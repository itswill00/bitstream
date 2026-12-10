package com.bitstream.app.data

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import org.json.JSONArray
import org.json.JSONObject

data class WatchEntry(
    val key: String,
    val title: String,
    val url: String,
    val referer: String?,
    val headers: String?,
    val posterUrl: String?,
    val apiName: String?,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
    val source: String? = null,
    val type: String? = null
) {
    val progress: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    fun toPlayRequest(): PlayRequest = PlayRequest(
        title = title,
        url = url,
        referer = referer,
        headers = headers,
        subtitles = null,
        key = key,
        posterUrl = posterUrl,
        apiName = apiName,
        source = source,
        type = type
    )
}

/** Local "continue watching" store, backed by SharedPreferences (JSON). */
object WatchStore {
    private const val PREFS = "bitstream_watch"
    private const val KEY = "entries"
    private const val MAX = 20

    private val revisionState = mutableIntStateOf(0)

    /** Read this in Compose to recompose when progress changes. */
    val revision: Int get() = revisionState.intValue

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun all(ctx: Context): List<WatchEntry> {
        val raw = prefs(ctx).getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                WatchEntry(
                    key = o.optString("key"),
                    title = o.optString("title"),
                    url = o.optString("url"),
                    referer = o.optString("referer").ifBlank { null },
                    headers = o.optString("headers").ifBlank { null },
                    posterUrl = o.optString("posterUrl").ifBlank { null },
                    apiName = o.optString("apiName").ifBlank { null },
                    positionMs = o.optLong("positionMs"),
                    durationMs = o.optLong("durationMs"),
                    updatedAt = o.optLong("updatedAt"),
                    source = o.optString("source").ifBlank { null },
                    type = o.optString("type").ifBlank { null }
                )
            }
        }.getOrDefault(emptyList())
    }

    fun get(ctx: Context, key: String): WatchEntry? = all(ctx).firstOrNull { it.key == key }

    fun save(ctx: Context, entry: WatchEntry) {
        runCatching {
            val trimmed = (all(ctx).filterNot { it.key == entry.key } + entry)
                .sortedByDescending { it.updatedAt }
                .take(MAX)
            val arr = JSONArray()
            trimmed.forEach { e ->
                arr.put(
                    JSONObject().apply {
                        put("key", e.key)
                        put("title", e.title)
                        put("url", e.url)
                        put("referer", e.referer ?: "")
                        put("headers", e.headers ?: "")
                        put("posterUrl", e.posterUrl ?: "")
                        put("apiName", e.apiName ?: "")
                        put("positionMs", e.positionMs)
                        put("durationMs", e.durationMs)
                        put("updatedAt", e.updatedAt)
                        put("source", e.source ?: "")
                        put("type", e.type ?: "")
                    }
                )
            }
            prefs(ctx).edit().putString(KEY, arr.toString()).apply()
            revisionState.intValue++
        }
    }

    fun remove(ctx: Context, key: String) {
        runCatching {
            val remaining = all(ctx).filterNot { it.key == key }
            val arr = JSONArray()
            remaining.forEach { e ->
                arr.put(
                    JSONObject().apply {
                        put("key", e.key)
                        put("title", e.title)
                        put("url", e.url)
                        put("referer", e.referer ?: "")
                        put("headers", e.headers ?: "")
                        put("posterUrl", e.posterUrl ?: "")
                        put("apiName", e.apiName ?: "")
                        put("positionMs", e.positionMs)
                        put("durationMs", e.durationMs)
                        put("updatedAt", e.updatedAt)
                        put("source", e.source ?: "")
                        put("type", e.type ?: "")
                    }
                )
            }
            prefs(ctx).edit().putString(KEY, arr.toString()).apply()
            revisionState.intValue++
        }
    }

    fun clear(ctx: Context) {
        prefs(ctx).edit().remove(KEY).apply()
        revisionState.intValue++
    }
}