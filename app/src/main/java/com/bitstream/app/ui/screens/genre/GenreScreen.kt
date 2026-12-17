package com.bitstream.app.ui.screens.genre

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitstream.app.R
import com.bitstream.app.data.AppLanguage
import com.bitstream.app.engine.TmdbGenres
import com.bitstream.app.engine.catchingCancellation
import com.bitstream.app.ui.components.EmptyState
import com.bitstream.app.ui.components.FitTitle
import com.bitstream.app.ui.components.GhostButton
import com.bitstream.app.ui.components.PickerChoiceChip
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.RemotePosterCard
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

/**
 * Genre browser: pick Movies or Series, then a genre and a sort order, and page
 * through TMDB's discover results. Tapping a title runs a provider search for
 * its name, because the app has no TMDB provider to open.
 *
 * The tabs and the genre chips live in the grid's first item instead of a fixed
 * header, so the full genre list is visible without permanently taking the top
 * of the screen from the results: they scroll away as soon as the user scrolls.
 * The sort control sits in the title bar, where a single icon replaces a whole
 * row of chips.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GenreScreen(
    onBack: () -> Unit,
    onSearch: (String) -> Unit,
    initialGenreName: String? = null,
    initialIsTv: Boolean = false
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val lang = remember { AppLanguage.current(context) }

    var isTv by remember { mutableStateOf(initialIsTv) }
    var sort by remember { mutableStateOf(TmdbGenres.Sort.Popular) }
    var sortMenu by remember { mutableStateOf(false) }
    var selectedGenre by remember { mutableStateOf<Int?>(null) }
    // Set when the screen was opened from a title's genre tag; the name is matched
    // to an id once the genre list arrives.
    var initialPending by remember { mutableStateOf(!initialGenreName.isNullOrBlank()) }
    var firstTabEffect by remember { mutableStateOf(true) }

    var genreList by remember { mutableStateOf<List<TmdbGenres.Genre>>(emptyList()) }
    var genreLoading by remember { mutableStateOf(true) }
    var genreFailed by remember { mutableStateOf(false) }
    var genreReload by remember { mutableIntStateOf(0) }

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

    // A genre id means something different for movies and series, so switching
    // the tab returns to "All" instead of reusing an id from the other list. The
    // first run is skipped so it does not clear the genre this screen was opened
    // with.
    LaunchedEffect(isTv) {
        if (firstTabEffect) {
            firstTabEffect = false
        } else {
            selectedGenre = null
            initialPending = false
        }
    }

    // Match the genre the user tapped on a title to an id in the loaded list.
    LaunchedEffect(genreList, genreFailed, initialPending) {
        if (!initialPending) return@LaunchedEffect
        val target = initialGenreName?.trim()?.lowercase()
        if (target.isNullOrEmpty()) {
            initialPending = false
            return@LaunchedEffect
        }
        if (genreList.isNotEmpty()) {
            val match = genreList.firstOrNull { it.name.lowercase() == target }
                ?: run {
                    // Provider tags are usually English while the list is
                    // localized. Genre ids do not depend on the language, so the
                    // English names still resolve to the right chip.
                    val english = catchingCancellation { TmdbGenres.genres(isTv, "en") }
                        .getOrNull()
                        .orEmpty()
                    english.firstOrNull { it.name.lowercase() == target }
                }
            match?.let { selectedGenre = it.id }
            initialPending = false
        } else if (genreFailed) {
            // Nothing to match against, so fall back to browsing everything.
            initialPending = false
        }
    }

    suspend fun loadPage(gen: Int) {
        try {
            val nextPage = page + 1
            val result = TmdbGenres.browse(isTv, selectedGenre, sort, nextPage, lang)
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

    LaunchedEffect(isTv, selectedGenre, sort, reload, initialPending) {
        // Do not fetch the unfiltered page while the tapped genre is still being
        // matched; it would flash "All" before the filtered results.
        if (initialPending) {
            items = emptyList()
            page = 0
            hasNext = true
            failed = false
            loading = true
            return@LaunchedEffect
        }
        generation++
        val gen = generation
        items = emptyList()
        page = 0
        hasNext = true
        failed = false
        loading = true
        // A new filter set starts at the top, so the tabs and the chips the user
        // just used come back into view.
        gridState.scrollToItem(0)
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
                    SortMenuItem(s.extra3.genreSortPopular, sort == TmdbGenres.Sort.Popular) {
                        sort = TmdbGenres.Sort.Popular
                        sortMenu = false
                    }
                    SortMenuItem(s.extra3.genreSortTopRated, sort == TmdbGenres.Sort.TopRated) {
                        sort = TmdbGenres.Sort.TopRated
                        sortMenu = false
                    }
                    SortMenuItem(s.extra3.genreSortNewest, sort == TmdbGenres.Sort.Newest) {
                        sort = TmdbGenres.Sort.Newest
                        sortMenu = false
                    }
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                refreshing = true
                reload++
            },
            modifier = Modifier.weight(1f)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = rememberPosterMinWidth()),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 40.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "genre-header") {
                    GenreHeader(
                        moviesLabel = s.extra3.genreMovies,
                        seriesLabel = s.extra3.genreSeries,
                        allLabel = s.all,
                        isTv = isTv,
                        onSelectType = { isTv = it },
                        genres = genreList,
                        listLoading = genreLoading,
                        listFailed = genreFailed,
                        selectedGenre = selectedGenre,
                        onSelectGenre = { initialPending = false; selectedGenre = it },
                        retryLabel = s.retry,
                        onRetryList = { genreReload++ }
                    )
                }

                when {
                    items.isEmpty() && loading -> item(
                        span = { GridItemSpan(maxLineSpan) },
                        key = "genre-loading"
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = BitCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    items.isEmpty() && failed -> item(
                        span = { GridItemSpan(maxLineSpan) },
                        key = "genre-failed"
                    ) {
                        EmptyState(
                            message = s.extra3.genreLoadFailed,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp),
                            action = s.retry,
                            onAction = { reload++ }
                        )
                    }

                    items.isEmpty() -> item(
                        span = { GridItemSpan(maxLineSpan) },
                        key = "genre-empty"
                    ) {
                        EmptyState(
                            message = s.extra3.genreEmpty,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                        )
                    }

                    else -> {
                        itemsIndexed(
                            items = items,
                            key = { index, item -> "$index|${item.name}|${item.year}" }
                        ) { index, item ->
                            Pressable(onClick = { onSearch(item.name) }) {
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
                            item(span = { GridItemSpan(maxLineSpan) }, key = "genre-more") {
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
                            item(span = { GridItemSpan(maxLineSpan) }, key = "genre-more-retry") {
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
    }
}

/** The Movie/Series tabs and the genre chips, used as the grid's first item. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenreHeader(
    moviesLabel: String,
    seriesLabel: String,
    allLabel: String,
    isTv: Boolean,
    onSelectType: (Boolean) -> Unit,
    genres: List<TmdbGenres.Genre>,
    listLoading: Boolean,
    listFailed: Boolean,
    selectedGenre: Int?,
    onSelectGenre: (Int?) -> Unit,
    retryLabel: String,
    onRetryList: () -> Unit
) {
    val s = LocalStrings.current
    Column {
        MediaTypeTabs(
            moviesLabel = moviesLabel,
            seriesLabel = seriesLabel,
            isTv = isTv,
            onSelect = onSelectType
        )
        Spacer(Modifier.height(14.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PickerChoiceChip(label = allLabel, selected = selectedGenre == null) {
                onSelectGenre(null)
            }
            genres.forEach { genre ->
                PickerChoiceChip(
                    label = genre.name,
                    selected = selectedGenre == genre.id
                ) { onSelectGenre(genre.id) }
            }
        }

        when {
            listLoading && genres.isEmpty() -> {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        color = BitCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            listFailed && genres.isEmpty() -> {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = s.extra3.genreListFailed,
                        color = CloudMuted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    GhostButton(text = retryLabel, onClick = onRetryList)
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
private fun MediaTypeTabs(
    moviesLabel: String,
    seriesLabel: String,
    isTv: Boolean,
    onSelect: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SmoothCornerShape(50.dp))
            .background(InkSurface)
            .padding(4.dp)
    ) {
        MediaTypeTab(moviesLabel, selected = !isTv, Modifier.weight(1f)) { onSelect(false) }
        MediaTypeTab(seriesLabel, selected = isTv, Modifier.weight(1f)) { onSelect(true) }
    }
}

@Composable
private fun MediaTypeTab(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Pressable(onClick = onClick, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(if (selected) BitCyan else InkSurface)
                .padding(vertical = 10.dp),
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
