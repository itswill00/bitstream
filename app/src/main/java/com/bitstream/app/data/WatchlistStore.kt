package com.bitstream.app.data

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import org.json.JSONArray
import org.json.JSONObject

data class WatchlistEntry(
    val key: String,
    val title: String,
    val url: String,
    val posterUrl: String?,
    val apiName: String?,
    val type: String?,
    val addedAt: Long,
    /** Release year, used to resolve the series on TMDB for episode alerts. */
    val year: Int? = null
)

/** Local "My list" bookmark store, backed by SharedPreferences (JSON). */
object WatchlistStore {
    private const val PREFS = "bitstream_watchlist"
    private const val KEY = "entries"
    private const val MAX = 200

    private val revisionState = mutableIntStateOf(0)

    /** Read this in Compose to recompose when the list changes. */
    val revision: Int get() = revisionState.intValue

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun all(ctx: Context): List<WatchlistEntry> {
        val raw = prefs(ctx).getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                WatchlistEntry(
                    key = o.optString("key"),
                    title = o.optString("title"),
                    url = o.optString("url"),
                    posterUrl = o.optString("posterUrl").ifBlank { null },
                    apiName = o.optString("apiName").ifBlank { null },
                    type = o.optString("type").ifBlank { null },
                    addedAt = o.optLong("addedAt"),
                    year = o.optInt("year", -1).takeIf { it > 0 }
                )
            }.sortedByDescending { it.addedAt }
        }.getOrDefault(emptyList())
    }

    fun contains(ctx: Context, key: String): Boolean = all(ctx).any { it.key == key }

    fun add(ctx: Context, entry: WatchlistEntry) {
        runCatching {
            val trimmed = (all(ctx).filterNot { it.key == entry.key } + entry)
                .sortedByDescending { it.addedAt }
                .take(MAX)
            persist(ctx, trimmed)
        }
    }

    fun remove(ctx: Context, key: String) {
        runCatching { persist(ctx, all(ctx).filterNot { it.key == key }) }
    }

    /** Adds when missing, removes when present; returns the new membership state. */
    fun toggle(ctx: Context, entry: WatchlistEntry): Boolean {
        return if (contains(ctx, entry.key)) {
            remove(ctx, entry.key)
            false
        } else {
            add(ctx, entry)
            true
        }
    }

    private fun persist(ctx: Context, list: List<WatchlistEntry>) {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("key", e.key)
                    put("title", e.title)
                    put("url", e.url)
                    put("posterUrl", e.posterUrl ?: "")
                    put("apiName", e.apiName ?: "")
                    put("type", e.type ?: "")
                    put("addedAt", e.addedAt)
                    put("year", e.year ?: -1)
                }
            )
        }
        prefs(ctx).edit().putString(KEY, arr.toString()).apply()
        revisionState.intValue++
    }
}
