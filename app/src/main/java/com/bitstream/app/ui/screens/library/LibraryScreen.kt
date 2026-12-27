package com.bitstream.app.ui.screens.library

import androidx.annotation.DrawableRes
import androidx.activity.compose.BackHandler
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.offline.Download
import coil3.compose.AsyncImage
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.ui.tv.tvRemembersFocus
import com.bitstream.app.R
import com.bitstream.app.data.PlayRequest
import com.bitstream.app.data.WatchEntry
import com.bitstream.app.data.WatchStore
import com.bitstream.app.data.WatchlistEntry
import com.bitstream.app.data.WatchlistStore
import com.bitstream.app.engine.OfflineStore
import com.bitstream.app.engine.watchKey
import com.bitstream.app.ui.components.continueWatchingActions
import com.bitstream.app.ui.components.EmptyState
import com.bitstream.app.ui.components.FitTitle
import com.bitstream.app.ui.components.MediaActionSheet
import com.bitstream.app.ui.components.ConfirmDialog
import com.bitstream.app.ui.components.GlassSearchField
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.remainingLabel
import com.bitstream.app.ui.components.timeAgo
import com.bitstream.app.ui.components.ProgressTrack
import com.bitstream.app.ui.components.NoticeBus
import com.bitstream.app.ui.components.SwipeToRemove
import com.bitstream.app.ui.components.foldForSearch
import com.bitstream.app.ui.components.matchesFolded
import com.bitstream.app.ui.components.RemotePosterCard
import com.bitstream.app.ui.components.watchlistActions
import com.bitstream.app.ui.components.typeLabel
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.BitStringsExtra
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.navigation.LibraryTabRequest
import com.bitstream.app.ui.theme.BitBlue
import com.bitstream.app.ui.theme.Motion
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.rememberPosterMinWidth
import com.bitstream.app.ui.theme.SmoothCornerShape
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun LibraryScreen(
    onResumePlay: (PlayRequest) -> Unit,
    onOpenLive: (String, String) -> Unit
) {
    val s = LocalStrings.current
    val extra = s.extra
    val context = LocalContext.current
    val window = LocalBitWindow.current
    var tab by remember { mutableIntStateOf(LibraryTabRequest.consume()) }
    // A shortcut or notification can ask for another tab while this one is shown.
    LaunchedEffect(LibraryTabRequest.revision) { tab = LibraryTabRequest.consume() }
    // Persist the chosen sub-tab, so returning to Library (which recreates this
    // screen) restores it instead of always resetting to Continue watching.
    LaunchedEffect(tab) { LibraryTabRequest.remember(tab) }

    val watchRevision = WatchStore.revision
    val nsfwRevision = com.bitstream.app.data.InterfacePrefs.revision
    val nsfwAllowed = remember(nsfwRevision) { com.bitstream.app.engine.nsfwContentAllowed() }
    val continueEntries = remember(watchRevision, nsfwRevision) {
        WatchStore.continueWatching(context)
    }

    val listRevision = WatchlistStore.revision
    val listEntries = remember(listRevision, nsfwRevision) {
        WatchlistStore.all(context).filter {
            nsfwAllowed || !com.bitstream.app.engine.isNsfwContent(it.apiName, it.type)
        }
    }

    // Search + sort for the saved-list tab. "Last watched" needs the watch store,
    // so it is keyed on that revision too and rebuilt when either store changes.
    // rememberSaveable so the query and sort survive a tab switch.
    var listQuery by rememberSaveable { mutableStateOf("") }
    var listSort by rememberSaveable { mutableIntStateOf(0) }
    // The saved title whose long-press action sheet is open.
    var actionEntry by remember { mutableStateOf<WatchlistEntry?>(null) }
    // The Continue watching row whose long-press menu is open.
    var actionWatch by remember { mutableStateOf<WatchEntry?>(null) }
    // WatchStore keys by "provider|title" while WatchlistEntry uses the detail
    // URL, so join on the same derived key instead of only the title. Two
    // providers can list the same title and must not share a timestamp.
    // Finished titles leave Continue watching, so their play time comes from the
    // separate last-played record.
    val watchUpdatedAt = remember(watchRevision, listRevision) {
        WatchStore.lastPlayed(context) +
            WatchStore.all(context).associate { watchKey(it.apiName, it.title) to it.updatedAt }
    }
    val listSearchIndex = remember(listEntries) {
        listEntries.associate { entry ->
            entry.key to Pair(
                foldForSearch(entry.title),
                foldForSearch(entry.apiName.orEmpty())
            )
        }
    }
    val visibleList = remember(listEntries, listQuery, listSort, watchUpdatedAt, listSearchIndex) {
        val q = foldForSearch(listQuery)
        val filtered = if (q.isBlank()) {
            listEntries
        } else {
            listEntries.filter { entry ->
                val fields = listSearchIndex[entry.key] ?: return@filter false
                fields.first.matchesFolded(q) || fields.second.matchesFolded(q)
            }
        }
        when (listSort) {
            1 -> {
                // Accents and case sort the way the language expects.
                val collator = java.text.Collator.getInstance()
                filtered.sortedWith { a, b -> collator.compare(a.title, b.title) }
            }
            2 -> filtered.sortedByDescending {
                watchUpdatedAt[watchKey(it.apiName, it.title)] ?: 0L
            }
            else -> filtered
        }
    }

    // Downloads refresh every second while the tab is shown; the byte delta
    // between samples gives the live download speed.
    var downloads by remember { mutableStateOf<List<OfflineStore.DownloadRow>>(emptyList()) }
    var downloadsLoaded by remember { mutableStateOf(false) }
    var freeBytes by remember { mutableLongStateOf(0L) }
    var confirmRemoveDownload by remember { mutableStateOf<OfflineStore.DownloadRow?>(null) }
    var confirmRemoveFinished by remember { mutableStateOf(false) }
    // Multi-select for the saved list: tap cards to pick, then remove together.
    var selecting by remember { mutableStateOf(false) }
    var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmRemoveSelected by remember { mutableStateOf(false) }
    // Each Library tab has its own list; keep the scroll position when the user
    // switches between Continue, List and Downloads and comes back.
    val continueGridState = rememberLazyGridState()
    val listGridState = rememberLazyGridState()
    val downloadsGridState = rememberLazyGridState()
    LaunchedEffect(tab) {
        selecting = false
        selectedKeys = emptySet()
    }
    BackHandler(enabled = selecting) {
        selecting = false
        selectedKeys = emptySet()
    }
    // Keep the multi-select set limited to rows the user can still see, so a
    // search filter cannot leave hidden entries counted or removed.
    LaunchedEffect(visibleList, selecting) {
        if (selecting && selectedKeys.isNotEmpty()) {
            val visible = visibleList.map { it.key }.toSet()
            if (!selectedKeys.all { it in visible }) {
                selectedKeys = selectedKeys.intersect(visible)
            }
        }
    }
    var downloadSpeeds by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    // Poll on every tab: the header count and the Downloads badge read this list,
    // and refreshing only on tab 2 left them stale while a download finished.
    LaunchedEffect(tab, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            // The download index and the cache live on disk, so every read runs off
            // the main thread; the first is done here for an immediate first paint.
            var live = OfflineStore.currentDownloads(context)
            val initial = withContext(Dispatchers.IO) { OfflineStore.listDownloads(context, live) }
            downloads = initial
            downloadsLoaded = true
            // Downloads interrupted by a restart only continue once the service runs.
            if (initial.any {
                    it.state == Download.STATE_QUEUED || it.state == Download.STATE_DOWNLOADING ||
                        it.state == Download.STATE_RESTARTING
                }
            ) {
                OfflineStore.ensureRunning(context)
            }
            var prevBytes = initial.associate { it.url to it.bytesDownloaded }
            var prevTime = System.currentTimeMillis()
            while (true) {
                // Tick every second only while the Downloads tab is open or a transfer
                // is live. Otherwise back off so an idle Library is not polled hard.
                val busy = tab == 2 || downloads.any {
                    it.state == Download.STATE_DOWNLOADING ||
                        it.state == Download.STATE_QUEUED
                }
                delay(if (busy) 1_000 else 5_000)
                live = OfflineStore.currentDownloads(context)
                val now = withContext(Dispatchers.IO) { OfflineStore.listDownloads(context, live) }
                val time = System.currentTimeMillis()
                if (tab == 2) {
                    val seconds = ((time - prevTime).coerceAtLeast(1)) / 1000.0
                    downloadSpeeds = buildMap {
                        now.forEach { row ->
                            val before = prevBytes[row.url]
                            if (before != null && row.state == Download.STATE_DOWNLOADING &&
                                row.bytesDownloaded >= before
                            ) {
                                put(row.url, ((row.bytesDownloaded - before) / seconds).toLong())
                            }
                        }
                    }
                    freeBytes = withContext(Dispatchers.IO) {
                        runCatching {
                            android.os.StatFs(OfflineStore.cacheDir(context).path).availableBytes
                        }.getOrDefault(0L)
                    }
                    downloads = now
                } else {
                    // Outside the Downloads tab the list is only used for the
                    // header count and badge. Progress-only changes would
                    // recompose the whole Library every second, so only publish
                    // structural or state changes here.
                    val changed = now.size != downloads.size ||
                        now.associate { it.url to it.state } !=
                        downloads.associate { it.url to it.state }
                    if (changed) downloads = now
                }
                prevBytes = now.associate { it.url to it.bytesDownloaded }
                prevTime = time
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding()
    ) {
        val stats = extra.libraryStats(
            continueEntries.size,
            listEntries.size,
            downloads.count { it.state == Download.STATE_COMPLETED }
        )
        if (window.isLandscape) {
            // Landscape has width to spare but very little height, so the title,
            // stats and the three segment tabs share one line.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = window.pagePadding,
                        end = window.pagePadding,
                        top = if (window.isCompactLandscape) 10.dp else 16.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.libraryTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.semantics { heading() }
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stats,
                        style = MaterialTheme.typography.bodySmall,
                        color = CloudMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(12.dp))
                Row(
                    modifier = Modifier
                        .weight(1.2f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SegmentTab(s.libraryContinue, continueEntries.size, tab == 0) { tab = 0 }
                    SegmentTab(s.libraryList, listEntries.size, tab == 1) { tab = 1 }
                    SegmentTab(extra.downloadsTitle, downloads.size, tab == 2) { tab = 2 }
                }
            }
        } else {
            Text(
                text = s.libraryTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(start = window.pagePadding, end = window.pagePadding, top = 18.dp)
                    .semantics { heading() }
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stats,
                style = MaterialTheme.typography.bodySmall,
                color = CloudMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = window.pagePadding)
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = window.pagePadding),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SegmentTab(s.libraryContinue, continueEntries.size, tab == 0) { tab = 0 }
                SegmentTab(s.libraryList, listEntries.size, tab == 1) { tab = 1 }
                SegmentTab(extra.downloadsTitle, downloads.size, tab == 2) { tab = 2 }
            }
        }
        Spacer(Modifier.height(if (window.isCompactLandscape) 8.dp else 14.dp))

        if (tab == 0) {
            if (continueEntries.isEmpty()) {
                EmptyState(s.libraryEmptyContinue, icon = R.drawable.ic_player_play)
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 320.dp),
                    state = continueGridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = window.pagePadding,
                        end = window.pagePadding,
                        bottom = window.bottomPadding
                    ),
                    horizontalArrangement = Arrangement.spacedBy(
                        if (window.isCompactLandscape) 10.dp else 12.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(
                        if (window.isCompactLandscape) 10.dp else 12.dp
                    )
                ) {
                    gridItemsIndexed(continueEntries, key = { _, e -> e.key }) { _, entry ->
                        val remove = {
                            val removed = WatchStore.removeTitle(context, entry.title)
                            NoticeBus.show(extra.removedFromContinue, extra.undo) {
                                removed.forEach { WatchStore.save(context, it) }
                            }
                        }
                        SwipeToRemove(onRemove = remove) {
                            ContinueRow(
                                entry = entry,
                                extra = extra,
                                onResume = {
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
                                onRemove = remove,
                                onLongPress = { actionWatch = entry }
                            )
                        }
                    }
                }
            }
        } else if (tab == 1) {
            if (listEntries.isEmpty()) {
                EmptyState(s.libraryEmptyList, icon = R.drawable.ic_bookmark)
            } else {
                LibraryToolbar(
                    query = listQuery,
                    onQueryChange = {
                        listQuery = it
                        listGridState.requestScrollToItem(0)
                    },
                    sort = listSort,
                    onSortChange = {
                        listSort = it
                        listGridState.requestScrollToItem(0)
                    },
                    extra = extra,
                    selecting = selecting,
                    selectedCount = selectedKeys.size,
                    allSelected = visibleList.isNotEmpty() &&
                        visibleList.all { it.key in selectedKeys },
                    onSelect = { selecting = true },
                    onToggleSelectAll = {
                        selectedKeys = if (visibleList.isNotEmpty() &&
                            visibleList.all { it.key in selectedKeys }
                        ) {
                            emptySet()
                        } else {
                            visibleList.map { it.key }.toSet()
                        }
                    },
                    onRemoveSelected = { confirmRemoveSelected = true },
                    onDone = {
                        selecting = false
                        selectedKeys = emptySet()
                    },
                    doneLabel = s.done
                )
                Spacer(Modifier.height(12.dp))
                if (visibleList.isEmpty()) {
                    EmptyState(extra.libraryNoMatch, icon = R.drawable.ic_bookmark)
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = rememberPosterMinWidth()),
                        state = listGridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = window.pagePadding,
                            end = window.pagePadding,
                            bottom = window.bottomPadding
                        ),
                        horizontalArrangement = Arrangement.spacedBy(
                            if (window.isCompactLandscape) 10.dp else 12.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(
                            if (window.isCompactLandscape) 12.dp else 16.dp
                        )
                    ) {
                        gridItemsIndexed(visibleList, key = { _, e -> e.key }) { i, entry ->
                            ListCard(
                                entry = entry,
                                index = i,
                                extra = extra,
                                selecting = selecting,
                                selected = entry.key in selectedKeys,
                                onOpen = {
                                    if (selecting) {
                                        selectedKeys = if (entry.key in selectedKeys) {
                                            selectedKeys - entry.key
                                        } else {
                                            selectedKeys + entry.key
                                        }
                                    } else {
                                        entry.apiName?.let { onOpenLive(it, entry.url) }
                                    }
                                },
                                onRemove = {
                                    WatchlistStore.remove(context, entry.key)
                                    NoticeBus.show(extra.removedFromList, extra.undo) {
                                        WatchlistStore.add(context, entry)
                                    }
                                },
                                onLongPress = if (selecting) null else { { actionEntry = entry } }
                            )
                        }
                    }
                }
            }
        } else {
            if (downloads.isEmpty()) {
                // Nothing until the index is read, so the empty text never flashes.
                if (downloadsLoaded) {
                    EmptyState(extra.downloadsEmpty, icon = R.drawable.ic_player_download)
                }
            } else {
                LazyVerticalGrid(
                    // Downloads carry a title, progress and actions, so two
                    // columns are still readable in landscape and halve the
                    // scrolling.
                    columns = GridCells.Adaptive(minSize = 320.dp),
                    state = downloadsGridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                            start = window.pagePadding,
                            end = window.pagePadding,
                            bottom = window.bottomPadding
                        ),
                    horizontalArrangement = Arrangement.spacedBy(
                        if (window.isCompactLandscape) 10.dp else 12.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(
                        if (window.isCompactLandscape) 10.dp else 12.dp
                    )
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        val used = downloads.sumOf { it.bytesDownloaded }
                        val activeDownloads = downloads.filter {
                            it.state == Download.STATE_DOWNLOADING ||
                                it.state == Download.STATE_QUEUED
                        }
                        val pausedDownloads = downloads.filter {
                            it.state == Download.STATE_STOPPED
                        }
                        // Storage on its own line: beside the bulk actions the free
                        // space was squeezed out in longer languages.
                        Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = buildString {
                                append(extra.downloadsStorage(formatBytes(context, used)))
                                if (freeBytes > 0) {
                                    append(" · ")
                                    append(extra.storageFree(formatBytes(context, freeBytes)))
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CloudMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (activeDownloads.isNotEmpty()) {
                                Pressable(onClick = {
                                    activeDownloads.forEach { OfflineStore.pause(context, it.url) }
                                }) {
                                    Text(
                                        text = s.extra4.downloadsPauseAll,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BitCyan,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            } else if (pausedDownloads.isNotEmpty()) {
                                Pressable(onClick = {
                                    pausedDownloads.forEach { OfflineStore.resume(context, it.url) }
                                }) {
                                    Text(
                                        text = s.extra4.downloadsResumeAll,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BitCyan,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (downloads.any { it.state == Download.STATE_COMPLETED }) {
                                Pressable(onClick = { confirmRemoveFinished = true }) {
                                    Text(
                                        text = extra.removeFinished,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BitCyan,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        }
                    }
                    gridItemsIndexed(downloads, key = { _, d -> d.url }) { _, row ->
                        DownloadRow(
                            row = row,
                            extra = extra,
                            speed = downloadSpeeds[row.url] ?: 0L,
                            onPlay = if (row.state != Download.STATE_COMPLETED) {
                                null
                            } else {
                                {
                                    // Downloads made before this was saved still play.
                                    onResumePlay(
                                        row.meta?.toPlayRequest(row.url, row.nsfw)
                                            ?: PlayRequest(
                                                title = row.title,
                                                url = row.url,
                                                key = "download:${row.url}",
                                                type = row.type,
                                                isNsfw = row.nsfw
                                            )
                                    )
                                }
                            },
                            onPause = { OfflineStore.pause(context, row.url) },
                            onResume = { OfflineStore.resume(context, row.url) },
                            onRetry = { OfflineStore.retry(context, row.url) },
                            onRemove = { confirmRemoveDownload = row }
                        )
                    }
                }
            }
        }
    }

    confirmRemoveDownload?.let { row ->
        ConfirmDialog(
            title = row.title,
            message = extra.removeDownloadConfirm,
            confirmLabel = extra.downloadsRemove,
            cancelLabel = s.cancel,
            onConfirm = {
                OfflineStore.remove(context, row.url)
                // Older download entries kept their own history key.
                WatchStore.remove(context, "download:${row.url}")
                downloads = downloads.filterNot { it.url == row.url }
                confirmRemoveDownload = null
            },
            onCancel = { confirmRemoveDownload = null }
        )
    }

    if (confirmRemoveSelected) {
        val chosen = visibleList.filter { it.key in selectedKeys }
        ConfirmDialog(
            title = extra.removeSelected(chosen.size),
            message = extra.removeSelectedConfirm,
            confirmLabel = extra.downloadsRemove,
            cancelLabel = s.cancel,
            onConfirm = {
                chosen.forEach { WatchlistStore.remove(context, it.key) }
                selecting = false
                selectedKeys = emptySet()
                confirmRemoveSelected = false
                NoticeBus.show(extra.removedFromList, extra.undo) {
                    chosen.forEach { WatchlistStore.add(context, it) }
                }
            },
            onCancel = { confirmRemoveSelected = false }
        )
    }

    if (confirmRemoveFinished) {
        ConfirmDialog(
            title = extra.removeFinished,
            message = extra.removeFinishedConfirm,
            confirmLabel = extra.downloadsRemove,
            cancelLabel = s.cancel,
            onConfirm = {
                downloads.filter { it.state == Download.STATE_COMPLETED }
                    .forEach { OfflineStore.remove(context, it.url) }
                downloads = downloads.filterNot { it.state == Download.STATE_COMPLETED }
                confirmRemoveFinished = false
            },
            onCancel = { confirmRemoveFinished = false }
        )
    }

    actionWatch?.let { entry ->
        MediaActionSheet(
            title = entry.title,
            subtitle = entry.apiName.orEmpty(),
            actions = continueWatchingActions(entry),
            onDismiss = { actionWatch = null }
        )
    }

    actionEntry?.let { entry ->
        MediaActionSheet(
            title = entry.title,
            subtitle = entry.apiName.orEmpty(),
            actions = watchlistActions(entry),
            onDismiss = { actionEntry = null }
        )
    }
}

private fun downloadStateLabel(extra: BitStringsExtra, state: Int): String = when (state) {
    Download.STATE_COMPLETED -> extra.downloadStateDone
    Download.STATE_QUEUED, Download.STATE_RESTARTING -> extra.downloadStateQueued
    Download.STATE_STOPPED -> extra.downloadStatePaused
    Download.STATE_FAILED -> extra.downloadStateFailed
    else -> extra.downloadStateDownloading
}

@Composable
private fun SegmentTab(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (selected) BitCyan else InkSurfaceVariant,
        animationSpec = tween(Motion.Standard),
        label = "segBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Ink else CloudMuted,
        animationSpec = tween(Motion.Standard),
        label = "segFg"
    )
    val intoView = remember { BringIntoViewRequester() }
    LaunchedEffect(selected) { if (selected) intoView.bringIntoView() }
    Pressable(
        onClick = onClick,
        modifier = Modifier
            .bringIntoViewRequester(intoView)
            .semantics { this.selected = selected }
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(bg)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelLarge,
                // One weight, so picking a tab does not shift the others.
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            if (count > 0) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = count.toString(),
                    color = if (selected) Ink.copy(alpha = 0.65f) else CloudMuted,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun LibraryToolbar(
    query: String,
    onQueryChange: (String) -> Unit,
    sort: Int,
    onSortChange: (Int) -> Unit,
    extra: BitStringsExtra,
    selecting: Boolean,
    selectedCount: Int,
    allSelected: Boolean,
    onSelect: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onRemoveSelected: () -> Unit,
    onDone: () -> Unit,
    doneLabel: String
) {
    val window = LocalBitWindow.current
    // The options scroll; Select and Done stay pinned so they are never off screen.
    val options = @Composable { rowModifier: Modifier ->
        Row(modifier = rowModifier, verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selecting) {
                    SortChip(extra.selectAll, allSelected) { onToggleSelectAll() }
                    SortChip(extra.removeSelected(selectedCount), selectedCount > 0) {
                        if (selectedCount > 0) onRemoveSelected()
                    }
                } else {
                    SortChip(extra.librarySortRecent, sort == 0) { onSortChange(0) }
                    SortChip(extra.librarySortTitle, sort == 1) { onSortChange(1) }
                    SortChip(extra.librarySortWatched, sort == 2) { onSortChange(2) }
                }
            }
            Spacer(Modifier.width(8.dp))
            // One chip that changes its label, so a remote keeps its place.
            SortChip(if (selecting) doneLabel else extra.selectItems, false) {
                if (selecting) onDone() else onSelect()
            }
        }
    }
    val search = @Composable { fieldModifier: Modifier ->
        GlassSearchField(
            value = query,
            placeholder = extra.librarySearchHint,
            onChange = onQueryChange,
            modifier = fieldModifier
        )
    }
    if (window.isCompactLandscape) {
        // Stacked rows left less than one poster row of a short screen.
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = window.pagePadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            search(Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            options(Modifier.weight(1.4f))
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = window.pagePadding)) {
            search(Modifier)
            Spacer(Modifier.height(10.dp))
            options(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SortChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (selected) BitCyan else InkSurfaceVariant,
        animationSpec = tween(Motion.Standard),
        label = "sortBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Ink else CloudMuted,
        animationSpec = tween(Motion.Standard),
        label = "sortFg"
    )
    Pressable(
        onClick = onClick,
        modifier = Modifier.semantics { this.selected = selected }
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(bg)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun RemoveButton(
    onClick: () -> Unit,
    desc: String,
    modifier: Modifier = Modifier
) {
    Pressable(
        onClick = onClick,
        modifier = modifier
            .size(38.dp)
            .clip(RoundedCornerShape(50))
            .background(InkSurfaceVariant)
            .semantics { contentDescription = desc }
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text = "✕", color = CloudMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** One row in the Downloads tab: state, progress, size and speed. */
@Composable
private fun DownloadRow(
    row: OfflineStore.DownloadRow,
    extra: BitStringsExtra,
    speed: Long,
    onPlay: (() -> Unit)?,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val done = row.state == Download.STATE_COMPLETED
    val failed = row.state == Download.STATE_FAILED
    val active = row.state == Download.STATE_DOWNLOADING ||
        row.state == Download.STATE_QUEUED ||
        row.state == Download.STATE_STOPPED

    val downloaded = formatBytes(context, row.bytesDownloaded)
    val totalLabel = if (row.totalBytes > 0) formatBytes(context, row.totalBytes) else null
    val sizeText = if (totalLabel != null) "$downloaded / $totalLabel" else downloaded
    val speedText = if (row.state == Download.STATE_DOWNLOADING && speed > 0) {
        " · ${formatBytes(context, speed)}/s"
    } else {
        ""
    }
    val sizeLine = buildString {
        append(sizeText)
        if (active) append(" · ${row.percent}%")
        append(speedText)
    }

    val info: @Composable (Modifier) -> Unit = { infoModifier ->
        Column(infoModifier) {
            Text(
                text = row.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(7.dp))
            StateChip(
                label = downloadStateLabel(extra, row.state),
                done = done,
                failed = failed
            )
            Spacer(Modifier.height(5.dp))
            // Its own line: beside the chip, percent and speed were cut off.
            Text(
                text = sizeLine,
                style = MaterialTheme.typography.labelSmall,
                color = CloudMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (active) {
                Spacer(Modifier.height(9.dp))
                ProgressTrack(progress = row.percent / 100f)
            }
        }
    }
    // A remote cannot reach the buttons inside a clickable row, so on TV only
    // the details are clickable and they get their own focus ring.
    val isTv = LocalIsTv.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SmoothCornerShape(18.dp))
            .background(InkSurface)
            // A finished download plays on tap.
            .then(if (onPlay != null && !isTv) Modifier.clickable(onClick = onPlay) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isTv && onPlay != null) {
            Pressable(onClick = onPlay, modifier = Modifier.weight(1f)) {
                info(Modifier.fillMaxWidth())
            }
        } else {
            info(Modifier.weight(1f))
        }
        Spacer(Modifier.width(12.dp))
        val actionIcon = when (row.state) {
            Download.STATE_DOWNLOADING, Download.STATE_QUEUED -> R.drawable.ic_player_pause
            Download.STATE_STOPPED -> R.drawable.ic_player_play
            Download.STATE_FAILED -> R.drawable.ic_player_replay
            else -> 0
        }
        val actionDesc = when (row.state) {
            Download.STATE_STOPPED -> extra.downloadResume
            Download.STATE_FAILED -> extra.downloadRetry
            else -> extra.downloadPause
        }
        if (actionIcon != 0) {
            RowIconButton(actionIcon, actionDesc) {
                when (row.state) {
                    Download.STATE_STOPPED -> onResume()
                    Download.STATE_FAILED -> onRetry()
                    else -> onPause()
                }
            }
            Spacer(Modifier.width(8.dp))
        }
        RemoveButton(onRemove, extra.remove)
    }
}

/** A small circular icon action, matched to [RemoveButton] in the same row. */
@Composable
private fun RowIconButton(@DrawableRes icon: Int, desc: String, onClick: () -> Unit) {
    Pressable(
        onClick = onClick,
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(50))
            .background(InkSurfaceVariant)
            .semantics { contentDescription = desc }
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = CloudMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun StateChip(label: String, done: Boolean, failed: Boolean) {
    val tint = when {
        done -> BitCyan
        failed -> Color(0xFFE2574C)
        else -> CloudMuted
    }
    Text(
        text = label,
        color = tint,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    )
}

@Composable
private fun ContinueRow(
    entry: WatchEntry,
    extra: BitStringsExtra,
    onResume: () -> Unit,
    onRemove: () -> Unit,
    onLongPress: () -> Unit
) {
    Pressable(
        onClick = onResume,
        onLongClick = onLongPress,
        modifier = Modifier.fillMaxWidth().tvRemembersFocus("library", entry.key)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SmoothCornerShape(18.dp))
                .background(InkSurface)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .aspectRatio(2f / 3f)
                    .clip(SmoothCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(InkSurfaceVariant, BitBlue.copy(alpha = 0.35f))
                        )
                    )
            ) {
                if (!entry.posterUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = entry.posterUrl,
                        contentDescription = entry.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(32.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x99000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_player_play),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                FitTitle(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2
                )
                // The episode first: a long source name must not cut it off.
                val meta = listOfNotNull(
                    if (entry.season != null && entry.episode != null) {
                        extra.episodeLabel(entry.season, entry.episode)
                    } else {
                        null
                    },
                    timeAgo(extra, entry.updatedAt),
                    entry.apiName?.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                Spacer(Modifier.height(3.dp))
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = CloudMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(9.dp))
                ProgressTrack(entry.progress)
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${(entry.progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = BitCyan,
                        fontWeight = FontWeight.Bold
                    )
                    remainingLabel(LocalStrings.current, entry.remainingMs)?.let { left ->
                        Text(
                            text = "  ·  $left",
                            style = MaterialTheme.typography.labelSmall,
                            color = CloudMuted
                        )
                    }
                }
            }
            // A remote cannot reach it; long press offers Remove instead.
            if (!LocalIsTv.current) {
                Spacer(Modifier.width(12.dp))
                RemoveButton(onRemove, "${extra.remove} ${entry.title}")
            }
        }
    }
}

@Composable
private fun ListCard(
    entry: WatchlistEntry,
    index: Int,
    extra: BitStringsExtra,
    selecting: Boolean,
    selected: Boolean,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    onLongPress: (() -> Unit)? = null
) {
    Box {
        Pressable(
            onClick = onOpen,
            onLongClick = onLongPress,
            modifier = if (selecting) {
                Modifier.semantics {
                    role = Role.Checkbox
                    toggleableState = ToggleableState(selected)
                }
            } else {
                Modifier
            }.tvRemembersFocus("library", entry.key)
        ) {
            RemotePosterCard(
                title = entry.title,
                subtitle = listOfNotNull(
                    entry.apiName?.takeIf { it.isNotBlank() },
                    timeAgo(extra, entry.addedAt)
                ).joinToString(" · "),
                posterUrl = entry.posterUrl,
                index = index,
                fillWidth = true
            )
        }
        if (selecting && selected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(SmoothCornerShape(18.dp))
                    .background(BitCyan.copy(alpha = 0.18f))
            )
        }
        typeLabel(entry.type)?.let { type ->
            Text(
                text = type.uppercase(),
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 6.dp, top = 6.dp, end = 44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x99000000))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        if (selecting) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(26.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) BitCyan else Color(0x99000000)),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Text(
                        text = "✓",
                        color = Ink,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            RemoveButton(
                onRemove,
                "${extra.remove} ${entry.title}",
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
            )
        }
    }
}

/** Short human size such as "12 MB"; used by the Downloads rows. */
private fun formatBytes(context: android.content.Context, bytes: Long): String =
    android.text.format.Formatter.formatShortFileSize(context, bytes.coerceAtLeast(0L))
