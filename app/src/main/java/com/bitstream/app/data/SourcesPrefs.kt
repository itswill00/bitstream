package com.bitstream.app.data

import android.content.Context
import java.util.Locale

/**
 * Sort and filter choices for the Sources screen. They are remembered so the
 * list does not reset to the default order every time the tab is opened.
 */
object SourcesPrefs {
    private const val PREFS = "bitstream_sources"
    private const val KEY_PROVIDER_SORT = "provider_sort"
    private const val KEY_PROVIDER_FILTER = "provider_filter"
    private const val KEY_PROVIDER_LANGUAGES = "provider_languages"
    private const val KEY_PROVIDER_TYPES = "provider_types"
    private const val KEY_EXTENSION_SORT = "extension_sort"
    private const val KEY_EXTENSION_FILTER = "extension_filter"
    private const val KEY_EXTENSION_LANGUAGES = "extension_languages"
    private const val KEY_EXTENSION_TYPES = "extension_types"
    private const val KEY_EXTENSION_REPOS = "extension_repos"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun readSet(ctx: Context, key: String): Set<String> =
        prefs(ctx).getStringSet(key, emptySet())?.toSet() ?: emptySet()

    private fun writeSet(ctx: Context, key: String, value: Set<String>) {
        val clean = value.map { it.trim().lowercase(Locale.ROOT) }.toSet()
        prefs(ctx).edit().putStringSet(key, clean).apply()
    }

    fun providerSort(ctx: Context): Int = prefs(ctx).getInt(KEY_PROVIDER_SORT, 0)

    fun setProviderSort(ctx: Context, value: Int) {
        prefs(ctx).edit().putInt(KEY_PROVIDER_SORT, value).apply()
    }

    fun providerFilter(ctx: Context): Int = prefs(ctx).getInt(KEY_PROVIDER_FILTER, 0)

    fun setProviderFilter(ctx: Context, value: Int) {
        prefs(ctx).edit().putInt(KEY_PROVIDER_FILTER, value).apply()
    }

    fun providerLanguages(ctx: Context): Set<String> =
        readSet(ctx, KEY_PROVIDER_LANGUAGES)

    fun setProviderLanguages(ctx: Context, value: Set<String>) {
        writeSet(ctx, KEY_PROVIDER_LANGUAGES, value)
    }

    fun providerTypes(ctx: Context): Set<String> = readSet(ctx, KEY_PROVIDER_TYPES)

    fun setProviderTypes(ctx: Context, value: Set<String>) {
        writeSet(ctx, KEY_PROVIDER_TYPES, value)
    }

    fun extensionSort(ctx: Context): Int = prefs(ctx).getInt(KEY_EXTENSION_SORT, 0)

    fun setExtensionSort(ctx: Context, value: Int) {
        prefs(ctx).edit().putInt(KEY_EXTENSION_SORT, value).apply()
    }

    fun extensionFilter(ctx: Context): Int = prefs(ctx).getInt(KEY_EXTENSION_FILTER, 0)

    fun setExtensionFilter(ctx: Context, value: Int) {
        prefs(ctx).edit().putInt(KEY_EXTENSION_FILTER, value).apply()
    }

    fun extensionLanguages(ctx: Context): Set<String> =
        readSet(ctx, KEY_EXTENSION_LANGUAGES)

    fun setExtensionLanguages(ctx: Context, value: Set<String>) {
        writeSet(ctx, KEY_EXTENSION_LANGUAGES, value)
    }

    fun extensionTypes(ctx: Context): Set<String> = readSet(ctx, KEY_EXTENSION_TYPES)

    fun setExtensionTypes(ctx: Context, value: Set<String>) {
        writeSet(ctx, KEY_EXTENSION_TYPES, value)
    }

    fun extensionRepos(ctx: Context): Set<String> = readSet(ctx, KEY_EXTENSION_REPOS)

    fun setExtensionRepos(ctx: Context, value: Set<String>) {
        writeSet(ctx, KEY_EXTENSION_REPOS, value)
    }
}