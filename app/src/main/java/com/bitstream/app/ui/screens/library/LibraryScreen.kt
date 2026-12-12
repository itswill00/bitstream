package com.bitstream.app.ui.screens.library

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.bitstream.app.data.PlayRequest
import com.bitstream.app.data.WatchEntry
import com.bitstream.app.data.WatchStore
import com.bitstream.app.data.WatchlistEntry
import com.bitstream.app.data.WatchlistStore
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.FitTitle
import com.bitstream.app.ui.components.RemotePosterCard
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitBlue
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.rememberPosterMinWidth

@Composable
fun LibraryScreen(
    onResumePlay: (PlayRequest) -> Unit,
    onOpenLive: (String, String) -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }

    val watchRevision = WatchStore.revision
    val continueEntries = remember(watchRevision) { WatchStore.continueWatching(context) }

    val listRevision = WatchlistStore.revision
    val listEntries = remember(listRevision) { WatchlistStore.all(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding()
    ) {
        Text(
            text = s.libraryTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp)
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SegmentTab(s.libraryContinue, tab == 0) { tab = 0 }
            SegmentTab(s.libraryList, tab == 1) { tab = 1 }
        }
        Spacer(Modifier.height(14.dp))

        if (tab == 0) {
            if (continueEntries.isEmpty()) {
                EmptyState(s.libraryEmptyContinue)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(continueEntries) { i, entry ->
                        ContinueRow(
                            entry = entry,
                            index = i,
                            removeLabel = s.libraryRemove,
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
                            onRemove = { WatchStore.remove(context, entry.key) }
                        )
                    }
                }
            }
        } else {
            if (listEntries.isEmpty()) {
                EmptyState(s.libraryEmptyList)
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = rememberPosterMinWidth()),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    gridItemsIndexed(listEntries) { i, entry ->
                        ListCard(
                            entry = entry,
                            index = i,
                            onOpen = { entry.apiName?.let { onOpenLive(it, entry.url) } },
                            onRemove = { WatchlistStore.remove(context, entry.key) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentTab(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (selected) BitCyan else InkSurfaceVariant,
        label = "segBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Ink else CloudMuted,
        label = "segFg"
    )
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(bg)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = message,
            color = CloudMuted,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(horizontal = 40.dp)
        )
    }
}

@Composable
private fun ContinueRow(
    entry: WatchEntry,
    index: Int,
    removeLabel: String,
    onResume: () -> Unit,
    onRemove: () -> Unit
) {
    Pressable(onClick = onResume, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(InkSurface)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(14.dp))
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
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                FitTitle(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2
                )
                if (!entry.apiName.isNullOrBlank()) {
                    Text(
                        text = entry.apiName,
                        style = MaterialTheme.typography.bodySmall,
                        color = CloudMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                ProgressTrack(entry.progress)
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(50))
                    .background(InkSurfaceVariant)
                    .clickableNoRipple(onRemove),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "✕", color = CloudMuted, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun ProgressTrack(progress: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(50))
            .background(InkSurfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(BitBlue, BitCyan)))
        )
    }
}

@Composable
private fun ListCard(
    entry: WatchlistEntry,
    index: Int,
    onOpen: () -> Unit,
    onRemove: () -> Unit
) {
    Box {
        Pressable(onClick = onOpen) {
            RemotePosterCard(
                title = entry.title,
                subtitle = entry.apiName.orEmpty(),
                posterUrl = entry.posterUrl,
                index = index,
                fillWidth = true
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(26.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x99000000))
                .clickableNoRipple(onRemove),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "✕", color = Color.White, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Small clickable overlay helper for remove buttons on top of cards. */
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)
