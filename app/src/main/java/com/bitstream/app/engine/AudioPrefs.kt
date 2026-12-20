package com.bitstream.app.engine

import android.content.Context
import org.json.JSONObject

/**
 * The audio track the user picked for one title, remembered so Continue watching
 * (and any re-open or source switch) resumes with the same track instead of the
 * stream's default. Provider keys are not stable across sources, so the label
 * and language are kept too and used as fallbacks when matching.
 */
data class AudioTitleState(
    val key: String? = null,
    val label: String? = null,
    val lang: String? = null,
    val episode: String? = null
)

object AudioPrefs {
    private const val PREFS = "bitstream_audio"
    private const val KEY_STATES = "title_state_map"

    /** Cap on how many per-title audio choices to remember. */
    private const val MAX_STATES = 200

    private val lock = Any()

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun titleState(ctx: Context, watchKey: String): AudioTitleState? = allStates(ctx)[watchKey]

    fun saveTitleState(ctx: Context, watchKey: String, state: AudioTitleState) =
        synchronized(lock) {
            val map = allStates(ctx).toMutableMap()
            map.remove(watchKey) // re-insert so the newest stays last for trimming
            map[watchKey] = state
            val trimmed = if (map.size > MAX_STATES) {
                map.entries.drop(map.size - MAX_STATES).associate { it.key to it.value }
            } else {
                map
            }
            persistStates(ctx, trimmed)
        }

    private fun allStates(ctx: Context): Map<String, AudioTitleState> {
        val raw = prefs(ctx).getString(KEY_STATES, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                for (key in obj.keys()) {
                    val entry = obj.optJSONObject(key) ?: continue
                    runCatching { entry.toTitleState() }.getOrNull()?.let { put(key, it) }
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun persistStates(ctx: Context, map: Map<String, AudioTitleState>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v.toJson()) }
        prefs(ctx).edit().putString(KEY_STATES, obj.toString()).apply()
    }

    private fun AudioTitleState.toJson(): JSONObject = JSONObject().apply {
        put("k", key ?: "")
        put("l", label ?: "")
        put("g", lang ?: "")
        put("e", episode ?: "")
    }

    private fun JSONObject.toTitleState(): AudioTitleState = AudioTitleState(
        key = optString("k").ifBlank { null },
        label = optString("l").ifBlank { null },
        lang = optString("g").ifBlank { null },
        episode = optString("e").ifBlank { null }
    )
}
