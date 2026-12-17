package com.bitstream.app.ui.screens.genre

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bitstream.app.R
import com.bitstream.app.data.AppLanguage
import com.bitstream.app.engine.LiveResult
import com.bitstream.app.engine.TmdbGenres
import com.bitstream.app.engine.catchingCancellation
import com.bitstream.app.engine.searchLive
import com.bitstream.app.ui.components.EmptyState
import com.bitstream.app.ui.components.FitTitle
import com.bitstream.app.ui.components.GhostButton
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
import com.bitstream.app.ui.theme.SmoothCornerShape
import com.bitstream.app.ui.theme.rememberPosterMinWidth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Genre browser: pick Movies or Series, then a genre and a sort order, and page
 * through TMDB's discover results.
 *
 * Genre switching is a single horizontal strip of chips next to the media
 * switch, so it stays in one row and never scrolls out of reach. The results
 * sit in a horizontal pager: swiping left or right moves to the next genre,
 * tapping a chip jumps to it, and each genre keeps its own page of results.
 * Tapping a title opens a sheet with the matches from the enabled providers
 * instead of leaving for the search tab, so back returns to the same genre page.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenreScreen(
    onBack: () -> Unit,
    onSearch: (String) -> Unit,
    onOpenLive: (String, String) -> Unit,
    initialGenreName: String? = null,
    initialIsTv: Boolean = false
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val lang = remember { AppLanguage.current(context) }

    var isTv by rememberSaveable { mutableStateOf(initialIsTv) }
    var sortOrdinal by rememberSaveable { mutableIntStateOf(0) }
    val sort = TmdbGenres.Sort.values().getOrElse(sortOrdinal) { TmdbGenres.Sort.Popular }
    var sortMenu by remember { mutableStateOf(false) }

    var genreList by remember { mutableStateOf<List<TmdbGenres.Genre>>(emptyList()) }
    var genreLoading by remember { mutableStateOf(true) }
    var genreFailed by remember { mutableStateOf(false) }
    var genreReload by remember { mutableIntStateOf(0) }

    // Set when the screen was opened from a title's genre tag. The name is
    // matched to a genre once the list arrives, and the pager starts on it.
    var initialPending by rememberSaveable { mutableStateOf(!initialGenreName.isNullOrBlank()) }
    var startIndex by rememberSaveable { mutableIntStateOf(0) }
    // The title whose provider matches are shown in the sheet.
    var matchTitle by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isTv, genreReload) {
        genreLoading = true
        genreFailed = false
        val list = catchingCancellation { TmdbGenres.genres(isTv, lang) }.getOrNull()
        if (list == null) {
            genreFailed = true
        } else {
            genreList = list
        }
        genreLoading = false
    }

    // Match the tapped genre to a page index once the list is loaded. Page 0 is
    // "All", so a genre at index i sits on page i + 1.
    LaunchedEffect(genreList, genreFailed, initialPending) {
        if (!initialPending) return@LaunchedEffect
        val target = initialGenreName?.trim()?.lowercase()
        if (target.isNullOrEmpty()) {
            initialPending = false
            return@LaunchedEffect
        }
        if (genreList.isNotEmpty()) {
            var index = genreList.indexOfFirst { it.name.lowercase() == target }
            if (index < 0) {
                // Provider tags are usually English while the list is localized.
                // Genre ids do not depend on the language, so the English names
                // still resolve to the right chip.
                val english = catchingCancellation { TmdbGenres.genres(isTv, "en") }
                    .getOrNull()
                    .orEmpty()
                val id = english.firstOrNull { it.name.lowercase() == target }?.id
                if (id != null) index = genreList.indexOfFirst { it.id == id }
            }
            if (index >= 0) startIndex = index + 1
            initialPending = false
        } else if (genreFailed) {
            // Nothing to match against, so fall back to browsing everything.
            initialPending = false
        }
    }

    val waiting = initialPending || (genreLoading && genreList.isEmpty() && !genreFailed)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Pressable(onClick = onBack) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(InkSurfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "‹",
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            FitTitle(
                text = s.extra3.genresTitle,
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                minFontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Box {
                Pressable(onClick = { sortMenu = true }) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(50))
                            .background(InkSurfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_set_sort),
                            contentDescription = s.extra3.genreSort,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = sortMenu,
                    onDismissRequest = { sortMenu = false }
                ) {
                    TmdbGenres.Sort.values().forEach { option ->
                        SortMenuItem(
                            label = when (option) {
                                TmdbGenres.Sort.Popular -> s.extra3.genreSortPopular
                                TmdbGenres.Sort.TopRated -> s.extra3.genreSortTopRated
                                TmdbGenres.Sort.Newest -> s.extra3.genreSortNewest
                            },
                            selected = sort == option
                        ) {
                            sortOrdinal = option.ordinal
                            sortMenu = false
                        }
                    }
                }
            }
        }

        if (waiting) {
            Box(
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
        } else {
            GenreBody(
                isTv = isTv,
                onSelectType = { selected ->
                    if (selected != isTv) {
                        isTv = selected
                        // Genre ids differ between movies and series, so a tab
                        // change starts again from All.
                        startIndex = 0
                        initialPending = false
                    }
                },
                genreList = genreList,
                genreLoading = genreLoading,
                genreFailed = genreFailed,
                onRetryGenres = { genreReload++ },
                sort = sort,
                lang = lang,
                startIndex = startIndex,
                onSettledPage = { startIndex = it },
                onOpenTitle = { matchTitle = it }
            )
        }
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
                onSearch(title)
            }
        )
    }
}

