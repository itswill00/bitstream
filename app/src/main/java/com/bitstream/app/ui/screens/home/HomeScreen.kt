package com.bitstream.app.ui.screens.home

import kotlin.random.Random
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.core.graphics.drawable.toBitmap
import coil3.compose.AsyncImage
import com.lagradost.cloudstream3.LoadResponse
import com.bitstream.app.ui.components.GhostButton
import com.bitstream.app.ui.components.openLink
import com.bitstream.app.R
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.data.AppInfo
import com.bitstream.app.data.PlayRequest
import com.bitstream.app.data.SettingsPrefs
import com.bitstream.app.data.StreamingApps
import com.bitstream.app.data.WatchEntry
import com.bitstream.app.data.WatchStore
import com.bitstream.app.data.WatchlistEntry
import com.bitstream.app.data.WatchlistStore
import com.bitstream.app.engine.Engine
import com.bitstream.app.engine.catchingCancellation
import com.bitstream.app.engine.HomeFeedCache
import com.bitstream.app.engine.HomeSection
import com.bitstream.app.engine.ALL_PROVIDERS
import com.bitstream.app.engine.LiveResult
import com.bitstream.app.engine.Performance
import com.bitstream.app.engine.ProviderPrefs
import com.bitstream.app.engine.homeProviders
import com.bitstream.app.engine.loadHomeFeed
import com.bitstream.app.engine.loadLive
import com.bitstream.app.ui.components.BitstreamMark
import com.bitstream.app.ui.components.EmptyState
import com.bitstream.app.ui.components.MediaActionSheet
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.ProviderPickerPill
import com.bitstream.app.ui.components.ProviderPickerSheet
import com.bitstream.app.ui.components.continueWatchingActions
import com.bitstream.app.ui.components.liveResultActions
import com.bitstream.app.ui.components.watchlistActions
import com.bitstream.app.ui.components.RemotePosterCard
import com.bitstream.app.ui.components.ResumePosterCard
import com.bitstream.app.ui.components.SearchGlyph
import com.bitstream.app.ui.components.SectionHeader
import com.bitstream.app.ui.components.typeLabel
import com.bitstream.app.ui.components.ShimmerHomeFeed
import com.bitstream.app.ui.components.TelegramPrompt
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitBlue
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.BitViolet
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.rememberPosterCardWidth
import com.bitstream.app.ui.theme.SmoothCornerShape
import com.bitstream.app.ui.tv.LocalIsTv
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

private sealed interface FeedState {
    data object Loading : FeedState
    data object Empty : FeedState
    data class Ready(val sections: List<HomeSection>) : FeedState
}

