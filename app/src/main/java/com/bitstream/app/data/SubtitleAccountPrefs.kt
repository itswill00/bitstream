package com.bitstream.app.data

import android.content.Context

/** OpenSubtitles account + cached bearer token for the subtitle downloader. */
object SubtitleAccountPrefs {
    private const val PREFS = "bitstream_opensubtitles"
    private const val KEY_USER = "username"
    private const val KEY_PASS = "password"
    private const val KEY_TOKEN = "token"
    private const val KEY_API = "api_key"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun apiKey(ctx: Context): String = prefs(ctx).getString(KEY_API, "") ?: ""

    fun saveApiKey(ctx: Context, value: String) {
        prefs(ctx).edit().putString(KEY_API, value.trim()).apply()
    }

    fun username(ctx: Context): String = prefs(ctx).getString(KEY_USER, "") ?: ""

    fun password(ctx: Context): String = prefs(ctx).getString(KEY_PASS, "") ?: ""

    fun token(ctx: Context): String? =
        prefs(ctx).getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }

    fun saveCredentials(ctx: Context, username: String, password: String) {
        prefs(ctx).edit().putString(KEY_USER, username).putString(KEY_PASS, password).apply()
    }

    fun saveToken(ctx: Context, token: String?) {
        prefs(ctx).edit().apply {
            if (token.isNullOrBlank()) remove(KEY_TOKEN) else putString(KEY_TOKEN, token)
        }.apply()
    }

    /**
     * Signs out completely: the cached token and the saved username, password and
     * API key. Signing out is meant to remove the account from the device, and the
     * credentials are stored in plain text, so nothing is left behind. This matches
     * SubDL, whose sign-out already clears every stored value.
     */
    fun clear(ctx: Context) {
        prefs(ctx).edit().clear().apply()
    }
}
