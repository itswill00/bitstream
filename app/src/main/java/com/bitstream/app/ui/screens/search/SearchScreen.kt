package com.bitstream.app.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bitstream.app.data.AppLanguage
import com.bitstream.app.data.RecentSearches
import com.bitstream.app.engine.Engine
import com.bitstream.app.engine.LiveResult
import com.bitstream.app.engine.TmdbGenres
import com.bitstream.app.engine.catchingCancellation
import com.bitstream.app.engine.loadHomeFeed
import com.bitstream.app.engine.providerNames
import com.bitstream.app.engine.searchLive
import com.bitstream.app.ui.components.Chip
import com.bitstream.app.ui.components.ConfirmDialog
import com.bitstream.app.ui.components.EmptyState
import com.bitstream.app.ui.components.MediaActionSheet
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.RemotePosterCard
import com.bitstream.app.ui.components.SearchGlyph
import com.bitstream.app.ui.components.SectionHeader
import com.bitstream.app.ui.components.ShimmerGrid
import com.bitstream.app.ui.components.liveResultActions
import com.bitstream.app.ui.navigation.SearchRequest
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudFaint
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.Motion
import com.bitstream.app.ui.theme.rememberPosterMinWidth
import com.bitstream.app.ui.theme.SmoothCornerShape
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    onOpenLive: (String, String) -> Unit,
    onOpenGenres: () -> Unit,
    onOpenGenre: (String) -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    var query by remember { mutableStateOf(SearchRequest.consume() ?: RecentSearches.lastQuery) }
    var live by remember { mutableStateOf<List<LiveResult>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var recentVersion by remember { mutableStateOf(0) }
    var confirmClearRecents by remember { mutableStateOf(false) }
    // The poster whose long-press action sheet is open.
    var actionItem by remember { mutableStateOf<LiveResult?>(null) }
    // Results come from every enabled provider; provider and type filters keep a
    // broad search readable, matching CloudStream's provider filter.
    var selectedApi by remember { mutableStateOf<String?>(null) }
    var selectedType by remember { mutableStateOf<String?>(null) }
    val providerOptions = remember(live) {
        live.map { it.apiName }.filter { it.isNotBlank() }.distinct()
    }
    val shown = remember(live, selectedApi) {
        if (selectedApi == null) live else live.filter { it.apiName == selectedApi }
    }
    val typeBuckets = remember(live) {
        // Keep a stable order instead of the order results happened to arrive in.
        SEARCH_TYPE_BUCKETS.filter { bucket ->
            live.any { matchesSearchType(it.type, bucket) }
        }
    }
    val typed = remember(shown, selectedType) {
        shown.filter { matchesSearchType(it.type, selectedType) }
    }
    LaunchedEffect(query) {
        selectedApi = null
        selectedType = null
        RecentSearches.lastQuery = query
    }
    LaunchedEffect(live) {
        if (selectedApi != null && live.none { it.apiName == selectedApi }) selectedApi = null
        if (selectedType != null && !typeBuckets.contains(selectedType)) selectedType = null
    }

    val engineState by Engine.state.collectAsState()
    // The header counts the providers that are actually enabled. engineState
    // .providers is every registered API, enabled or not, so it lied after the
    // user turned sources off.
    val activeProviders = remember(engineState.providers) { providerNames().size }
    val hasProviders = activeProviders > 0

    LaunchedEffect(query, hasProviders) {
        val trimmed = query.trim()
        if (trimmed.length >= 2 && hasProviders) {
            loading = true
            delay(350)
            live = searchLive(trimmed)
            loading = false
            if (live.isNotEmpty()) {
                RecentSearches.add(context, trimmed)
                recentVersion++
            }
        } else {
            live = emptyList()
            loading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = s.searchTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (hasProviders) s.providersActive(activeProviders) else s.preparingProviders,
            color = CloudMuted,
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(14.dp))
        SearchBar(query = query, placeholder = s.searchPlaceholder, onQueryChange = { query = it })
        Spacer(Modifier.height(20.dp))

        when {
            query.trim().length < 2 -> BlankState(
                recentVersion = recentVersion,
                hasProviders = hasProviders,
                onPickQuery = { query = it },
                onClearRecents = { confirmClearRecents = true },
                onOpenLive = onOpenLive,
                onOpenGenres = onOpenGenres,
                onOpenGenre = onOpenGenre,
                onLongPress = { actionItem = it }
            )
            loading -> SkeletonGrid()
            live.isNotEmpty() -> {
                Text(
                    text = s.resultsProviders(typed.size),
                    color = CloudMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (providerOptions.size > 1) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(s.all, selectedApi == null) { selectedApi = null }
                        providerOptions.forEach { api ->
                            FilterChip(api, selectedApi == api) { selectedApi = api }
                        }
                    }
                }
                if (typeBuckets.size > 1) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(s.all, selectedType == null) { selectedType = null }
                        typeBuckets.forEach { bucket ->
                            val label = when (bucket) {
                                "movie" -> s.extra.typeMovies
                                "series" -> s.extra.typeSeries
                                else -> s.extra.typeAnime
                            }
                            FilterChip(label, selectedType == bucket) { selectedType = bucket }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (typed.isEmpty()) {
                    // Results exist, the filters just exclude all of them.
                    EmptyState(s.extra2.noFilterMatch)
                } else {
                    ResultGrid(typed, onOpenLive) { actionItem = it }
                }
            }
            else -> EmptyState(s.noResults(query))
        }
    }

    if (confirmClearRecents) {
        ConfirmDialog(
            title = s.clearSearches,
            message = s.clearSearchesDesc,
            confirmLabel = s.confirm,
            cancelLabel = s.cancel,
            onConfirm = {
                confirmClearRecents = false
                RecentSearches.clear(context)
                recentVersion++
            },
            onCancel = { confirmClearRecents = false }
        )
    }

    actionItem?.let { item ->
        MediaActionSheet(
            title = item.name,
            subtitle = item.apiName,
            actions = liveResultActions(item),
            onDismiss = { actionItem = null }
        )
    }
}

