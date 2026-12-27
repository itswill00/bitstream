package com.bitstream.app.ui.screens.home

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.bitstream.app.ui.tv.tvRemembersFocus
import com.bitstream.app.R
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.data.PlayRequest
import com.bitstream.app.data.WatchStore
import com.bitstream.app.data.WatchlistStore
import com.bitstream.app.engine.ALL_PROVIDERS
import com.bitstream.app.engine.Engine
import com.bitstream.app.engine.HomeFeedCache
import com.bitstream.app.engine.HomeSection
import com.bitstream.app.engine.LiveResult
import com.bitstream.app.engine.ProviderPrefs
import com.bitstream.app.engine.homeProviders
import com.bitstream.app.engine.loadHomeFeed
import com.bitstream.app.ui.components.continueWatchingActions
import com.bitstream.app.ui.components.MediaActionSheet
import com.bitstream.app.ui.components.BitstreamMark
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.CloudWhite
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.tv.TvButton
import com.bitstream.app.ui.tv.TvDimens
import com.bitstream.app.ui.tv.TvFocusable
import com.bitstream.app.ui.tv.TvIconButton
import com.bitstream.app.ui.tv.TvPickerDialog
import com.bitstream.app.ui.tv.TvPickerOption
import com.bitstream.app.ui.tv.TvPosterCard
import com.bitstream.app.ui.tv.TvSectionHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

private const val PAGE = "home"

private sealed interface TvFeedState {
    data object Loading : TvFeedState
    data object Empty : TvFeedState
    data class Ready(val sections: List<HomeSection>) : TvFeedState
}

/**
 * 10-foot Home for Android TV. It uses the same feed cache and stores as the
 * phone page but drops the auto-advancing carousel, parallax and pull-to-refresh
 * in favor of a static featured card and focusable poster rows.
 */
