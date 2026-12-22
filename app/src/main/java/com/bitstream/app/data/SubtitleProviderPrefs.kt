package com.bitstream.app.data

import android.content.Context

/**
 * Per-provider settings for the online subtitle sources: whether each one is
 * searched, and its own credentials.
 *
 * OpenSubtitles keeps its account in [com.bitstream.app.data.SubtitleAccountPrefs]
 * for backwards compatibility; every other provider stores its key or account
 * here, namespaced by provider id so the fields never collide.
 */
object SubtitleProviderPrefs {
    private const val PREFS = "bitstream_subtitle_providers"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(ctx: Context, id: String): Boolean = prefs(ctx).getBoolean("enabled_$id", true)

    fun setEnabled(ctx: Context, id: String, enabled: Boolean) {
        prefs(ctx).edit().putBoolean("enabled_$id", enabled).apply()
    }

    /** Keys whose values are credentials and must be encrypted at rest. */
    private val sensitiveKeys = setOf("api_key", "password", "token")

    fun value(ctx: Context, id: String, key: String): String {
        val stored = prefs(ctx).getString("$id.$key", "") ?: ""
        return if (key in sensitiveKeys) SecureSecrets.decode(ctx, stored) else stored
    }

    fun put(ctx: Context, id: String, key: String, value: String) {
        val stored = if (key in sensitiveKeys) {
            SecureSecrets.encode(ctx, value.trim())
        } else {
            value.trim()
        }
        val editor = prefs(ctx).edit().putString("$id.$key", stored)
        if (key == "email" || key == "password") editor.remove("$id.token")
        editor.apply()
    }

    fun clear(ctx: Context, id: String) {
        prefs(ctx).edit()
            .remove("$id.api_key")
            .remove("$id.email")
            .remove("$id.password")
            .remove("$id.token")
            .apply()
    }
}
