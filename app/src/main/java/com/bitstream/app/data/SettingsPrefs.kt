package com.bitstream.app.data

import android.content.Context

object SettingsPrefs {
    private const val PREFS = "bitstream_settings"
    private const val KEY_RESUME = "resume_playback"
    private const val KEY_AUTOPLAY = "autoplay_first_link"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun resume(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_RESUME, true)

    fun setResume(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_RESUME, value).apply()
    }

    fun autoPlay(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_AUTOPLAY, false)

    fun setAutoPlay(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_AUTOPLAY, value).apply()
    }
}