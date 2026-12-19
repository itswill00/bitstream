package com.bitstream.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupportPromptPrefsTest {
    private val day = 24L * 60L * 60L * 1000L
    private val now = 1_800_000_000_000L
    private val oldLaunch = now - 10L * day

    private fun eligible(
        now: Long = this.now,
        firstLaunchAt: Long = oldLaunch,
        sessions: Int = 3,
        shownCount: Int = 0,
        lastShownAt: Long = 0L,
        stoppedForever: Boolean = false,
        supportOpened: Boolean = false
    ) = SupportPromptPrefs.shouldPrompt(
        now = now,
        firstLaunchAt = firstLaunchAt,
        sessions = sessions,
        shownCount = shownCount,
        lastShownAt = lastShownAt,
        stoppedForever = stoppedForever,
        supportOpened = supportOpened
    )

    @Test
    fun establishedUserWithEnoughSessionsIsEligible() {
        assertTrue(eligible())
    }

    @Test
    fun newInstallNeedsThreeDays() {
        assertFalse(eligible(now = oldLaunch + SupportPromptPrefs.MIN_AGE_MS - 1L))
        assertTrue(eligible(now = oldLaunch + SupportPromptPrefs.MIN_AGE_MS))
    }

    @Test
    fun userNeedsThreePlaybackSessions() {
        assertFalse(eligible(sessions = SupportPromptPrefs.MIN_SESSIONS - 1))
        assertTrue(eligible(sessions = SupportPromptPrefs.MIN_SESSIONS))
    }

    @Test
    fun missingFirstLaunchIsNotEligible() {
        assertFalse(eligible(firstLaunchAt = 0L))
    }

    @Test
    fun promptWaitsThirtyDaysAfterBeingShown() {
        assertFalse(
            eligible(
                shownCount = 1,
                lastShownAt = now - SupportPromptPrefs.COOLDOWN_MS + 1L
            )
        )
        assertTrue(
            eligible(
                shownCount = 1,
                lastShownAt = now - SupportPromptPrefs.COOLDOWN_MS
            )
        )
    }

    @Test
    fun promptStopsAfterTwoImpressions() {
        assertFalse(
            eligible(
                shownCount = SupportPromptPrefs.MAX_PROMPTS,
                lastShownAt = now - SupportPromptPrefs.COOLDOWN_MS
            )
        )
    }

    @Test
    fun permanentOptOutAndAlreadySupportedStopThePrompt() {
        assertFalse(eligible(stoppedForever = true))
        assertFalse(eligible(supportOpened = true))
    }
}
