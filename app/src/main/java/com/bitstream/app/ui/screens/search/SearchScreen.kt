package com.bitstream.app.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bitstream.app.R
import com.bitstream.app.data.AppLanguage
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.data.RecentSearches
import com.bitstream.app.engine.Engine
import com.bitstream.app.engine.LiveResult
import com.bitstream.app.engine.ProviderPrefs
import com.bitstream.app.engine.TmdbGenres
import com.bitstream.app.engine.catchingCancellation
import com.bitstream.app.engine.HomeFeedCache
import com.bitstream.app.engine.ALL_PROVIDERS
import com.bitstream.app.engine.loadHomeFeed
import com.bitstream.app.engine.providerNames
import com.bitstream.app.engine.searchLive
import com.bitstream.app.ui.components.ConfirmDialog
import com.bitstream.app.ui.components.EmptyState
import com.bitstream.app.ui.components.MediaActionSheet
import com.bitstream.app.ui.components.PickerChoiceChip
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.RemotePosterCard
import com.bitstream.app.ui.components.SearchGlyph
import com.bitstream.app.ui.components.SectionHeader
import com.bitstream.app.ui.components.ShimmerGrid
import com.bitstream.app.ui.components.ShimmerPosterCard
import com.bitstream.app.ui.components.liveResultActions
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.navigation.GenreRequest
import com.bitstream.app.ui.navigation.SearchRequest
import com.bitstream.app.ui.screens.genre.GenrePill
import com.bitstream.app.ui.screens.genre.GenrePickerSheet
import com.bitstream.app.ui.screens.genre.GenreResults
import com.bitstream.app.ui.screens.genre.ProviderMatchSheet
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudFaint
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.Motion
import com.bitstream.app.ui.theme.rememberPosterMinWidth
import com.bitstream.app.ui.theme.SmoothCornerShape
import kotlinx.coroutines.delay

/** Keeps the last search result set alive across detail pushes and tab switches. */
private object SearchMemory {
    var liveQuery: String = ""
    var live: List<LiveResult> = emptyList()
    var selectedApi: String? = null
    var selectedType: String? = null
    var providerVersion: Int = -1
    var nsfwAllowed: Boolean = false
}

