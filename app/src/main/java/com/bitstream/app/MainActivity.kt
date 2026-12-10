package com.bitstream.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.bitstream.app.data.SampleData
import com.bitstream.app.ui.components.BitTab
import com.bitstream.app.ui.i18n.LangPrefs
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.i18n.stringsFor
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
import com.lagradost.cloudstream3.CommonActivity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        CommonActivity.activity = this

        setContent {
            val context = LocalContext.current
            var lang by remember { mutableStateOf(LangPrefs.get(context)) }

            CompositionLocalProvider(LocalStrings provides stringsFor(lang)) {
                BitstreamTheme {
                    val nav = rememberAppNavigator(Route.Onboarding)
                    BackHandler(enabled = nav.canGoBack) { nav.back() }

                    AnimatedContent(
                        targetState = nav.current,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                        },
                        label = "route"
                    ) { route ->
                        when (route) {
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

                            Route.Settings -> SettingsScreen(
                                language = lang,
                                onLanguageChange = {
                                    lang = it
                                    LangPrefs.set(context, it)
                                },
                                onBack = { nav.back() }
                            )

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
    }

    override fun onDestroy() {
        if (CommonActivity.activity === this) CommonActivity.activity = null
        super.onDestroy()
    }
}

private fun AppNavigator.handleTab(tab: BitTab) {
    when (tab) {
        BitTab.Home -> replaceRoot(Route.Home)
        BitTab.Search -> if (current !is Route.Search) navigate(Route.Search)
        BitTab.Settings -> if (current !is Route.Settings) navigate(Route.Settings)
    }
}