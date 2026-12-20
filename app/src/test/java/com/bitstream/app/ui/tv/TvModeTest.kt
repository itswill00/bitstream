package com.bitstream.app.ui.tv

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TvModeTest {
    @Test
    fun televisionUiModeIsTv() {
        assertTrue(TvMode.resolve(uiModeType = 4, hasLeanback = false))
    }

    @Test
    fun leanbackFeatureIsTv() {
        assertTrue(TvMode.resolve(uiModeType = 1, hasLeanback = true))
    }

    @Test
    fun phoneIsNotTv() {
        assertFalse(TvMode.resolve(uiModeType = 1, hasLeanback = false))
        assertFalse(TvMode.resolve(uiModeType = null, hasLeanback = false))
    }
}
