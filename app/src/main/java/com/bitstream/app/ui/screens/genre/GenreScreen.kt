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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bitstream.app.R
import com.bitstream.app.data.AppLanguage
import com.bitstream.app.engine.LiveResult
import com.bitstream.app.engine.TmdbGenres
import com.bitstream.app.engine.catchingCancellation
import com.bitstream.app.engine.searchLive
import com.bitstream.app.ui.components.EmptyState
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

/**
 * Genre browser, modelled on how Prime Video and Netflix do it: the screen is
 * the results, and the genre is a single selector in the header. Tapping it
 * opens a sheet with every genre visible at once, so choosing a genre never
 * needs a long sideways swipe. The sheet also carries the Movies/Series switch.
 *
 * Tapping a result opens a sheet with the matches from the enabled providers,
 * so the user stays in the genre and back returns to the same place.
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
    // 0 is "All"; TMDB genre ids are always positive.
    var selectedGenreId by rememberSaveable { mutableIntStateOf(0) }
    var pickerOpen by remember { mutableStateOf(false) }

    var genreList by remember { mutableStateOf<List<TmdbGenres.Genre>>(emptyList()) }
    var genreLoading by remember { mutableStateOf(true) }
    var genreFailed by remember { mutableStateOf(false) }
    var genreReload by remember { mutableIntStateOf(0) }

    // Set when the screen was opened from a title's genre tag. The name is
    // matched to an id once the list arrives.
    var initialPending by rememberSaveable { mutableStateOf(!initialGenreName.isNullOrBlank()) }
    // The title whose provider matches are shown in the sheet.
    var matchTitle by remember { mutableStateOf<String?>(null) }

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
        // Drop the old list so chips from the other media type cannot be picked
        // while the new list is on its way.
        genreList = emptyList()
        val list = catchingCancellation { TmdbGenres.genres(isTv, lang) }.getOrNull()
        if (list == null) {
            genreFailed = true
        } else {
            genreList = list
        }
        genreLoading = false
    }

    // Resolve a genre tapped on a title to a TMDB id once the list is loaded.
    LaunchedEffect(genreList, genreFailed, initialPending) {
        if (!initialPending) return@LaunchedEffect
        val target = initialGenreName?.trim()?.lowercase()
        if (target.isNullOrEmpty()) {
            initialPending = false
            return@LaunchedEffect
        }
        if (genreList.isNotEmpty()) {
            var match = genreList.firstOrNull { it.name.lowercase() == target }
            if (match == null) {
                // Provider tags are usually English while the list is localized.
                // Genre ids do not depend on the language.
                val english = catchingCancellation { TmdbGenres.genres(isTv, "en") }
                    .getOrNull()
                    .orEmpty()
                val id = english.firstOrNull { it.name.lowercase() == target }?.id
                if (id != null) match = genreList.firstOrNull { it.id == id }
            }
            selectedGenreId = match?.id ?: 0
            initialPending = false
        } else if (genreFailed) {
            // Nothing to match against, so fall back to browsing everything.
            initialPending = false
        }
    }

    suspend fun loadPage(gen: Int) {
        try {
            val nextPage = page + 1
            val result = TmdbGenres.browse(isTv, selectedGenreId.takeIf { it > 0 }, sort, nextPage, lang)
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

    LaunchedEffect(isTv, selectedGenreId, sort, reload, initialPending) {
        // Hold the first fetch while the tapped genre is still being matched, so
        // the unfiltered list never flashes first.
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

    val selectedName = if (selectedGenreId == 0) {
        s.all
    } else {
        genreList.firstOrNull { it.id == selectedGenreId }?.name ?: s.all
    }
    val mediaLabel = if (isTv) s.extra3.genreSeries else s.extra3.genreMovies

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
            Spacer(Modifier.width(10.dp))
            Pressable(
                onClick = { pickerOpen = true },
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SmoothCornerShape(16.dp))
                        .background(InkSurfaceVariant)
                        .padding(start = 12.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_set_genre),
                        contentDescription = null,
                        tint = BitCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedName,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = mediaLabel,
                            color = CloudMuted,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_set_expand),
                        contentDescription = s.extra3.genresEntry,
                        tint = CloudMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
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

        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                refreshing = true
                reload++
            },
            modifier = Modifier.weight(1f)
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
                        Pressable(onClick = { matchTitle = item.name }) {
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

    if (pickerOpen) {
        GenrePickerSheet(
            isTv = isTv,
            onSelectType = { selected ->
                if (selected != isTv) {
                    isTv = selected
                    // Genre ids differ between movies and series, so the sheet
                    // falls back to All on the new list.
                    selectedGenreId = 0
                    initialPending = false
                }
            },
            genres = genreList,
            loading = genreLoading,
            failed = genreFailed,
            onRetry = { genreReload++ },
            selectedGenreId = selectedGenreId,
            onSelectGenre = { id ->
                selectedGenreId = id ?: 0
                pickerOpen = false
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
                onSearch(title)
            }
        )
    }
}

/**
 * The genre picker. Every genre is laid out at once in a wrapping grid instead
 * of a strip that has to be swiped, and the Movies/Series switch lives here too.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenrePickerSheet(
    isTv: Boolean,
    onSelectType: (Boolean) -> Unit,
    genres: List<TmdbGenres.Genre>,
    loading: Boolean,
    failed: Boolean,
    onRetry: () -> Unit,
    selectedGenreId: Int,
    onSelectGenre: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .navigationBarsPadding()
                    .glassSurface(SmoothCornerShape(24.dp), tint = InkSurface)
                    .padding(vertical = 16.dp)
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
                        .heightIn(max = 340.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PickerChoiceChip(label = s.all, selected = selectedGenreId == 0) {
                            onSelectGenre(null)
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

@Composable
private fun PickerTab(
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

/**
 * The matches for a tapped title across the enabled providers. It replaces the
 * old jump to the search tab: the user stays in the genre, opens the detail
 * straight from here, and back returns to where they were.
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
