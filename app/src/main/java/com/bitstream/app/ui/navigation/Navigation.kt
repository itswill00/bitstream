package com.bitstream.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.bitstream.app.ui.components.BitTab

sealed interface Route {
    data object Home : Route
    data object Search : Route
    data object Library : Route
    data object Settings : Route
    data object Providers : Route
    data object StremioAddons : Route
    data object PlayerSettings : Route
    data object SmoothMotion : Route
    data object SubtitleSettings : Route
    data object Language : Route
    data object Backup : Route
    data object Network : Route
    data object Tmdb : Route
    data object Interface : Route
    data object OnlineSubtitles : Route
    data object Connections : Route
    data object About : Route
    data object Logs : Route
    data object BugReport : Route
    data class LiveDetail(val apiName: String, val url: String) : Route

    data class Play(
        val title: String,
        val url: String,
        val referer: String? = null,
        val headers: String? = null,
        val subtitles: String? = null,
        val key: String? = null,
        val posterUrl: String? = null,
        val apiName: String? = null,
        val source: String? = null,
        val type: String? = null,
        val resolveData: String? = null,
        val detailUrl: String? = null,
        val episodes: String? = null,
        val episodeIndex: Int = 0,
        val season: Int? = null,
        val episode: Int? = null,
        val year: Int? = null,
        val malId: Int? = null,
        val isNsfw: Boolean = false
    ) : Route

    data class Category(
        val apiName: String,
        val requestIndex: Int,
        val sourceName: String,
        val title: String
    ) : Route
}

/**
 * A Bundle-safe key that identifies a route for saveable-state retention. The
 * state holder saves its keys into the Bundle, so the key must be a String (or
 * another Bundle type), not the route object itself.
 */
val Route.saveKey: String
    get() = when (this) {
        Route.Home -> "home"
        Route.Search -> "search"
        Route.Library -> "library"
        Route.Settings -> "settings"
        Route.Providers -> "providers"
        Route.StremioAddons -> "stremio-addons"
        Route.PlayerSettings -> "player-settings"
        Route.SmoothMotion -> "smooth-motion"
        Route.SubtitleSettings -> "subtitle-settings"
        Route.Language -> "language"
        Route.Backup -> "backup"
        Route.Network -> "network"
        Route.Tmdb -> "tmdb"
        Route.Interface -> "interface"
        Route.OnlineSubtitles -> "online-subtitles"
        Route.Connections -> "connections"
        Route.About -> "about"
        Route.Logs -> "logs"
        Route.BugReport -> "bug-report"
        is Route.LiveDetail -> "live:$apiName:$url"
        is Route.Category -> "category:$apiName:$requestIndex:$sourceName:$title"
        is Route.Play -> "play:${key ?: url}"
    }

