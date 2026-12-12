package com.bitstream.app.data

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf

/**
 * Look-and-feel switches: poster density and which elements the browse, home and
 * detail screens show. Read with [revision] in Compose so a change repaints the
 * screens without a restart.
 */
object InterfacePrefs {
    private const val PREFS = "bitstream_interface"
    private const val KEY_POSTER_SIZE = "poster_size"
    private const val KEY_POSTER_TITLE = "poster_title"
    private const val KEY_POSTER_PROVIDER = "poster_provider"
    private const val KEY_HERO_ROTATE = "hero_rotate"
    private const val KEY_CONTINUE = "show_continue"
    private const val KEY_CAST = "show_cast"
    private const val KEY_SIMILAR = "show_similar"

    /** Minimum poster width in dp, from compact to large. */
    val POSTER_SIZES_DP = listOf(84, 96, 112)

    private val revisionState = mutableIntStateOf(0)

    /** Read in Compose to react to an interface change. */
    val revision: Int get() = revisionState.intValue

    fun posterSize(ctx: Context): Int = prefs(ctx).getInt(KEY_POSTER_SIZE, 1).coerceIn(0, 2)

    fun setPosterSize(ctx: Context, value: Int) {
        prefs(ctx).edit().putInt(KEY_POSTER_SIZE, value.coerceIn(0, 2)).apply()
        revisionState.intValue++
    }

    fun posterMinWidthDp(ctx: Context): Float = POSTER_SIZES_DP[posterSize(ctx)].toFloat()

    fun showPosterTitle(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_POSTER_TITLE, true)

    fun setShowPosterTitle(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_POSTER_TITLE, value).apply()
        revisionState.intValue++
    }

    fun showPosterProvider(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_POSTER_PROVIDER, true)

    fun setShowPosterProvider(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_POSTER_PROVIDER, value).apply()
        revisionState.intValue++
    }

    fun heroAutoRotate(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_HERO_ROTATE, true)

    fun setHeroAutoRotate(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_HERO_ROTATE, value).apply()
        revisionState.intValue++
    }

    fun showContinueWatching(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_CONTINUE, true)

    fun setShowContinueWatching(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_CONTINUE, value).apply()
        revisionState.intValue++
    }

    fun showCast(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_CAST, true)

    fun setShowCast(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_CAST, value).apply()
        revisionState.intValue++
    }

    fun showSimilar(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_SIMILAR, true)

    fun setShowSimilar(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_SIMILAR, value).apply()
        revisionState.intValue++
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}