/**
 * The media switch, the genre strip and the swipeable results pager.
 *
 * Every genre page owns its loading and paging state, so swiping to the next
 * genre is instant once its first page is cached, and the page the user came
 * from keeps its place.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GenreBody(
    isTv: Boolean,
    onSelectType: (Boolean) -> Unit,
    genreList: List<TmdbGenres.Genre>,
    genreLoading: Boolean,
    genreFailed: Boolean,
    onRetryGenres: () -> Unit,
    sort: TmdbGenres.Sort,
    lang: String,
    startIndex: Int,
    onSettledPage: (Int) -> Unit,
    onOpenTitle: (String) -> Unit
) {
    val s = LocalStrings.current
    val pages = remember(genreList) { listOf<Int?>(null) + genreList.map { it.id } }
    val pagerState = rememberPagerState(
        initialPage = startIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0)),
        pageCount = { pages.size }
    )
    val chipState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val selectedPage = pagerState.currentPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))

    // The first run is skipped so returning to the screen keeps the page the
    // user left on; a real media switch starts from All.
    var firstType by remember { mutableStateOf(true) }
    LaunchedEffect(isTv) {
        if (firstType) {
            firstType = false
        } else {
            pagerState.scrollToPage(0)
            chipState.scrollToItem(0)
        }
    }

    // Keep the active chip on screen when the page changes by swipe or tap.
    LaunchedEffect(pagerState.settledPage, pages.size) {
        val settled = pagerState.settledPage
        if (settled in pages.indices) {
            chipState.animateScrollToItem(settled)
            onSettledPage(settled)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompactMediaSwitch(
                moviesLabel = s.extra3.genreMovies,
                seriesLabel = s.extra3.genreSeries,
                isTv = isTv,
                onSelect = onSelectType
            )
            Spacer(Modifier.width(10.dp))
            LazyRow(
                state = chipState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(pages.size) { index ->
                    val label = if (index == 0) s.all else genreList.getOrNull(index - 1)?.name.orEmpty()
                    PickerChoiceChip(label = label, selected = selectedPage == index) {
                        scope.launch { pagerState.animateScrollToPage(index) }
                    }
                }
                if (genreLoading && genreList.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = BitCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else if (genreFailed && genreList.isEmpty()) {
                    item {
                        PickerChoiceChip(label = s.retry, selected = false) { onRetryGenres() }
                    }
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            key = { index -> pages.getOrNull(index)?.let { "genre-$it" } ?: "genre-all" }
        ) { page ->
            GenreResultPage(
                isTv = isTv,
                genreId = pages.getOrNull(page),
                sort = sort,
                lang = lang,
                onOpenTitle = onOpenTitle
            )
        }
    }
}

/** One genre's results, with its own paging and pull-to-refresh state. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GenreResultPage(
    isTv: Boolean,
    genreId: Int?,
    sort: TmdbGenres.Sort,
    lang: String,
    onOpenTitle: (String) -> Unit
) {
    val s = LocalStrings.current
    var items by remember { mutableStateOf<List<TmdbGenres.Item>>(emptyList()) }
    var page by remember { mutableIntStateOf(0) }
    var hasNext by remember { mutableStateOf(true) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    // Bumped on every reset so a cancelled in-flight page cannot clear the flag
    // the new load owns, or append to the fresh list.
    var generation by remember { mutableIntStateOf(0) }
    val gridState = rememberLazyGridState()

    suspend fun loadPage(gen: Int) {
        try {
            val nextPage = page + 1
            val result = TmdbGenres.browse(isTv, genreId, sort, nextPage, lang)
            if (gen != generation) return
            if (result.items.isNotEmpty()) {
                items = (items + result.items).distinctBy { it.name + "|" + it.year }
                page = nextPage
            }
            hasNext = result.hasNext && result.items.isNotEmpty()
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
        loadPage(generation)
    }

    LaunchedEffect(isTv, genreId, sort, reload) {
        generation++
        val gen = generation
        items = emptyList()
        page = 0
        hasNext = true
        failed = false
        loading = true
        loadPage(gen)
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
        modifier = Modifier.fillMaxSize()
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
                onAction = { reload++ }
            )

            items.isEmpty() -> EmptyState(message = s.extra3.genreEmpty)

            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = rememberPosterMinWidth()),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 40.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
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
                            GhostButton(text = s.retry) { reload++ }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The matches for a tapped title across the enabled providers. It replaces the
 * old jump to the search tab: the user stays on the genre page, opens the
 * detail straight from here, and back returns to where they were.
 */
