package com.bitstream.app.ui.navigation

import com.bitstream.app.ui.components.BitTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun singleOverlayGoesBackToItsTab() {
        val nav = navigator(BitTab.Search)
        nav.push(Route.LiveDetail("provider", "https://example.test/title"))
        assertEquals(Route.Search, nav.backTarget)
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
