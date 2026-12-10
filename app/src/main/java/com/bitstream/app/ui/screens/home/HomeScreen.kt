package com.bitstream.app.ui.screens.home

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.bitstream.app.data.PlayRequest
import com.bitstream.app.data.WatchStore
import com.bitstream.app.engine.Engine
import com.bitstream.app.engine.HomeFeedCache
import com.bitstream.app.engine.HomeSection
import com.bitstream.app.engine.ProviderPrefs
import com.bitstream.app.engine.LiveResult
import com.bitstream.app.engine.loadHomeFeed
import com.bitstream.app.ui.components.BitstreamMark
import com.bitstream.app.ui.components.Chip
import com.bitstream.app.ui.components.GhostButton
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.RemotePosterCard
import com.bitstream.app.ui.components.SearchGlyph
import com.bitstream.app.ui.components.SectionHeader
import com.bitstream.app.ui.components.ShimmerRow
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitBlue
import com.bitstream.app.ui.theme.BitViolet
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurfaceVariant

private sealed interface FeedState {
    data object Loading : FeedState
    data object Empty : FeedState
    data class Ready(val sections: List<HomeSection>) : FeedState
}

@Composable
fun HomeScreen(
    onOpenLive: (String, String) -> Unit,
    onOpenSearch: () -> Unit,
    onResumePlay: (PlayRequest) -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val engineState by Engine.state.collectAsState()
    var reload by remember { mutableStateOf(0) }

    val revision = WatchStore.revision
    val continueEntries = remember(revision) { WatchStore.all(context) }

    val providerVersion = ProviderPrefs.version
    val cachedFeed = remember(providerVersion) { HomeFeedCache.get(context)?.first ?: emptyList() }
    val feed by produceState<FeedState>(
        if (cachedFeed.isNotEmpty()) FeedState.Ready(cachedFeed) else FeedState.Loading,
        engineState.providers,
        reload,
        providerVersion
    ) {
        if (engineState.providers <= 0) {
            value = if (engineState.syncing) FeedState.Loading else FeedState.Empty
            return@produceState
        }
        val sections = runCatching { loadHomeFeed(context, force = reload > 0) }
            .getOrDefault(emptyList())
        value = if (sections.isEmpty()) FeedState.Empty else FeedState.Ready(sections)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(onOpenSearch)

        if (continueEntries.isNotEmpty()) {
            SectionHeader(
                title = s.homeContinue,
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .fillMaxWidth()
            )
            LazyRow(
                modifier = Modifier.padding(bottom = 6.dp),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                itemsIndexed(continueEntries) { i, entry ->
                    Pressable(onClick = { onResumePlay(entry.toPlayRequest()) }) {
                        RemotePosterCard(
                            title = entry.title,
                            subtitle = "Resume • ${(entry.progress * 100).toInt()}%",
                            posterUrl = entry.posterUrl,
                            index = i,
                            width = 132.dp
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (val state = feed) {
                FeedState.Loading -> LoadingFeed()
                FeedState.Empty -> EmptyFeed(onRetry = { reload++ })
                is FeedState.Ready -> FeedContent(state.sections, onOpenLive)
            }
        }
    }
}

@Composable
private fun TopBar(onOpenSearch: () -> Unit) {
    val s = LocalStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BitstreamMark(size = 34.dp)
        Spacer(Modifier.width(12.dp))
        Text(
            text = s.appName,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.weight(1f))
        Pressable(onClick = onOpenSearch) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(50))
                    .background(InkSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                SearchGlyph(size = 20.dp, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun FeedContent(sections: List<HomeSection>, onOpenLive: (String, String) -> Unit) {
    val s = LocalStrings.current
    val hero = sections.firstOrNull()?.items?.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        if (hero != null) {
            item { Hero(hero, s.watch) { onOpenLive(hero.apiName, hero.url) } }
        }
        sections.forEach { section ->
            item {
                SectionHeader(
                    title = section.name,
                    modifier = Modifier
                        .padding(start = 20.dp, end = 20.dp, top = 18.dp)
                        .fillMaxWidth()
                )
            }
            item {
                LazyRow(
                    modifier = Modifier.padding(top = 12.dp, bottom = 6.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(section.items) { i, item ->
                        Pressable(onClick = { onOpenLive(item.apiName, item.url) }) {
                            RemotePosterCard(
                                title = item.name,
                                subtitle = item.apiName,
                                posterUrl = item.posterUrl,
                                index = i,
                                width = if (section.horizontal) 200.dp else 132.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Hero(item: LiveResult, watchLabel: String, onClick: () -> Unit) {
    Pressable(onClick = onClick, modifier = Modifier.padding(horizontal = 20.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF233A7A), BitBlue, BitViolet),
                        start = Offset.Zero,
                        end = Offset.Infinite
                    )
                )
        ) {
            if (!item.posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.posterUrl,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xCC000000))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(20.dp)
            ) {
                Chip(item.apiName)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "▶", color = Ink, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Text(text = watchLabel, color = Ink, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun LoadingFeed() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        repeat(3) {
            ShimmerRow(count = 4, width = 132.dp)
        }
    }
}

@Composable
private fun EmptyFeed(onRetry: () -> Unit) {
    val s = LocalStrings.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = s.emptyHome, color = CloudMuted, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(14.dp))
            GhostButton(text = s.syncNow) { onRetry() }
        }
    }
}