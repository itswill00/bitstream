package com.bitstream.app.engine

import android.content.Context
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

data class HomeSection(
    val name: String,
    val items: List<LiveResult>,
    val horizontal: Boolean
)

/** Disk cache for the home feed so the app opens instantly. */
object HomeFeedCache {
    private const val PREFS = "bitstream_cache"
    private const val KEY_AT = "home_at"
    private const val KEY_DATA = "home_data"
    const val TTL_MS = 6 * 60 * 60 * 1000L // 6 hours

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun get(ctx: Context): Pair<List<HomeSection>, Long>? {
        val raw = prefs(ctx).getString(KEY_DATA, null) ?: return null
        val at = prefs(ctx).getLong(KEY_AT, 0L)
        return runCatching {
            val arr = JSONArray(raw)
            val sections = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val itemsArr = o.optJSONArray("items") ?: JSONArray()
                val items = (0 until itemsArr.length()).mapNotNull { j ->
                    val io = itemsArr.optJSONObject(j) ?: return@mapNotNull null
                    LiveResult(
                        name = io.optString("name"),
                        url = io.optString("url"),
                        apiName = io.optString("apiName"),
                        posterUrl = io.optString("posterUrl").ifBlank { null },
                        type = io.optString("type").ifBlank { null }
                    )
                }
                if (items.isEmpty()) null else HomeSection(
                    name = o.optString("name"),
                    items = items,
                    horizontal = o.optBoolean("horizontal", false)
                )
            }
            sections to at
        }.getOrNull()
    }

    fun put(ctx: Context, sections: List<HomeSection>) {
        runCatching {
            val arr = JSONArray()
            sections.forEach { sec ->
                val items = JSONArray()
                sec.items.forEach { item ->
                    items.put(
                        JSONObject().apply {
                            put("name", item.name)
                            put("url", item.url)
                            put("apiName", item.apiName)
                            put("posterUrl", item.posterUrl ?: "")
                            put("type", item.type ?: "")
                        }
                    )
                }
                arr.put(
                    JSONObject().apply {
                        put("name", sec.name)
                        put("horizontal", sec.horizontal)
                        put("items", items)
                    }
                )
            }
            prefs(ctx).edit()
                .putLong(KEY_AT, System.currentTimeMillis())
                .putString(KEY_DATA, arr.toString())
                .apply()
        }
    }

    fun clear(ctx: Context) {
        prefs(ctx).edit().remove(KEY_AT).remove(KEY_DATA).apply()
    }
}

/**
 * Loads the home feed, using a disk cache. When the cache is fresh it is
 * returned without any network call, so opening the app is instant.
 */
suspend fun loadHomeFeed(context: Context, force: Boolean = false): List<HomeSection> =
    withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!force) {
            val cached = HomeFeedCache.get(context)
            if (cached != null && cached.first.isNotEmpty() && now - cached.second < HomeFeedCache.TTL_MS) {
                return@withContext cached.first
            }
        }

        val fresh = fetchHomeFeed()
        if (fresh.isNotEmpty()) {
            HomeFeedCache.put(context, fresh)
            fresh
        } else {
            HomeFeedCache.get(context)?.first ?: emptyList()
        }
    }

private suspend fun fetchHomeFeed(): List<HomeSection> {
    val apis = APIHolder.apis.toList()
        .filter { it.mainPage.isNotEmpty() && ProviderPrefs.isEnabled(it.name) }
        .sortedByDescending { it.name.contains("StreamPlay", ignoreCase = true) }

    for (api in apis) {
        val sections = loadProviderSections(api)
        if (sections.isNotEmpty()) return sections
    }
    return emptyList()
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