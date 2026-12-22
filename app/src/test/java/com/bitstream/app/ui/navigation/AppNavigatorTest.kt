package com.bitstream.app.ui.navigation

import com.bitstream.app.ui.components.BitTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNavigatorTest {
    private fun navigator(tab: BitTab) = AppNavigator(tab, emptyList())

    @Test
    fun homeRootHasNoBackTarget() {
        assertNull(navigator(BitTab.Home).backTarget)
    }

    @Test
    fun otherTabsGoBackToHome() {
        assertEquals(Route.Home, navigator(BitTab.Search).backTarget)
        assertEquals(Route.Home, navigator(BitTab.Library).backTarget)
        assertEquals(Route.Home, navigator(BitTab.Sources).backTarget)
        assertEquals(Route.Home, navigator(BitTab.Settings).backTarget)
    }

    @Test
    fun tabHistoryReturnsToPreviousTabsBeforeHome() {
        val nav = navigator(BitTab.Home)
        nav.selectTab(BitTab.Search)
        nav.selectTab(BitTab.Library)
        assertEquals(Route.Search, nav.backTarget)
        assertTrue(nav.back())
        assertEquals(Route.Search, nav.current)
        assertEquals(Route.Home, nav.backTarget)
        assertTrue(nav.back())
        assertEquals(Route.Home, nav.current)
        assertNull(nav.backTarget)
        assertFalse(nav.back())
    }

    @Test
    fun selectingHomeClearsTabHistory() {
        val nav = navigator(BitTab.Home)
        nav.selectTab(BitTab.Search)
        nav.selectTab(BitTab.Library)
        nav.selectTab(BitTab.Home)
        assertNull(nav.backTarget)
        assertFalse(nav.back())
    }

    @Test
    fun singleOverlayGoesBackToItsTab() {
        val nav = navigator(BitTab.Search)
        nav.push(Route.LiveDetail("provider", "https://example.test/title"))
        assertEquals(Route.Search, nav.backTarget)
    }

    @Test
    fun navigatorStateRoundTripsThroughSaveableEncoding() {
        val nav = navigator(BitTab.Home)
        nav.selectTab(BitTab.Search)
        nav.push(Route.LiveDetail("provider", "https://example.test/title"))
        nav.push(
            Route.Play(
                title = "Example",
                url = "https://example.test/video.mp4"
            )
        )
        val restored = AppNavigator.restoreState(nav.encodeState(), BitTab.Home)
        assertEquals(BitTab.Search, restored.tab)
        assertTrue(restored.current is Route.Play)
        assertEquals("Example", (restored.current as Route.Play).title)
        assertTrue(restored.back())
        assertEquals(Route.LiveDetail("provider", "https://example.test/title"), restored.current)
        assertTrue(restored.back())
        assertEquals(Route.Search, restored.current)
        assertTrue(restored.back())
        assertEquals(Route.Home, restored.current)
    }

    @Test
    fun storageRouteRoundTripsThroughSaveableEncoding() {
        val nav = navigator(BitTab.Settings)
        nav.push(Route.Storage)
        assertEquals(Route.Settings, nav.backTarget)
        val restored = AppNavigator.restoreState(nav.encodeState(), BitTab.Home)
        assertEquals(Route.Storage, restored.current)
        assertTrue(restored.back())
        assertEquals(Route.Settings, restored.current)
    }

    @Test
    fun nestedOverlaysGoBackToThePreviousOverlay() {
        val nav = navigator(BitTab.Home)
        val first = Route.LiveDetail("provider", "https://example.test/one")
        val second = Route.LiveDetail("provider", "https://example.test/two")
        nav.push(first)
        nav.push(second)
        assertEquals(first, nav.backTarget)
        nav.back()
        assertEquals(Route.Home, nav.backTarget)
    }
}
