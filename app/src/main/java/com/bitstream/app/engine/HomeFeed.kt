package com.bitstream.app.engine

import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class HomeSection(
    val name: String,
    val items: List<LiveResult>,
    val horizontal: Boolean
)

/**
 * Loads the home feed from the first provider that returns real sections.
 * Providers are ordered with StreamPlay first, then everything else.
 */
suspend fun loadHomeFeed(): List<HomeSection> = withContext(Dispatchers.IO) {
    val apis = APIHolder.apis.toList()
        .filter { it.mainPage.isNotEmpty() }
        .sortedByDescending { it.name.contains("StreamPlay", ignoreCase = true) }

    for (api in apis) {
        val sections = loadProviderSections(api)
        if (sections.isNotEmpty()) return@withContext sections
    }
    emptyList()
}

private suspend fun loadProviderSections(api: MainAPI): List<HomeSection> = coroutineScope {
    val requests = api.mainPage.take(7)
    val responses = requests.map { mp ->
        async {
            withTimeoutOrNull(15_000) {
                runCatching {
                    api.getMainPage(
                        1,
                        MainPageRequest(
                            name = mp.name,
                            data = mp.data,
                            horizontalImages = mp.horizontalImages
                        )
                    )
                }.getOrNull()
            }
        }
    }.awaitAll()

    responses.filterNotNull().flatMap { response ->
        response.items.mapNotNull { pageList ->
            val items = pageList.list.mapNotNull { r ->
                LiveResult(
                    name = r.name,
                    url = r.url,
                    apiName = r.apiName,
                    posterUrl = r.posterUrl,
                    type = r.type?.name
                )
            }
            if (items.isEmpty()) null else HomeSection(
                name = pageList.name,
                items = items,
                horizontal = pageList.isHorizontalImages
            )
        }
    }
}