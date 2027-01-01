package com.bitstream.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.lifecycle.Lifecycle
import androidx.activity.ComponentActivity
import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.zIndex
import com.bitstream.app.ui.tv.TvFocusMemory
import com.bitstream.app.ui.tv.TvMinimalScroll
import com.bitstream.app.ui.components.openLink
import com.bitstream.app.data.AppInfo
import com.bitstream.app.data.AppLanguage
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.data.OnboardingPrefs
import com.bitstream.app.data.PlayRequest
import com.bitstream.app.data.SupportPromptPrefs
import com.bitstream.app.engine.OfflineStore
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
import com.bitstream.app.ui.navigation.NavUnfold
import com.bitstream.app.ui.navigation.rememberNavFoldState
import com.bitstream.app.ui.navigation.saveKey
import com.bitstream.app.ui.screens.player.PipActions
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
import com.bitstream.app.ui.screens.settings.StorageScreen
import com.bitstream.app.ui.screens.settings.SmoothMotionSettingsScreen
import com.bitstream.app.ui.screens.settings.StremioAddonsScreen
import com.bitstream.app.ui.screens.settings.SubtitleSettingsScreen
import com.bitstream.app.ui.screens.settings.TmdbSettingsScreen
import com.bitstream.app.ui.screens.update.UpdateHost
import com.bitstream.app.ui.theme.BitstreamTheme
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.BitWindow
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.ui.tv.TvMode
import com.bitstream.app.ui.tv.TvNavigationRail
import com.bitstream.app.ui.tv.TvRailWidth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.Motion
import com.lagradost.cloudstream3.CommonActivity

class MainActivity : ComponentActivity() {
    /** Set from a `bitstream://` link and consumed once the navigator exists. */
    private val deepLink = mutableStateOf<Uri?>(null)

