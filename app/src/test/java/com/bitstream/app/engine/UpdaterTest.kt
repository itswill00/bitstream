package com.bitstream.app.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterTest {
    @Test
    fun newerDateTimeStampWins() {
        assertTrue(Updater.isNewer("2026.12.23-1111", "2026.12.23-1013"))
        assertFalse(Updater.isNewer("2026.12.23-0959", "2026.12.23-1013"))
    }

    @Test
    fun equalStampsAreNotNewer() {
        assertFalse(Updater.isNewer("v2026.12.23-1013", "2026.12.23-1013"))
    }

    @Test
    fun nonNumericVersionsFallBackToStringComparison() {
        assertTrue(Updater.isNewer("2.0", "1.0"))
        assertFalse(Updater.isNewer("beta", "beta"))
        assertFalse(Updater.isNewer("", "2026.12.23-1013"))
    }
}
