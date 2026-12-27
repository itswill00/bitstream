package com.bitstream.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.bitstream.app.ui.tv.TvFocusMemory
import com.bitstream.app.ui.components.BitTab
import org.json.JSONArray
import org.json.JSONObject

sealed interface Route {
    data object Home : Route
    data object Search : Route
    data object Library : Route
    data object Settings : Route
    data object Providers : Route
    /** Sources opened from Settings: a page over it, not the Sources tab. */
    data object SourcesPage : Route
    data object StremioAddons : Route
    data object PlayerSettings : Route
    data object SmoothMotion : Route
    data object SubtitleSettings : Route
    data object Language : Route
    data object Backup : Route
    data object Storage : Route
    data object Network : Route
    data object Tmdb : Route
    data object Interface : Route
    data object OnlineSubtitles : Route
    data object Connections : Route
    data object About : Route
    data object Logs : Route
    data object BugReport : Route
    data class LiveDetail(val apiName: String, val url: String) : Route

    /** A search opened from a title page, so Back returns to that title. */
    data class SearchPage(val id: Long) : Route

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
        Route.SourcesPage -> "sources-page"
        Route.StremioAddons -> "stremio-addons"
        Route.PlayerSettings -> "player-settings"
        Route.SmoothMotion -> "smooth-motion"
        Route.SubtitleSettings -> "subtitle-settings"
        Route.Language -> "language"
        Route.Backup -> "backup"
        Route.Storage -> "storage"
        Route.Network -> "network"
        Route.Tmdb -> "tmdb"
        Route.Interface -> "interface"
        Route.OnlineSubtitles -> "online-subtitles"
        Route.Connections -> "connections"
        Route.About -> "about"
        Route.Logs -> "logs"
        Route.BugReport -> "bug-report"
        is Route.LiveDetail -> "live:$apiName:$url"
        is Route.SearchPage -> "search-page:$id"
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
    initialOverlay: List<Route>,
    initialTabBackStack: List<BitTab> = emptyList()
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
    private val tabBackStack = mutableStateListOf<BitTab>().apply { addAll(initialTabBackStack) }

    val hasOverlay: Boolean get() = overlay.isNotEmpty()

    /** Saved-state keys of the pushed pages, bottom first. */
    val overlayKeys: List<String> get() = overlay.map { it.saveKey }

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
        TvFocusMemory.returning = false
    }

    fun push(route: Route) {
        // A second tap while the page slides out, or one share link opened twice,
        // must not stack a page on itself: Back would then compose it twice under
        // one saved-state key, which crashes.
        if (route.saveKey == current.saveKey) return
        // Search pages get a new id every time, so a double tap needs its own check.
        if (route is Route.SearchPage && current is Route.SearchPage) return
        direction = 1
        TvFocusMemory.returning = false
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
            TvFocusMemory.returning = true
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

    internal fun encodeState(): String {
        fun build(pages: List<Route>?): String {
            val root = JSONObject()
                .put("tab", tab.name)
                .put("back", JSONArray(tabBackStack.map { it.name }))
            if (pages != null) {
                root.put("overlay", JSONArray(pages.map { it.encodeRoute() }))
            }
            return root.toString()
        }
        // Keep the saved transaction well below Android's Binder limit. A long
        // series' episode list is dropped first; the player can find sources again
        // without it. Failing that, restore just the tab and back stack.
        val full = build(overlay)
        if (full.length <= MAX_STATE_CHARS) return full
        val lite = build(
            overlay.map {
                if (it is Route.Play) it.copy(episodes = null, subtitles = null) else it
            }
        )
        return if (lite.length <= MAX_STATE_CHARS) lite else build(null)
    }

    companion object {
        private const val MAX_TAB_HISTORY = 10
        private const val MAX_STATE_CHARS = 100_000

        fun restoreState(raw: String?, fallbackTab: BitTab): AppNavigator {
            val empty = AppNavigator(fallbackTab, emptyList())
            if (raw.isNullOrBlank()) return empty
            return runCatching {
                val root = JSONObject(raw)
                val tab = BitTab.values().firstOrNull { it.name == root.optString("tab") }
                    ?: fallbackTab
                val back = root.optJSONArray("back")?.let { arr ->
                    (0 until arr.length()).mapNotNull { i ->
                        val name = arr.optString(i)
                        BitTab.values().firstOrNull { it.name == name }
                    }
                }.orEmpty()
                val overlay = root.optJSONArray("overlay")?.let { arr ->
                    (0 until arr.length()).mapNotNull { i ->
                        arr.optJSONObject(i)?.decodeRoute()
                    }
                }.orEmpty()
                AppNavigator(tab, overlay, back)
            }.getOrDefault(empty)
        }
    }
}