@Composable
fun SearchScreen(
    onOpenLive: (String, String) -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current
    val lang = remember { AppLanguage.current(context) }
    val focusManager = LocalFocusManager.current
    val engineState by Engine.state.collectAsState()
    val interfaceRevision = InterfacePrefs.revision
    val providerVersion = ProviderPrefs.version
    val nsfwAllowed = remember(interfaceRevision) { InterfacePrefs.nsfwEnabled(context) }
    var query by rememberSaveable { mutableStateOf(RecentSearches.lastQuery) }
    val memoryFresh = remember {
        SearchMemory.liveQuery == query &&
            SearchMemory.providerVersion == providerVersion &&
            SearchMemory.nsfwAllowed == nsfwAllowed
    }
    var live by remember {
        mutableStateOf(if (memoryFresh) SearchMemory.live else emptyList())
    }
    var loading by remember { mutableStateOf(false) }
    var selectedApi by remember {
        mutableStateOf<String?>(if (memoryFresh) SearchMemory.selectedApi else null)
    }
    var selectedType by remember {
        mutableStateOf<String?>(if (memoryFresh) SearchMemory.selectedType else null)
    }
    var skipInitialSearch by remember { mutableStateOf(memoryFresh) }
    LaunchedEffect(Unit) {
        SearchRequest.consume()?.let { requested ->
            // A request from another screen is a new search, never a restored one.
            skipInitialSearch = false
            query = requested
        }
    }
    val gridState = rememberLazyGridState()
    var lastGridQuery by rememberSaveable { mutableStateOf(query) }
    var recentVersion by remember { mutableIntStateOf(0) }
    var confirmClearRecents by remember { mutableStateOf(false) }
    // The poster whose long-press action sheet is open.
    var actionItem by remember { mutableStateOf<LiveResult?>(null) }

    // Genre browsing lives on this screen instead of a separate route: one
    // selector, one result area, and the search box stays in reach.
    val genreRequest = remember { GenreRequest.consume() }
    var browsingGenre by rememberSaveable { mutableStateOf(false) }
    var genreIsTv by rememberSaveable { mutableStateOf(false) }
    var selectedGenreId by rememberSaveable { mutableIntStateOf(0) }
    var sortOrdinal by rememberSaveable { mutableIntStateOf(0) }
    val sort = TmdbGenres.Sort.values().getOrElse(sortOrdinal) { TmdbGenres.Sort.Popular }
    var pickerOpen by remember { mutableStateOf(false) }
    // Name of a genre requested from a detail page, waiting for the list to
    // resolve it to an id.
    var pendingGenreName by remember { mutableStateOf<String?>(null) }
    var genreList by remember { mutableStateOf<List<TmdbGenres.Genre>>(emptyList()) }
    var genreLoading by remember { mutableStateOf(true) }
    var genreFailed by remember { mutableStateOf(false) }
    var genreReload by remember { mutableIntStateOf(0) }
    // The TMDB title whose provider matches are open in the sheet.
    var matchTitle by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(genreRequest) {
        val request = genreRequest ?: return@LaunchedEffect
        if (request.openPicker) {
            pickerOpen = true
        } else {
            genreIsTv = request.isTv
            browsingGenre = true
            pendingGenreName = request.genreName?.takeIf { it.isNotBlank() }
            if (pendingGenreName == null) selectedGenreId = 0
        }
    }

    val needGenres = browsingGenre || pickerOpen || pendingGenreName != null
    LaunchedEffect(needGenres, genreIsTv, genreReload) {
        if (!needGenres) return@LaunchedEffect
        genreLoading = true
        genreFailed = false
        // Drop the old list so chips from the other media type cannot be picked
        // while the new list is on its way.
        genreList = emptyList()
        val list = catchingCancellation { TmdbGenres.genres(genreIsTv, lang) }.getOrNull()
        if (list == null) {
            genreFailed = true
        } else {
            genreList = list
        }
        genreLoading = false
    }

    // Resolve a genre tapped on a title to a TMDB id once the list is loaded.
    LaunchedEffect(nsfwAllowed) {
        if (!nsfwAllowed && selectedGenreId == TmdbGenres.NSFW_GENRE_ID) {
            selectedGenreId = 0
            browsingGenre = false
        }
    }

    LaunchedEffect(genreList, genreFailed, pendingGenreName) {
        val target = pendingGenreName?.trim()?.lowercase() ?: return@LaunchedEffect
        if (genreList.isNotEmpty()) {
            var match = genreList.firstOrNull { it.name.lowercase() == target }
            if (match == null) {
                // Provider tags are usually English while the list is localized.
                // Genre ids do not depend on the language.
                val english = catchingCancellation { TmdbGenres.genres(genreIsTv, "en") }
                    .getOrNull()
                    .orEmpty()
                val id = english.firstOrNull { it.name.lowercase() == target }?.id
                if (id != null) match = genreList.firstOrNull { it.id == id }
            }
            selectedGenreId = match?.id ?: 0
            pendingGenreName = null
        } else if (genreFailed) {
            // Nothing to match against, so fall back to browsing everything.
            pendingGenreName = null
        }
    }
    // Results come from every enabled provider; provider and type filters keep a
    // broad search readable, matching CloudStream's provider filter.
    // The provider list is chosen from a sheet; it can be long with a megarepo.
    var providerSheet by remember { mutableStateOf(false) }
    val providerOptions = remember(live) {
        live.map { it.apiName }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val shown = remember(live, selectedApi) {
        if (selectedApi == null) live else live.filter { it.apiName == selectedApi }
    }
    val typeBuckets = remember(live, nsfwAllowed) {
        // Keep a stable order instead of the order results happened to arrive in.
        val buckets = if (nsfwAllowed) SEARCH_TYPE_BUCKETS + "nsfw" else SEARCH_TYPE_BUCKETS
        buckets.filter { bucket ->
            live.any { matchesSearchType(it.type, bucket) }
        }
    }
    val typed = remember(shown, selectedType) {
        shown.filter { matchesSearchType(it.type, selectedType) }
    }
    LaunchedEffect(query) {
        RecentSearches.lastQuery = query
        if (query != lastGridQuery) {
            gridState.scrollToItem(0)
            lastGridQuery = query
        }
    }
    LaunchedEffect(live, selectedApi, selectedType, providerVersion, nsfwAllowed) {
        SearchMemory.live = live
        SearchMemory.selectedApi = selectedApi
        SearchMemory.selectedType = selectedType
        SearchMemory.providerVersion = providerVersion
        SearchMemory.nsfwAllowed = nsfwAllowed
    }
    LaunchedEffect(live) {
        if (selectedApi != null && live.none { it.apiName == selectedApi }) selectedApi = null
        if (selectedType != null && !typeBuckets.contains(selectedType)) selectedType = null
    }
    LaunchedEffect(typeBuckets) {
        if (selectedType != null && !typeBuckets.contains(selectedType)) selectedType = null
    }

    // The header counts the providers that are actually enabled. engineState
    // .providers is every registered API, enabled or not, so it lied after the
    // user turned sources off.
    val activeProviders = remember(engineState.providers, providerVersion) {
        providerNames().size
    }
    val hasProviders = activeProviders > 0

    LaunchedEffect(query, hasProviders, providerVersion, interfaceRevision) {
        if (skipInitialSearch) {
            skipInitialSearch = false
            if (query.trim().isNotEmpty() && hasProviders) return@LaunchedEffect
        }
        val trimmed = query.trim()
        if (trimmed.isNotEmpty() && hasProviders) {
            loading = true
            delay(350)
            val results = searchLive(trimmed)
            live = results.filter {
                nsfwAllowed || !com.bitstream.app.engine.isNsfwContent(it.apiName, it.type)
            }
            SearchMemory.liveQuery = trimmed
            SearchMemory.live = live
            loading = false
            if (live.isNotEmpty()) {
                RecentSearches.add(context, trimmed)
                recentVersion++
            }
        } else {
            live = emptyList()
            SearchMemory.live = emptyList()
            SearchMemory.liveQuery = ""
            loading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = window.pagePadding)
    ) {
        val searching = query.trim().isNotEmpty()
        val selectedName = when (selectedGenreId) {
            0 -> s.all
            TmdbGenres.NSFW_GENRE_ID -> s.extra4.nsfwLabel
            else -> genreList.firstOrNull { it.id == selectedGenreId }?.name ?: s.all
        }
        val providerCount = if (hasProviders) {
            s.providersActive(activeProviders)
        } else {
            s.preparingProviders
        }
        // Landscape gives the header one row: title, provider count, field and
        // genre control. The portrait header keeps its two calmer rows.
        if (window.isLandscape) {
            Spacer(Modifier.height(if (window.isCompactLandscape) 2.dp else 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.searchTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                if (!window.isCompactLandscape) {
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = providerCount,
                        color = CloudMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 120.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f)) {
                    SearchBar(
                        query = query,
                        placeholder = s.searchPlaceholder,
                        onQueryChange = { query = it }
                    )
                }
                Spacer(Modifier.width(8.dp))
                GenrePill(
                    browsing = browsingGenre,
                    selectedName = selectedName,
                    onOpenPicker = {
                        focusManager.clearFocus()
                        pickerOpen = true
                    },
                    onClear = {
                        browsingGenre = false
                        selectedGenreId = 0
                    }
                )
            }
        } else {
            Spacer(Modifier.height(8.dp))
            // The provider count shares the title row; it does not need a line of
            // its own above the field the user came for.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = s.searchTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = providerCount,
                    color = CloudMuted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(12.dp))
            // The genre control shares the search row: one tidy line for both ways
            // into the catalog, and the results get the rest of the screen.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    SearchBar(
                        query = query,
                        placeholder = s.searchPlaceholder,
                        onQueryChange = { query = it }
                    )
                }
                Spacer(Modifier.width(8.dp))
                GenrePill(
                    browsing = browsingGenre,
                    selectedName = selectedName,
                    onOpenPicker = {
                        focusManager.clearFocus()
                        pickerOpen = true
                    },
                    onClear = {
                        browsingGenre = false
                        selectedGenreId = 0
                    }
                )
            }
        }
        if (!searching) {
            Spacer(Modifier.height(if (window.isCompactLandscape) 8.dp else 12.dp))
            when {
                pendingGenreName != null -> Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = BitCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                }
                browsingGenre -> GenreResults(
                    isTv = genreIsTv,
                    genreId = selectedGenreId.takeIf { it != 0 },
                    sort = sort,
                    lang = lang,
                    onOpenTitle = { matchTitle = it },
                    modifier = Modifier.weight(1f)
                )
                else -> BlankState(
                    state = gridState,
                    recentVersion = recentVersion,
                    hasProviders = hasProviders,
                    providerVersion = providerVersion,
                    onPickQuery = { query = it },
                    onClearRecents = { confirmClearRecents = true },
                    onRemoveRecent = { q ->
                        RecentSearches.remove(context, q)
                        recentVersion++
                    },
                    onOpenLive = onOpenLive,
                    onLongPress = { actionItem = it }
                )
            }
        } else {
            Spacer(Modifier.height(if (window.isCompactLandscape) 10.dp else 20.dp))
            when {
                loading -> SkeletonGrid()
                live.isNotEmpty() -> {
                    // Landscape folds the result count, the provider filter and
                    // the type chips onto one scrollable line. Portrait keeps
                    // the wrapping rows, where there is room for them.
                    if (window.isLandscape) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = s.resultsProviders(typed.size),
                                color = CloudMuted,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (providerOptions.size > 1) {
                                ProviderFilterPill(
                                    label = selectedApi ?: s.extra3.allProviders,
                                    onClick = { providerSheet = true }
                                )
                            }
                            if (typeBuckets.size > 1) {
                                FilterChip(s.all, selectedType == null) { selectedType = null }
                                typeBuckets.forEach { bucket ->
                                    val label = when (bucket) {
                                        "movie" -> s.extra.typeMovies
                                        "series" -> s.extra.typeSeries
                                        "nsfw" -> s.extra4.nsfwLabel
                                        else -> s.extra.typeAnime
                                    }
                                    FilterChip(label, selectedType == bucket) {
                                        selectedType = bucket
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.resultsProviders(typed.size),
                                color = CloudMuted,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (providerOptions.size > 1) {
                                Spacer(Modifier.width(10.dp))
                                ProviderFilterPill(
                                    label = selectedApi ?: s.extra3.allProviders,
                                    onClick = { providerSheet = true }
                                )
                            }
                        }
                        if (typeBuckets.size > 1) {
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(s.all, selectedType == null) { selectedType = null }
                                typeBuckets.forEach { bucket ->
                                    val label = when (bucket) {
                                        "movie" -> s.extra.typeMovies
                                        "series" -> s.extra.typeSeries
                                        "nsfw" -> s.extra4.nsfwLabel
                                        else -> s.extra.typeAnime
                                    }
                                    FilterChip(label, selectedType == bucket) {
                                        selectedType = bucket
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(if (window.isCompactLandscape) 8.dp else 12.dp))
                    if (typed.isEmpty()) {
                        // Results exist, the filters just exclude all of them.
                        EmptyState(s.extra2.noFilterMatch)
                    } else {
                        ResultGrid(typed, gridState, onOpenLive) { actionItem = it }
                    }
                }
                else -> EmptyState(s.noResults(query))
            }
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

    if (pickerOpen) {
        GenrePickerSheet(
            isTv = genreIsTv,
            onSelectType = { selected ->
                if (selected != genreIsTv) {
                    genreIsTv = selected
                    // Genre ids differ between movies and series, so the sheet
                    // falls back to All on the new list.
                    selectedGenreId = 0
                    pendingGenreName = null
                }
            },
            genres = genreList,
            loading = genreLoading,
            failed = genreFailed,
            onRetry = { genreReload++ },
            selectedGenreId = selectedGenreId,
            onSelectGenre = { id ->
                selectedGenreId = id ?: 0
                browsingGenre = true
                pickerOpen = false
                // Picking a genre is a browse intent, so a leftover query must
                // not keep covering the genre results.
                query = ""
                focusManager.clearFocus()
            },
            sort = sort,
            onSelectSort = { sortOrdinal = it.ordinal },
            onDismiss = { pickerOpen = false }
        )
    }

    matchTitle?.let { title ->
        ProviderMatchSheet(
            title = title,
            onDismiss = { matchTitle = null },
            onOpen = { result ->
                matchTitle = null
                onOpenLive(result.apiName, result.url)
            },
            onOpenSearch = {
                matchTitle = null
                query = title
            }
        )
    }

    if (providerSheet) {
        ProviderFilterSheet(
            providers = providerOptions,
            selected = selectedApi,
            onSelect = { api ->
                selectedApi = api
                providerSheet = false
            },
            onDismiss = { providerSheet = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlankState(
    state: LazyGridState,
    recentVersion: Int,
    hasProviders: Boolean,
    providerVersion: Int,
    onPickQuery: (String) -> Unit,
    onClearRecents: () -> Unit,
    onRemoveRecent: (String) -> Unit,
    onOpenLive: (String, String) -> Unit,
    onLongPress: (LiveResult) -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current
    val recents = remember(recentVersion) { RecentSearches.all(context) }

    val blankRevision = InterfacePrefs.revision
    val blankNsfwAllowed = remember(blankRevision) {
        com.bitstream.app.engine.nsfwContentAllowed()
    }
    val trendingStart = remember(hasProviders, providerVersion, blankRevision) {
        HomeFeedCache.memory(ALL_PROVIDERS)?.firstOrNull()?.items.orEmpty()
    }
    var trendingLoading by remember(hasProviders, providerVersion) {
        mutableStateOf(hasProviders && trendingStart.isEmpty())
    }
    val trending by produceState<List<LiveResult>>(
        trendingStart,
        hasProviders,
        providerVersion,
        blankRevision
    ) {
        if (!hasProviders) {
            trendingLoading = false
            value = emptyList()
            return@produceState
        }
        value = runCatching {
            loadHomeFeed(context).firstOrNull()?.items.orEmpty()
        }.getOrDefault(emptyList()).filter {
            blankNsfwAllowed || !com.bitstream.app.engine.isNsfwContent(it.apiName, it.type)
        }
        trendingLoading = false
    }

    // The recents live in the same scrolling grid as the trending titles, so a
    // long list pushes the section down instead of squeezing or covering it.
    LazyVerticalGrid(
        state = state,
        columns = GridCells.Adaptive(minSize = rememberPosterMinWidth()),
        contentPadding = PaddingValues(bottom = window.bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (recents.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "recent-header") {
                SectionHeader(
                    title = s.recentSearch,
                    action = s.extra.searchClear,
                    onAction = onClearRecents
                )
            }
            item(span = { GridItemSpan(maxLineSpan) }, key = "recent-chips") {
                if (window.isLandscape) {
                    // A landscape window is short. Keep recents to one scrollable
                    // strip instead of letting a long history wrap into a wall
                    // that pushes the trending grid off screen.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recents.forEach { recent ->
                            RecentChip(
                                text = recent,
                                onClick = { onPickQuery(recent) },
                                onRemove = { onRemoveRecent(recent) }
                            )
                        }
                    }
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recents.forEach { recent ->
                            RecentChip(
                                text = recent,
                                onClick = { onPickQuery(recent) },
                                onRemove = { onRemoveRecent(recent) }
                            )
                        }
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }, key = "trending-header") {
            SectionHeader(title = s.trending)
        }

        when {
            !hasProviders -> item(span = { GridItemSpan(maxLineSpan) }, key = "no-providers") {
                EmptyState(
                    message = s.preparingProviders,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                )
            }

            trendingLoading -> repeat(6) {
                item(key = "trending-skeleton-$it") {
                    ShimmerPosterCard(modifier = Modifier.fillMaxWidth())
                }
            }

            trending.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }, key = "trending-empty") {
                EmptyState(
                    message = s.extra2.emptyTrending,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                )
            }

            else -> itemsIndexed(
                items = trending,
                key = { index, item -> "$index|${item.apiName}|${item.url}" }
            ) { index, item ->
                Pressable(
                    onClick = { onOpenLive(item.apiName, item.url) },
                    onLongClick = { onLongPress(item) }
                ) {
                    RemotePosterCard(
                        title = item.name,
                        subtitle = item.apiName,
                        posterUrl = item.posterUrl,
                        index = index,
                        fillWidth = true,
                        rating = item.rating
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentChip(
    text: String,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val s = LocalStrings.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(InkSurfaceVariant)
            .heightIn(min = 36.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Pressable(onClick = onClick) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_set_history),
                    contentDescription = null,
                    tint = CloudMuted,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = text,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 190.dp)
                )
            }
        }
        Pressable(
            onClick = onRemove,
            modifier = Modifier.semantics { contentDescription = s.extra.remove }
        ) {
            Box(
                modifier = Modifier.size(34.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "×",
                    color = CloudMuted,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

/**
 * The compact provider filter. A sheet holds the list instead of a sideways
 * row, which would be hidden once a megarepo enables a dozen providers.
 */
@Composable
private fun ProviderFilterPill(label: String, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(InkSurfaceVariant)
                .padding(start = 10.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_set_layers),
                contentDescription = null,
                tint = CloudMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 150.dp)
            )
            Spacer(Modifier.width(2.dp))
            Icon(
                painter = painterResource(R.drawable.ic_set_expand),
                contentDescription = null,
                tint = CloudMuted,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun ProviderFilterSheet(
    providers: List<String>,
    selected: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val window = LocalBitWindow.current
    val sheetScrollMax = if (window.isLandscape) {
        (window.height * 0.48f).coerceIn(150.dp, 360.dp)
    } else {
        360.dp
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Tapping the empty area above the sheet dismisses it.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    .padding(12.dp)
                    .then(
                        if (window.isLandscape) Modifier.widthIn(max = 760.dp)
                        else Modifier
                    )
                    .navigationBarsPadding()
                    .glassSurface(SmoothCornerShape(24.dp), tint = InkSurface)
                    .padding(vertical = if (window.isCompactLandscape) 10.dp else 16.dp)
            ) {
                Text(
                    text = s.extra.filterProviders,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .heightIn(max = sheetScrollMax)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PickerChoiceChip(
                            label = s.extra3.allProviders,
                            selected = selected == null
                        ) { onSelect(null) }
                        providers.forEach { provider ->
                            PickerChoiceChip(
                                label = provider,
                                selected = selected == provider
                            ) { onSelect(provider) }
                        }
                    }
                }
            }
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
    state: LazyGridState,
    onOpenLive: (String, String) -> Unit,
    onLongPress: (LiveResult) -> Unit
) {
    val window = LocalBitWindow.current
    LazyVerticalGrid(
        state = state,
        columns = GridCells.Adaptive(minSize = rememberPosterMinWidth()),
        contentPadding = PaddingValues(bottom = window.bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        itemsIndexed(items, key = { _, item -> "${item.apiName}|${item.url}" }) { i, item ->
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
    val window = LocalBitWindow.current
    ShimmerGrid(count = 6, bottomPadding = window.bottomPadding)
}

@Composable
private fun SearchBar(query: String, placeholder: String, onQueryChange: (String) -> Unit) {
    val s = LocalStrings.current
    val focusManager = LocalFocusManager.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(50))
            .background(InkSurfaceVariant)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchGlyph(size = 20.dp, color = CloudMuted)
        Spacer(Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    color = CloudFaint,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
                    .semantics { contentDescription = placeholder }
            )
        }
        if (query.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Pressable(
                onClick = {
                    onQueryChange("")
                    focusManager.clearFocus()
                },
                modifier = Modifier.semantics { contentDescription = s.extra.remove }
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
        "nsfw" -> com.bitstream.app.engine.isNsfwType(t)
        else -> true
    }
}