package com.bitstream.app.data

import android.content.Context

/**
 * Optional user-supplied TMDB credential. Accepts either the classic v3 API key
 * or a v4 Read Access Token. Values are encrypted at rest like the other account
 * secrets; an empty value falls back to the bundled public key.
 */
object TmdbPrefs {
    private const val PREFS = "bitstream_tmdb"
    private const val KEY_API = "api_key"

    @Volatile
    private var cached: String? = null

    fun initialize(ctx: Context) {
        cached = read(ctx)
    }

    fun apiKey(ctx: Context): String = read(ctx)

    /** Fast, context-free read used by the engine on every TMDB request. */
    fun currentKey(): String = cached ?: ""

    fun setApiKey(ctx: Context, value: String) {
        val clean = value.trim()
        cached = clean
        val editor = prefs(ctx).edit()
        if (clean.isBlank()) {
            editor.remove(KEY_API)
        } else {
            editor.putString(KEY_API, SecureSecrets.encode(ctx, clean))
        }
        editor.apply()
    }

    private fun read(ctx: Context): String {
        return SecureSecrets.decode(ctx, prefs(ctx).getString(KEY_API, "") ?: "").trim()
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
