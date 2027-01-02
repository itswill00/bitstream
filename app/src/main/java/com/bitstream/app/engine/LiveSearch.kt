package com.bitstream.app.engine

import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.utils.ExtractorLink
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class LiveResult(
    val name: String,
    val url: String,
    val apiName: String,
    val posterUrl: String?,
    val type: String?,
    /** 0..10, or null when the provider gives no score. */
    val rating: Double? = null
)

/** Normalises CloudStream's score field into a 0..10 rating. */
internal fun SearchResponse.rating10(): Double? =
    score?.toDouble(10)?.takeIf { it >= 0.1 }

/**
 * Runs a provider search. CloudStream uses the paginated `search(query, page)`
 * first; the single-arg variant throws `NotImplementedError` for providers that
 * only implement pagination, so we try that as a secondary fallback.
 */
private suspend fun searchOne(api: MainAPI, query: String): List<SearchResponse> {
    val paged = catchingCancellation { api.search(query, 1)?.items }
    paged.getOrNull()?.let { return it }
    val single = catchingCancellation { api.search(query) }
    single.getOrNull()?.let { return it }
    // A real failure (offline, broken site) must not pass for "no results": it
    // would be cached and repeated after the connection is back.
    listOf(paged, single)
        .firstNotNullOfOrNull { it.exceptionOrNull()?.takeIf { e -> e !is NotImplementedError } }
        ?.let { throw it }
    return emptyList()
}

private const val SEARCH_CACHE_TTL_MS = 5 * 60 * 1000L
private const val SEARCH_CACHE_MAX = 96

/** Small process-memory LRU for provider query results, including TTL expiry. */
internal object ProviderSearchCache {
    private data class Entry(val results: List<LiveResult>, val at: Long)

    private val entries = LinkedHashMap<String, Entry>(SEARCH_CACHE_MAX, 0.75f, true)

    @Synchronized
    fun get(key: String, now: Long = System.currentTimeMillis()): List<LiveResult>? {
        val entry = entries[key] ?: return null
        if (now - entry.at > SEARCH_CACHE_TTL_MS) {
            entries.remove(key)
            return null
        }
        return entry.results
    }

    @Synchronized
    fun put(
        key: String,
        results: List<LiveResult>,
        now: Long = System.currentTimeMillis()
    ) {
        entries[key] = Entry(results.toList(), now)
        while (entries.size > SEARCH_CACHE_MAX) {
            val oldest = entries.entries.iterator()
            if (!oldest.hasNext()) break
            oldest.next()
            oldest.remove()
        }
    }

    @Synchronized
    fun clear() {
        entries.clear()
    }
}

internal fun providerSearchCacheKey(
    apiName: String,
    query: String,
    nsfwAllowed: Boolean,
    language: String
): String = listOf(
    apiName,
    query.trim().lowercase(java.util.Locale.ROOT),
    if (nsfwAllowed) "1" else "0",
    language
).joinToString("\u0000")

private const val MAX_CONCURRENT_SEARCHES = 6
private const val PROVIDER_SEARCH_TIMEOUT_MS = 20_000L
private val searchGate = Semaphore(MAX_CONCURRENT_SEARCHES)

/** Results for one provider, or null when the request failed or timed out. */
private suspend fun searchProvider(api: MainAPI, query: String): List<LiveResult>? {
    val nsfwAllowed = nsfwContentAllowed()
    val cacheKey = providerSearchCacheKey(
        apiName = api.name,
        query = query,
        nsfwAllowed = nsfwAllowed,
        language = java.util.Locale.getDefault().toLanguageTag()
    )
    ProviderSearchCache.get(cacheKey)?.let { return it }
    if (!nsfwAllowed && api.isNsfwProvider()) return emptyList()
    return searchGate.withPermit {
        // Another provider search may have filled this entry while we waited.
        ProviderSearchCache.get(cacheKey)?.let { return@withPermit it }
        val results = try {
            // A provider that hangs must not hold a permit or keep the whole
            // search spinning forever. Timeout is not cached, so a retry works.
            withTimeoutOrNull(PROVIDER_SEARCH_TIMEOUT_MS) { searchOne(api, query) }
        } catch (c: kotlinx.coroutines.CancellationException) {
            throw c
        } catch (t: Throwable) {
            Engine.note("Search '${api.name}' error: ${t.message}")
            // Do not cache a failed request: the provider may recover on retry.
            return@withPermit null
        }
        if (results == null) {
            Engine.note("Search '${api.name}' timed out")
            return@withPermit null
        }
        val mapped = results.map { r ->
            PosterHeaders.remember(r.posterUrl, r.posterHeaders)
            LiveResult(
                name = r.name,
                url = r.url,
                apiName = r.apiName,
                posterUrl = r.posterUrl,
                type = r.type?.name,
                rating = r.rating10()
            )
        }.filter { nsfwAllowed || !isNsfwContent(it.apiName, it.type) }
        ProviderSearchCache.put(cacheKey, mapped)
        mapped
    }
}

