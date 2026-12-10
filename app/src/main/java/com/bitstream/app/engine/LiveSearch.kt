package com.bitstream.app.engine

import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.utils.ExtractorLink
import kotlinx.coroutines.Dispatchers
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

/** Search across every enabled provider. */
suspend fun searchLive(query: String): List<LiveResult> = withContext(Dispatchers.IO) {
    ProviderPrefs.enabledApis().flatMap { api ->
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
    }.distinctBy { it.apiName + "|" + it.url }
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
    }
    links.distinctBy { it.url } to subtitles.distinctBy { it.url }
}

suspend fun resolveLinks(apiName: String, data: String): List<ExtractorLink> =
    resolvePlayback(apiName, data).first

fun providerNames(): List<String> = ProviderPrefs.enabledApis().map { it.name }.distinct()