@Composable
private fun BlankState(
    recentVersion: Int,
    hasProviders: Boolean,
    onPickQuery: (String) -> Unit,
    onClearRecents: () -> Unit,
    onOpenLive: (String, String) -> Unit,
    onOpenGenres: () -> Unit,
    onOpenGenre: (String) -> Unit,
    onLongPress: (LiveResult) -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val recents = remember(recentVersion) { RecentSearches.all(context) }
    val lang = remember { AppLanguage.current(context) }

    var genreShortcuts by remember { mutableStateOf<List<TmdbGenres.Genre>>(emptyList()) }
    var shortcutLoading by remember { mutableStateOf(true) }
    LaunchedEffect(lang) {
        val list = catchingCancellation { TmdbGenres.genres(isTv = false, appLang = lang) }
            .getOrNull()
            .orEmpty()
        genreShortcuts = TmdbGenres.featured(list, isTv = false, limit = 4)
        shortcutLoading = false
    }

    var trendingLoading by remember(hasProviders) { mutableStateOf(hasProviders) }
    val trending by produceState<List<LiveResult>>(emptyList(), hasProviders) {
        if (!hasProviders) {
            trendingLoading = false
            value = emptyList()
            return@produceState
        }
        value = runCatching {
            loadHomeFeed(context).firstOrNull()?.items ?: emptyList()
        }.getOrDefault(emptyList())
        trendingLoading = false
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (recents.isNotEmpty()) {
            SectionHeader(
                title = s.recentSearch,
                action = s.extra.searchClear,
                onAction = onClearRecents
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(recents.size) { i ->
                    Pressable(onClick = { onPickQuery(recents[i]) }) {
                        Chip(recents[i])
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }

        GenreShortcuts(
            genres = genreShortcuts,
            loading = shortcutLoading,
            onOpenGenre = onOpenGenre,
            onSeeAll = onOpenGenres
        )
        Spacer(Modifier.height(20.dp))

        SectionHeader(title = s.trending)
        Spacer(Modifier.height(12.dp))

        Box(modifier = Modifier.weight(1f)) {
            when {
                !hasProviders -> EmptyState(s.preparingProviders)
                trendingLoading -> SkeletonGrid()
                trending.isEmpty() -> EmptyState(s.extra2.emptyTrending)
                else -> ResultGrid(trending, onOpenLive, onLongPress)
            }
        }
    }
}

/**
 * Quick genre shortcuts for the search blank state. Four tiles open a genre
 * directly in one tap, and "See all" opens the full browser with its selector.
 * The popular genres come first; if the list cannot be loaded a single tile
 * still leads to the browser.
 */
@Composable
private fun GenreShortcuts(
    genres: List<TmdbGenres.Genre>,
    loading: Boolean,
    onOpenGenre: (String) -> Unit,
    onSeeAll: () -> Unit
) {
    val s = LocalStrings.current
    SectionHeader(
        title = s.extra3.genresTitle,
        action = s.seeAll,
        onAction = onSeeAll
    )
    Spacer(Modifier.height(10.dp))
    when {
        loading && genres.isEmpty() -> ShortcutPlaceholders()
        genres.isEmpty() -> GenreTile(
            label = s.extra3.genresEntry,
            modifier = Modifier.fillMaxWidth(),
            onClick = onSeeAll
        )
        else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            genres.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { genre ->
                        GenreTile(
                            label = genre.name,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenGenre(genre.name) }
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ShortcutPlaceholders() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(SmoothCornerShape(16.dp))
                            .background(InkSurfaceVariant.copy(alpha = 0.55f))
                    )
                }
            }
        }
    }
}

