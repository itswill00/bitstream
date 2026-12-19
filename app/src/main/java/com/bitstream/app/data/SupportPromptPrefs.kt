package com.bitstream.app.data

import android.content.Context

/**
 * Persists the state for the optional "support the app" prompt.
 *
 * The prompt is deliberately conservative: a new or updated install records its
 * first launch here, so existing users do not get prompted immediately after an
 * update. After that the user needs a few days and a few real playback sessions
 * before the prompt can appear, and it is shown at most twice with a long
 * cooldown. Opening the support link or choosing "Don't ask again" stops the
 * automatic prompt for good; the manual support cards stay available.
 */
object SupportPromptPrefs {
    private const val PREFS = "bitstream_support_prompt"
    private const val KEY_FIRST_LAUNCH = "first_launch_at"
    private const val KEY_SESSIONS = "playback_sessions"
    private const val KEY_SHOWN_COUNT = "shown_count"
    private const val KEY_LAST_SHOWN = "last_shown_at"
    private const val KEY_STOPPED = "stopped_forever"
    private const val KEY_SUPPORT_OPENED = "support_opened_at"

    const val MIN_AGE_MS = 3L * 24L * 60L * 60L * 1000L
    const val MIN_SESSIONS = 3
    const val COOLDOWN_MS = 30L * 24L * 60L * 60L * 1000L
    const val MAX_PROMPTS = 2

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Records the first launch once; later calls are a no-op. */
    fun ensureFirstLaunch(ctx: Context, now: Long = System.currentTimeMillis()) {
        val p = prefs(ctx)
        if (!p.contains(KEY_FIRST_LAUNCH)) {
            p.edit().putLong(KEY_FIRST_LAUNCH, now).apply()
        }
    }

    fun firstLaunchAt(ctx: Context): Long = prefs(ctx).getLong(KEY_FIRST_LAUNCH, 0L)

    fun playbackSessions(ctx: Context): Int = prefs(ctx).getInt(KEY_SESSIONS, 0)

    /** Counts one meaningful player session, capped so the counter cannot grow forever. */
    fun recordPlaybackSession(ctx: Context) {
        val p = prefs(ctx)
        val next = (p.getInt(KEY_SESSIONS, 0) + 1).coerceAtMost(1_000)
        p.edit().putInt(KEY_SESSIONS, next).apply()
    }

    fun promptShownCount(ctx: Context): Int = prefs(ctx).getInt(KEY_SHOWN_COUNT, 0)

    fun lastShownAt(ctx: Context): Long = prefs(ctx).getLong(KEY_LAST_SHOWN, 0L)

    fun isStoppedForever(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_STOPPED, false)

    fun supportOpenedAt(ctx: Context): Long = prefs(ctx).getLong(KEY_SUPPORT_OPENED, 0L)

    /**
     * Pure eligibility check so the thresholds are covered by plain JVM tests.
     */
    fun shouldPrompt(
        now: Long,
        firstLaunchAt: Long,
        sessions: Int,
        shownCount: Int,
        lastShownAt: Long,
        stoppedForever: Boolean,
        supportOpened: Boolean
    ): Boolean {
        if (stoppedForever || supportOpened) return false
        if (firstLaunchAt <= 0L) return false
        if (now - firstLaunchAt < MIN_AGE_MS) return false
        if (sessions < MIN_SESSIONS) return false
        if (shownCount >= MAX_PROMPTS) return false
        if (lastShownAt > 0L && now - lastShownAt < COOLDOWN_MS) return false
        return true
    }

    fun shouldShow(ctx: Context, now: Long = System.currentTimeMillis()): Boolean {
        val p = prefs(ctx)
        return shouldPrompt(
            now = now,
            firstLaunchAt = p.getLong(KEY_FIRST_LAUNCH, 0L),
            sessions = p.getInt(KEY_SESSIONS, 0),
            shownCount = p.getInt(KEY_SHOWN_COUNT, 0),
            lastShownAt = p.getLong(KEY_LAST_SHOWN, 0L),
            stoppedForever = p.getBoolean(KEY_STOPPED, false),
            supportOpened = p.getLong(KEY_SUPPORT_OPENED, 0L) > 0L
        )
    }

    /** Call when the dialog is actually displayed; starts the cooldown and show budget. */
    fun markShown(ctx: Context, now: Long = System.currentTimeMillis()) {
        val p = prefs(ctx)
        val shown = (p.getInt(KEY_SHOWN_COUNT, 0) + 1).coerceAtMost(MAX_PROMPTS)
        p.edit()
            .putInt(KEY_SHOWN_COUNT, shown)
            .putLong(KEY_LAST_SHOWN, now)
            .apply()
    }

    /** The user chose "Don't ask again". */
    fun stopForever(ctx: Context) {
        prefs(ctx).edit().putBoolean(KEY_STOPPED, true).apply()
    }

    /** The user opened the support link, from the prompt or from Settings/About. */
    fun markSupportOpened(ctx: Context, now: Long = System.currentTimeMillis()) {
        val p = prefs(ctx)
        if (p.getLong(KEY_SUPPORT_OPENED, 0L) <= 0L) {
            p.edit().putLong(KEY_SUPPORT_OPENED, now).apply()
        }
    }
}