/** A poster on Home that a long-press can act on. */
private sealed interface HomePoster {
    data class Live(val item: LiveResult) : HomePoster
    data class Saved(val entry: WatchlistEntry) : HomePoster
    data class Continue(val entry: WatchEntry) : HomePoster
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenLive: (String, String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenGenres: () -> Unit,
    onOpenSources: () -> Unit,
    onResumePlay: (PlayRequest) -> Unit,
    onOpenCategory: (apiName: String, requestIndex: Int, sourceName: String, title: String) -> Unit,
    onSeeAllContinue: () -> Unit,
    onSeeAllList: () -> Unit
) {
    if (LocalIsTv.current) {
        TvHomeScreen(
            onOpenLive = onOpenLive,
            onOpenSearch = onOpenSearch,
            onOpenGenres = onOpenGenres,
            onOpenSources = onOpenSources,
            onResumePlay = onResumePlay,
            onOpenCategory = onOpenCategory,
            onSeeAllContinue = onSeeAllContinue,
            onSeeAllList = onSeeAllList
        )
        return
    }
    val engineState by Engine.state.collectAsState()
    val context = LocalContext.current
    val window = LocalBitWindow.current
    val s = LocalStrings.current
    var reload by remember { mutableIntStateOf(0) }
    // One-shot force flag; reload itself is never reset because it also drives the
    // produceState key.
    var forceRefresh by remember { mutableStateOf(false) }
    // Drives the pull-to-refresh spinner. Set when a pull starts, cleared once
    // the feed has been rebuilt.
    var refreshing by remember { mutableStateOf(false) }
    var selectedProvider by remember { mutableStateOf(InterfacePrefs.homeProvider(context)) }
    var providerSheet by remember { mutableStateOf(false) }
    var actionTarget by remember { mutableStateOf<HomePoster?>(null) }

    val revision = WatchStore.revision
    val interfaceRevision = InterfacePrefs.revision
    val continueEntries = remember(revision, interfaceRevision) {
        WatchStore.continueWatching(context)
    }
    val showContinue = remember(interfaceRevision) { InterfacePrefs.showContinueWatching(context) }

    val providerVersion = ProviderPrefs.version
    val providers = remember(providerVersion, engineState.providers) { homeProviders() }
    val pinnedProviders = remember(interfaceRevision, InterfacePrefs.pinRevision, providers) {
        InterfacePrefs.pinnedProviders(context).filter { it in providers }
    }
    // Drop a remembered provider that is no longer installed or enabled, but stay
    // put while the list is still empty during startup.
    LaunchedEffect(providers, engineState.syncing) {
        val selected = selectedProvider
        if (!engineState.syncing && providers.isNotEmpty() && selected != null &&
            selected !in providers
        ) {
            selectedProvider = null
            InterfacePrefs.setHomeProvider(context, null)
        }
        if (providers.isEmpty()) providerSheet = false
    }
    // Start from the in-memory feed when Home is re-entered, so a tab switch
    // does not flash the shimmer skeleton over the transition. The network
    // refresh below still runs and replaces it when it has something new.
    val feedKey = selectedProvider ?: ALL_PROVIDERS
    val feedStart = remember(feedKey) {
        HomeFeedCache.memory(feedKey)
            ?.takeIf { it.isNotEmpty() }
            ?.let { FeedState.Ready(it) }
            ?: FeedState.Loading
    }
    val feed by produceState<FeedState>(
        feedStart,
        engineState.providers,
        // Without this key, a sync that ends with zero providers left the state
        // at Loading forever and the retry button never appeared.
        engineState.syncing,
        reload,
        providerVersion,
        selectedProvider
    ) {
        if (engineState.providers <= 0) {
            value = if (engineState.syncing) FeedState.Loading else FeedState.Empty
            refreshing = false
            return@produceState
        }
        // Paint this provider's cache right away, and never keep the previous
        // provider's feed on screen after a switch. produceState retains its old
        // value across key changes, so reset it before the off-thread disk read.
        val key = selectedProvider ?: ALL_PROVIDERS
        val memory = HomeFeedCache.memory(key)?.takeIf { it.isNotEmpty() }
        value = if (memory != null) FeedState.Ready(memory) else FeedState.Loading
        val cached = memory ?: withContext(Dispatchers.IO) {
            HomeFeedCache.get(context, key)?.first
        }.orEmpty()
        if (memory == null && cached.isNotEmpty()) value = FeedState.Ready(cached)
        val force = forceRefresh
        if (force) forceRefresh = false
        val sections = catchingCancellation {
            // Refresh when the cache is older than the TTL or the user asked to
            // reload. The featured carousel is shuffled on every entry regardless,
            // so Home still looks different each visit without hammering every
            // provider on each tab switch.
            loadHomeFeed(context, provider = selectedProvider, force = force)
        }.getOrDefault(emptyList())
        // A failed refresh must not wipe what is already on screen: keep the last
        // good cache instead of collapsing Home to its empty state.
        value = when {
            sections.isNotEmpty() -> FeedState.Ready(sections)
            cached.isNotEmpty() -> FeedState.Ready(cached)
            else -> FeedState.Empty
        }
        refreshing = false
    }

    Column(modifier = Modifier.fillMaxSize().background(Ink)) {
        val readySections = (feed as? FeedState.Ready)?.sections
        TopBar(
            onOpenSearch = onOpenSearch,
            onOpenGenres = onOpenGenres,
            onRandom = {
                val pool = readySections?.flatMap { it.items }.orEmpty()
                pool.randomOrNull()?.let { onOpenLive(it.apiName, it.url) }
            },
            randomEnabled = !readySections.isNullOrEmpty(),
            providerLabel = if (providers.isNotEmpty()) selectedProvider ?: s.all else null,
            onOpenProviders = { providerSheet = true }
        )
        // Streaming app shortcuts are useful even before any provider is set up,
        // but they live inside the feed items so they scroll away with the rest.
        val showStreamingApps = remember(interfaceRevision) {
            InterfacePrefs.showStreamingApps(context)
        }
        val appLifecycleOwner = LocalLifecycleOwner.current
        var installedApps by remember { mutableStateOf(StreamingApps.installed(context)) }
        DisposableEffect(appLifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    installedApps = StreamingApps.installed(context)
                }
            }
            appLifecycleOwner.lifecycle.addObserver(observer)
            onDispose { appLifecycleOwner.lifecycle.removeObserver(observer) }
        }
        fun pickProvider(provider: String?) {
            selectedProvider = provider
            InterfacePrefs.setHomeProvider(context, provider)
        }

        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                refreshing = true
                forceRefresh = true
                reload++
            },
            modifier = Modifier.weight(1f)
        ) {
            when (val state = feed) {
                FeedState.Loading -> ShimmerHomeFeed()
                FeedState.Empty -> if (continueEntries.isEmpty() || !showContinue) {
                    EmptyFeed(
                        hasSources = providers.isNotEmpty(),
                        // Nothing installed at all, as on a first run offline.
                        noneInstalled = engineState.providers == 0,
                        onOpenSources = onOpenSources,
                        onRetry = {
                            if (engineState.providers == 0) Engine.resync(context)
                            forceRefresh = true
                            reload++
                        },
                        pinnedProviders = pinnedProviders,
                        installedApps = installedApps,
                        showStreamingApps = showStreamingApps,
                        selectedProvider = selectedProvider,
                        onPickProvider = ::pickProvider
                    )
                } else {
                    FeedContent(
                        emptyList(),
                        continueEntries,
                        onOpenLive,
                        onResumePlay,
                        onOpenCategory,
                        onSeeAllContinue,
                        onSeeAllList,
                        onLongPress = { actionTarget = it },
                        // The feed failed: say so below Continue watching.
                        onRetryFeed = {
                            if (engineState.providers == 0) Engine.resync(context)
                            forceRefresh = true
                            reload++
                        },
                        pinnedProviders = pinnedProviders,
                        installedApps = installedApps,
                        showStreamingApps = showStreamingApps,
                        selectedProvider = selectedProvider,
                        onPickProvider = ::pickProvider
                    )
                }
                is FeedState.Ready -> FeedContent(
                    state.sections,
                    continueEntries,
                    onOpenLive,
                    onResumePlay,
                    onOpenCategory,
                    onSeeAllContinue,
                    onSeeAllList,
                    onLongPress = { actionTarget = it },
                    pinnedProviders = pinnedProviders,
                    installedApps = installedApps,
                    showStreamingApps = showStreamingApps,
                    selectedProvider = selectedProvider,
                    onPickProvider = ::pickProvider
                )
            }
        }
    }

    if (providerSheet) {
        ProviderPickerSheet(
            title = s.extra4.homeSource,
            providers = providers,
            selected = selectedProvider,
            allLabel = s.extra3.allProviders,
            pinned = pinnedProviders.toSet(),
            onTogglePin = { name -> InterfacePrefs.togglePinnedProvider(context, name) },
            onSelect = { provider ->
                providerSheet = false
                selectedProvider = provider
                InterfacePrefs.setHomeProvider(context, provider)
            },
            onDismiss = { providerSheet = false }
        )
    }

    actionTarget?.let { target ->
        val title: String
        val subtitle: String?
        val actions = when (target) {
            is HomePoster.Live -> {
                title = target.item.name
                subtitle = target.item.apiName
                liveResultActions(target.item)
            }
            is HomePoster.Saved -> {
                title = target.entry.title
                subtitle = target.entry.apiName.orEmpty()
                watchlistActions(target.entry)
            }
            is HomePoster.Continue -> {
                title = target.entry.title
                subtitle = target.entry.apiName.orEmpty()
                continueWatchingActions(target.entry)
            }
        }
        MediaActionSheet(
            title = title,
            subtitle = subtitle,
            actions = actions,
            onDismiss = { actionTarget = null }
        )
    }
}

