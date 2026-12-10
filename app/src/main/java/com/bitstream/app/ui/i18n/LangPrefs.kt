package com.bitstream.app.ui.i18n

import android.content.Context

object LangPrefs {
    private const val PREFS = "bitstream_prefs"
    private const val KEY = "app_lang"

    fun get(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "en") ?: "en"

    fun set(context: Context, value: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, value).apply()
    }
}