package com.bitstream.app.engine

import android.content.Context
import org.json.JSONObject

/** Visual + timing settings for subtitles, persisted across sessions. */
data class SubtitleStyle(
    val fontSizeSp: Float = 20f,
    val textColor: Int = 0xFFFFFFFF.toInt(),
    val bold: Boolean = false,
    val uppercase: Boolean = false,
    val outline: Boolean = true,
    val background: Boolean = false,
    val elevationDp: Int = 20
)

object SubtitlePrefs {
    private const val PREFS = "bitstream_subtitle"
    private const val KEY_SIZE = "size"
    private const val KEY_COLOR = "color"
    private const val KEY_BOLD = "bold"
    private const val KEY_UPPER = "upper"
    private const val KEY_OUTLINE = "outline"
    private const val KEY_BG = "bg"
    private const val KEY_ELEVATION = "elevation"
    private const val KEY_OFFSETS = "offset_ms_map"

    /** Cap on how many per-title delays to remember. */
    private const val MAX_OFFSETS = 200

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun style(ctx: Context): SubtitleStyle {
        val p = prefs(ctx)
        val defaults = SubtitleStyle()
        return SubtitleStyle(
            fontSizeSp = p.getFloat(KEY_SIZE, defaults.fontSizeSp),
            textColor = p.getInt(KEY_COLOR, defaults.textColor),
            bold = p.getBoolean(KEY_BOLD, defaults.bold),
            uppercase = p.getBoolean(KEY_UPPER, defaults.uppercase),
            outline = p.getBoolean(KEY_OUTLINE, defaults.outline),
            background = p.getBoolean(KEY_BG, defaults.background),
            elevationDp = p.getInt(KEY_ELEVATION, defaults.elevationDp)
        )
    }

    fun saveStyle(ctx: Context, style: SubtitleStyle) {
        prefs(ctx).edit()
            .putFloat(KEY_SIZE, style.fontSizeSp)
            .putInt(KEY_COLOR, style.textColor)
            .putBoolean(KEY_BOLD, style.bold)
            .putBoolean(KEY_UPPER, style.uppercase)
            .putBoolean(KEY_OUTLINE, style.outline)
            .putBoolean(KEY_BG, style.background)
            .putInt(KEY_ELEVATION, style.elevationDp)
            .apply()
    }

    /**
     * Subtitle delay in milliseconds for one title (keyed by its watch key;
     * positive = subtitles appear earlier).
     *
     * It used to be a single global value, so syncing one title shifted the
     * subtitles of every other title and forced a manual re-sync each time.
     */
    fun offsetMs(ctx: Context, key: String): Long = allOffsets(ctx)[key] ?: 0L

    fun saveOffset(ctx: Context, key: String, value: Long) {
        val map = allOffsets(ctx).toMutableMap()
        map.remove(key)
        if (value != 0L) map[key] = value
        val trimmed = if (map.size > MAX_OFFSETS) {
            map.entries.drop(map.size - MAX_OFFSETS).associate { it.key to it.value }
        } else {
            map
        }
        persistOffsets(ctx, trimmed)
    }

    private fun allOffsets(ctx: Context): Map<String, Long> {
        val raw = prefs(ctx).getString(KEY_OFFSETS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            obj.keys().asSequence().associateWith { obj.optLong(it) }
        }.getOrDefault(emptyMap())
    }

    private fun persistOffsets(ctx: Context, map: Map<String, Long>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs(ctx).edit().putString(KEY_OFFSETS, obj.toString()).apply()
    }
}
