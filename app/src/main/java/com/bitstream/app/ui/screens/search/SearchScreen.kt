package com.bitstream.app.ui.screens.search

import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bitstream.app.ui.tv.tvInitialFocus
import com.bitstream.app.ui.tv.leaveField
import com.bitstream.app.ui.tv.tvRemembersFocus
import com.bitstream.app.R
import com.bitstream.app.data.AppLanguage
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.data.RecentSearches
import com.bitstream.app.data.SearchPrefs
import com.bitstream.app.engine.Engine
import com.bitstream.app.engine.LiveResult
import com.bitstream.app.engine.ProviderPrefs
import com.bitstream.app.engine.TmdbGenres
import com.bitstream.app.engine.catchingCancellation
import com.bitstream.app.engine.HomeFeedCache
import com.bitstream.app.engine.homeProviders
import com.bitstream.app.engine.ALL_PROVIDERS
import com.bitstream.app.engine.loadHomeFeed
import com.bitstream.app.engine.providerNames
import com.bitstream.app.engine.searchLiveProgressive
import com.bitstream.app.ui.components.BackButton
import com.bitstream.app.ui.components.ConfirmDialog
import com.bitstream.app.ui.components.EmptyState
import com.bitstream.app.ui.components.MediaActionSheet
import com.bitstream.app.ui.components.NoticeBus
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.ProviderPickerPill
import com.bitstream.app.ui.components.ProviderPickerSheet
import com.bitstream.app.ui.components.RemotePosterCard
import com.bitstream.app.ui.components.SearchGlyph
import com.bitstream.app.ui.components.ShimmerBox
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
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.ui.tv.TvFocusColor
import kotlinx.coroutines.delay

/** Keeps the last search result set alive across detail pushes and tab switches. */
private class SearchMemory {
    var liveQuery: String = ""
    var live: List<LiveResult> = emptyList()
    /** True only after every provider finished for [liveQuery]. */
    var completed: Boolean = false
    var selectedApi: String? = null
    var selectedType: String? = null
    var providerVersion: Int = -1
    var nsfwAllowed: Boolean = false

    companion object {
        val tab = SearchMemory()

        // Searches opened from a title stay apart, so the tab keeps its own.
        val page = SearchMemory()
    }
}

