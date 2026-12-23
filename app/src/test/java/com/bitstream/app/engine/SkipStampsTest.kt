package com.bitstream.app.engine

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
