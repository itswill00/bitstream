package com.bitstream.app.ui.screens.settings

import com.bitstream.app.ui.i18n.EnglishStrings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchTest {
    private val s = EnglishStrings

    @Test
    fun blankQueryShowsEverySection() {
        SettingsSection.entries.forEach { section ->
            assertTrue(SettingsSearch.visible(section, s, "  ", debugBuild = false))
        }
    }

    @Test
    fun releaseSearchHidesSmoothMotionRows() {
        assertFalse(SettingsSearch.visible(SettingsSection.PLAYBACK, s, "smooth motion", debugBuild = false))
        assertFalse(SettingsSearch.visible(SettingsSection.APP, s, "smooth motion", debugBuild = false))
        assertTrue(SettingsSearch.visible(SettingsSection.PLAYBACK, s, "smooth motion", debugBuild = true))
        assertFalse(SettingsSearch.visible(SettingsSection.APP, s, "smooth motion", debugBuild = true))
    }

    @Test
    fun releaseSearchHidesStatsOverlay() {
        assertFalse(SettingsSearch.visible(SettingsSection.APP, s, "live stats", debugBuild = false))
        assertTrue(SettingsSearch.visible(SettingsSection.APP, s, "live stats", debugBuild = true))
    }

    @Test
    fun nestedLabelsMatchTheirSection() {
        assertTrue(SettingsSearch.visible(SettingsSection.PLAYBACK, s, "double tap", debugBuild = false))
        assertTrue(SettingsSearch.visible(SettingsSection.PLAYBACK, s, "resume playback", debugBuild = false))
        assertTrue(SettingsSearch.visible(SettingsSection.PLAYBACK, s, "auto-play first", debugBuild = false))
        assertTrue(SettingsSearch.visible(SettingsSection.PLAYBACK, s, "auto-skip countdown", debugBuild = false))
        assertTrue(SettingsSearch.visible(SettingsSection.PLAYBACK, s, "auto-skip types", debugBuild = false))
        assertTrue(SettingsSearch.visible(SettingsSection.PLAYBACK, s, "instant", debugBuild = false))
        assertTrue(SettingsSearch.visible(SettingsSection.NETWORK, s, "diagnostics", debugBuild = false))
        assertTrue(SettingsSearch.visible(SettingsSection.DATA, s, "storage", debugBuild = false))
        assertTrue(SettingsSearch.visible(SettingsSection.DATA, s, "clear cache", debugBuild = false))
        assertTrue(SettingsSearch.visible(SettingsSection.DEBUG, s, "report a bug", debugBuild = false))
    }

    @Test
    fun punctuationIsFoldedForMatching() {
        assertTrue(SettingsSearch.visible(SettingsSection.PLAYBACK, s, "double-tap", debugBuild = false))
    }

    @Test
    fun unknownQueryHidesEverySection() {
        SettingsSection.entries.forEach { section ->
            assertFalse(SettingsSearch.visible(section, s, "zzzz-no-match", debugBuild = false))
        }
    }

    @Test
    fun aboutCardMatchesVersionAndCommunity() {
        assertTrue(SettingsSearch.about(s, "version"))
        assertTrue(SettingsSearch.about(s, "telegram"))
        assertFalse(SettingsSearch.about(s, "proxy"))
    }

    @Test
    fun subtitleStyleWordsFindPlayback() {
        assertTrue(SettingsSearch.visible(SettingsSection.PLAYBACK, s, "outline", debugBuild = false))
        assertTrue(SettingsSearch.visible(SettingsSection.DATA, s, "export", debugBuild = false))
    }
}