@Composable
fun SearchScreen(
    onOpenLive: (String, String) -> Unit,
    /** Set when this search was opened over another page, which Back returns to. */
    onBack: (() -> Unit)? = null,
    onOpenSources: () -> Unit = {}
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current
    val lang = remember { AppLanguage.current(context) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val isTv = LocalIsTv.current
    val pageBackFocus = remember { FocusRequester() }
    val engineState by Engine.state.collectAsState()
    val interfaceRevision = InterfacePrefs.revision
    val providerVersion = ProviderPrefs.version
    val nsfwAllowed = remember(interfaceRevision) { InterfacePrefs.nsfwEnabled(context) }
    val isTab = onBack == null
    val focusPage = if (isTab) "search" else "search-page"
    val memory = if (isTab) SearchMemory.tab else SearchMemory.page
    var query by rememberSaveable { mutableStateOf(if (isTab) RecentSearches.lastQuery else "") }
    val memorySame = remember {
        memory.liveQuery == query.trim() &&
            memory.providerVersion == providerVersion &&
            memory.nsfwAllowed == nsfwAllowed
    }
    val memoryFresh = remember { memorySame && memory.completed }
    var live by remember {
        mutableStateOf(if (memorySame) memory.live else emptyList())
    }
    // The query whose search has finished; anything else is still pending.
    var completedQuery by remember { mutableStateOf(if (memoryFresh) query.trim() else "") }
    var searchFailed by remember { mutableStateOf(false) }
    // Some providers answered and some did not; Search runs again for the rest.
    var searchPartialFailure by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var searchActive by remember { mutableStateOf(false) }
    // Saved filters belong to the tab; a search from a title looks everywhere.
    val savedFilterProvider = remember { if (isTab) SearchPrefs.provider(context) else null }
    val savedFilterType = remember { if (isTab) SearchPrefs.type(context) else null }
    var selectedApi by remember {
        mutableStateOf(if (memoryFresh) memory.selectedApi else savedFilterProvider)
    }
    var selectedType by remember {
        mutableStateOf(if (memoryFresh) memory.selectedType else savedFilterType)
    }
    var skipInitialSearch by remember { mutableStateOf(memoryFresh) }
    var searchEpoch by remember { mutableIntStateOf(0) }
    var handledSearchEpoch by remember { mutableIntStateOf(0) }
    val searchFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (SearchRequest.consumeFocus()) {
            // Wait for the field to be placed before asking for the keyboard.
            withFrameNanos { }
            runCatching { searchFocus.requestFocus() }
        }
    }
    LaunchedEffect(Unit) {
        SearchRequest.consume()?.let { requested ->
            // A request from another screen is a new search, never a restored one.
            skipInitialSearch = false
            query = requested
        }
    }
    val gridState = rememberLazyGridState()
    // Scrolling the results puts the keyboard away. A remote scrolls by moving
    // focus, which must stay.
    LaunchedEffect(gridState, isTv) {
        if (isTv) return@LaunchedEffect
        snapshotFlow { gridState.isScrollInProgress }
            .collect { scrolling -> if (scrolling) focusManager.clearFocus() }
    }
    var lastGridQuery by rememberSaveable { mutableStateOf(query.trim()) }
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
            // A restored search query must not keep covering the genre results.
            query = ""
            if (!isTv) focusManager.clearFocus()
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
        if (!nsfwAllowed && selectedType == "nsfw") selectedType = null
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
            if (match == null) NoticeBus.show(s.extra4.genreNotFound(pendingGenreName.orEmpty()))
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
    val pinnedProviders = remember(interfaceRevision, InterfacePrefs.pinRevision, providerOptions) {
        InterfacePrefs.pinnedProviders(context).filter { it in providerOptions }
    }
    val homeCapable = remember(providerVersion) { homeProviders().toSet() }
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
        if (isTab) RecentSearches.lastQuery = query
        if (query.trim() != lastGridQuery) {
            // The result grid is detached while a search is loading, so a
            // suspending reset here could delay the effect. Request it instead.
            gridState.requestScrollToItem(0)
            lastGridQuery = query.trim()
        }
    }
    LaunchedEffect(live, selectedApi, selectedType, providerVersion, nsfwAllowed) {
        memory.live = live
        memory.selectedApi = selectedApi
        memory.selectedType = selectedType
        memory.providerVersion = providerVersion
        memory.nsfwAllowed = nsfwAllowed
    }
    LaunchedEffect(selectedApi, selectedType) {
        if (!isTab) return@LaunchedEffect
        SearchPrefs.setProvider(context, selectedApi)
        SearchPrefs.setType(context, selectedType)
    }
    LaunchedEffect(live, selectedApi, selectedType, searchActive, completedQuery) {
        // Keep the user's chosen filter while providers are still arriving; only
        // drop a scope that is truly absent once the search has completed.
        if (!searchActive && live.isNotEmpty() && completedQuery == query.trim()) {
            if (selectedApi != null && live.none { it.apiName == selectedApi }) {
                selectedApi = null
            }
            if (selectedType != null && !typeBuckets.contains(selectedType)) {
                selectedType = null
            }
        }
    }

    // The header counts the providers that are actually enabled. engineState
    // .providers is every registered API, enabled or not, so it lied after the
    // user turned sources off.
    val activeProviders = remember(engineState.providers, providerVersion) {
        providerNames().size
    }
    val hasProviders = activeProviders > 0

    // Keyed on the trimmed query, so a trailing space does not restart a search.
    LaunchedEffect(query.trim(), hasProviders, providerVersion, interfaceRevision, searchEpoch) {
        val immediate = searchEpoch != handledSearchEpoch
        handledSearchEpoch = searchEpoch
        if (skipInitialSearch) {
            skipInitialSearch = false
            if (query.trim().isNotEmpty() && hasProviders) return@LaunchedEffect
        }
        val trimmed = query.trim()
        if (trimmed.isNotEmpty() && hasProviders) {
            // Coming back mid-search, or searching again, keeps what is on screen.
            val resuming = live.isNotEmpty() && memory.liveQuery == trimmed &&
                memory.providerVersion == providerVersion &&
                memory.nsfwAllowed == nsfwAllowed
            searchActive = true
            completedQuery = ""
            searchFailed = false
            searchPartialFailure = false
            if (!resuming) {
                loading = true
                live = emptyList()
                memory.live = emptyList()
            }
            memory.liveQuery = trimmed
            memory.completed = false
            if (!immediate) delay(350)
            var lastUiAt = 0L
            var pending: List<LiveResult>? = null
            fun applyPartial(partial: List<LiveResult>) {
                live = partial.filter {
                    nsfwAllowed || !com.bitstream.app.engine.isNsfwContent(it.apiName, it.type)
                }
                memory.live = live
                if (live.isNotEmpty()) loading = false
            }
            searchLiveProgressive(trimmed, onFinished = { allFailed, someFailed ->
                searchFailed = allFailed
                searchPartialFailure = someFailed
            }).collect { partial ->
                pending = partial
                if (resuming && partial.size < live.size) return@collect
                val now = android.os.SystemClock.uptimeMillis()
                if (live.isEmpty() || now - lastUiAt >= 90L) {
                    applyPartial(partial)
                    lastUiAt = now
                    pending = null
                }
            }
            pending?.let { applyPartial(it) }
            loading = false
            searchActive = false
            completedQuery = trimmed
            // An offline search is not a finished one: returning should try again.
            memory.completed = !searchFailed
            if (live.isNotEmpty()) {
                // Debounced search runs while the user is still typing. Wait a
                // moment before recording the query, otherwise every prefix that
                // produced results would fill the recent history. An explicit
                // submit is already deliberate, so record it right away.
                if (!immediate) delay(1_200)
                RecentSearches.add(context, trimmed)
                recentVersion++
            }
        } else {
            live = emptyList()
            memory.live = emptyList()
            memory.liveQuery = ""
            memory.completed = false
            completedQuery = ""
            searchFailed = false
            searchPartialFailure = false
            loading = false
            searchActive = false
        }
    }

    // The keyboard's Search key only restarts a search that is not already
    // running or on screen, so results do not blink away.
    val submitSearch: () -> Unit = {
        focusManager.leaveField(isTv, keyboard)
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            RecentSearches.add(context, trimmed)
            recentVersion++
            val running = searchActive && memory.liveQuery == trimmed
            val shownAlready = completedQuery == trimmed && live.isNotEmpty() &&
                !searchPartialFailure
            if (!running && !shownAlready) searchEpoch++
        }
    }
    // Back clears the search first, then leaves the tab.
    BackHandler(enabled = onBack == null && (query.isNotBlank() || browsingGenre)) {
        query = ""
        browsingGenre = false
        selectedGenreId = 0
        if (!isTv) focusManager.clearFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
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
                if (onBack != null) {
                    BackButton(onBack, Modifier.tvInitialFocus(pageBackFocus, enabled = isTv))
                    Spacer(Modifier.width(10.dp))
                }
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
                        focusRequester = searchFocus,
                        onQueryChange = { query = it },
                        onSearch = submitSearch
                    )
                }
                Spacer(Modifier.width(8.dp))
                GenrePill(
                    // The genre does not apply while a search is shown.
                    browsing = browsingGenre && !searching,
                    selectedName = selectedName,
                    onOpenPicker = {
                        if (!isTv) focusManager.clearFocus()
                        pickerOpen = true
                    },
                    onClear = {
                        browsingGenre = false
                        selectedGenreId = 0
                    }
                )
            }
        } else {
            // Level with the Library title, so switching tabs does not jump.
            Spacer(Modifier.height(if (onBack == null) 18.dp else 8.dp))
            // The provider count shares the title row; it does not need a line of
            // its own above the field the user came for.
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    BackButton(onBack, Modifier.tvInitialFocus(pageBackFocus, enabled = isTv))
                    Spacer(Modifier.width(12.dp))
                }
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
                        focusRequester = searchFocus,
                        onQueryChange = { query = it },
                        onSearch = submitSearch
                    )
                }
                Spacer(Modifier.width(8.dp))
                GenrePill(
                    // The genre does not apply while a search is shown.
                    browsing = browsingGenre && !searching,
                    selectedName = selectedName,
                    onOpenPicker = {
                        if (!isTv) focusManager.clearFocus()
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
                    focusPage = focusPage,
                    recentVersion = recentVersion,
                    hasProviders = hasProviders,
                    providerVersion = providerVersion,
                    onPickQuery = {
                        query = it
                        searchEpoch++
                    },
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
                !hasProviders && !engineState.syncing -> EmptyState(
                    s.extra3.emptyNoSources,
                    action = s.extra2.navExtensions,
                    onAction = onOpenSources
                )
                live.isEmpty() && (loading || searchActive || completedQuery != query.trim()) ->
                    SkeletonGrid()
                live.isNotEmpty() -> {
                    // Landscape folds the result count, provider filter and type
                    // chips onto one scrollable line. Portrait wraps them, so no
                    // chip hides off screen.
                    val compactFilters = window.isLandscape
                    if (compactFilters) {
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
                            if (searchActive) SearchingDot()
                            if (providerOptions.size > 1 || selectedApi != null) {
                                ProviderPickerPill(
                                    label = selectedApi ?: s.extra3.allProviders,
                                    onClick = { providerSheet = true }
                                )
                            }
                            if (typeBuckets.size > 1 || selectedType != null) {
                                FilterChip(s.all, selectedType == null) { selectedType = null }
                                typeBuckets.forEach { bucket ->
                                    val label = when (bucket) {
                                        "movie" -> s.extra.typeMovies
                                        "series" -> s.extra.typeSeries
                                        "nsfw" -> s.extra4.nsfwLabel
                                        "live" -> s.extra4.sourceTypeLive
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
                            if (searchActive) {
                                Spacer(Modifier.width(8.dp))
                                SearchingDot()
                            }
                            if (providerOptions.size > 1 || selectedApi != null) {
                                Spacer(Modifier.width(10.dp))
                                ProviderPickerPill(
                                    label = selectedApi ?: s.extra3.allProviders,
                                    onClick = { providerSheet = true }
                                )
                            }
                        }
                        if (typeBuckets.size > 1 || selectedType != null) {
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
                                        "live" -> s.extra4.sourceTypeLive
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
                        if (searchActive) {
                            // Filters can be stale while providers are still arriving;
                            // do not claim they exclude everything until the search ends.
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = BitCyan,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        } else {
                            // Results exist, the filters just exclude all of them.
                            EmptyState(s.extra2.noFilterMatch)
                        }
                    } else {
                        ResultGrid(
                            typed,
                            gridState,
                            focusPage,
                            onOpenLive = { api, url ->
                                val trimmed = query.trim()
                                if (trimmed.isNotEmpty()) {
                                    RecentSearches.add(context, trimmed)
                                    recentVersion++
                                }
                                onOpenLive(api, url)
                            }
                        ) { actionItem = it }
                    }
                }
                searchFailed -> EmptyState(
                    s.extra3.errorNetwork,
                    action = s.retry,
                    onAction = { searchEpoch++ }
                )
                else -> EmptyState(s.noResults(query.trim()))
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
                    // Genre ids differ between movies and series, so find the
                    // same genre by name in the new list.
                    pendingGenreName = genreList.firstOrNull { it.id == selectedGenreId }?.name
                    genreList = emptyList()
                    genreIsTv = selected
                    if (selectedGenreId != TmdbGenres.NSFW_GENRE_ID) selectedGenreId = 0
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
                // A remote returns to the genre button the dialog came from.
                if (!isTv) focusManager.clearFocus()
            },
            sort = sort,
            onSelectSort = {
                sortOrdinal = it.ordinal
                // Sorting is browsing: show it behind the sheet.
                browsingGenre = true
                query = ""
            },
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
                searchEpoch++
            }
        )
    }

    if (providerSheet) {
        ProviderPickerSheet(
            title = s.extra.filterProviders,
            providers = providerOptions,
            selected = selectedApi,
            allLabel = s.extra3.allProviders,
            pinned = pinnedProviders.toSet(),
            onTogglePin = { name -> InterfacePrefs.togglePinnedProvider(context, name) },
            pinnable = homeCapable,
            onSelect = { api ->
                selectedApi = api
                providerSheet = false
            },
            onDismiss = { providerSheet = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
/** Small spinner while slower providers are still answering. */
@Composable
private fun SearchingDot() {
    CircularProgressIndicator(
        color = BitCyan,
        strokeWidth = 2.dp,
        modifier = Modifier.size(14.dp)
    )
}

@Composable
private fun BlankState(
    state: LazyGridState,
    focusPage: String,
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
    var trendingRetry by remember { mutableIntStateOf(0) }
    val trending by produceState<List<LiveResult>>(
        trendingStart,
        hasProviders,
        providerVersion,
        blankRevision,
        trendingRetry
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

    val compact = window.isCompactLandscape
    val emptyHeight = if (compact) 96.dp else 180.dp
    // The recents live in the same scrolling grid as the trending titles, so a
    // long list pushes the section down instead of squeezing or covering it.
    LazyVerticalGrid(
        state = state,
        columns = GridCells.Adaptive(minSize = rememberPosterMinWidth()),
        contentPadding = PaddingValues(bottom = window.bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 18.dp),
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
                if (window.isLandscape || !window.isWide) {
                    // A short landscape or phone-width window keeps recents to
                    // one scrollable strip instead of letting a long history wrap
                    // into a wall that pushes the trending grid off screen.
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
                        .heightIn(min = emptyHeight)
                )
            }

            trendingLoading -> repeat(6) {
                item(key = "trending-skeleton-$it") {
                    ShimmerPosterCard(modifier = Modifier.fillMaxWidth())
                }
            }

            trending.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }, key = "trending-empty") {
                EmptyState(
                    message = s.extra3.emptyTrending,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = emptyHeight),
                    action = s.retry,
                    onAction = {
                        trendingLoading = true
                        trendingRetry++
                    }
                )
            }

            else -> itemsIndexed(
                items = trending,
                key = { index, item -> "$index|${item.apiName}|${item.url}" }
            ) { index, item ->
                Pressable(
                    onClick = { onOpenLive(item.apiName, item.url) },
                    onLongClick = { onLongPress(item) },
                    modifier = Modifier.tvRemembersFocus(focusPage, "${item.apiName}|${item.url}")
                ) {
                    RemotePosterCard(
                        title = item.name,
                        subtitle = item.apiName,
                        posterUrl = item.posterUrl,
                        index = index,
                        fillWidth = true,
                        rating = item.rating,
                        autoSizeTitle = false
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
    Pressable(
        onClick = onClick,
        modifier = Modifier.semantics { this.selected = selected }
    ) {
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
    focusPage: String,
    onOpenLive: (String, String) -> Unit,
    onLongPress: (LiveResult) -> Unit
) {
    val window = LocalBitWindow.current
    val compact = window.isCompactLandscape
    // Results arrive provider by provider. Grouping them under the extension
    // name keeps a long mixed list readable and stops every poster repeating
    // the same provider subtitle.
    val groups = remember(items) {
        items.groupBy { it.apiName.ifBlank { "?" } }.toList()
    }
    var cardIndex = 0
    LazyVerticalGrid(
        state = state,
        columns = GridCells.Adaptive(minSize = rememberPosterMinWidth()),
        contentPadding = PaddingValues(bottom = window.bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 18.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        groups.forEach { (provider, groupItems) ->
            item(
                key = "header|$provider",
                span = { GridItemSpan(maxLineSpan) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = provider,
                        color = CloudMuted,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = groupItems.size.toString(),
                        color = CloudFaint,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            itemsIndexed(
                groupItems,
                key = { _, item -> "${item.apiName}|${item.url}" }
            ) { _, item ->
                val index = cardIndex++
                Pressable(
                    onClick = { onOpenLive(item.apiName, item.url) },
                    onLongClick = { onLongPress(item) },
                    modifier = Modifier.tvRemembersFocus(focusPage, "${item.apiName}|${item.url}")
                ) {
                    RemotePosterCard(
                        title = item.name,
                        subtitle = "",
                        posterUrl = item.posterUrl,
                        index = index,
                        fillWidth = true,
                        rating = item.rating,
                        autoSizeTitle = false
                    )
                }
            }
        }
    }
}

@Composable
private fun SkeletonGrid() {
    val window = LocalBitWindow.current
    Column {
        // The filter chips above the results, so the grid does not jump down.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) {
                ShimmerBox(modifier = Modifier.width(72.dp).height(34.dp), corner = 17.dp)
            }
        }
        Spacer(Modifier.height(12.dp))
        ShimmerGrid(count = 6, bottomPadding = window.bottomPadding)
    }
}

@Composable
private fun SearchBar(
    query: String,
    placeholder: String,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit
) {
    val s = LocalStrings.current
    val focusManager = LocalFocusManager.current
    val isTv = LocalIsTv.current
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .onFocusChanged { focused = it.hasFocus }
            .then(
                if (isTv && focused) {
                    Modifier.border(3.dp, TvFocusColor, shape)
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(InkSurfaceVariant)
            .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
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
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Search,
                    showKeyboardOnFocus = !isTv
                ),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                modifier = Modifier.fillMaxWidth()
                    .focusRequester(focusRequester)
                    // The label only while empty, or it hides the typed text from TalkBack.
                    .then(if (query.isEmpty()) Modifier.semantics { contentDescription = placeholder } else Modifier)
            )
        }
        if (query.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            Pressable(
                onClick = {
                    onQueryChange("")
                    // The keyboard stays for the next query; a remote needs
                    // somewhere to go once this button is gone.
                    if (isTv) focusRequester.requestFocus()
                },
                modifier = Modifier.semantics { contentDescription = s.clear }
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
private val SEARCH_TYPE_BUCKETS = listOf("movie", "series", "anime", "live")
private val SEARCH_MOVIE_TYPES = setOf("Movie", "AnimeMovie", "Torrent", "Video")
private val SEARCH_SERIES_TYPES = setOf(
    "TvSeries", "AsianDrama", "Cartoon", "Documentary", "Others", "OVA", "ONA"
)
private val SEARCH_ANIME_TYPES = setOf("Anime", "AnimeMovie", "OVA", "ONA")
private val SEARCH_LIVE_TYPES = setOf("Live")

private fun matchesSearchType(type: String?, bucket: String?): Boolean {
    if (bucket == null) return true
    val t = type.orEmpty()
    return when (bucket) {
        "movie" -> t in SEARCH_MOVIE_TYPES
        "series" -> t in SEARCH_SERIES_TYPES
        "anime" -> t in SEARCH_ANIME_TYPES
        "live" -> t in SEARCH_LIVE_TYPES
        "nsfw" -> com.bitstream.app.engine.isNsfwType(t)
        else -> true
    }
}