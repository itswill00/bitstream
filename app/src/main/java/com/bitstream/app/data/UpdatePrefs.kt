package com.bitstream.app.data

import android.content.Context

/** State for the in-app updater (throttling, skipped versions, preference). */
object UpdatePrefs {
    private const val PREFS = "bitstream_update"
    private const val KEY_LAST_CHECK = "last_check"
    private const val KEY_SKIPPED = "skipped_version"
    private const val KEY_AUTO = "auto_check"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun lastCheck(ctx: Context): Long = prefs(ctx).getLong(KEY_LAST_CHECK, 0L)

    fun setLastCheck(ctx: Context, value: Long) {
        prefs(ctx).edit().putLong(KEY_LAST_CHECK, value).apply()
    }

    fun skippedVersion(ctx: Context): String? =
        prefs(ctx).getString(KEY_SKIPPED, null)?.takeIf { it.isNotBlank() }

    fun setSkippedVersion(ctx: Context, version: String?) {
        prefs(ctx).edit().apply {
            if (version.isNullOrBlank()) remove(KEY_SKIPPED) else putString(KEY_SKIPPED, version)
        }.apply()
    }

    fun autoCheck(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_AUTO, true)

    fun setAutoCheck(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_AUTO, value).apply()
    }
}
