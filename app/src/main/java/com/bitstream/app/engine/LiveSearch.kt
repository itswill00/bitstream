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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    catchingCancellation { api.search(query, 1)?.items }.getOrNull()?.let { return it }
    catchingCancellation { api.search(query) }.getOrNull()?.let { return it }
    return emptyList()
}

private suspend fun searchProvider(api: MainAPI, query: String): List<LiveResult> {
    val results = try {
        searchOne(api, query)
    } catch (c: kotlinx.coroutines.CancellationException) {
        throw c
    } catch (t: Throwable) {
        Engine.note("Search '${api.name}' error: ${t.message}")
        emptyList()
    }
    if (!nsfwContentAllowed() && api.isNsfwProvider()) return emptyList()
    return results.map { r ->
        LiveResult(
            name = r.name,
            url = r.url,
            apiName = r.apiName,
            posterUrl = r.posterUrl,
            type = r.type?.name,
            rating = r.rating10()
        )
    }.filter { nsfwContentAllowed() || !isNsfwContent(it.apiName, it.type) }
}

/** Search across every enabled provider, in parallel. */
suspend fun searchLive(query: String): List<LiveResult> = withContext(Dispatchers.IO) {
    val apis = ProviderPrefs.enabledApis()
    coroutineScope {
        apis.map { api -> async { searchProvider(api, query) } }.awaitAll().flatten()
            .distinctBy { it.apiName + "|" + it.url }
    }
}

/**
 * Emits the merged results after each provider finishes, so a slow provider no
 * longer holds back results that are already ready. The first emission arrives
 * as early as the fastest provider; the flow completes once all providers end.
 */
fun searchLiveProgressive(query: String): Flow<List<LiveResult>> = channelFlow {
    val apis = ProviderPrefs.enabledApis()
    val merged = LinkedHashMap<String, LiveResult>()
    val lock = Any()
    coroutineScope {
        apis.map { api ->
            launch(Dispatchers.IO) {
                val results = searchProvider(api, query)
                if (results.isEmpty()) return@launch
                val snapshot = synchronized(lock) {
                    results.forEach { merged.putIfAbsent(it.apiName + "|" + it.url, it) }
                    merged.values.toList()
                }
                send(snapshot)
            }
        }.forEach { it.join() }
    }
}

suspend fun loadLive(apiName: String, url: String): LoadResponse? = withContext(Dispatchers.IO) {
    val api = APIHolder.getApiFromNameNull(apiName) ?: return@withContext null
    if (!nsfwContentAllowed() && api.isNsfwProvider()) return@withContext null
    val response = runCatching { api.load(url) }.getOrNull() ?: return@withContext null
    if (!nsfwContentAllowed() && isNsfwType(response.type?.name)) return@withContext null
    response
}

/** A single event emitted while a provider resolves playback links. */
sealed interface PlaybackEvent {
    data class Link(val link: ExtractorLink) : PlaybackEvent
    data class Subtitle(val file: SubtitleFile) : PlaybackEvent
    data object Done : PlaybackEvent
}

fun providerNames(): List<String> = ProviderPrefs.enabledApis().map { it.name }.distinct()