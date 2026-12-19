package com.bitstream.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.bitstream.app.data.AppInfo
import com.bitstream.app.data.AppLanguage
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.data.OnboardingPrefs
import com.bitstream.app.data.PlayRequest
import com.bitstream.app.data.SupportPromptPrefs
import com.bitstream.app.engine.AppLog
import com.bitstream.app.engine.UpdateBus
import com.bitstream.app.ui.components.BitTab
import com.bitstream.app.ui.components.Haptic
import com.bitstream.app.ui.components.NoticeBus
import com.bitstream.app.ui.components.NoticeHost
import com.bitstream.app.ui.components.SupportPromptDialog
import com.bitstream.app.ui.components.rememberHaptics
import com.bitstream.app.ui.glass.BitGlassNavigationBar
import com.bitstream.app.ui.glass.GlassPolicy
import com.bitstream.app.ui.glass.appBackdrop
import com.bitstream.app.ui.glass.rememberAppBackdrop
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.i18n.stringsFor
import com.bitstream.app.ui.navigation.AppNavigator
import com.bitstream.app.ui.navigation.GenreRequest
import com.bitstream.app.ui.navigation.LibraryTabRequest
import com.bitstream.app.ui.navigation.Route
import com.bitstream.app.ui.navigation.SearchRequest
import com.bitstream.app.ui.navigation.isTabRoot
import com.bitstream.app.ui.navigation.rememberAppNavigator
import com.bitstream.app.ui.navigation.rememberNavFoldState
import com.bitstream.app.ui.navigation.saveKey
import com.bitstream.app.ui.screens.detail.LiveDetailScreen
import com.bitstream.app.ui.screens.category.CategoryScreen
import com.bitstream.app.ui.screens.home.HomeScreen
import com.bitstream.app.ui.screens.library.LibraryScreen
import com.bitstream.app.ui.screens.onboarding.OnboardingScreen
import com.bitstream.app.ui.screens.player.PlayerScreen
import com.bitstream.app.ui.screens.providers.ProvidersScreen
import com.bitstream.app.ui.screens.search.SearchScreen
import com.bitstream.app.ui.screens.settings.AboutScreen
import com.bitstream.app.ui.screens.settings.BackupScreen
import com.bitstream.app.ui.screens.settings.BugReportScreen
import com.bitstream.app.ui.screens.settings.ConnectionsScreen
import com.bitstream.app.ui.screens.settings.InterfaceSettingsScreen
import com.bitstream.app.ui.screens.settings.LanguageScreen
import com.bitstream.app.ui.screens.settings.LogsScreen
import com.bitstream.app.ui.screens.settings.NetworkSettingsScreen
import com.bitstream.app.ui.screens.settings.OnlineSubtitlesScreen
import com.bitstream.app.ui.screens.settings.PlayerSettingsScreen
import com.bitstream.app.ui.screens.settings.SettingsScreen
import com.bitstream.app.ui.screens.settings.SmoothMotionSettingsScreen
import com.bitstream.app.ui.screens.settings.SubtitleSettingsScreen
import com.bitstream.app.ui.screens.update.UpdateHost
import com.bitstream.app.ui.theme.BitstreamTheme
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.BitWindow
import kotlinx.coroutines.delay
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.Motion
import com.lagradost.cloudstream3.CommonActivity

class MainActivity : ComponentActivity() {
    /** Set from a `bitstream://` link and consumed once the navigator exists. */
    private val deepLink = mutableStateOf<Uri?>(null)

    /** True while the activity is shown as a picture in picture window. */
    private val pipMode = mutableStateOf(false)

    /**
     * The window size, updated only from the system-supplied configuration.
     *
     * The activity handles rotation itself (see `configChanges` in the
     * manifest), and the base context is wrapped for the in-app language, so
     * `LocalConfiguration` and the wrapped resources can keep reporting the
     * portrait dp values after a rotation on some builds. The `newConfig`
     * parameter of [onConfigurationChanged] is authoritative and never stale,
     * so the landscape rail keys off this state instead.
     */
    private val windowState = mutableStateOf<BitWindow?>(null)