@Composable
private fun GenreTile(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Pressable(onClick = onClick, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(SmoothCornerShape(16.dp))
                .background(InkSurfaceVariant),
            contentAlignment = Alignment.CenterStart
        ) {
            // A faint monogram makes the tile read as a small card instead of a
            // plain button, while the label stays clear on the left.
            Text(
                text = label.trim().take(1).uppercase(),
                color = BitCyan.copy(alpha = 0.16f),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp)
            )
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 14.dp, end = 34.dp)
            )
        }
    }
}

@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    // The colour used to switch in the same frame as the tap, with no animation,
    // while the chip also jumped to bold: the label's width changed and pushed
    // every chip after it. The colour carries the selection now, and the weight
    // stays put so the row never reflows.
    val bg by animateColorAsState(
        targetValue = if (selected) BitCyan else InkSurfaceVariant,
        animationSpec = tween(Motion.Standard),
        label = "filterChipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Ink else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(Motion.Standard),
        label = "filterChipFg"
    )
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(bg)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ResultGrid(
    items: List<LiveResult>,
    onOpenLive: (String, String) -> Unit,
    onLongPress: (LiveResult) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = rememberPosterMinWidth()),
        contentPadding = PaddingValues(bottom = 120.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        itemsIndexed(items) { i, item ->
            Pressable(
                onClick = { onOpenLive(item.apiName, item.url) },
                onLongClick = { onLongPress(item) }
            ) {
                RemotePosterCard(
                    title = item.name,
                    subtitle = item.apiName,
                    posterUrl = item.posterUrl,
                    index = i,
                    fillWidth = true,
                    rating = item.rating
                )
            }
        }
    }
}

@Composable
private fun SkeletonGrid() {
    ShimmerGrid(count = 6, bottomPadding = 120.dp)
}

@Composable
private fun SearchBar(query: String, placeholder: String, onQueryChange: (String) -> Unit) {
    val focusManager = LocalFocusManager.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SmoothCornerShape(18.dp))
            .background(InkSurfaceVariant)
            .padding(start = 16.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchGlyph(size = 20.dp, color = CloudMuted)
        Spacer(Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(text = placeholder, color = CloudFaint, style = MaterialTheme.typography.bodyLarge)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(BitCyan),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Pressable(
                onClick = {
                    onQueryChange("")
                    focusManager.clearFocus()
                }
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(50))
                        .background(InkSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "✕", color = CloudMuted, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** Type buckets shown as search filters, in display order. */
private val SEARCH_TYPE_BUCKETS = listOf("movie", "series", "anime")

private fun matchesSearchType(type: String?, bucket: String?): Boolean {
    if (bucket == null) return true
    val t = type.orEmpty()
    return when (bucket) {
        "movie" -> t in setOf("Movie", "AnimeMovie", "Torrent", "Video")
        "series" -> t in setOf(
            "TvSeries", "AsianDrama", "Cartoon", "Documentary", "Live", "Others", "OVA", "ONA"
        )
        "anime" -> t in setOf("Anime", "AnimeMovie", "OVA", "ONA")
        else -> true
    }
}