    /** The link already followed, so a recreated activity does not follow it again. */
    private var handledLink: String? = null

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
        return BitWindow.from(widthDp, heightDp, TvMode.isTv(this))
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
        // A recreated activity still holds the intent it was opened with; follow
        // that link only if it differs from the one already handled. A task
        // reopened from Recents is not a fresh link either.
        handledLink = savedInstanceState?.getString(KEY_HANDLED_LINK)
        val incoming = intent?.data?.takeIf { it.scheme == DEEP_LINK_SCHEME }
        val fromHistory =
            (intent?.flags ?: 0) and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (incoming != null && !fromHistory && incoming.toString() != handledLink) {
            handledLink = incoming.toString()
            deepLink.value = incoming
        }
        // Downloads cut off by a restart only continue once the service runs.
        if (savedInstanceState == null) OfflineStore.resumeInterrupted(this)
        com.bitstream.app.ui.theme.AccentState.apply(
            com.bitstream.app.data.InterfacePrefs.accentColor(this)
        )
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
                configuration.locales[0].language
            }
            var onboarding by remember { mutableStateOf(!OnboardingPrefs.isDone(context)) }
            // Authoritative window from onConfigurationChanged; the resources
            // fallback only covers the first frame before onCreate seeds it.
            val window = windowState.value ?: windowFromConfig(configuration)
            val navCompact = window.isCompactLandscape
            val isTv = remember { TvMode.isTv(context) }

            CompositionLocalProvider(
                LocalStrings provides stringsFor(lang),
                LocalBitWindow provides window,
                LocalIsTv provides isTv
            ) {
                BitstreamTheme {
                    val s = LocalStrings.current

                    UpdateHost()

                    if (onboarding) {
                        OnboardingScreen(
                            replay = OnboardingPrefs.isDone(context),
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
                        // A popped page starts fresh next time instead of
                        // restoring the scroll position of its last visit.
                        var openKeys by remember { mutableStateOf(nav.overlayKeys) }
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
                        LaunchedEffect(nav.tab, navAutoHide, nav.hasOverlay) { navFold.reset() }
                        LaunchedEffect(navFold) {
                            snapshotFlow { NavUnfold.requests }.collect { navFold.reset() }
                        }
                        val foldFraction by animateFloatAsState(
                            targetValue = if (navAutoHide && navFold.isFolded) 1f else 0f,
                            animationSpec = Motion.settle(),
                            label = "navFold"
                        )
                        val railSide =
                            if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
                        val foldDistancePx = with(LocalDensity.current) {
                            (if (navCompact) 120.dp else 150.dp).toPx()
                        }
                        val haptics = rememberHaptics()
                        // Predictive back: the current page follows the system
                        // gesture and the destination is drawn behind it, so a
                        // cancelled swipe snaps back instead of navigating.
                        // Plain float states updated on the frame the flow emits:
                        // the graphics layers below read them in the draw phase,
                        // so gesture progress never recomposes the page tree.
                        var predictiveProgress by remember { mutableFloatStateOf(0f) }
                        var predictiveDismiss by remember { mutableFloatStateOf(0f) }
                        var predictiveTarget by remember { mutableStateOf<Route?>(null) }
                        var predictiveDirection by remember { mutableFloatStateOf(1f) }
                        var predictiveGeneration by remember { mutableIntStateOf(0) }
                        var suppressNextTransition by remember { mutableStateOf<Route?>(null) }
                        val predictiveEnabled = !isTv &&
                            nav.current !is Route.Play &&
                            nav.backTarget != null
                        var exitArmedAt by remember { mutableLongStateOf(0L) }
                        // Back on TV returns to the rail before leaving the app.
                        val railFocus = remember { FocusRequester() }
                        var railFocused by remember { mutableStateOf(false) }
                        PredictiveBackHandler(enabled = predictiveEnabled) { progressFlow ->
                            val target = nav.backTarget ?: return@PredictiveBackHandler
                            val generation = ++predictiveGeneration
                            predictiveTarget = target
                            predictiveDirection = 1f
                            predictiveProgress = 0f
                            predictiveDismiss = 0f
                            var committed = false
                            try {
                                progressFlow.collect { event ->
                                    predictiveDirection =
                                        if (event.swipeEdge == BackEventCompat.EDGE_RIGHT) {
                                            -1f
                                        } else {
                                            1f
                                        }
                                    predictiveProgress = event.progress.coerceIn(0f, 1f)
                                }
                                committed = true
                                // The gesture committed. Finish the travel while
                                // fading the leaving page out over the destination,
                                // then swap without a duplicate page transition.
                                coroutineScope {
                                    launch {
                                        animate(
                                            initialValue = predictiveProgress,
                                            targetValue = 1f,
                                            animationSpec = tween(
                                                Motion.Exit,
                                                easing = FastOutLinearInEasing
                                            )
                                        ) { value, _ ->
                                            if (generation == predictiveGeneration) {
                                                predictiveProgress = value
                                            }
                                        }
                                    }
                                    launch {
                                        animate(
                                            initialValue = predictiveDismiss,
                                            targetValue = 1f,
                                            animationSpec = tween(
                                                Motion.Exit,
                                                easing = FastOutLinearInEasing
                                            )
                                        ) { value, _ ->
                                            if (generation == predictiveGeneration) {
                                                predictiveDismiss = value
                                            }
                                        }
                                    }
                                }
                                suppressNextTransition = target
                                nav.back()
                                if (generation == predictiveGeneration) {
                                    predictiveTarget = null
                                    predictiveDirection = 1f
                                    predictiveProgress = 0f
                                    predictiveDismiss = 0f
                                }
                            } catch (e: CancellationException) {
                                if (committed) {
                                    // A second Back arrived while this one was
                                    // finishing, so finish it now.
                                    suppressNextTransition = target
                                    nav.back()
                                    if (generation == predictiveGeneration) {
                                        predictiveTarget = null
                                        predictiveDirection = 1f
                                        predictiveProgress = 0f
                                        predictiveDismiss = 0f
                                    }
                                    throw e
                                }
                                // The user let go before committing: settle the
                                // current page back and stay on this route.
                                withContext(NonCancellable) {
                                    animate(
                                        initialValue = predictiveProgress,
                                        targetValue = 0f,
                                        animationSpec = Motion.settle()
                                    ) { value, _ ->
                                        if (generation == predictiveGeneration) {
                                            predictiveProgress = value
                                        }
                                    }
                                }
                                if (generation == predictiveGeneration) {
                                    predictiveTarget = null
                                    predictiveDirection = 1f
                                    predictiveProgress = 0f
                                    predictiveDismiss = 0f
                                }
                                throw e
                            }
                        }
                        // Fallback for the Home root (double-back exit guard) and
                        // the player, whose own back handler owns its sheets and
                        // lock state. Non-Home tabs and overlays use predictive
                        // back above.
                        BackHandler(enabled = !predictiveEnabled) {
                            if (!nav.back()) {
                                if (isTv && !railFocused &&
                                    runCatching { railFocus.requestFocus() }.isSuccess
                                ) {
                                    return@BackHandler
                                }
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
                        // Moving anywhere disarms the exit guard, so a stray
                        // first back cannot be finished off much later.
                        LaunchedEffect(nav.current) {
                            exitArmedAt = 0L
                            if (suppressNextTransition == nav.current) {
                                suppressNextTransition = null
                            }
                            // Only the items composed with the returning page may
                            // take focus back; a later scroll must not.
                            if (TvFocusMemory.returning) {
                                delay(1_500)
                                TvFocusMemory.returning = false
                            }
                        }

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
                                    lastConfig ?: configuration
                                )
                            }
                        }

                        val pendingDeepLink = deepLink.value
                        LaunchedEffect(pendingDeepLink, nav) {
                            val uri = pendingDeepLink ?: return@LaunchedEffect
                            deepLink.value = null
                            // Launcher shortcuts and share links both arrive here:
                            // the host picks a tab, otherwise it is a detail link.
                            when (uri.host?.lowercase()) {
                                "search" -> nav.selectTab(BitTab.Search)
                                "library" -> {
                                    LibraryTabRequest.request(1)
                                    nav.selectTab(BitTab.Library)
                                }
                                "continue" -> {
                                    LibraryTabRequest.request(0)
                                    nav.selectTab(BitTab.Library)
                                }
                                // The download notification.
                                "downloads" -> {
                                    LibraryTabRequest.request(2)
                                    nav.selectTab(BitTab.Library)
                                }
                                "detail" -> {
                                    val api = uri.getQueryParameter("api")
                                    val url = uri.getQueryParameter("url")
                                    // Stremio titles use stremio:// or JSON ids, so
                                    // only schemes that reach into the device are refused.
                                    val validUrl = !url.isNullOrBlank() &&
                                        listOf("file:", "content:", "javascript:")
                                            .none { url.startsWith(it, ignoreCase = true) }
                                    if (!api.isNullOrBlank() && validUrl) {
                                        nav.push(Route.LiveDetail(api, url!!))
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Ink)
                        ) {
                            val routeTransition = updateTransition(
                                targetState = nav.current,
                                label = "route"
                            )
                            // A popped page starts fresh next time instead of
                            // restoring where it was. Its state can only be dropped
                            // once it has left the composition, after the transition.
                            LaunchedEffect(nav.overlayKeys) {
                                val now = nav.overlayKeys
                                val popped = openKeys.filterNot { it in now }
                                if (popped.isEmpty()) {
                                    openKeys = now
                                    return@LaunchedEffect
                                }
                                snapshotFlow {
                                    routeTransition.currentState == routeTransition.targetState &&
                                        routeTransition.currentState == nav.current
                                }.first { it }
                                repeat(2) { withFrameNanos { } }
                                popped.forEach(destinationState::removeState)
                                openKeys = now
                            }
                            // While a page is still sliding it stays composed, and
                            // a preview of it would reuse its saved-state key and
                            // crash, so the preview waits for the page to settle.
                            val predictiveRoute = predictiveTarget?.takeIf {
                                routeTransition.currentState == routeTransition.targetState
                            }
                            if (predictiveRoute != null) {
                                // The destination is composed behind the current
                                // page only while a back gesture is in flight.
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(
                                            if (window.isLandscape &&
                                                predictiveRoute.isTabRoot
                                            ) {
                                                Modifier.padding(
                                                    start = window.navRailWidth + 12.dp
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .graphicsLayer {
                                            val p = (predictiveProgress +
                                                predictiveDismiss).coerceIn(0f, 1f)
                                            val s = 0.94f + 0.06f * p
                                            scaleX = s
                                            scaleY = s
                                            alpha = 0.82f + 0.18f * p
                                        }
                                        .clipToBounds()
                                        .background(Ink)
                                        .then(
                                            if (nav.hasOverlay &&
                                                predictiveRoute.isTabRoot &&
                                                glassEnabled
                                            ) {
                                                Modifier.appBackdrop(appBackdrop)
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    RouteDestination(
                                        route = predictiveRoute,
                                        nav = nav,
                                        destinationState = destinationState,
                                        inPip = pipMode.value,
                                        onReplayOnboarding = {
                                            onboarding = true
                                        }
                                    )
                                }
                            }
                            routeTransition.AnimatedContent(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(if (nav.hasOverlay) 2f else 1f)
                                    .graphicsLayer {
                                        if (predictiveTarget != null) {
                                            val p = predictiveProgress.coerceIn(0f, 1f)
                                            val d = predictiveDismiss.coerceIn(0f, 1f)
                                            translationX = size.width * (
                                                PREDICTIVE_BACK_TRAVEL * p +
                                                    PREDICTIVE_BACK_DISMISS_TRAVEL * d
                                                ) * predictiveDirection
                                            val s = 1f -
                                                PREDICTIVE_BACK_SCALE * p -
                                                PREDICTIVE_BACK_DISMISS_SCALE * d
                                            scaleX = s
                                            scaleY = s
                                            alpha = 1f - d
                                            val corner = PREDICTIVE_BACK_CORNER * p
                                            shape = RoundedCornerShape(corner)
                                            clip = p > 0.001f || d > 0.001f
                                            shadowElevation =
                                                PREDICTIVE_BACK_SHADOW.toPx() * p
                                        } else {
                                            translationX = 0f
                                            scaleX = 1f
                                            scaleY = 1f
                                            alpha = 1f
                                            shape = RectangleShape
                                            clip = false
                                            shadowElevation = 0f
                                        }
                                    }
                                    .then(
                                        if (navAutoHide && !isTv) Modifier.nestedScroll(navFold)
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
                                    if (suppressNextTransition == targetState) {
                                        EnterTransition.None togetherWith ExitTransition.None
                                    } else if (isTv) {
                                        // TV skips the sliding page travel so heavy
                                        // pages are not drawn twice while moving.
                                        fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                                    } else if (initialState.isTabRoot && targetState.isTabRoot) {
                                        Motion.tabEnter(navDirection >= 0) togetherWith Motion.tabExit()
                                    } else {
                                        Motion.pageEnter(navDirection >= 0) togetherWith
                                            Motion.pageExit(navDirection >= 0)
                                    }
                                }
                            ) { route ->
                                // Landscape and TV keep tab pages clear of the
                                // rail. Per page, so a leaving page does not jump
                                // when the next one covers the rail.
                                val inset = when {
                                    !route.isTabRoot -> 0.dp
                                    isTv -> TvRailWidth
                                    window.isLandscape -> window.navRailWidth + 12.dp
                                    else -> 0.dp
                                }
                                Box(Modifier.fillMaxSize().padding(start = inset)) {
                                    RouteDestination(
                                        route = route,
                                        nav = nav,
                                        destinationState = destinationState,
                                        inPip = pipMode.value,
                                        onReplayOnboarding = {
                                            onboarding = true
                                        }
                                    )
                                }
                            }

                            if (isTv && !nav.hasOverlay && nav.current !is Route.Play) {
                                TvNavigationRail(
                                    active = nav.tab,
                                    homeLabel = s.navHome,
                                    searchLabel = s.navSearch,
                                    libraryLabel = s.navLibrary,
                                    sourcesLabel = s.extra2.navExtensions,
                                    settingsLabel = s.navSettings,
                                    onSelect = { nav.selectTab(it) },
                                    modifier = Modifier
                                        .zIndex(3f)
                                        .align(Alignment.CenterStart),
                                    current = railFocus,
                                    onFocusChange = { railFocused = it }
                                )
                            }

                            if (!isTv) {
                                // Fades back after a page closes instead of
                                // popping in over it.
                                AnimatedVisibility(
                                    visible = !nav.hasOverlay ||
                                        predictiveRoute?.isTabRoot == true,
                                    enter = fadeIn(tween(Motion.Standard)),
                                    exit = ExitTransition.None,
                                    modifier = Modifier
                                        .zIndex(if (nav.hasOverlay) 1f else 3f)
                                        .align(
                                            if (window.isLandscape) Alignment.CenterStart
                                            else Alignment.BottomCenter
                                        )
                                ) {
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
                                            .graphicsLayer {
                                                if (window.isLandscape) {
                                                    // The rail is on the right in
                                                    // right-to-left layouts.
                                                    translationX = -foldFraction * foldDistancePx * railSide
                                                } else {
                                                    translationY = foldFraction * foldDistancePx
                                                }
                                                alpha = 1f - foldFraction
                                            }
                                            // Keep the rail clear of a landscape
                                            // camera cutout on the left edge.
                                            .windowInsetsPadding(
                                                WindowInsets.displayCutout.union(WindowInsets.navigationBars)
                                                    .only(WindowInsetsSides.Horizontal)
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
                            }
                            // Transient feedback, the one place it is drawn for every
                            // screen. Kept off the player, which owns the whole screen.
                            if (nav.current !is Route.Play) {
                                NoticeHost(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        // Pages draw at zIndex 1 or 2 on an opaque
                                        // background, so this has to sit above them.
                                        .zIndex(4f)
                                        .navigationBarsPadding()
                                        .padding(
                                            bottom = if (nav.hasOverlay) 28.dp
                                            else if (window.isLandscape) 24.dp
                                            else if (navCompact) 76.dp
                                            else 96.dp
                                        )
                                        .widthIn(max = 520.dp)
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
        // Closing the window stops the activity instead of bringing it back;
        // without a pause the audio kept playing with nothing on screen.
        if (!isInPictureInPictureMode && lifecycle.currentState == Lifecycle.State.CREATED) {
            PipActions.onLeave?.invoke()
        }
    }

    override fun onStop() {
        super.onStop()
        // TV has no picture in picture or screen-off listening: Home means stop.
        if (TvMode.isTv(this)) PipActions.onLeave?.invoke()
    }

    override fun onResume() {
        super.onResume()
        // Let the update host probe for a newer build on every app open.
        UpdateBus.onForeground()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val uri = intent.data?.takeIf { it.scheme == DEEP_LINK_SCHEME } ?: return
        handledLink = uri.toString()
        deepLink.value = uri
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_HANDLED_LINK, handledLink)
    }

    override fun onDestroy() {
        if (CommonActivity.activity === this) CommonActivity.activity = null
        super.onDestroy()
    }
}

private const val DEEP_LINK_SCHEME = "bitstream"
private const val KEY_HANDLED_LINK = "handled_deep_link"

/** Predictive back geometry, all scaled by gesture progress. */
private const val PREDICTIVE_BACK_TRAVEL = 0.32f
private const val PREDICTIVE_BACK_DISMISS_TRAVEL = 0.20f
private const val PREDICTIVE_BACK_SCALE = 0.08f
private const val PREDICTIVE_BACK_DISMISS_SCALE = 0.04f
private val PREDICTIVE_BACK_CORNER = 24.dp
private val PREDICTIVE_BACK_SHADOW = 18.dp

/**
 * One route's UI, reusable for the current page and for the page revealed behind
 * a predictive back gesture. The saveable state provider restores scroll and
 * rememberSaveable state for both without sharing a live instance.
 */
@Composable
private fun RouteDestination(
    route: Route,
    nav: AppNavigator,
    destinationState: SaveableStateHolder,
    inPip: Boolean,
    onReplayOnboarding: () -> Unit
) {
    destinationState.SaveableStateProvider(route.saveKey) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                // A landscape phone can put the camera cutout on the left, under the rail.
                // Pages keep clear of it, but the player owns the whole frame edge to edge.
                .then(
                    if (route is Route.Play) Modifier
                    else Modifier
                        // A landscape 3-button bar sits at a side, like a cutout.
                        .windowInsetsPadding(
                            WindowInsets.displayCutout.union(WindowInsets.navigationBars)
                                .only(WindowInsetsSides.Horizontal)
                        )
                        .imePadding()
                )
        ) {
            when (route) {
            Route.Home -> HomeScreen(
                onOpenLive = { api, url -> nav.push(Route.LiveDetail(api, url)) },
                onOpenSearch = {
                    SearchRequest.requestFocus()
                    nav.selectTab(BitTab.Search)
                },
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
                onOpenLive = { api, url -> nav.push(Route.LiveDetail(api, url)) },
                onOpenSources = { nav.selectTab(BitTab.Sources) }
            )

            Route.Library -> LibraryScreen(
                onResumePlay = { request -> nav.push(request.toRoute()) },
                onOpenLive = { api, url -> nav.push(Route.LiveDetail(api, url)) }
            )

            Route.Settings -> SettingsScreen(
                onOpenProviders = { nav.push(Route.SourcesPage) },
                onOpenStremioAddons = { nav.push(Route.StremioAddons) },
                onOpenPlayerSettings = { nav.push(Route.PlayerSettings) },
                onOpenSmoothMotion = { nav.push(Route.SmoothMotion) },
                onOpenSubtitleSettings = { nav.push(Route.SubtitleSettings) },
                onOpenOnlineSubtitles = { nav.push(Route.OnlineSubtitles) },
                onOpenTmdbSettings = { nav.push(Route.Tmdb) },
                onOpenLanguage = { nav.push(Route.Language) },
                onOpenNetwork = { nav.push(Route.Network) },
                onOpenConnections = { nav.push(Route.Connections) },
                onOpenInterface = { nav.push(Route.Interface) },
                onOpenBackup = { nav.push(Route.Backup) },
                onOpenStorage = { nav.push(Route.Storage) },
                onOpenAbout = { nav.push(Route.About) },
                onOpenLogs = { nav.push(Route.Logs) },
                onOpenBugReport = { nav.push(Route.BugReport) }
            )

            Route.Providers -> ProvidersScreen(onBack = { nav.back() }, showBack = false)
            Route.SourcesPage -> ProvidersScreen(onBack = { nav.back() })
            Route.StremioAddons -> StremioAddonsScreen(onBack = { nav.back() })
            Route.PlayerSettings -> PlayerSettingsScreen(onBack = { nav.back() })
            Route.SmoothMotion -> SmoothMotionSettingsScreen(onBack = { nav.back() })
            Route.SubtitleSettings -> SubtitleSettingsScreen(onBack = { nav.back() })
            Route.OnlineSubtitles -> OnlineSubtitlesScreen(onBack = { nav.back() })
            Route.Connections -> ConnectionsScreen(onBack = { nav.back() })
            Route.Language -> LanguageScreen(onBack = { nav.back() })
            Route.Network -> NetworkSettingsScreen(onBack = { nav.back() })
            Route.Tmdb -> TmdbSettingsScreen(onBack = { nav.back() })
            Route.Interface -> InterfaceSettingsScreen(onBack = { nav.back() })
            Route.Backup -> BackupScreen(onBack = { nav.back() })
            Route.Storage -> StorageScreen(
                onBack = { nav.back() },
                onOpenDownloads = {
                    LibraryTabRequest.request(2)
                    nav.selectTab(BitTab.Library)
                }
            )
            Route.About -> AboutScreen(
                onBack = { nav.back() },
                onReplayOnboarding = onReplayOnboarding
            )
            Route.Logs -> LogsScreen(onBack = { nav.back() })
            Route.BugReport -> BugReportScreen(onBack = { nav.back() })

            is Route.LiveDetail -> TvMinimalScroll { LiveDetailScreen(
                apiName = route.apiName,
                url = route.url,
                onBack = { nav.back() },
                onOpenDetail = { api, detailUrl ->
                    nav.push(Route.LiveDetail(api, detailUrl))
                },
                onSearch = { query ->
                    SearchRequest.request(query)
                    nav.push(Route.SearchPage(System.nanoTime()))
                },
                onOpenGenre = { name, isTv ->
                    GenreRequest.browse(name, isTv)
                    nav.push(Route.SearchPage(System.nanoTime()))
                },
                onPlay = { request -> nav.push(request.toRoute()) }
            ) }

            is Route.SearchPage -> SearchScreen(
                onOpenLive = { api, url -> nav.push(Route.LiveDetail(api, url)) },
                onBack = { nav.back() },
                onOpenSources = { nav.selectTab(BitTab.Sources) }
            )

            is Route.Category -> CategoryScreen(
                apiName = route.apiName,
                requestIndex = route.requestIndex,
                sourceName = route.sourceName,
                title = route.title,
                onBack = { nav.back() },
                onOpenLive = { api, url -> nav.push(Route.LiveDetail(api, url)) }
            )

            is Route.Play -> PlayerWindowHost {
                PlayerScreen(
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
                    inPip = inPip,
                    onBack = { nav.back() }
                )
            }
            }
        }
    }
}

/**
 * Gives the player window metrics of the actual player surface. MainActivity
 * deliberately freezes the app window state while the player owns the screen to
 * avoid flashing the landscape rail, so without this the player, its pickers and
 * the telemetry overlay all laid out against the pre-rotation portrait size.
 */
@Composable
private fun PlayerWindowHost(content: @Composable () -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val width = maxWidth.value.roundToInt().coerceAtLeast(1)
        val height = maxHeight.value.roundToInt().coerceAtLeast(1)
        val playerWindow = remember(width, height) { BitWindow.from(width, height) }
        CompositionLocalProvider(LocalBitWindow provides playerWindow) {
            content()
        }
    }
}

/**
 * Shows the optional support prompt once the user has some history, and only
 * while a tab root is visible. The dialog is a separate window so it never
 * competes with the navigation transition or a player overlay.
 */
@Composable
private fun SupportPromptHost(nav: AppNavigator) {
    if (LocalIsTv.current) return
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
                openLink(context, AppInfo.DONATION_URL)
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