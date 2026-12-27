package com.bitstream.app.ui.screens.category

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitstream.app.ui.tv.tvRemembersFocus
import com.bitstream.app.engine.LiveResult
import com.bitstream.app.engine.loadSectionPage
import com.bitstream.app.ui.components.NoticeBus
import com.bitstream.app.ui.components.BackButton
import com.bitstream.app.ui.components.EmptyState
import com.bitstream.app.ui.components.FitTitle
import com.bitstream.app.ui.components.GhostButton
import com.bitstream.app.ui.components.MediaActionSheet
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.RemotePosterCard
import com.bitstream.app.ui.components.liveResultActions
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.rememberPosterMinWidth
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.ui.tv.tvInitialFocus
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * "See all" grid for a home section. Loads the next pages of the provider's main
 * page as the user scrolls (CloudStream-style pagination).
 */
/** In-memory snapshot of a category page so back from a detail keeps its rows. */
private data class CategorySnapshot(
    val items: List<LiveResult>,
    val page: Int,
    val hasNext: Boolean,
    val horizontal: Boolean
)

private object CategoryMemory {
    private const val MAX = 20
    private val map = LinkedHashMap<String, CategorySnapshot>(MAX, 0.75f, true)

    @Synchronized fun get(key: String): CategorySnapshot? = map[key]

    @Synchronized fun put(key: String, snapshot: CategorySnapshot) {
        map[key] = snapshot
        while (map.size > MAX) {
            val oldest = map.keys.firstOrNull() ?: break
            map.remove(oldest)
        }
    }

    @Synchronized fun remove(key: String) {
        map.remove(key)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreen(
    apiName: String,
    requestIndex: Int,
    sourceName: String,
    title: String,
    onBack: () -> Unit,
    onOpenLive: (String, String) -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val isTv = LocalIsTv.current
    val backFocus = remember { FocusRequester() }
    val window = LocalBitWindow.current
    val memoryKey = "$apiName|$requestIndex|$sourceName|$title"
    val restored = remember(memoryKey) { CategoryMemory.get(memoryKey) }
    var items by remember(memoryKey) { mutableStateOf(restored?.items ?: emptyList()) }
    var page by remember(memoryKey) { mutableIntStateOf(restored?.page ?: 0) }
    var hasNext by remember(memoryKey) { mutableStateOf(restored?.hasNext ?: true) }
    var horizontal by remember(memoryKey) { mutableStateOf(restored?.horizontal ?: false) }
    var loading by remember(memoryKey) { mutableStateOf(restored == null) }
    var failed by remember(memoryKey) { mutableStateOf(false) }
    // Pull-to-refresh restarts pagination from page one.
    var reload by remember { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }
    var skipInitialLoad by remember(memoryKey) { mutableStateOf(restored != null) }
    // Bumped on every reset so a cancelled in-flight page cannot clear the flag
    // that the new load owns, or overwrite the fresh list.
    var generation by remember { mutableIntStateOf(0) }
    var actionItem by remember { mutableStateOf<LiveResult?>(null) }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    suspend fun loadPage(gen: Int, replace: Boolean = false) {
        try {
            val nextPage = if (replace) 1 else page + 1
            val result = loadSectionPage(apiName, requestIndex, sourceName, nextPage)
            if (gen != generation) return
            val more = result.items
            val hasMore = result.hasNext
            if (result.items.isNotEmpty()) horizontal = result.horizontal
            // Some providers ignore the page number and repeat page one; stop when
            // a page adds nothing new instead of asking forever.
            val merged = (if (replace) more else items + more)
                .distinctBy { it.apiName + "|" + it.url }
            val grew = if (replace) merged.isNotEmpty() else merged.size > items.size
            if (grew) {
                items = merged
                page = nextPage
            }
            hasNext = hasMore && grew
            failed = false
            if (items.isNotEmpty()) {
                CategoryMemory.put(
                    memoryKey,
                    CategorySnapshot(items, page, hasNext, horizontal)
                )
            }
        } catch (c: kotlinx.coroutines.CancellationException) {
            throw c
        } catch (_: Throwable) {
            if (gen == generation) failed = true
        } finally {
            // A superseded load must not clear the new load's loading flag.
            if (gen == generation) loading = false
        }
    }

    suspend fun loadNext() {
        if (loading || !hasNext) return
        loading = true
        failed = false
        loadPage(generation)
    }

    LaunchedEffect(apiName, requestIndex, sourceName, reload) {
        if (skipInitialLoad && reload == 0) {
            skipInitialLoad = false
            refreshing = false
            return@LaunchedEffect
        }
        skipInitialLoad = false
        // Non-suspending reset: the first composition may not have laid the
        // grid out yet, and this effect must still start loading immediately.
        gridState.requestScrollToItem(0)
        generation++
        val gen = generation
        // A refresh keeps the grid until the new first page arrives, so pulling
        // down while offline does not wipe it.
        val replace = reload > 0 && items.isNotEmpty()
        if (!replace) {
            items = emptyList()
            page = 0
            hasNext = true
        }
        failed = false
        loading = true
        CategoryMemory.remove(memoryKey)
        loadPage(gen, replace)
        refreshing = false
        if (replace && failed) {
            // The old grid is still shown; keep it for coming back, without a
            // Retry that would fetch the next page instead.
            failed = false
            CategoryMemory.put(memoryKey, CategorySnapshot(items, page, hasNext, horizontal))
            NoticeBus.show(s.errorLoading)
        }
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
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = window.pagePadding,
                    vertical = if (window.isCompactLandscape) 8.dp else 12.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackButton(onBack, Modifier.tvInitialFocus(backFocus, enabled = isTv))
            Spacer(Modifier.width(14.dp))
            FitTitle(
                text = title,
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                minFontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = apiName,
                color = CloudMuted,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 140.dp)
            )
        }

        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                refreshing = true
                reload++
            },
            modifier = Modifier.weight(1f)
        ) {
            // Wide artwork, as in the home row, keeps its shape here.
            val minWidth = rememberPosterMinWidth()
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = if (horizontal) minWidth * 1.6f else minWidth),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = window.pagePadding,
                    end = window.pagePadding,
                    top = 4.dp,
                    bottom = window.overlayBottomPadding
                ),
                horizontalArrangement = Arrangement.spacedBy(
                    if (window.isCompactLandscape) 10.dp else 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(
                    if (window.isCompactLandscape) 12.dp else 18.dp
                )
            ) {
                itemsIndexed(
                    items = items,
                    key = { _, item -> item.apiName + "|" + item.url }
                ) { index, item ->
                    Pressable(
                        onClick = { onOpenLive(item.apiName, item.url) },
                        onLongClick = { actionItem = item },
                        modifier = Modifier.tvRemembersFocus(memoryKey, "${item.apiName}|${item.url}")
                    ) {
                        RemotePosterCard(
                            title = item.name,
                            subtitle = item.apiName,
                            posterUrl = item.posterUrl,
                            index = index,
                            fillWidth = true,
                            rating = item.rating,
                            aspectRatio = if (horizontal) 16f / 9f else 2f / 3f
                        )
                    }
                }
                if (loading) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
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
                } else if (failed && items.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(
                            message = s.errorLoading,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp),
                            action = s.retry,
                            onAction = { scope.launch { loadNext() } }
                        )
                    }
                } else if (failed) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            GhostButton(text = s.retry) {
                                scope.launch { loadNext() }
                            }
                        }
                    }
                } else if (!hasNext && items.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(
                            message = s.extra3.emptyCategory,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp)
                        )
                    }
                }
            }
        }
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