@Composable
fun TvHomeScreen(
    onOpenLive: (String, String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenGenres: () -> Unit,
    onOpenSources: () -> Unit,
    onResumePlay: (PlayRequest) -> Unit,
    onOpenCategory: (apiName: String, requestIndex: Int, sourceName: String, title: String) -> Unit,
    onSeeAllContinue: () -> Unit,
    onSeeAllList: () -> Unit
) {
    val engineState by Engine.state.collectAsState()
    val context = LocalContext.current
    val s = LocalStrings.current
    var reload by remember { mutableIntStateOf(0) }
    // One-shot force flag, so only an explicit refresh skips the cache TTL and
    // later recompositions or provider switches still use the cached feed.
    var forceRefresh by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var selectedProvider by remember { mutableStateOf(InterfacePrefs.homeProvider(context)) }
    var providerDialog by remember { mutableStateOf(false) }

    val watchRevision = WatchStore.revision
    val interfaceRevision = InterfacePrefs.revision
    val continueEntries = remember(watchRevision, interfaceRevision) {
        WatchStore.continueWatching(context)
    }
    val showContinue = remember(interfaceRevision) { InterfacePrefs.showContinueWatching(context) }
    val showMyList = remember(interfaceRevision) { InterfacePrefs.showMyList(context) }
    val nsfwAllowed = remember(interfaceRevision) { com.bitstream.app.engine.nsfwContentAllowed() }
    val listRevision = WatchlistStore.revision
    val savedEntries = remember(listRevision, interfaceRevision) {
        WatchlistStore.all(context)
            .filter { nsfwAllowed || !com.bitstream.app.engine.isNsfwContent(it.apiName, it.type) }
            .take(20)
    }

    val providerVersion = ProviderPrefs.version
    val providers = remember(providerVersion, engineState.providers) { homeProviders() }
    LaunchedEffect(providers, engineState.syncing) {
        val selected = selectedProvider
        // A partly loaded list during startup must not reset the choice.
        if (!engineState.syncing && providers.isNotEmpty() && selected != null &&
            selected !in providers
        ) {
            selectedProvider = null
            InterfacePrefs.setHomeProvider(context, null)
        }
        if (providers.isEmpty()) providerDialog = false
    }

    val feedKey = selectedProvider ?: ALL_PROVIDERS
    val feedStart = remember(feedKey) {
        HomeFeedCache.memory(feedKey)
            ?.takeIf { it.isNotEmpty() }
            ?.let { TvFeedState.Ready(it) }
            ?: TvFeedState.Loading
    }
    val feed by produceState<TvFeedState>(
        feedStart,
        engineState.providers,
        engineState.syncing,
        reload,
        providerVersion,
        selectedProvider
    ) {
        if (engineState.providers <= 0) {
            refreshing = false
            value = if (engineState.syncing) TvFeedState.Loading else TvFeedState.Empty
            return@produceState
        }
        val key = selectedProvider ?: ALL_PROVIDERS
        val memory = HomeFeedCache.memory(key)?.takeIf { it.isNotEmpty() }
        value = if (memory != null) TvFeedState.Ready(memory) else TvFeedState.Loading
        val cached = memory ?: withContext(Dispatchers.IO) {
            HomeFeedCache.get(context, key)?.first
        }.orEmpty()
        if (memory == null && cached.isNotEmpty()) value = TvFeedState.Ready(cached)
        val force = forceRefresh
        if (force) forceRefresh = false
        val sections = runCatching {
            loadHomeFeed(context, provider = selectedProvider, force = force)
        }.getOrDefault(emptyList())
        refreshing = false
        value = when {
            sections.isNotEmpty() -> TvFeedState.Ready(sections)
            cached.isNotEmpty() -> TvFeedState.Ready(cached)
            else -> TvFeedState.Empty
        }
    }

    // Bringing TV Home into focus is left to the rail; pressing right moves into
    // the header or the hero button through normal Compose focus traversal.

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TvHomeHeader(
                providerLabel = if (providers.isNotEmpty()) {
                    selectedProvider ?: s.all
                } else null,
                onOpenProviders = { providerDialog = true },
                refreshing = refreshing,
                onRefresh = {
                    forceRefresh = true
                    refreshing = true
                    reload++
                },
                randomEnabled = (feed as? TvFeedState.Ready)?.sections?.any { it.items.isNotEmpty() } == true,
                onRandom = {
                    val pool = (feed as? TvFeedState.Ready)?.sections
                        ?.flatMap { it.items }
                        .orEmpty()
                    pool.randomOrNull()?.let { onOpenLive(it.apiName, it.url) }
                },
                onOpenGenres = onOpenGenres,
                onOpenSearch = onOpenSearch
            )
            when (val state = feed) {
                TvFeedState.Loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = CloudWhite)
                }
                TvFeedState.Empty -> TvEmptyHome(
                    hasSources = providers.isNotEmpty(),
                    onOpenSources = onOpenSources,
                    onRetry = {
                        forceRefresh = true
                        reload++
                    }
                )
                is TvFeedState.Ready -> TvFeedContent(
                    sections = state.sections,
                    continueEntries = continueEntries,
                    savedEntries = savedEntries,
                    showContinue = showContinue,
                    showMyList = showMyList,
                    onOpenLive = onOpenLive,
                    onResumePlay = onResumePlay,
                    onOpenCategory = onOpenCategory,
                    onSeeAllContinue = onSeeAllContinue,
                    onSeeAllList = onSeeAllList
                )
            }
        }
    }

    if (providerDialog) {
        val options = listOf(TvPickerOption<String?>(null, s.extra3.allProviders)) +
            providers.map { TvPickerOption<String?>(it, it) }
        TvPickerDialog(
            title = s.extra4.homeSource,
            options = options,
            selected = selectedProvider,
            onSelect = { provider ->
                providerDialog = false
                selectedProvider = provider
                InterfacePrefs.setHomeProvider(context, provider)
            },
            onDismiss = { providerDialog = false }
        )
    }
}