/** True for the five bottom-nav roots; pushed pages return false. */
val Route.isTabRoot: Boolean
    get() = when (this) {
        Route.Home, Route.Search, Route.Library, Route.Providers, Route.Settings -> true
        else -> false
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

    /**
     * Which way the last navigation moved: 1 into a deeper page, -1 back out.
     * The page transition slides with it, so going forward and going back do not
     * look the same. [BitTab] is declared in bar order, so comparing the ordinals
     * gives the direction of a tab change.
     */
    var direction by mutableIntStateOf(1)
        private set

    private val overlay: SnapshotStateList<Route> =
        mutableStateListOf<Route>().apply { addAll(initialOverlay) }

    /** Visited tabs behind the active tab, newest last, capped so it cannot grow forever. */
    private val tabBackStack = mutableStateListOf<BitTab>()

    val hasOverlay: Boolean get() = overlay.isNotEmpty()

    val current: Route
        get() = overlay.lastOrNull() ?: routeForTab(tab)

    /**
     * The destination a back gesture would reveal, or null when back at the Home
     * root. Used by predictive back to draw the previous page behind the current
     * one while the gesture is still in progress.
     */
    val backTarget: Route?
        get() = when {
            overlay.isNotEmpty() -> overlay.getOrNull(overlay.size - 2) ?: routeForTab(tab)
            tab != BitTab.Home -> routeForTab(tabBackStack.lastOrNull() ?: BitTab.Home)
            else -> null
        }

    private fun routeForTab(target: BitTab): Route = when (target) {
        BitTab.Home -> Route.Home
        BitTab.Search -> Route.Search
        BitTab.Library -> Route.Library
        BitTab.Sources -> Route.Providers
        BitTab.Settings -> Route.Settings
    }

    fun selectTab(newTab: BitTab) {
        direction = newTab.ordinal.compareTo(tab.ordinal)
        if (newTab != tab) {
            if (newTab == BitTab.Home) {
                tabBackStack.clear()
            } else {
                // Tapping a tab that is already in history moves it to the
                // current position instead of leaving a stale copy behind.
                while (tabBackStack.remove(newTab)) {
                    // remove all older occurrences
                }
                if (tab != BitTab.Home && tabBackStack.lastOrNull() != tab) {
                    tabBackStack.add(tab)
                    while (tabBackStack.size > MAX_TAB_HISTORY) {
                        tabBackStack.removeAt(0)
                    }
                }
            }
        }
        tab = newTab
        overlay.clear()
    }

    fun push(route: Route) {
        direction = 1
        overlay.add(route)
    }

    /**
     * Navigates back through overlays first, then through the tab history, and
     * finally to the Home root. Returns false only at the Home root, where the
     * caller owns the double-back exit guard.
     */
    fun back(): Boolean {
        if (overlay.isNotEmpty()) {
            direction = -1
            overlay.removeAt(overlay.size - 1)
            return true
        }
        if (tab == BitTab.Home) return false
        val target = tabBackStack.removeLastOrNull() ?: BitTab.Home
        direction = target.ordinal.compareTo(tab.ordinal)
        tab = target
        overlay.clear()
        return true
    }

    private companion object {
        const val MAX_TAB_HISTORY = 10
    }
}

@Composable
fun rememberAppNavigator(initialTab: BitTab = BitTab.Home): AppNavigator {
    return remember { AppNavigator(initialTab, emptyList()) }
}

/**
 * A search the user asked for from elsewhere (for example tapping a cast member
 * on the detail page). The Search tab consumes it once when it opens, so the
 * query is filled in and run instead of the previous search resurfacing.
 */
object SearchRequest {
    private var pending: String? = null

    fun request(query: String) {
        pending = query.takeIf { it.isNotBlank() }
    }

    fun consume(): String? {
        val query = pending
        pending = null
        return query
    }
}

/**
 * One-shot request to open the search tab in genre mode. Home's genre button
 * asks for the picker, and a genre tag on a detail page asks for that genre's
 * results; Search consumes it once when it opens.
 */
object GenreRequest {
    data class Request(
        val genreName: String?,
        val isTv: Boolean,
        val openPicker: Boolean
    )

    private var pending: Request? = null

    fun browse(genreName: String?, isTv: Boolean = false) {
        pending = Request(genreName = genreName, isTv = isTv, openPicker = false)
    }

    fun openPicker() {
        pending = Request(genreName = null, isTv = false, openPicker = true)
    }

    fun consume(): Request? {
        val request = pending
        pending = null
        return request
    }
}

/**
 * One-shot request for which Library tab to show. Home's "See all" actions set
 * this before switching tabs; LibraryScreen consumes it so a normal bottom-nav
 * tap still lands on the default tab.
 */
object LibraryTabRequest {
    private var requested = 0

    // The tab the user actually looked at last. The Library composable is
    // recreated on every tab switch, so without this a plain bottom-nav tap kept
    // landing back on Continue watching and threw away the List/Downloads choice.
    private var last = 0

    fun request(tab: Int) {
        requested = tab
        last = tab
    }

    fun consume(): Int {
        val tab = requested
        requested = 0
        return if (tab != 0) tab else last
    }

    /** Remember the tab the user switched to, for the next time the screen opens. */
    fun remember(tab: Int) {
        last = tab
    }
}