package com.bitstream.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.bitstream.app.data.SampleData
import com.bitstream.app.ui.components.BitTab
import com.bitstream.app.ui.navigation.AppNavigator
import com.bitstream.app.ui.navigation.Route
import com.bitstream.app.ui.navigation.rememberAppNavigator
import com.bitstream.app.ui.screens.detail.DetailScreen
import com.bitstream.app.ui.screens.detail.LiveDetailScreen
import com.bitstream.app.ui.screens.home.HomeScreen
import com.bitstream.app.ui.screens.onboarding.OnboardingScreen
import com.bitstream.app.ui.screens.player.PlayerScreen
import com.bitstream.app.ui.screens.search.SearchScreen
import com.bitstream.app.ui.screens.settings.SettingsScreen
import com.bitstream.app.ui.theme.BitstreamTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BitstreamTheme {
                val nav = rememberAppNavigator(Route.Onboarding)

                BackHandler(enabled = nav.canGoBack) { nav.back() }

                when (val route = nav.current) {
                    Route.Onboarding -> OnboardingScreen(
                        onStart = { nav.replaceRoot(Route.Home) },
                        onSecondary = { nav.replaceRoot(Route.Home) }
                    )

                    Route.Home -> HomeScreen(
                        onOpenDetail = { nav.navigate(Route.Detail(it)) },
                        onSelectTab = { tab -> nav.handleTab(tab) }
                    )

                    Route.Search -> SearchScreen(
                        onOpenDetail = { nav.navigate(Route.Detail(it)) },
                        onOpenLive = { api, url -> nav.navigate(Route.LiveDetail(api, url)) },
                        onSelectTab = { tab -> nav.handleTab(tab) }
                    )

                    Route.Settings -> SettingsScreen(onBack = { nav.back() })

                    is Route.Detail -> DetailScreen(
                        titleId = route.id,
                        onBack = { nav.back() },
                        onPlay = { id ->
                            val title = SampleData.byId(id)
                            nav.navigate(Route.Play(title.name, null))
                        }
                    )

                    is Route.LiveDetail -> LiveDetailScreen(
                        apiName = route.apiName,
                        url = route.url,
                        onBack = { nav.back() },
                        onPlay = { title, url -> nav.navigate(Route.Play(title, url)) }
                    )

                    is Route.Play -> PlayerScreen(
                        title = route.title,
                        url = route.url,
                        onBack = { nav.back() }
                    )
                }
            }
        }
    }
}

private fun AppNavigator.handleTab(tab: BitTab) {
    when (tab) {
        BitTab.Home -> replaceRoot(Route.Home)
        BitTab.Search -> if (current !is Route.Search) navigate(Route.Search)
        BitTab.Settings -> if (current !is Route.Settings) navigate(Route.Settings)
    }
}