@Composable
private fun StreamingAppsRow(
    apps: List<com.bitstream.app.data.StreamingApp>,
    context: android.content.Context,
    topPadding: Dp = 14.dp
) {
    val s = LocalStrings.current
    val window = LocalBitWindow.current
    Column(modifier = Modifier.padding(top = topPadding)) {
        SectionHeader(
            title = s.extra4.streamingAppsTitle,
            modifier = Modifier.padding(horizontal = window.pagePadding)
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = window.pagePadding),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(apps, key = { _, app -> app.packageName }) { _, app ->
                StreamingAppTile(context, app)
            }
        }
    }
}

@Composable
private fun StreamingAppTile(context: android.content.Context, app: com.bitstream.app.data.StreamingApp) {
    val icon = remember(app.packageName) {
        runCatching {
            context.packageManager.getApplicationIcon(app.packageName)
                .toBitmap(96, 96)
                .asImageBitmap()
        }.getOrNull()
    }
    Pressable(
        onClick = {
            val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
            if (intent != null) {
                runCatching { context.startActivity(intent) }
            }
        },
        modifier = Modifier.width(76.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(SmoothCornerShape(15.dp))
                    .background(InkSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (icon != null) {
                    androidx.compose.foundation.Image(
                        bitmap = icon,
                        contentDescription = app.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = app.label.firstOrNull()?.uppercase() ?: "?",
                        color = CloudMuted,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = app.label,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PinnedProviderChipsRow(
    pinnedProviders: List<String>,
    selectedProvider: String?,
    onPickProvider: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PinnedProviderChip(s.all, selectedProvider == null) { onPickProvider(null) }
        pinnedProviders.forEach { name ->
            PinnedProviderChip(name, selectedProvider == name) { onPickProvider(name) }
        }
    }
}

@Composable
private fun PinnedProviderChip(label: String, active: Boolean, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (active) BitCyan else InkSurfaceVariant)
                .padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(
                text = label,
                color = if (active) Ink else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TopBar(
    onOpenSearch: () -> Unit,
    onOpenGenres: () -> Unit,
    onRandom: () -> Unit,
    randomEnabled: Boolean,
    providerLabel: String?,
    onOpenProviders: () -> Unit
) {
    val s = LocalStrings.current
    val window = LocalBitWindow.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                horizontal = window.pagePadding,
                vertical = if (window.isCompactLandscape) 8.dp else 12.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BitstreamMark(size = 34.dp)
        Spacer(Modifier.width(12.dp))
        if (providerLabel != null) {
            Box(modifier = Modifier.weight(1f)) {
                ProviderPickerPill(
                    label = providerLabel,
                    onClick = onOpenProviders,
                    contentDescription = "${s.extra4.homeSource}: $providerLabel"
                )
            }
        } else {
            Text(
                text = s.appName,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        if (randomEnabled) {
            // CloudStream's random button: open one item from the current feed.
            Pressable(
                onClick = onRandom,
                modifier = Modifier.semantics { contentDescription = s.extra.randomPick }
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(50))
                        .background(InkSurfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_shuffle),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
        }
        Pressable(
            onClick = onOpenGenres,
            modifier = Modifier.semantics { contentDescription = s.extra3.genresEntry }
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(50))
                    .background(InkSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_set_genre),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Pressable(
            onClick = onOpenSearch,
            modifier = Modifier.semantics { contentDescription = s.searchTitle }
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(50))
                    .background(InkSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                SearchGlyph(size = 20.dp, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun FeedContent(
    sections: List<HomeSection>,
    continueEntries: List<WatchEntry>,
    onOpenLive: (String, String) -> Unit,
    onResumePlay: (PlayRequest) -> Unit,
    onOpenCategory: (apiName: String, requestIndex: Int, sourceName: String, title: String) -> Unit,
    onSeeAllContinue: () -> Unit,
    onSeeAllList: () -> Unit,
    onLongPress: (HomePoster) -> Unit,
    onRetryFeed: (() -> Unit)? = null,
    pinnedProviders: List<String> = emptyList(),
    installedApps: List<com.bitstream.app.data.StreamingApp> = emptyList(),
    showStreamingApps: Boolean = true,
    selectedProvider: String? = null,
    onPickProvider: (String?) -> Unit = {}
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current
    val sectionGap = if (window.isCompactLandscape) 14.dp else 22.dp
    val rowGap = if (window.isCompactLandscape) 8.dp else 12.dp
    val posterSpacing = if (window.isCompactLandscape) 10.dp else 14.dp
    val interfaceRevision = InterfacePrefs.revision
    val showContinue = remember(interfaceRevision) { InterfacePrefs.showContinueWatching(context) }
    val showMyList = remember(interfaceRevision) { InterfacePrefs.showMyList(context) }
    // Poster rows need an explicit width; the setting used to reach only the grids.
    val posterWidth = rememberPosterCardWidth()
    // One-time invitation to the Telegram community. Dismissing it is persisted.
    var showTelegram by remember { mutableStateOf(!SettingsPrefs.telegramPromptSeen(context)) }

    fun openCommunity(url: String) {
        openLink(context, url)
        SettingsPrefs.setTelegramPromptSeen(context, true)
        showTelegram = false
    }
    val listRevision = WatchlistStore.revision
    val nsfwRevision = InterfacePrefs.revision
    val nsfwAllowed = remember(nsfwRevision) { com.bitstream.app.engine.nsfwContentAllowed() }
    val savedEntries = remember(listRevision, nsfwRevision) {
        WatchlistStore.all(context)
            .filter {
                nsfwAllowed || !com.bitstream.app.engine.isNsfwContent(it.apiName, it.type)
            }
            .take(20)
    }
    // Saved, so returning from a title does not reshuffle the carousel.
    val shuffleSeed = rememberSaveable { Random.nextInt() }
    val featured = remember(sections) {
        sections.flatMap { it.items }
            .distinctBy { it.apiName + "|" + it.url }
            // Shuffle so the carousel is not always the same handful of posters,
            // and keep a larger pool to page through (CloudStream shuffles too).
            .shuffled(Random(shuffleSeed))
            .take(12)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = window.bottomPadding)
    ) {
        if (pinnedProviders.isNotEmpty()) {
            item(key = "pinned-chips") {
                PinnedProviderChipsRow(
                    pinnedProviders = pinnedProviders,
                    selectedProvider = selectedProvider,
                    onPickProvider = onPickProvider,
                    modifier = Modifier.padding(
                        start = window.pagePadding,
                        end = window.pagePadding,
                        top = sectionGap,
                        bottom = 4.dp
                    )
                )
            }
        }
        if (showStreamingApps && installedApps.isNotEmpty()) {
            item(key = "streaming-apps") {
                StreamingAppsRow(
                    apps = installedApps,
                    context = context,
                    topPadding = sectionGap
                )
            }
        }

        if (featured.isNotEmpty()) {
            item(key = "hero") { HomeHero(featured, onOpenLive) }
        }

        if (showTelegram) {
            item(key = "telegram") {
                TelegramPrompt(
                    onChannel = { openCommunity(AppInfo.TELEGRAM_CHANNEL_URL) },
                    onSupport = { openCommunity(AppInfo.TELEGRAM_SUPPORT_URL) },
                    onDismiss = {
                        SettingsPrefs.setTelegramPromptSeen(context, true)
                        showTelegram = false
                    },
                    modifier = Modifier.padding(
                        horizontal = window.pagePadding,
                        vertical = if (window.isCompactLandscape) 8.dp else 14.dp
                    )
                )
            }
        }

        if (showContinue && continueEntries.isNotEmpty()) {
            item(key = "continue-header") {
                SectionHeader(
                    title = s.homeContinue,
                    action = s.seeAll,
                    onAction = onSeeAllContinue,
                    modifier = Modifier
                        .padding(start = window.pagePadding, end = window.pagePadding, top = sectionGap)
                        .fillMaxWidth()
                )
            }
            item(key = "continue-row") {
                LazyRow(
                    modifier = Modifier.padding(top = rowGap, bottom = 4.dp),
                    contentPadding = PaddingValues(horizontal = window.pagePadding),
                    horizontalArrangement = Arrangement.spacedBy(posterSpacing)
                ) {
                    itemsIndexed(continueEntries, key = { _, entry -> entry.key }) { i, entry ->
                        val extra = s.extra
                        val episode = if (entry.season != null && entry.episode != null) {
                            extra.episodeLabel(entry.season, entry.episode)
                        } else {
                            null
                        }
                        val hasDuration = entry.durationMs > 0
                        Pressable(
                            onClick = {
                                val api = entry.apiName
                                val detail = entry.detailUrl
                                // Legacy/partial entries can't list sources: reopen the
                                // detail page so links and subtitles resolve fresh.
                                if (entry.resolveData.isNullOrBlank() &&
                                    !api.isNullOrBlank() && !detail.isNullOrBlank()
                                ) {
                                    onOpenLive(api, detail)
                                } else {
                                    onResumePlay(entry.toPlayRequest())
                                }
                            },
                            onLongClick = { onLongPress(HomePoster.Continue(entry)) }
                        ) {
                            ResumePosterCard(
                                title = entry.title,
                                // CloudStream keeps the episode on the poster,
                                // above the title, instead of adding a second
                                // text row below it. Movies carry no extra line.
                                episode = episode?.takeIf { it.isNotBlank() },
                                posterUrl = entry.posterUrl,
                                index = i,
                                width = posterWidth,
                                progress = entry.progress.takeIf { hasDuration }
                            )
                        }
                    }
                }
            }
        }

        if (showMyList && savedEntries.isNotEmpty()) {
            item(key = "list-header") {
                SectionHeader(
                    title = s.libraryList,
                    action = s.seeAll,
                    onAction = onSeeAllList,
                    modifier = Modifier
                        .padding(start = window.pagePadding, end = window.pagePadding, top = sectionGap)
                        .fillMaxWidth()
                )
            }
            item(key = "list-row") {
                LazyRow(
                    modifier = Modifier.padding(top = rowGap, bottom = 4.dp),
                    contentPadding = PaddingValues(horizontal = window.pagePadding),
                    horizontalArrangement = Arrangement.spacedBy(posterSpacing)
                ) {
                    itemsIndexed(savedEntries, key = { _, entry -> entry.key }) { index, entry ->
                        Pressable(
                            onClick = { entry.apiName?.let { onOpenLive(it, entry.url) } },
                            onLongClick = { onLongPress(HomePoster.Saved(entry)) }
                        ) {
                            RemotePosterCard(
                                title = entry.title,
                                subtitle = entry.apiName.orEmpty(),
                                posterUrl = entry.posterUrl,
                                index = index,
                                width = posterWidth
                            )
                        }
                    }
                }
            }
        }

        sections.forEachIndexed { sectionIndex, section ->
            item(key = "section-header:$sectionIndex") {
                val canExpand = section.requestIndex >= 0 && section.provider.isNotBlank()
                SectionHeader(
                    title = section.name,
                    action = if (canExpand) s.seeAll else null,
                    onAction = if (canExpand) {
                        {
                            onOpenCategory(
                                section.provider,
                                section.requestIndex,
                                section.sourceName,
                                // The provider is shown beside it already.
                                section.sourceName.ifBlank { section.name }
                            )
                        }
                    } else null,
                    modifier = Modifier
                        .padding(start = window.pagePadding, end = window.pagePadding, top = sectionGap)
                        .fillMaxWidth()
                )
            }
            item(key = "section-row:${section.provider}:${section.name}:$sectionIndex") {
                LazyRow(
                    modifier = Modifier.padding(top = rowGap, bottom = 4.dp),
                    contentPadding = PaddingValues(horizontal = window.pagePadding),
                    horizontalArrangement = Arrangement.spacedBy(posterSpacing)
                ) {
                    itemsIndexed(
                        section.items,
                        key = { _, item -> "${item.apiName}|${item.url}" }
                    ) { i, item ->
                        Pressable(
                            onClick = { onOpenLive(item.apiName, item.url) },
                            onLongClick = { onLongPress(HomePoster.Live(item)) }
                        ) {
                            RemotePosterCard(
                                title = item.name,
                                subtitle = item.apiName,
                                posterUrl = item.posterUrl,
                                index = i,
                                width = if (section.horizontal) 200.dp else posterWidth,
                                rating = item.rating,
                                aspectRatio = if (section.horizontal) 16f / 9f else 2f / 3f
                            )
                        }
                    }
                }
            }
        }
        if (sections.isEmpty() && onRetryFeed != null) {
            item(key = "feed-failed") {
                EmptyState(
                    message = s.emptyHome,
                    action = s.retry,
                    onAction = onRetryFeed,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp)
                )
            }
        }
    }
}

/** Banner details already loaded this session, so art does not flicker back. */
private object HeroDetails {
    private val entries = object : LinkedHashMap<String, LoadResponse>(24, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, LoadResponse>) = size > 24
    }

    @Synchronized
    fun get(key: String): LoadResponse? = entries[key]

    @Synchronized
    fun put(key: String, value: LoadResponse) {
        entries[key] = value
    }
}

/** Auto-advancing featured carousel: the "hero" at the top of Home. */
@Composable
private fun HomeHero(items: List<LiveResult>, onOpenLive: (String, String) -> Unit) {
    val s = LocalStrings.current
    val count = items.size
    // A very large virtual page count makes the carousel loop forever: swiping
    // past the last item wraps to the first and the auto-rotate keeps going. The
    // real item is looked up with a modulo, and the start sits near the middle so
    // there is room to swipe both ways.
    val initialPage = remember(count) {
        if (count > 1) Int.MAX_VALUE / 2 - (Int.MAX_VALUE / 2) % count else 0
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { Int.MAX_VALUE })
    val context = LocalContext.current
    val window = LocalBitWindow.current
    val pixelDensity = LocalDensity.current.density
    // Portrait can afford a tall cinematic banner. In landscape the same 500 dp
    // would fill the whole viewport, so scale it to the available height while
    // keeping a floor that still shows the artwork and the actions.
    val heroHeight = when {
        // The compact landscape hero is a banner, not a wall: the first row of
        // the feed has to be visible without scrolling past a portrait-sized
        // banner that happens to be wide.
        window.isCompactLandscape -> (window.height * 0.36f).coerceIn(128.dp, 200.dp)
        window.isLandscape -> (window.height * 0.58f).coerceIn(240.dp, 380.dp)
        // Keep the first poster row within reach on short portrait phones instead
        // of letting a fixed 500 dp banner fill most of the screen.
        else -> (window.height * 0.60f).coerceIn(360.dp, 500.dp)
    }
    val compact = window.isCompactLandscape
    val heroMirror = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val heroRevision = InterfacePrefs.revision
    val lowEnd = remember { Performance.isLowEndDevice(context) }
    val autoRotate = remember(heroRevision, lowEnd) {
        InterfacePrefs.heroAutoRotate(context) && !lowEnd
    }

    // The banner looks best with the detail art: search results only carry a
    // poster, which a wide banner would crop badly. Loading the detail (like
    // CloudStream's banner) also brings the logo and the tags.
    var details by remember(items) {
        mutableStateOf(
            items.mapNotNull { item ->
                val key = "${item.apiName}|${item.url}"
                HeroDetails.get(key)?.let { key to it }
            }.toMap()
        )
    }
    // Load the visible slide and its neighbours, then more as the user swipes,
    // instead of firing a detail request for every slide up front.
    LaunchedEffect(items, pagerState.currentPage) {
        val n = items.size
        if (n == 0) return@LaunchedEffect
        val wanted = listOf(
            pagerState.currentPage - 1,
            pagerState.currentPage,
            pagerState.currentPage + 1
        ).map { Math.floorMod(it, n) }.distinct()
        coroutineScope {
            wanted.map { i ->
                async {
                    val item = items[i]
                    // Key by provider too: two providers can expose the same URL,
                    // and a URL-only key showed one banner's art on the other.
                    val key = "${item.apiName}|${item.url}"
                    if (details.containsKey(key)) return@async
                    val res = runCatching { loadLive(item.apiName, item.url) }.getOrNull()
                    if (res != null) {
                        HeroDetails.put(key, res)
                        details = details + (key to res)
                    }
                }
            }.awaitAll()
        }
    }

    val current = items[Math.floorMod(pagerState.currentPage, count)]
    val listRevision = WatchlistStore.revision
    var saved by remember(current.url, listRevision) {
        mutableStateOf(WatchlistStore.contains(context, current.url))
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(count, autoRotate, lifecycleOwner) {
        if (autoRotate && count > 1) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    val pageBeforeWait = pagerState.currentPage
                    delay(6_500)
                    // A manual swipe during the wait changes the page; restart the
                    // whole interval instead of advancing straight after the user
                    // just chose a slide.
                    if (pagerState.isScrollInProgress || pagerState.currentPage != pageBeforeWait) {
                        continue
                    }
                    try {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    } catch (c: CancellationException) {
                        // A user drag cancels the animation. Only stop rotating when
                        // this coroutine itself was cancelled, not on a drag.
                        currentCoroutineContext().ensureActive()
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            contentPadding = PaddingValues(horizontal = window.pagePadding),
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight)
        ) { page ->
            // Depth: the focused card is full size and opaque, the neighbours
            // shrink and fade, so the row reads as layered. The pager reads live
            // inside graphicsLayer (draw phase), not in the page body, so swiping
            // does not recompose the slide and its two images every frame.
            val item = items[Math.floorMod(page, count)]
            val pageOffset = {
                (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
            }
            HeroSlide(
                item = item,
                details = details["${item.apiName}|${item.url}"],
                compact = compact,
                pageOffset = pageOffset,
                onOpen = { onOpenLive(item.apiName, item.url) },
                modifier = Modifier.graphicsLayer {
                    val signedOffset = pageOffset().coerceIn(-1f, 1f)
                    val depth = 1f - signedOffset.absoluteValue
                    // A shallow 3D coverflow: neighbours sit smaller, slightly
                    // dimmed and angled away, while the centre slide rests flat
                    // so logo artwork and genre chips stay crisp. The whole read
                    // happens in the draw phase, never in composition.
                    val scale = lerp(0.86f, 1f, depth)
                    scaleX = scale
                    scaleY = scale
                    // Mirrored with the pager in right-to-left layouts.
                    rotationY = signedOffset * 22f * heroMirror
                    cameraDistance = 16f * pixelDensity
                    alpha = lerp(0.58f, 1f, depth)
                }
            )
        }

        // Actions for the visible banner, fixed like CloudStream's holder so they
        // do not move while the banner swipes.
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (compact) 12.dp else 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Pressable(
                onClick = {
                    saved = WatchlistStore.toggle(
                        context,
                        WatchlistEntry(
                            key = current.url,
                            title = current.name,
                            url = current.url,
                            posterUrl = current.posterUrl,
                            apiName = current.apiName,
                            type = current.type,
                            addedAt = System.currentTimeMillis()
                        )
                    )
                },
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x33FFFFFF))
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(
                            if (saved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark
                        ),
                        contentDescription = if (saved) s.extra.removeFromList else s.addToList,
                        tint = if (saved) BitCyan else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Pressable(
                onClick = { onOpenLive(current.apiName, current.url) },
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 26.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_info),
                        contentDescription = null,
                        tint = Ink,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = s.extra.sectionDetails,
                        color = Ink,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroSlide(
    item: LiveResult,
    details: LoadResponse?,
    compact: Boolean,
    pageOffset: () -> Float,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val banner = details?.backgroundPosterUrl?.takeIf { it.isNotBlank() } ?: item.posterUrl
    val logo = details?.logoUrl?.takeIf { it.isNotBlank() }
    val tags = details?.tags?.filter { it.isNotBlank() }?.distinct()?.take(4).orEmpty()
    val pixelDensity = LocalDensity.current.density
    val topScrim = remember {
        Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent))
    }
    val bottomScrim = remember {
        Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6000000)))
    }

    val mirror = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(SmoothCornerShape(26.dp))
            .background(Ink)
            .border(1.dp, Color.White.copy(alpha = 0.10f), SmoothCornerShape(26.dp))
            .clickable(onClickLabel = LocalStrings.current.extra.sectionDetails, onClick = onOpen)
    ) {
        if (!banner.isNullOrBlank()) {
            AsyncImage(
                model = banner,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    // Parallax the artwork inside the card as the pager moves.
                    // The extra 14% scale leaves a 7% margin on every side, more
                    // than the 5.5% horizontal travel, so the card edge can never
                    // expose a transparent strip.
                    .graphicsLayer {
                        val signed = pageOffset().coerceIn(-1f, 1f)
                        scaleX = 1.14f
                        scaleY = 1.14f
                        translationX = -signed * size.width * 0.055f
                        translationY = -signed * size.height * 0.012f
                    }
            )
        }

        // CloudStream-style shadows: a short one at the top for the type chip and
        // a taller one at the bottom for the logo, title and genre chips.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 96.dp else 130.dp)
                .align(Alignment.TopCenter)
                .background(topScrim)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 180.dp else 280.dp)
                .align(Alignment.BottomCenter)
                .background(bottomScrim)
        )

        item.type?.takeIf { it.isNotBlank() }?.let { typeLabel(it) }?.let { label ->
            GlassChip(
                label,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
            )
        }

        // Centered block: the provider's logo when there is one (the title image
        // CloudStream shows), otherwise the title text, plus the genre chips.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                // Foreground depth layer: as the card turns away, the artwork
                // drifts one way while the logo, title and genre chips float
                // the other way with an extra Y turn, so the text never reads
                // as paint stuck flat onto the image.
                .graphicsLayer {
                    val signed = pageOffset().coerceIn(-1f, 1f)
                    val depth = 1f - signed.absoluteValue
                    translationX = signed * size.width * 0.045f
                    val fgScale = 0.97f + 0.03f * depth
                    scaleX = fgScale
                    scaleY = fgScale
                    rotationY = signed * 11f * mirror
                    cameraDistance = 14f * pixelDensity
                }
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = if (compact) 66.dp else 86.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (logo != null) {
                AsyncImage(
                    model = logo,
                    contentDescription = item.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .heightIn(max = if (compact) 34.dp else 64.dp)
                        .widthIn(max = 250.dp)
                )
            } else {
                Text(
                    text = item.name,
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (tags.isNotEmpty() && !compact) {
                Spacer(Modifier.height(9.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(
                        8.dp,
                        Alignment.CenterHorizontally
                    ),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0x2EFFFFFF))
                                .border(
                                    1.dp,
                                    Color.White.copy(alpha = 0.16f),
                                    RoundedCornerShape(50)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = tag,
                                color = Color.White.copy(alpha = 0.90f),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassChip(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x3DFFFFFF))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun EmptyFeed(
    hasSources: Boolean,
    noneInstalled: Boolean,
    onOpenSources: () -> Unit,
    onRetry: () -> Unit,
    pinnedProviders: List<String> = emptyList(),
    installedApps: List<com.bitstream.app.data.StreamingApp> = emptyList(),
    showStreamingApps: Boolean = true,
    selectedProvider: String? = null,
    onPickProvider: (String?) -> Unit = {}
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    // A LazyColumn keeps the empty state scrollable so pull-to-refresh receives
    // nested scroll events instead of being stuck on a static Box.
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        if (pinnedProviders.isNotEmpty()) {
            item(key = "pinned-chips") {
                PinnedProviderChipsRow(
                    pinnedProviders = pinnedProviders,
                    selectedProvider = selectedProvider,
                    onPickProvider = onPickProvider,
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = 4.dp
                    )
                )
            }
        }
        if (showStreamingApps && installedApps.isNotEmpty()) {
            item(key = "streaming-apps") {
                StreamingAppsRow(
                    apps = installedApps,
                    context = context,
                    topPadding = 14.dp
                )
            }
        }
        item {
            if (noneInstalled) {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 420.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    EmptyState(
                        message = s.extra4.noProvidersYet,
                        action = s.retry,
                        onAction = onRetry,
                        modifier = Modifier.fillMaxWidth()
                    )
                    // Extensions removed by hand stay removed, so Sources is the way back.
                    GhostButton(text = s.extra2.navExtensions, onClick = onOpenSources)
                }
            } else if (hasSources) {
                // Sources exist but nothing loaded: a failed refresh, so offer a retry.
                EmptyState(
                    message = s.emptyHome,
                    action = s.retry,
                    onAction = onRetry,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 420.dp)
                )
            } else {
                EmptyState(
                    message = s.extra3.emptyNoSources,
                    action = s.navSources,
                    onAction = onOpenSources,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 420.dp)
                )
            }
        }
    }
}
