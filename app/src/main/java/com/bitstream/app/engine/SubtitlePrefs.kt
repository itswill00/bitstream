package com.bitstream.app.engine

import android.content.Context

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
    private const val KEY_OFFSET = "offset_ms"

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

    /** Subtitle delay in milliseconds (positive = subtitles appear earlier). */
    fun offsetMs(ctx: Context): Long = prefs(ctx).getLong(KEY_OFFSET, 0L)

    fun saveOffset(ctx: Context, value: Long) {
        prefs(ctx).edit().putLong(KEY_OFFSET, value).apply()
    }
}