@Composable
private fun TvHomeHeader(
    providerLabel: String?,
    onOpenProviders: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    randomEnabled: Boolean,
    onRandom: () -> Unit,
    onOpenGenres: () -> Unit,
    onOpenSearch: () -> Unit
) {
    val s = LocalStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = TvDimens.OverscanHorizontal,
                end = TvDimens.OverscanHorizontal,
                top = TvDimens.OverscanVertical,
                bottom = 12.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BitstreamMark(size = 40.dp)
        Spacer(Modifier.width(4.dp))
        Text(
            text = s.appName,
            style = MaterialTheme.typography.titleLarge,
            color = CloudWhite,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (providerLabel != null) {
            TvFocusable(
                onClick = onOpenProviders,
                shape = TvDimens.ButtonShape,
                focusedScale = 1.04f
            ) {
                Row(
                    modifier = Modifier
                        .background(InkSurfaceVariant)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_set_layers),
                        contentDescription = null,
                        tint = CloudMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = providerLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = CloudWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 180.dp)
                    )
                }
            }
        }
        Box(contentAlignment = Alignment.Center) {
            TvIconButton(
                iconRes = R.drawable.ic_set_refresh,
                contentDescription = s.refresh,
                onClick = onRefresh
            )
            // The feed stays on screen while it reloads, so say something is happening.
            if (refreshing) {
                CircularProgressIndicator(
                    color = CloudWhite,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
        if (randomEnabled) {
            TvIconButton(
                iconRes = R.drawable.ic_shuffle,
                contentDescription = s.extra.randomPick,
                onClick = onRandom
            )
        }
        TvIconButton(
            iconRes = R.drawable.ic_set_genre,
            contentDescription = s.extra3.genresEntry,
            onClick = onOpenGenres
        )
        TvIconButton(
            iconRes = R.drawable.ic_nav_search,
            contentDescription = s.searchTitle,
            onClick = onOpenSearch
        )
    }
}

@Composable
private fun TvFeedContent(
    sections: List<HomeSection>,
    continueEntries: List<com.bitstream.app.data.WatchEntry>,
    savedEntries: List<com.bitstream.app.data.WatchlistEntry>,
    showContinue: Boolean,
    showMyList: Boolean,
    onOpenLive: (String, String) -> Unit,
    onResumePlay: (PlayRequest) -> Unit,
    onOpenCategory: (apiName: String, requestIndex: Int, sourceName: String, title: String) -> Unit,
    onSeeAllContinue: () -> Unit,
    onSeeAllList: () -> Unit
) {
    val s = LocalStrings.current
    var actionWatch by remember {
        mutableStateOf<com.bitstream.app.data.WatchEntry?>(null)
    }
    actionWatch?.let { entry ->
        MediaActionSheet(
            title = entry.title,
            subtitle = entry.apiName.orEmpty(),
            actions = continueWatchingActions(entry),
            onDismiss = { actionWatch = null }
        )
    }
    // Saved, so Back returns to the same featured title.
    val shuffleSeed = rememberSaveable { Random.nextInt() }
    val featured = remember(sections) {
        sections.flatMap { it.items }
            .distinctBy { it.apiName + "|" + it.url }
            .shuffled(Random(shuffleSeed))
            .take(8)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = TvDimens.OverscanHorizontal,
            end = TvDimens.OverscanHorizontal,
            bottom = TvDimens.OverscanVertical
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        featured.firstOrNull()?.let { hero ->
            item(key = "hero") {
                TvHeroCard(
                    item = hero,
                    onWatch = { onOpenLive(hero.apiName, hero.url) }
                )
            }
        }

        if (showContinue && continueEntries.isNotEmpty()) {
            item(key = "continue-header") {
                TvSectionHeader(
                    title = s.homeContinue,
                    action = s.seeAll,
                    onAction = onSeeAllContinue
                )
            }
            item(key = "continue-row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    itemsIndexed(continueEntries, key = { _, entry -> entry.key }) { _, entry ->
                        val episode = if (entry.season != null && entry.episode != null) {
                            s.extra.episodeLabel(entry.season, entry.episode)
                        } else {
                            entry.apiName.orEmpty()
                        }
                        TvPosterCard(
                            title = entry.title,
                            subtitle = episode,
                            posterUrl = entry.posterUrl,
                            progress = entry.progress.takeIf { entry.durationMs > 0 },
                            modifier = Modifier.tvRemembersFocus(PAGE, "continue:${entry.key}"),
                            onClick = {
                                val api = entry.apiName
                                val detail = entry.detailUrl
                                if (entry.resolveData.isNullOrBlank() &&
                                    !api.isNullOrBlank() && !detail.isNullOrBlank()
                                ) {
                                    onOpenLive(api, detail)
                                } else {
                                    onResumePlay(entry.toPlayRequest())
                                }
                            },
                            onLongClick = { actionWatch = entry }
                        )
                    }
                }
            }
        }

        if (showMyList && savedEntries.isNotEmpty()) {
            item(key = "list-header") {
                TvSectionHeader(
                    title = s.libraryList,
                    action = s.seeAll,
                    onAction = onSeeAllList
                )
            }
            item(key = "list-row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    itemsIndexed(savedEntries, key = { _, entry -> entry.key }) { _, entry ->
                        TvPosterCard(
                            title = entry.title,
                            subtitle = entry.apiName.orEmpty(),
                            posterUrl = entry.posterUrl,
                            modifier = Modifier.tvRemembersFocus(PAGE, "list:${entry.key}"),
                            onClick = { entry.apiName?.let { onOpenLive(it, entry.url) } }
                        )
                    }
                }
            }
        }

        sections.forEachIndexed { sectionIndex, section ->
            item(key = "section-header:${section.provider}:${section.name}:$sectionIndex") {
                val canExpand = section.requestIndex >= 0 && section.provider.isNotBlank()
                TvSectionHeader(
                    title = section.name,
                    action = if (canExpand) s.seeAll else null,
                    onAction = if (canExpand) {
                        {
                            onOpenCategory(
                                section.provider,
                                section.requestIndex,
                                section.sourceName,
                                section.name
                            )
                        }
                    } else null
                )
            }
            item(key = "section-row:${section.provider}:${section.name}:$sectionIndex") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    itemsIndexed(
                        section.items,
                        key = { _, item -> "${item.apiName}|${item.url}" }
                    ) { _, item ->
                        TvPosterCard(
                            modifier = Modifier.tvRemembersFocus(
                                PAGE, "$sectionIndex:${item.apiName}|${item.url}"
                            ),
                            title = item.name,
                            subtitle = item.apiName,
                            posterUrl = item.posterUrl,
                            width = if (section.horizontal) 240.dp else 148.dp,
                            aspectRatio = if (section.horizontal) 16f / 9f else 2f / 3f,
                            rating = item.rating,
                            onClick = { onOpenLive(item.apiName, item.url) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvHeroCard(item: LiveResult, onWatch: () -> Unit) {
    val s = LocalStrings.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(InkSurface)
    ) {
        if (!item.posterUrl.isNullOrBlank()) {
            AsyncImage(
                model = item.posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Ink,
                        0.48f to Ink.copy(alpha = 0.90f),
                        1f to Color.Transparent
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.64f)
                .padding(horizontal = 30.dp, vertical = 22.dp)
        ) {
            Text(
                text = item.apiName,
                style = MaterialTheme.typography.labelMedium,
                color = CloudMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.name,
                style = MaterialTheme.typography.headlineMedium,
                color = CloudWhite,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp)
            )
            Spacer(Modifier.height(16.dp))
            TvButton(
                text = s.watch,
                modifier = Modifier.tvRemembersFocus(PAGE, "hero"),
                onClick = onWatch,
                iconRes = R.drawable.ic_player_play
            )
        }
    }
}

@Composable
private fun TvEmptyHome(
    hasSources: Boolean,
    onOpenSources: () -> Unit,
    onRetry: () -> Unit
) {
    val s = LocalStrings.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 48.dp, vertical = 32.dp)
        ) {
            Text(
                text = if (hasSources) s.emptyHome else s.extra3.emptyNoSources,
                style = MaterialTheme.typography.bodyLarge,
                color = CloudMuted
            )
            Spacer(Modifier.height(20.dp))
            if (hasSources) {
                TvButton(text = s.retry, onClick = onRetry)
            } else {
                TvButton(text = s.navSources, onClick = onOpenSources)
            }
        }
    }
}