private fun Route.encodeRoute(): JSONObject = JSONObject().apply {
    when (val route = this@encodeRoute) {
        Route.Home -> put("type", "home")
        Route.Search -> put("type", "search")
        Route.Library -> put("type", "library")
        Route.Settings -> put("type", "settings")
        Route.Providers -> put("type", "providers")
        Route.SourcesPage -> put("type", "sources-page")
        Route.StremioAddons -> put("type", "stremio-addons")
        Route.PlayerSettings -> put("type", "player-settings")
        Route.SmoothMotion -> put("type", "smooth-motion")
        Route.SubtitleSettings -> put("type", "subtitle-settings")
        Route.Language -> put("type", "language")
        Route.Backup -> put("type", "backup")
        Route.Storage -> put("type", "storage")
        Route.Network -> put("type", "network")
        Route.Tmdb -> put("type", "tmdb")
        Route.Interface -> put("type", "interface")
        Route.OnlineSubtitles -> put("type", "online-subtitles")
        Route.Connections -> put("type", "connections")
        Route.About -> put("type", "about")
        Route.Logs -> put("type", "logs")
        Route.BugReport -> put("type", "bug-report")
        is Route.SearchPage -> put("type", "search-page").put("id", route.id)
        is Route.LiveDetail -> put("type", "live-detail")
            .put("apiName", route.apiName)
            .put("url", route.url)
        is Route.Category -> put("type", "category")
            .put("apiName", route.apiName)
            .put("requestIndex", route.requestIndex)
            .put("sourceName", route.sourceName)
            .put("title", route.title)
        is Route.Play -> put("type", "play")
            .put("title", route.title)
            .put("url", route.url)
            .apply {
                route.referer?.let { put("referer", it) }
                route.headers?.let { put("headers", it) }
                route.subtitles?.let { put("subtitles", it) }
                route.key?.let { put("key", it) }
                route.posterUrl?.let { put("posterUrl", it) }
                route.apiName?.let { put("apiName", it) }
                route.source?.let { put("source", it) }
                route.type?.let { put("type2", it) }
                route.resolveData?.let { put("resolveData", it) }
                route.detailUrl?.let { put("detailUrl", it) }
                route.episodes?.let { put("episodes", it) }
                put("episodeIndex", route.episodeIndex)
                route.season?.let { put("season", it) }
                route.episode?.let { put("episode", it) }
                route.year?.let { put("year", it) }
                route.malId?.let { put("malId", it) }
                put("isNsfw", route.isNsfw)
            }
    }
}

private fun JSONObject.decodeRoute(): Route? = when (optString("type")) {
    "home" -> Route.Home
    "search" -> Route.Search
    "library" -> Route.Library
    "settings" -> Route.Settings
    "providers" -> Route.Providers
    "sources-page" -> Route.SourcesPage
    "stremio-addons" -> Route.StremioAddons
    "player-settings" -> Route.PlayerSettings
    "smooth-motion" -> Route.SmoothMotion
    "subtitle-settings" -> Route.SubtitleSettings
    "language" -> Route.Language
    "backup" -> Route.Backup
    "storage" -> Route.Storage
    "network" -> Route.Network
    "tmdb" -> Route.Tmdb
    "interface" -> Route.Interface
    "online-subtitles" -> Route.OnlineSubtitles
    "connections" -> Route.Connections
    "about" -> Route.About
    "logs" -> Route.Logs
    "bug-report" -> Route.BugReport
    "live-detail" -> Route.LiveDetail(optString("apiName"), optString("url"))
    "search-page" -> Route.SearchPage(optLong("id"))
    "category" -> Route.Category(
        apiName = optString("apiName"),
        requestIndex = optInt("requestIndex"),
        sourceName = optString("sourceName"),
        title = optString("title")
    )
    "play" -> Route.Play(
        title = optString("title"),
        url = optString("url"),
        referer = optString("referer").ifBlank { null },
        headers = optString("headers").ifBlank { null },
        subtitles = optString("subtitles").ifBlank { null },
        key = optString("key").ifBlank { null },
        posterUrl = optString("posterUrl").ifBlank { null },
        apiName = optString("apiName").ifBlank { null },
        source = optString("source").ifBlank { null },
        type = optString("type2").ifBlank { null },
        resolveData = optString("resolveData").ifBlank { null },
        detailUrl = optString("detailUrl").ifBlank { null },
        episodes = optString("episodes").ifBlank { null },
        episodeIndex = optInt("episodeIndex"),
        season = optInt("season").takeIf { has("season") },
        episode = optInt("episode").takeIf { has("episode") },
        year = optInt("year").takeIf { has("year") },
        malId = optInt("malId").takeIf { has("malId") },
        isNsfw = optBoolean("isNsfw")
    )
    else -> null
}

@Composable
fun rememberAppNavigator(initialTab: BitTab = BitTab.Home): AppNavigator {
    return rememberSaveable(
        saver = Saver(
            save = { it.encodeState() },
            restore = { AppNavigator.restoreState(it, initialTab) }
        )
    ) {
        AppNavigator(initialTab, emptyList())
    }
}

/**
 * A search the user asked for from elsewhere (for example tapping a cast member
 * on the detail page). The Search tab consumes it once when it opens, so the
 * query is filled in and run instead of the previous search resurfacing.
 */
object SearchRequest {
    private var pending: String? = null
    private var focusField = false

    /** A search button was pressed, so the field should be ready for typing. */
    fun requestFocus() {
        focusField = true
    }

    fun consumeFocus(): Boolean {
        val focus = focusField
        focusField = false
        return focus
    }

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

    /** Bumped on every request, so a Library already on screen switches too. */
    var revision by mutableIntStateOf(0)
        private set

    // The tab the user actually looked at last. The Library composable is
    // recreated on every tab switch, so without this a plain bottom-nav tap kept
    // landing back on Continue watching and threw away the List/Downloads choice.
    private var last = 0

    fun request(tab: Int) {
        requested = tab
        last = tab
        revision++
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