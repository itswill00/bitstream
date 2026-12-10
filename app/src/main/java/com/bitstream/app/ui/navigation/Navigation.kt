package com.bitstream.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable

sealed interface Route {
    data object Onboarding : Route
    data object Home : Route
    data object Search : Route
    data object Settings : Route

    /** Sample-data detail. */
    data class Detail(val id: String) : Route

    /** Live provider result detail. */
    data class LiveDetail(val apiName: String, val url: String) : Route

    /** Player. [url] == null shows the demo surface. */
    data class Play(val title: String, val url: String?) : Route
}

private const val SEP = "\u0001"

private fun routeToString(route: Route): String = when (route) {
    Route.Onboarding -> "onboarding"
    Route.Home -> "home"
    Route.Search -> "search"
    Route.Settings -> "settings"
    is Route.Detail -> "detail:$SEP${route.id}"
    is Route.LiveDetail -> "live:$SEP${route.apiName}$SEP${route.url}"
    is Route.Play -> "play:$SEP${route.title}$SEP${route.url ?: ""}"
}

private fun stringToRoute(s: String): Route {
    val parts = s.split(SEP)
    return when (parts.firstOrNull()) {
        "onboarding" -> Route.Onboarding
        "home" -> Route.Home
        "search" -> Route.Search
        "settings" -> Route.Settings
        "detail" -> Route.Detail(parts.getOrElse(1) { "" })
        "live" -> Route.LiveDetail(parts.getOrElse(1) { "" }, parts.getOrElse(2) { "" })
        "play" -> Route.Play(parts.getOrElse(1) { "" }, parts.getOrElse(2) { "" }.ifBlank { null })
        else -> Route.Home
    }
}

class AppNavigator internal constructor(
    private val stack: SnapshotStateList<Route>
) {
    val current: Route get() = stack.lastOrNull() ?: Route.Home
    val canGoBack: Boolean get() = stack.size > 1

    fun navigate(route: Route) {
        stack.add(route)
    }

    fun replaceRoot(route: Route) {
        stack.clear()
        stack.add(route)
    }

    fun back() {
        if (stack.size > 1) stack.removeAt(stack.size - 1)
    }
}

@Composable
fun rememberAppNavigator(initial: Route = Route.Onboarding): AppNavigator {
    val stack = rememberSaveable(
        saver = Saver<SnapshotStateList<Route>, List<String>>(
            save = { it.map(::routeToString) },
            restore = { list -> mutableStateListOf<Route>().apply { addAll(list.map(::stringToRoute)) } }
        )
    ) {
        mutableStateListOf(initial)
    }
    return remember(stack) { AppNavigator(stack) }
}
