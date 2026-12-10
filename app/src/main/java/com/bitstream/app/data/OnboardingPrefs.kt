package com.bitstream.app.data

import android.content.Context

/**
 * Persists whether the first-run onboarding has been completed.
 *
 * Backed by [android.content.SharedPreferences], which survive app **updates**
 * (same package, data is kept). It is only cleared on a fresh install or an
 * explicit replay, so the intro never reappears after the user finishes it.
 */
object OnboardingPrefs {
    private const val PREFS = "bitstream_onboarding"
    private const val KEY_DONE = "done"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isDone(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_DONE, false)

    fun setDone(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_DONE, value).apply()
    }
}