@Composable
private fun ProviderMatchSheet(
    title: String,
    onDismiss: () -> Unit,
    onOpen: (LiveResult) -> Unit,
    onOpenSearch: () -> Unit
) {
    val s = LocalStrings.current
    var results by remember(title) { mutableStateOf<List<LiveResult>?>(null) }

    LaunchedEffect(title) {
        results = catchingCancellation { searchLive(title) }.getOrNull().orEmpty()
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
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.78f)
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
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodySmall,
                        color = CloudMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
                        message = s.extra3.genreMatchEmpty,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        action = s.extra3.genreMatchSearch,
                        onAction = onOpenSearch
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
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            itemsIndexed(
                                items = found,
                                key = { index, item -> "$index|${item.apiName}|${item.url}" }
                            ) { index, item ->
                                Pressable(onClick = { onOpen(item) }) {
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
private fun SortMenuItem(label: String, selected: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                color = if (selected) BitCyan else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        },
        onClick = onClick
    )
}

@Composable
private fun CompactMediaSwitch(
    moviesLabel: String,
    seriesLabel: String,
    isTv: Boolean,
    onSelect: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(InkSurface)
            .padding(3.dp)
    ) {
        SwitchTab(moviesLabel, selected = !isTv) { onSelect(false) }
        SwitchTab(seriesLabel, selected = isTv) { onSelect(true) }
    }
}

@Composable
private fun SwitchTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (selected) BitCyan else Color.Transparent)
                .padding(horizontal = 11.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) Ink else CloudMuted,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}
