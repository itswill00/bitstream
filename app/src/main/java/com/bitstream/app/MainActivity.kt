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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.bitstream.app.data.PlayRequest
import com.bitstream.app.ui.components.BitNavigationBar
import com.bitstream.app.ui.components.BitTab
import com.bitstream.app.ui.i18n.LangPrefs
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.i18n.stringsFor
import com.bitstream.app.ui.navigation.Route
import com.bitstream.app.ui.navigation.rememberAppNavigator
import com.bitstream.app.ui.screens.detail.LiveDetailScreen
import com.bitstream.app.ui.screens.home.HomeScreen
import com.bitstream.app.ui.screens.onboarding.OnboardingScreen
import com.bitstream.app.ui.screens.player.PlayerScreen
import com.bitstream.app.ui.screens.providers.ProvidersScreen
import com.bitstream.app.ui.screens.search.SearchScreen
import com.bitstream.app.ui.screens.settings.PlayerSettingsScreen
import com.bitstream.app.ui.screens.settings.SettingsScreen
import com.bitstream.app.ui.theme.BitstreamTheme
import com.bitstream.app.ui.theme.Ink
import com.lagradost.cloudstream3.CommonActivity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        CommonActivity.activity = this

        setContent {
            val context = LocalContext.current
            var lang by remember { mutableStateOf(LangPrefs.get(context)) }
            var onboarding by remember { mutableStateOf(true) }

            CompositionLocalProvider(LocalStrings provides stringsFor(lang)) {
                BitstreamTheme {
                    val s = LocalStrings.current

                    if (onboarding) {
                        OnboardingScreen(
                            onStart = { onboarding = false },
                            onSecondary = { onboarding = false }
                        )
                    } else {
                        val nav = rememberAppNavigator(BitTab.Home)
                        BackHandler(enabled = nav.hasOverlay) { nav.back() }

                        Scaffold(
                            containerColor = Ink,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            bottomBar = {
                                if (!nav.hasOverlay) {
                                    BitNavigationBar(
                                        active = nav.tab,
                                        homeLabel = s.navHome,
                                        searchLabel = s.navSearch,
                                        settingsLabel = s.navSettings,
                                        onSelect = { nav.selectTab(it) }
                                    )
                                }
                            }
                        ) { padding ->
                            AnimatedContent(
                                targetState = nav.current,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(padding),
                                transitionSpec = {
                                    (fadeIn(tween(220)) + slideInVertically { it / 14 }) togetherWith
                                        (fadeOut(tween(150)) + slideOutVertically { -it / 14 })
                                },
                                label = "route"
                            ) { route ->
                                when (route) {
                                    Route.Home -> HomeScreen(
                                        onOpenLive = { api, url -> nav.push(Route.LiveDetail(api, url)) },
                                        onOpenSearch = { nav.selectTab(BitTab.Search) },
                                        onResumePlay = { request -> nav.push(request.toRoute()) }
                                    )

                                    Route.Search -> SearchScreen(
                                        onOpenLive = { api, url -> nav.push(Route.LiveDetail(api, url)) }
                                    )

                                    Route.Settings -> SettingsScreen(
                                        language = lang,
                                        onLanguageChange = {
                                            lang = it
                                            LangPrefs.set(context, it)
                                        },
                                        onOpenProviders = { nav.push(Route.Providers) },
                                        onOpenPlayerSettings = { nav.push(Route.PlayerSettings) }
                                    )

                                    Route.Providers -> ProvidersScreen(onBack = { nav.back() })
                                    Route.PlayerSettings -> PlayerSettingsScreen(onBack = { nav.back() })

                                    is Route.LiveDetail -> LiveDetailScreen(
                                        apiName = route.apiName,
                                        url = route.url,
                                        onBack = { nav.back() },
                                        onPlay = { request -> nav.push(request.toRoute()) }
                                    )

                                    is Route.Play -> PlayerScreen(
                                        title = route.title,
                                        url = route.url,
                                        referer = route.referer,
                                        headers = route.headers,
                                        subtitles = route.subtitles,
                                        key = route.key,
                                        posterUrl = route.posterUrl,
                                        apiName = route.apiName,
                                        onBack = { nav.back() }
                                    )
                                }
                            }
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

private fun PlayRequest.toRoute(): Route.Play = Route.Play(
    title = title,
    url = url,
    referer = referer,
    headers = headers,
    subtitles = subtitles,
    key = key,
    posterUrl = posterUrl,
    apiName = apiName
)