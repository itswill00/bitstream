package com.bitstream.app.ui.screens.genre

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.R
import com.bitstream.app.engine.LiveResult
import com.bitstream.app.engine.TmdbGenres
import com.bitstream.app.engine.catchingCancellation
import com.bitstream.app.engine.searchLiveProgressive
import com.bitstream.app.ui.components.EmptyState
import com.bitstream.app.ui.components.GhostButton
import com.bitstream.app.ui.components.NoticeBus
import com.bitstream.app.ui.components.PickerChoiceChip
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.RemotePosterCard
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape
import com.bitstream.app.ui.theme.rememberPosterMinWidth
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.ui.tv.tvInitialFocus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * The compact genre control that sits beside the search field. When a genre is
 * active it shows that name and a cross to drop back to discovery; the sort
 * order lives in the picker sheet so this row stays on one line.
 */
@Composable
internal fun GenrePill(
    browsing: Boolean,
    selectedName: String,
    onOpenPicker: () -> Unit,
    onClear: () -> Unit
) {
    val s = LocalStrings.current
    Row(
        modifier = Modifier
            // Same height and corner as the search field, and a fixed width so
            // browsing never resizes it.
            .width(if (LocalIsTv.current) 170.dp else 120.dp)
            .height(38.dp)
            .clip(RoundedCornerShape(50))
            .background(if (browsing) BitCyan.copy(alpha = 0.18f) else InkSurfaceVariant),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Pressable(
            onClick = onOpenPicker,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 12.dp, end = if (browsing) 2.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_set_genre),
                    contentDescription = null,
                    tint = if (browsing) BitCyan else CloudMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (browsing) selectedName else s.extra3.genresEntry,
                    color = if (browsing) BitCyan else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!browsing) {
                    Spacer(Modifier.width(3.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_set_expand),
                        contentDescription = null,
                        tint = CloudMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        if (browsing) {
            Pressable(onClick = onClear, modifier = Modifier.semantics { contentDescription = s.clear }) {
                Box(
                    modifier = Modifier.width(34.dp).fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "×",
                        color = CloudMuted,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
            Spacer(Modifier.width(2.dp))
        }
    }
}

/**
 * Pages of the last genre browse, so coming back from a title keeps the grid and
 * its scroll position instead of starting over at page one.
 */
private object GenreMemory {
    var key: String? = null
    var items: List<TmdbGenres.Item> = emptyList()
    var page = 0
    var hasNext = true
}

/**
 * TMDB discover results for one genre, rendered inside the search page. It owns
 * its paging and pull-to-refresh state; tapping a title hands it to the caller,
 * which opens the provider match sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GenreResults(
    isTv: Boolean,
    genreId: Int?,
    sort: TmdbGenres.Sort,
    lang: String,
    onOpenTitle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val window = LocalBitWindow.current
    val requestKey = "$isTv|$genreId|$sort|$lang"
    val restored = remember { GenreMemory.key == requestKey && GenreMemory.items.isNotEmpty() }
    var items by remember {
        mutableStateOf(if (restored) GenreMemory.items else emptyList())
    }
    var page by remember { mutableIntStateOf(if (restored) GenreMemory.page else 0) }
    var hasNext by remember { mutableStateOf(!restored || GenreMemory.hasNext) }
    // Start in the loading state: the grid is not composed until the first
    // page arrives, so showing the empty state first also caused a scroll
    // request on an attached-but-not-laid-out grid below.
    var loading by remember { mutableStateOf(!restored) }
    // The request the grid's scroll position belongs to.
    var shownKey by rememberSaveable { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    // Bumped on every reset so a cancelled in-flight page cannot clear the flag
    // the new load owns, or append to the fresh list.
    var generation by remember { mutableIntStateOf(0) }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    suspend fun loadPage(gen: Int, scanEmpty: Boolean = false, replace: Boolean = false) {
        try {
            var nextPage = if (replace) 1 else page + 1
            var result = TmdbGenres.browse(isTv, genreId, sort, nextPage, lang)
            // The NSFW bucket filters TMDB's adult flag locally, so a page can be
            // empty while later pages still contain matches. Walk a couple of
            // pages before showing an empty state.
            var scanned = 0
            while (scanEmpty && result.items.isEmpty() && result.hasNext && scanned < 3) {
                nextPage++
                scanned++
                result = TmdbGenres.browse(isTv, genreId, sort, nextPage, lang)
            }
            if (gen != generation) return
            if (replace) {
                items = result.items.distinctBy { it.name + "|" + it.year }
            } else if (result.items.isNotEmpty()) {
                items = (items + result.items).distinctBy { it.name + "|" + it.year }
            }
            page = nextPage
            hasNext = result.hasNext && result.items.isNotEmpty()
            GenreMemory.key = requestKey
            GenreMemory.items = items
            GenreMemory.page = page
            GenreMemory.hasNext = hasNext
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            if (gen == generation) failed = true
        } finally {
            if (gen == generation) loading = false
        }
    }

    suspend fun loadNext() {
        if (loading || !hasNext) return
        loading = true
        failed = false
        loadPage(generation, scanEmpty = genreId == TmdbGenres.NSFW_GENRE_ID)
    }

    var handledReload by remember { mutableIntStateOf(reload) }
    LaunchedEffect(requestKey, reload) {
        val refresh = reload != handledReload
        handledReload = reload
        if (!refresh && GenreMemory.key == requestKey && GenreMemory.items.isNotEmpty()) {
            // The same browse as before: keep its pages and position.
            generation++
            items = GenreMemory.items
            page = GenreMemory.page
            hasNext = GenreMemory.hasNext
            loading = false
            failed = false
            if (shownKey != requestKey) gridState.requestScrollToItem(0)
            shownKey = requestKey
            return@LaunchedEffect
        }
        if (refresh) {
            // Ask TMDB again, keeping the grid until the new first page arrives.
            TmdbGenres.forgetPages(isTv, genreId, sort, lang)
            generation++
            val gen = generation
            failed = false
            loading = true
            loadPage(gen, scanEmpty = genreId == TmdbGenres.NSFW_GENRE_ID, replace = true)
            refreshing = false
            gridState.requestScrollToItem(0)
            if (failed && items.isNotEmpty()) NoticeBus.show(s.errorLoading)
            return@LaunchedEffect
        }
        // Request the reset instead of suspending on the first layout: on the
        // initial load the grid is still showing the loading state and has no
        // layout to scroll yet.
        gridState.requestScrollToItem(0)
        shownKey = requestKey
        generation++
        val gen = generation
        items = emptyList()
        page = 0
        hasNext = true
        failed = false
        loading = true
        loadPage(gen, scanEmpty = genreId == TmdbGenres.NSFW_GENRE_ID)
        refreshing = false
    }

    // Load the next page when the last row comes into view.
    LaunchedEffect(gridState, items.size, hasNext) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .distinctUntilChanged()
            .collect { last ->
                if (last >= 0 && hasNext && last >= items.size - 5) loadNext()
            }
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            refreshing = true
            reload++
        },
        modifier = modifier.fillMaxSize()
    ) {
        when {
            items.isEmpty() && loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = BitCyan,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(22.dp)
                )
            }

            items.isEmpty() && failed -> EmptyState(
                message = s.extra3.genreLoadFailed,
                action = s.retry,
                onAction = { scope.launch { loadNext() } }
            )

            items.isEmpty() -> EmptyState(message = s.extra3.genreEmpty)

            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = rememberPosterMinWidth()),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = window.bottomPadding),
                horizontalArrangement = Arrangement.spacedBy(
                    if (window.isCompactLandscape) 10.dp else 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(
                    if (window.isCompactLandscape) 12.dp else 18.dp
                )
            ) {
                itemsIndexed(
                    items = items,
                    key = { index, item -> "$index|${item.name}|${item.year}" }
                ) { index, item ->
                    Pressable(onClick = { onOpenTitle(item.name) }) {
                        RemotePosterCard(
                            title = item.name,
                            subtitle = item.year?.toString().orEmpty(),
                            posterUrl = item.posterUrl,
                            index = index,
                            fillWidth = true,
                            rating = item.rating
                        )
                    }
                }
                if (loading) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = BitCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                } else if (failed) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            GhostButton(text = s.retry) {
                                scope.launch { loadNext() }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The genre picker. Every genre is laid out at once in a wrapping grid instead
 * of a strip that has to be swiped, and the Movies/Series switch lives here too.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GenrePickerSheet(
    isTv: Boolean,
    onSelectType: (Boolean) -> Unit,
    genres: List<TmdbGenres.Genre>,
    loading: Boolean,
    failed: Boolean,
    onRetry: () -> Unit,
    selectedGenreId: Int,
    onSelectGenre: (Int?) -> Unit,
    sort: TmdbGenres.Sort,
    onSelectSort: (TmdbGenres.Sort) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val window = LocalBitWindow.current
    val isTvMode = LocalIsTv.current
    val firstFocus = remember { FocusRequester() }
    // The scroll area must fit a short landscape window: title, switch and
    // sort already spend part of the height before the chips start.
    val genreScrollMax = if (window.isLandscape) {
        (window.height * 0.44f).coerceIn(150.dp, 340.dp)
    } else {
        340.dp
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
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(12.dp)
                    .navigationBarsPadding()
                    .glassSurface(SmoothCornerShape(24.dp), tint = InkSurface)
                    .padding(vertical = if (window.isCompactLandscape) 10.dp else 16.dp)
            ) {
                Text(
                    text = s.extra3.genresTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(SmoothCornerShape(50.dp))
                        .background(InkSurfaceVariant)
                        .padding(4.dp)
                ) {
                    PickerTab(s.extra3.genreMovies, selected = !isTv, Modifier.weight(1f)) {
                        onSelectType(false)
                    }
                    PickerTab(s.extra3.genreSeries, selected = isTv, Modifier.weight(1f)) {
                        onSelectType(true)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .heightIn(max = genreScrollMax)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                ) {
                    Text(
                        text = s.extra3.genreSort,
                        style = MaterialTheme.typography.labelLarge,
                        color = CloudMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PickerChoiceChip(
                            label = s.extra3.genreSortPopular,
                            selected = sort == TmdbGenres.Sort.Popular
                        ) { onSelectSort(TmdbGenres.Sort.Popular) }
                        PickerChoiceChip(
                            label = s.extra3.genreSortTopRated,
                            selected = sort == TmdbGenres.Sort.TopRated
                        ) { onSelectSort(TmdbGenres.Sort.TopRated) }
                        PickerChoiceChip(
                            label = s.extra3.genreSortNewest,
                            selected = sort == TmdbGenres.Sort.Newest
                        ) { onSelectSort(TmdbGenres.Sort.Newest) }
                    }
                    Spacer(Modifier.height(14.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PickerChoiceChip(
                            label = s.all,
                            selected = selectedGenreId == 0,
                            modifier = Modifier.tvInitialFocus(firstFocus, enabled = isTvMode)
                        ) {
                            onSelectGenre(null)
                        }
                        if (InterfacePrefs.nsfwEnabled(LocalContext.current)) {
                            PickerChoiceChip(
                                label = s.extra4.nsfwLabel,
                                selected = selectedGenreId == TmdbGenres.NSFW_GENRE_ID
                            ) {
                                onSelectGenre(TmdbGenres.NSFW_GENRE_ID)
                            }
                        }
                        genres.forEach { genre ->
                            PickerChoiceChip(
                                label = genre.name,
                                selected = selectedGenreId == genre.id
                            ) { onSelectGenre(genre.id) }
                        }
                    }
                    when {
                        loading && genres.isEmpty() -> {
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    color = BitCyan,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        failed && genres.isEmpty() -> {
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = s.extra3.genreListFailed,
                                    color = CloudMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(10.dp))
                                GhostButton(text = s.retry, onClick = onRetry)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The matches for a tapped title across the enabled providers, so opening a
 * genre result goes straight to its detail page and back returns to the same
 * results instead of bouncing through the search tab.
 */
@Composable
internal fun ProviderMatchSheet(
    title: String,
    onDismiss: () -> Unit,
    onOpen: (LiveResult) -> Unit,
    onOpenSearch: () -> Unit
) {
    val s = LocalStrings.current
    val window = LocalBitWindow.current
    val isTvMode = LocalIsTv.current
    val firstFocus = remember { FocusRequester() }
    var results by remember(title) { mutableStateOf<List<LiveResult>?>(null) }
    var searching by remember(title) { mutableStateOf(true) }
    var failed by remember(title) { mutableStateOf(false) }
    var attempt by remember(title) { mutableIntStateOf(0) }

    LaunchedEffect(title, attempt) {
        searching = true
        failed = false
        results = null
        catchingCancellation {
            searchLiveProgressive(title) { allFailed, _ -> failed = allFailed }.collect {
                results = it
            }
        }
        searching = false
        if (results == null) results = emptyList()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            // The sheet must reach the real bottom edge; with the default the
            // window is already inset and navigationBarsPadding double-pads it.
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
                    .widthIn(max = 860.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(if (window.isCompactLandscape) 0.90f else 0.78f)
                    .padding(12.dp)
                    .navigationBarsPadding()
                    .glassSurface(SmoothCornerShape(24.dp), tint = InkSurface)
                    .padding(top = 16.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = s.extra3.genreMatchTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodySmall,
                            color = CloudMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        // More sources may still add matches.
                        if (searching && results != null) {
                            Spacer(Modifier.width(8.dp))
                            CircularProgressIndicator(
                                color = BitCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                val found = results
                when {
                    found == null -> Box(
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

                    found.isEmpty() -> EmptyState(
                        message = if (failed) s.errorLoading else s.extra3.genreMatchEmpty,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        action = if (failed) s.retry else s.extra3.genreMatchSearch,
                        onAction = { if (failed) attempt++ else onOpenSearch() }
                    )

                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = rememberPosterMinWidth()),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = 12.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(
                                if (window.isCompactLandscape) 10.dp else 12.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(
                                if (window.isCompactLandscape) 12.dp else 16.dp
                            )
                        ) {
                            itemsIndexed(
                                items = found,
                                key = { index, item -> "$index|${item.apiName}|${item.url}" }
                            ) { index, item ->
                                Pressable(
                                    onClick = { onOpen(item) },
                                    modifier = if (index == 0 && isTvMode) {
                                        Modifier.tvInitialFocus(firstFocus, enabled = true)
                                    } else {
                                        Modifier
                                    }
                                ) {
                                    RemotePosterCard(
                                        title = item.name,
                                        subtitle = item.apiName,
                                        posterUrl = item.posterUrl,
                                        index = index,
                                        fillWidth = true,
                                        rating = item.rating,
                                        forceSubtitle = true
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            GhostButton(text = s.extra3.genreMatchSearch, onClick = onOpenSearch)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerTab(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Pressable(
        onClick = onClick,
        modifier = modifier.semantics { this.selected = selected }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(if (selected) BitCyan else InkSurfaceVariant)
                .padding(vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) Ink else CloudMuted,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
