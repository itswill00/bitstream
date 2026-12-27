package com.bitstream.app.ui.theme

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BitWindowTest {

    @Test
    fun portraitPhoneHasNoRailAndFullBottomClearance() {
        val window = BitWindow.from(360, 640)
        assertFalse(window.isLandscape)
        assertEquals(0.dp, window.navRailWidth)
        assertEquals(120.dp, window.bottomPadding)
        assertEquals(20.dp, window.pagePadding)
        assertEquals(20.dp, window.contentPadding)
    }

    @Test
    fun compactLandscapePhoneGetsTheSlimRail() {
        val window = BitWindow.from(800, 360)
        assertTrue(window.isLandscape)
        assertTrue(window.isCompactLandscape)
        assertEquals(84.dp, window.navRailWidth)
        assertEquals(32.dp, window.bottomPadding)
    }

    @Test
    fun tallLandscapeGetsTheWideRail() {
        val window = BitWindow.from(1180, 800)
        assertTrue(window.isLandscape)
        assertFalse(window.isCompactLandscape)
        assertEquals(88.dp, window.navRailWidth)
    }

    @Test
    fun contentCenteringAccountsForTheRail() {
        // 800 wide in landscape: rail 68 + 12 gap leaves 720, so a 680 cap
        // centres with 20 dp each side, below the 24 dp page padding floor.
        val phone = BitWindow.from(800, 360)
        assertEquals(24.dp, phone.contentPadding)

        // 1280 wide: available 1180 after the wide rail, cap centres at 250.
        val tablet = BitWindow.from(1280, 800)
        assertEquals(250.dp, tablet.contentPadding)
    }

    @Test
    fun twoPaneNeedsBothWidthAndHeight() {
        assertTrue(BitWindow.from(1000, 560).isTwoPane)
        assertFalse(BitWindow.from(1000, 400).isTwoPane)
        assertFalse(BitWindow.from(700, 900).isTwoPane)
    }

    @Test
    fun televisionKeepsOverscanMargin() {
        val window = BitWindow.from(960, 540, tv = true)
        assertEquals(48.dp, window.pagePadding)
        assertTrue(window.contentPadding >= window.pagePadding)
    }
}
