package com.bitstream.app.engine

import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.LoadResponse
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

private inline fun <T> safeList(block: () -> List<T>?): List<T> =
    runCatching { block() }.getOrNull().orEmpty()

/** Search across every loaded provider. */
suspend fun searchLive(query: String): List<LiveResult> = withContext(Dispatchers.IO) {
    APIHolder.apis.toList().flatMap { api ->
        safeList { api.search(query) }.map { r ->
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

suspend fun resolveLinks(apiName: String, data: String): List<ExtractorLink> =
    withContext(Dispatchers.IO) {
        val api = APIHolder.getApiFromNameNull(apiName) ?: return@withContext emptyList()
        val out = mutableListOf<ExtractorLink>()
        runCatching {
            api.loadLinks(data, false, {}, { link -> out.add(link) })
        }
        out.distinctBy { it.url }
    }

fun providerNames(): List<String> = APIHolder.apis.toList().map { it.name }.distinct()
