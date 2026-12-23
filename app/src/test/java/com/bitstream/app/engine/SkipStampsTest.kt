package com.bitstream.app.engine

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SkipStampsTest {
    private val intro = SkipStamps.Stamp(SkipStamps.Kind.Intro, 10_000L, 40_000L)
    private val credits = SkipStamps.Stamp(SkipStamps.Kind.Credits, 100_000L, 130_000L)

    @Test
    fun activeStampStartsAtSegmentAndStopsBeforeItsEnd() {
        val stamps = listOf(intro, credits)
        assertNull(SkipStamps.activeAt(stamps, 9_999L))
        assertSame(intro, SkipStamps.activeAt(stamps, 10_000L))
        assertSame(intro, SkipStamps.activeAt(stamps, 39_698L))
        // The last 301 ms of a segment no longer offer the skip chip.
        assertNull(SkipStamps.activeAt(stamps, 39_699L))
        assertNull(SkipStamps.activeAt(stamps, 40_000L))
    }

    @Test
    fun introDbSegmentReadsMillisecondsSecondsAndDurationFallback() {
        val ms = SkipStamps.parseIntroDbSegment(
            JSONObject("""{"start_ms":12000,"end_ms":45000}"""),
            SkipStamps.Kind.Intro,
            durationMs = 1_200_000L
        )
        assertEquals(SkipStamps.Stamp(SkipStamps.Kind.Intro, 12_000L, 45_000L), ms)

        val seconds = SkipStamps.parseIntroDbSegment(
            JSONObject("""{"start_sec":10.5,"end_sec":40}"""),
            SkipStamps.Kind.Recap,
            durationMs = 1_200_000L
        )
        assertEquals(SkipStamps.Stamp(SkipStamps.Kind.Recap, 10_500L, 40_000L), seconds)

        val openEnd = SkipStamps.parseIntroDbSegment(
            JSONObject("""{"start_sec":90}"""),
            SkipStamps.Kind.Credits,
            durationMs = 1_200_000L
        )
        assertEquals(SkipStamps.Stamp(SkipStamps.Kind.Credits, 90_000L, 1_200_000L), openEnd)

        assertNull(
            SkipStamps.parseIntroDbSegment(
                JSONObject("""{"start_ms":5000,"end_ms":5000}"""),
                SkipStamps.Kind.Credits,
                durationMs = 1_200_000L
            )
        )
    }

    @Test
    fun autoSkipRequiresEnabledTypeAndNoDecline() {
        assertTrue(
            SkipStamps.autoSkipAllowed(
                intro, declined = null, enabled = true,
                allowedTypes = setOf(SkipStamps.Kind.Intro.prefKey)
            )
        )
        assertFalse(
            SkipStamps.autoSkipAllowed(
                intro, declined = null, enabled = false,
                allowedTypes = setOf(SkipStamps.Kind.Intro.prefKey)
            )
        )
        assertFalse(
            SkipStamps.autoSkipAllowed(
                credits, declined = null, enabled = true,
                allowedTypes = setOf(SkipStamps.Kind.Intro.prefKey)
            )
        )
        assertFalse(
            SkipStamps.autoSkipAllowed(
                intro, declined = intro, enabled = true,
                allowedTypes = setOf(SkipStamps.Kind.Intro.prefKey)
            )
        )
    }
}