    /**
     * True while the player owns the screen. Rotation callbacks that arrive
     * while it is open are only recorded, not applied: the player forces
     * landscape itself, and applying that to the page underneath made the
     * portrait-locked app flash the landscape rail while the player rotated
     * back out.
     */
    private var playerVisible = false

    /** Rotation callbacks are ignored until this uptime, letting the exit settle. */
    private var ignoreRotationUntil = 0L

    /** Last configuration supplied by the system, used when the grace ends. */
    private var lastConfig: Configuration? = null

    private fun windowFromConfig(config: Configuration): BitWindow {
        var widthDp = config.screenWidthDp
        var heightDp = config.screenHeightDp
        if (config.orientation == Configuration.ORIENTATION_LANDSCAPE && widthDp < heightDp) {
            val swap = widthDp
            widthDp = heightDp
            heightDp = swap
        }
        return BitWindow.from(widthDp, heightDp)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        lastConfig = newConfig
        val window = windowFromConfig(newConfig)
        if (playerVisible || SystemClock.uptimeMillis() < ignoreRotationUntil) {
            AppLog.i(
                "Window",
                "hold ${newConfig.screenWidthDp}x${newConfig.screenHeightDp}" +
                    " orient=${newConfig.orientation} landscape=${window.isLandscape}"
            )
            return
        }
        windowState.value = window
        AppLog.i(
            "Window",
            "config ${newConfig.screenWidthDp}x${newConfig.screenHeightDp}" +
                " orient=${newConfig.orientation} landscape=${window.isLandscape}"
        )
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        windowState.value = windowFromConfig(resources.configuration)
        deepLink.value = intent?.data?.takeIf { it.scheme == DEEP_LINK_SCHEME }
        // The app is always dark regardless of the system theme, so pin dark
        // system-bar icons explicitly; the default auto style picked dark icons
        // on light-mode devices and put them on the dark Ink background.
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        CommonActivity.activity = this
        // Existing installs record their first launch after the update, so the
        // optional support prompt never appears right after upgrading.
        SupportPromptPrefs.ensureFirstLaunch(this)

        setContent {
            val context = LocalContext.current
            val configuration = LocalConfiguration.current
            val lang = remember(configuration) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    configuration.locales[0].language
                } else {
                    @Suppress("DEPRECATION")
                    configuration.locale.language
                }
            }
            var onboarding by remember { mutableStateOf(!OnboardingPrefs.isDone(context)) }
            // Authoritative window from onConfigurationChanged; the resources
            // fallback only covers the first frame before onCreate seeds it.
            val window = windowState.value ?: windowFromConfig(context.resources.configuration)
            val navCompact = window.isCompactLandscape