/** Search across every enabled provider, in parallel. */
suspend fun searchLive(query: String): List<LiveResult> = withContext(Dispatchers.IO) {
    val apis = ProviderPrefs.enabledApis()
    coroutineScope {
        apis.map { api -> async { searchProvider(api, query) } }.awaitAll().filterNotNull().flatten()
            .distinctBy { it.apiName + "|" + it.url }
    }
}

/**
 * Emits the merged results after each provider finishes, so a slow provider no
 * longer holds back results that are already ready. The first emission arrives
 * as early as the fastest provider; the flow completes once all providers end.
 * [onFinished] reports whether every provider failed and whether any did, so an
 * offline search can offer a retry instead of claiming there is nothing to find.
 */
fun searchLiveProgressive(
    query: String,
    onFinished: (allFailed: Boolean, someFailed: Boolean) -> Unit = { _, _ -> }
): Flow<List<LiveResult>> = channelFlow {
    val apis = ProviderPrefs.enabledApis()
    val merged = LinkedHashMap<String, LiveResult>()
    val lock = Mutex()
    val sendLock = Mutex()
    var answered = 0
    var snapshotSeq = 0
    var sentSeq = 0
    coroutineScope {
        apis.map { api ->
            launch(Dispatchers.IO) {
                val results = searchProvider(api, query) ?: return@launch
                lock.withLock { answered++ }
                if (results.isEmpty()) return@launch
                // Snapshot under the lock, then send through a separate lock.
                // Snapshot seq numbers make sure a newer list can never be
                // overwritten by an older one, while the state lock is free
                // during a slow collector send so other providers can keep merging.
                val (snapshot, seq) = lock.withLock {
                    results.forEach { merged.putIfAbsent(it.apiName + "|" + it.url, it) }
                    merged.values.toList() to ++snapshotSeq
                }
                sendLock.withLock {
                    if (seq > sentSeq) {
                        send(snapshot)
                        sentSeq = seq
                    }
                }
            }
        }.forEach { it.join() }
    }
    val failed = apis.size - answered
    onFinished(apis.isNotEmpty() && answered == 0, failed > 0)
}

private const val PROVIDER_WAIT_MS = 20_000L

/**
 * Waits for [apiName] to be registered. Extensions load in the background at
 * launch, so a page opened from a link or restored after a restart asks early.
 */
internal suspend fun awaitProvider(apiName: String) {
    if (APIHolder.getApiFromNameNull(apiName) != null) return
    withTimeoutOrNull(PROVIDER_WAIT_MS) {
        Engine.state.first {
            APIHolder.getApiFromNameNull(apiName) != null || (!it.syncing && it.providers > 0)
        }
    }
}

suspend fun loadLive(apiName: String, url: String): LoadResponse? = withContext(Dispatchers.IO) {
    awaitProvider(apiName)
    val api = APIHolder.getApiFromNameNull(apiName) ?: return@withContext null
    if (!nsfwContentAllowed() && api.isNsfwProvider()) return@withContext null
    val response = catchingCancellation { api.load(url) }.getOrNull() ?: return@withContext null
    if (!nsfwContentAllowed() && isNsfwType(response.type.name)) return@withContext null
    PosterHeaders.remember(response.posterUrl, response.posterHeaders)
    PosterHeaders.remember(response.backgroundPosterUrl, response.posterHeaders)
    response.recommendations?.forEach { PosterHeaders.remember(it.posterUrl, it.posterHeaders) }
    response
}

/** A single event emitted while a provider resolves playback links. */
sealed interface PlaybackEvent {
    data class Link(val link: ExtractorLink) : PlaybackEvent
    data class Subtitle(val file: SubtitleFile) : PlaybackEvent
    data object Done : PlaybackEvent
}

fun providerNames(): List<String> = ProviderPrefs.enabledApis().map { it.name }.distinct()