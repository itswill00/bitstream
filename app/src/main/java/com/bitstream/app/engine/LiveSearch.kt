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
import kotlinx.coroutines.withContext

data class LiveResult(
    val name: String,
    val url: String,
    val apiName: String,
    val posterUrl: String?,
    val type: String?
)

/**
 * Runs a provider search. CloudStream uses the paginated `search(query, page)`
 * first; the single-arg variant throws `NotImplementedError` for providers that
 * only implement pagination, so we try that as a secondary fallback.
 */
private suspend fun searchOne(api: MainAPI, query: String): List<SearchResponse> {
    runCatching { api.search(query, 1)?.items }.getOrNull()?.let { return it }
    runCatching { api.search(query) }.getOrNull()?.let { return it }
    return emptyList()
}

/** Search across every enabled provider, in parallel. */
suspend fun searchLive(query: String): List<LiveResult> = withContext(Dispatchers.IO) {
    val apis = ProviderPrefs.enabledApis()
    coroutineScope {
        apis.map { api ->
            async {
                val results = try {
                    searchOne(api, query)
                } catch (t: Throwable) {
                    Engine.note("Search '${api.name}' error: ${t.message}")
                    emptyList()
                }
                results.map { r ->
                    LiveResult(
                        name = r.name,
                        url = r.url,
                        apiName = r.apiName,
                        posterUrl = r.posterUrl,
                        type = r.type?.name
                    )
                }
            }
        }.awaitAll().flatten().distinctBy { it.apiName + "|" + it.url }
    }
}

suspend fun loadLive(apiName: String, url: String): LoadResponse? = withContext(Dispatchers.IO) {
    val api = APIHolder.getApiFromNameNull(apiName) ?: return@withContext null
    runCatching { api.load(url) }.getOrNull()
}

/** Resolves all playable links and subtitle tracks for a data url. */
suspend fun resolvePlayback(
    apiName: String,
    data: String
): Pair<List<ExtractorLink>, List<SubtitleFile>> = withContext(Dispatchers.IO) {
    val api = APIHolder.getApiFromNameNull(apiName)
        ?: return@withContext emptyList<ExtractorLink>() to emptyList()
    val links = mutableListOf<ExtractorLink>()
    val subtitles = mutableListOf<SubtitleFile>()
    runCatching {
        api.loadLinks(data, false, { subtitles.add(it) }, { links.add(it) })
    }.onFailure { if (it is CancellationException) throw it }
    links.distinctBy { it.url } to subtitles.distinctBy { it.url }
}

/** A single event emitted while a provider resolves playback links. */
sealed interface PlaybackEvent {
    data class Link(val link: ExtractorLink) : PlaybackEvent
    data class Subtitle(val file: SubtitleFile) : PlaybackEvent
    data object Done : PlaybackEvent
}

/**
 * Resolves playback links **incrementally**: every link is emitted through the
 * flow as soon as its extractor finishes, instead of waiting for the whole
 * provider to finish. This lets the UI show/auto-play the first link quickly
 * while the remaining sources keep resolving in the background.
 */
fun resolvePlaybackFlow(apiName: String, data: String): Flow<PlaybackEvent> = callbackFlow {
    val api = APIHolder.getApiFromNameNull(apiName)
    if (api == null) {
        close()
        return@callbackFlow
    }
    runCatching {
        api.loadLinks(
            data,
            false,
            { trySend(PlaybackEvent.Subtitle(it)) },
            { trySend(PlaybackEvent.Link(it)) }
        )
    }.onFailure { if (it is CancellationException) throw it }
    trySend(PlaybackEvent.Done)
    close()
}

suspend fun resolveLinks(apiName: String, data: String): List<ExtractorLink> =
    resolvePlayback(apiName, data).first

fun providerNames(): List<String> = ProviderPrefs.enabledApis().map { it.name }.distinct()