            CompositionLocalProvider(
                LocalStrings provides stringsFor(lang),
                LocalBitWindow provides window
            ) {
                BitstreamTheme {
                    val s = LocalStrings.current

                    UpdateHost()

                    if (onboarding) {
                        OnboardingScreen(
                            onFinish = {
                                OnboardingPrefs.setDone(context, true)
                                onboarding = false
                            }
                        )
                    } else {
                        val nav = rememberAppNavigator(BitTab.Home)
                        SupportPromptHost(nav)
                        // Read before the animated content so the transition that
                        // starts this frame sees the direction of this move.
                        val navDirection = nav.direction
                        // Arm the rotation hold before the player's own effect
                        // starts the forced landscape rotation.
                        val playerOnScreen = nav.current is Route.Play
                        SideEffect { if (playerOnScreen) playerVisible = true }
                        val appBackdrop = rememberAppBackdrop()
                        val navFold = rememberNavFoldState()
                        // Keeps each destination's saveable state (scroll position,
                        // and anything created with rememberSaveable) alive while it
                        // is off screen. Without it, opening a detail page over Home
                        // or switching tabs rebuilt the page from the top.
                        val destinationState = rememberSaveableStateHolder()
                        // Effects can be turned off in Settings; the revision read
                        // makes the nav and the backdrop react without a restart.
                        val interfaceRevision = InterfacePrefs.revision
                        val glassEnabled = remember(interfaceRevision) {
                            GlassPolicy.effectsEnabled(context)
                        }
                        // The bar can be told to stay put instead of folding away
                        // while the page scrolls.
                        val navAutoHide = remember(interfaceRevision) {
                            InterfacePrefs.navAutoHide(context)
                        }
                        // A folded bar always comes back on a tab change, so the
                        // new page never starts with the nav out of reach.
                        LaunchedEffect(nav.tab, navAutoHide) { navFold.reset() }
                        val foldFraction by animateFloatAsState(
                            targetValue = if (navAutoHide && navFold.isFolded) 1f else 0f,
                            animationSpec = Motion.settle(),
                            label = "navFold"
                        )
                        val foldDistancePx = with(LocalDensity.current) {
                            (if (navCompact) 120.dp else 150.dp).toPx()
                        }
                        val haptics = rememberHaptics()
                        // Back, in order: close the page on top, go Home from
                        // another tab, and only leave the app after a second
                        // back. With gesture navigation an edge swipe is a back,
                        // so one swipe at a tab root used to close the app.
                        var exitArmedAt by remember { mutableLongStateOf(0L) }
                        BackHandler {
                            when {
                                nav.hasOverlay -> nav.back()
                                nav.tab != BitTab.Home -> nav.selectTab(BitTab.Home)
                                else -> {
                                    val now = SystemClock.uptimeMillis()
                                    if (exitArmedAt > 0L &&
                                        now - exitArmedAt <= BACK_EXIT_WINDOW_MS
                                    ) {
                                        (context as? Activity)?.finish()
                                    } else {
                                        exitArmedAt = now
                                        haptics.play(Haptic.Tick)
                                        NoticeBus.show(s.extra2.pressBackAgainToExit)
                                    }
                                }
                            }
                        }
                        // Moving anywhere disarms the exit guard, so a stray
                        // first back cannot be finished off much later.
                        LaunchedEffect(nav.current) { exitArmedAt = 0L }

                        // Freeze the page window while the player is open, then
                        // wait out the rotate-back before applying the final
                        // configuration. Without this, exiting a landscape
                        // player briefly showed the landscape rail over the
                        // portrait page it was returning to.
                        LaunchedEffect(nav.current) {
                            if (nav.current is Route.Play) {
                                playerVisible = true
                            } else if (playerVisible) {
                                playerVisible = false
                                ignoreRotationUntil = SystemClock.uptimeMillis() + 900L
                                delay(900L)
                                windowState.value = windowFromConfig(
                                    lastConfig ?: context.resources.configuration
                                )
                            }
                        }

                        val pendingDeepLink = deepLink.value
                        LaunchedEffect(pendingDeepLink, nav) {
                            val uri = pendingDeepLink ?: return@LaunchedEffect
                            deepLink.value = null
                            // Launcher shortcuts and share links both arrive here:
                            // the host picks a tab, otherwise it is a detail link.
                            when (uri.host) {
                                "search" -> nav.selectTab(BitTab.Search)
                                "library" -> {
                                    LibraryTabRequest.request(1)
                                    nav.selectTab(BitTab.Library)
                                }
                                "continue" -> {
                                    LibraryTabRequest.request(0)
                                    nav.selectTab(BitTab.Library)
                                }
                                else -> {
                                    val api = uri.getQueryParameter("api")
                                    val url = uri.getQueryParameter("url")
                                    if (!api.isNullOrBlank() && !url.isNullOrBlank()) {
                                        nav.push(Route.LiveDetail(api, url))
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Ink)
                        ) {
                            AnimatedContent(
                                targetState = nav.current,
                                modifier = Modifier
                                    .fillMaxSize()
                                    // Landscape reserves the left edge for the
                                    // vertical nav rail. The player is exempt: it
                                    // owns the full frame in every orientation.
                                    .then(
                                        if (window.isLandscape && !nav.hasOverlay &&
                                            nav.current !is Route.Play
                                        ) {
                                            Modifier.padding(start = window.navRailWidth + 12.dp)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .then(
                                        if (navAutoHide) Modifier.nestedScroll(navFold)
                                        else Modifier
                                    )
                                    .clipToBounds()
                                    .background(Ink)
                                    // One recording for the whole route stack,
                                    // outside the page transition. A page-level
                                    // layer was captured inside its own scale and
                                    // slide, so the glass sampled a transformed
                                    // layer and the two largest tabs stuttered.
                                    .then(
                                        if (!nav.hasOverlay && glassEnabled) {
                                            Modifier.appBackdrop(appBackdrop)
                                        } else {
                                            Modifier
                                        }
                                    ),
                                // One shared page push for every route: a tab change,
                                // a detail page and a player all move in the direction
                                // the user moved. Tab roots use a shorter hand-off than
                                // a pushed page because Home and Search are much heavier
                                // than the settings screens behind them.
                                transitionSpec = {
                                    if (initialState.isTabRoot && targetState.isTabRoot) {
                                        Motion.tabEnter(navDirection >= 0) togetherWith Motion.tabExit()
                                    } else {
                                        Motion.pageEnter(navDirection >= 0) togetherWith
                                            Motion.pageExit(navDirection >= 0)
                                    }
                                },
                                label = "route"
                            ) { route ->
                                destinationState.SaveableStateProvider(route.saveKey) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            // A landscape phone can put the camera
                                            // cutout on the left, under the rail.
                                            // Pages keep clear of it, but the player
                                            // owns the whole frame edge to edge.
                                            .then(
                                                if (route is Route.Play) Modifier
                                                else Modifier.windowInsetsPadding(
                                                    WindowInsets.displayCutout.only(
                                                        WindowInsetsSides.Horizontal
                                                    )
                                                )
                                            )
                                    ) {
                                        when (route) {
                                    Route.Home -> HomeScreen(
                                        onOpenLive = { api, url -> nav.push(Route.LiveDetail(api, url)) },
                                        onOpenSearch = { nav.selectTab(BitTab.Search) },
                                        onOpenGenres = {
                                            GenreRequest.openPicker()
                                            nav.selectTab(BitTab.Search)
                                        },
                                        onOpenSources = { nav.selectTab(BitTab.Sources) },
                                        onResumePlay = { request -> nav.push(request.toRoute()) },
                                        onOpenCategory = { api, idx, source, title ->
                                            nav.push(Route.Category(api, idx, source, title))
                                        },
                                        onSeeAllContinue = {
                                            LibraryTabRequest.request(0)
                                            nav.selectTab(BitTab.Library)
                                        },
                                        onSeeAllList = {
                                            LibraryTabRequest.request(1)
                                            nav.selectTab(BitTab.Library)
                                        }
                                    )

                                    Route.Search -> SearchScreen(
                                        onOpenLive = { api, url -> nav.push(Route.LiveDetail(api, url)) }
                                    )

                                    Route.Library -> LibraryScreen(
                                        onResumePlay = { request -> nav.push(request.toRoute()) },
                                        onOpenLive = { api, url -> nav.push(Route.LiveDetail(api, url)) }
                                    )

                                    Route.Settings -> SettingsScreen(
                                        onOpenProviders = { nav.push(Route.Providers) },
                                        onOpenPlayerSettings = { nav.push(Route.PlayerSettings) },
                                        onOpenSmoothMotion = { nav.push(Route.SmoothMotion) },
                                        onOpenSubtitleSettings = { nav.push(Route.SubtitleSettings) },
                                        onOpenOnlineSubtitles = { nav.push(Route.OnlineSubtitles) },
                                        onOpenLanguage = { nav.push(Route.Language) },
                                        onOpenNetwork = { nav.push(Route.Network) },
                                        onOpenConnections = { nav.push(Route.Connections) },
                                        onOpenInterface = { nav.push(Route.Interface) },
                                        onOpenBackup = { nav.push(Route.Backup) },
                                        onOpenAbout = { nav.push(Route.About) },
                                        onOpenLogs = { nav.push(Route.Logs) },
                                        onOpenBugReport = { nav.push(Route.BugReport) }
                                    )

                                    Route.Providers -> ProvidersScreen(
                                        onBack = { nav.back() },
                                        showBack = nav.hasOverlay
                                    )
                                    Route.PlayerSettings -> PlayerSettingsScreen(onBack = { nav.back() })
                                    Route.SmoothMotion -> SmoothMotionSettingsScreen(onBack = { nav.back() })
                                    Route.SubtitleSettings -> SubtitleSettingsScreen(onBack = { nav.back() })
                                    Route.OnlineSubtitles -> OnlineSubtitlesScreen(onBack = { nav.back() })
                                    Route.Connections -> ConnectionsScreen(onBack = { nav.back() })
                                    Route.Language -> LanguageScreen(onBack = { nav.back() })
                                    Route.Network -> NetworkSettingsScreen(onBack = { nav.back() })
                                    Route.Interface -> InterfaceSettingsScreen(onBack = { nav.back() })
                                    Route.Backup -> BackupScreen(onBack = { nav.back() })
                                    Route.About -> AboutScreen(
                                        onBack = { nav.back() },
                                        onReplayOnboarding = {
                                            OnboardingPrefs.setDone(context, false)
                                            onboarding = true
                                        }
                                    )
                                    Route.Logs -> LogsScreen(onBack = { nav.back() })
                                    Route.BugReport -> BugReportScreen(onBack = { nav.back() })

                                    is Route.LiveDetail -> LiveDetailScreen(
                                        apiName = route.apiName,
                                        url = route.url,
                                        onBack = { nav.back() },
                                        onOpenDetail = { api, detailUrl ->
                                            nav.push(Route.LiveDetail(api, detailUrl))
                                        },
                                        onSearch = { query ->
                                            SearchRequest.request(query)
                                            nav.selectTab(BitTab.Search)
                                        },
                                        onOpenGenre = { name, isTv ->
                                            GenreRequest.browse(name, isTv)
                                            nav.selectTab(BitTab.Search)
                                        },
                                        onPlay = { request -> nav.push(request.toRoute()) }
                                    )

                                    is Route.Category -> CategoryScreen(
                                        apiName = route.apiName,
                                        requestIndex = route.requestIndex,
                                        sourceName = route.sourceName,
                                        title = route.title,
                                        onBack = { nav.back() },
                                        onOpenLive = { api, url -> nav.push(Route.LiveDetail(api, url)) }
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
                                        source = route.source,
                                        type = route.type,
                                        resolveData = route.resolveData,
                                        detailUrl = route.detailUrl,
                                        episodes = route.episodes,
                                        episodeIndex = route.episodeIndex,
                                        season = route.season,
                                        episode = route.episode,
                                        year = route.year,
                                        malId = route.malId,
                                        isNsfw = route.isNsfw,
                                        inPip = pipMode.value,
                                        onBack = { nav.back() }
                                    )
                                        }
                                    }
                                }
                            }

                            if (!nav.hasOverlay) {
                                BitGlassNavigationBar(
                                    backdrop = appBackdrop,
                                    active = nav.tab,
                                    homeLabel = s.navHome,
                                    searchLabel = s.navSearch,
                                    libraryLabel = s.navLibrary,
                                    sourcesLabel = s.extra2.navExtensions,
                                    settingsLabel = s.navSettings,
                                    compact = navCompact,
                                    vertical = window.isLandscape,
                                    modifier = Modifier
                                        .align(
                                            if (window.isLandscape) Alignment.CenterStart
                                            else Alignment.BottomCenter
                                        )
                                        .graphicsLayer {
                                            if (window.isLandscape) {
                                                translationX = -foldFraction * foldDistancePx
                                            } else {
                                                translationY = foldFraction * foldDistancePx
                                            }
                                            alpha = 1f - foldFraction
                                        }
                                        // Keep the rail clear of a landscape
                                        // camera cutout on the left edge.
                                        .windowInsetsPadding(
                                            WindowInsets.displayCutout.only(
                                                WindowInsetsSides.Horizontal
                                            )
                                        )
                                        // The vertical rail is centred and
                                        // clear of the gesture bar, so a bottom
                                        // inset would only push it off centre.
                                        .then(
                                            if (window.isLandscape) Modifier
                                            else Modifier.navigationBarsPadding()
                                        )
                                        .padding(
                                            start = if (window.isLandscape) 10.dp
                                            else if (navCompact) 16.dp
                                            else 20.dp,
                                            end = if (window.isLandscape) 0.dp
                                            else if (navCompact) 16.dp
                                            else 20.dp,
                                            top = if (window.isLandscape) 0.dp
                                            else if (navCompact) 8.dp
                                            else 14.dp,
                                            bottom = if (window.isLandscape) 0.dp
                                            else if (navCompact) 8.dp
                                            else 14.dp
                                        ),
                                    onSelect = { nav.selectTab(it) }
                                )
                            }
                            // Transient feedback, the one place it is drawn for every
                            // screen. Kept off the player, which owns the whole screen.
                            if (nav.current !is Route.Play) {
                                NoticeHost(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                        .padding(
                                            bottom = if (nav.hasOverlay) 28.dp
                                            else if (window.isLandscape) 24.dp
                                            else if (navCompact) 76.dp
                                            else 96.dp
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        pipMode.value = isInPictureInPictureMode
    }

    override fun onResume() {
        super.onResume()
        // Let the update host probe for a newer build on every app open.
        UpdateBus.onForeground()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLink.value = intent.data?.takeIf { it.scheme == DEEP_LINK_SCHEME }
    }

    override fun onDestroy() {
        if (CommonActivity.activity === this) CommonActivity.activity = null
        super.onDestroy()
    }
}

private const val DEEP_LINK_SCHEME = "bitstream"

/**
 * Shows the optional support prompt once the user has some history, and only
 * while a tab root is visible. The dialog is a separate window so it never
 * competes with the navigation transition or a player overlay.
 */
@Composable
private fun SupportPromptHost(nav: AppNavigator) {
    val context = LocalContext.current
    var visible by remember { mutableStateOf(false) }
    val route = nav.current
    LaunchedEffect(route) {
        if (!route.isTabRoot || visible) return@LaunchedEffect
        if (!SupportPromptPrefs.shouldShow(context)) return@LaunchedEffect
        delay(1_200L)
        if (nav.current == route && SupportPromptPrefs.shouldShow(context)) {
            SupportPromptPrefs.markShown(context)
            visible = true
        }
    }
    if (visible) {
        SupportPromptDialog(
            onSupport = {
                SupportPromptPrefs.markSupportOpened(context)
                visible = false
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(AppInfo.DONATION_URL))
                    )
                }
            },
            onLater = { visible = false },
            onNever = {
                SupportPromptPrefs.stopForever(context)
                visible = false
            }
        )
    }
}

/** How long the second back still leaves the app. */
private const val BACK_EXIT_WINDOW_MS = 2_000L

private fun PlayRequest.toRoute(): Route.Play = Route.Play(
    title = title,
    url = url,
    referer = referer,
    headers = headers,
    subtitles = subtitles,
    key = key,
    posterUrl = posterUrl,
    apiName = apiName,
    source = source,
    type = type,
    resolveData = resolveData,
    detailUrl = detailUrl,
    episodes = episodes,
    episodeIndex = episodeIndex,
    season = season,
    episode = episode,
    year = year,
    malId = malId,
    isNsfw = isNsfw
)