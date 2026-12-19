package com.bitstream.app.data

import android.content.Context

/** Lightweight persisted Search filters: provider scope and media type. */
object SearchPrefs {
    private const val PREFS = "bitstream_search_prefs"
    private const val KEY_PROVIDER = "provider"
    private const val KEY_TYPE = "type"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun provider(ctx: Context): String? =
        prefs(ctx).getString(KEY_PROVIDER, null)?.takeIf { it.isNotBlank() }

    fun setProvider(ctx: Context, api: String?) {
        val edit = prefs(ctx).edit()
        if (api.isNullOrBlank()) edit.remove(KEY_PROVIDER) else edit.putString(KEY_PROVIDER, api)
        edit.apply()
    }

    fun type(ctx: Context): String? =
        prefs(ctx).getString(KEY_TYPE, null)?.takeIf { it.isNotBlank() }

    fun setType(ctx: Context, type: String?) {
        val edit = prefs(ctx).edit()
        if (type.isNullOrBlank()) edit.remove(KEY_TYPE) else edit.putString(KEY_TYPE, type)
        edit.apply()
    }
}
