package com.bitstream.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.bitstream.app.ui.components.BitTab

sealed interface Route {
    data object Home : Route
    data object Search : Route
    data object Settings : Route
    data class Detail(val id: String) : Route
    data class LiveDetail(val apiName: String, val url: String) : Route
    data class Play(val title: String, val url: String?) : Route
}

private const val SEP = "\u0001"

private fun encodeTab(tab: BitTab): String = "tab:" + tab.name

private fun routeToString(route: Route): String = when (route) {
    Route.Home -> "home"
    Route.Search -> "search"
    Route.Settings -> "settings"
    is Route.Detail -> "detail$SEP${route.id}"
    is Route.LiveDetail -> "live$SEP${route.apiName}$SEP${route.url}"
    is Route.Play -> "play$SEP${route.title}$SEP${route.url ?: ""}"
}

private fun stringToRoute(s: String): Route? {
    val p = s.split(SEP)
    return when (p.firstOrNull()) {
        "home" -> Route.Home
        "search" -> Route.Search
        "settings" -> Route.Settings
        "detail" -> Route.Detail(p.getOrElse(1) { "" })
        "live" -> Route.LiveDetail(p.getOrElse(1) { "" }, p.getOrElse(2) { "" })
        "play" -> Route.Play(p.getOrElse(1) { "" }, p.getOrElse(2) { "" }.ifBlank { null })
        else -> null
    }
}

/**
 * Tab-based navigator:
 *  - [tab] is the persistent bottom-navigation tab,
 *  - [overlay] is a stack for full-screen routes (detail / player) on top of it.
 */
class AppNavigator internal constructor(
    initialTab: BitTab,
    initialOverlay: List<Route>
) {
    var tab by mutableStateOf(initialTab)
        private set

    private val overlay: SnapshotStateList<Route> =
        mutableStateListOf<Route>().apply { addAll(initialOverlay) }

    val hasOverlay: Boolean get() = overlay.isNotEmpty()

    val current: Route
        get() = overlay.lastOrNull() ?: when (tab) {
            BitTab.Home -> Route.Home
            BitTab.Search -> Route.Search
            BitTab.Settings -> Route.Settings
        }

    fun selectTab(newTab: BitTab) {
        tab = newTab
        overlay.clear()
    }

    fun push(route: Route) {
        overlay.add(route)
    }

    fun back() {
        if (overlay.isNotEmpty()) overlay.removeAt(overlay.size - 1)
    }
}

@Composable
fun rememberAppNavigator(initialTab: BitTab = BitTab.Home): AppNavigator {
    return remember { AppNavigator(initialTab, emptyList()) }
}