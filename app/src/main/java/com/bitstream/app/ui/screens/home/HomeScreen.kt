package com.bitstream.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.data.SampleData
import com.bitstream.app.data.Title
import com.bitstream.app.ui.components.BitBottomBar
import com.bitstream.app.ui.components.BitTab
import com.bitstream.app.ui.components.BitstreamMark
import com.bitstream.app.ui.components.Chip
import com.bitstream.app.ui.components.PosterCard
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.SearchGlyph
import com.bitstream.app.ui.components.SectionHeader
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitBlue
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.BitViolet
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurfaceVariant

@Composable
fun HomeScreen(
    onOpenDetail: (String) -> Unit,
    onSelectTab: (BitTab) -> Unit
) {
    val s = LocalStrings.current

    Scaffold(
        containerColor = Ink,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            BitBottomBar(
                active = BitTab.Home,
                homeLabel = s.navHome,
                searchLabel = s.navSearch,
                settingsLabel = s.navSettings,
                onSelect = onSelectTab
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TopBar()
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                item { Hero(onClick = { onOpenDetail(SampleData.popular[1].id) }) }
                item { CategoryChips() }
                item {
                    SectionHeader(
                        title = s.homeContinue,
                        modifier = Modifier.padding(horizontal = 20.dp),
                        action = s.seeAll
                    )
                }
                item { PosterRow(SampleData.continueWatching, land = true, onClick = onOpenDetail) }
                item {
                    SectionHeader(
                        title = s.homePopular,
                        modifier = Modifier.padding(horizontal = 20.dp),
                        action = s.seeAll
                    )
                }
                item { PosterRow(SampleData.popular, onClick = onOpenDetail) }
                item {
                    SectionHeader(
                        title = s.homeNew,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
                item { PosterRow(SampleData.newlyAdded, onClick = onOpenDetail) }
                item {
                    SectionHeader(
                        title = s.homeAnime,
                        modifier = Modifier.padding(horizontal = 20.dp),
                        action = s.seeAll
                    )
                }
                item { PosterRow(SampleData.anime, onClick = onOpenDetail) }
            }
        }
    }
}

@Composable
private fun TopBar() {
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

@Composable
private fun Hero(onClick: () -> Unit) {
    val s = LocalStrings.current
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
                Chip(s.editorPick)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Neon City Nights",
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
                    Text(text = s.watch, color = Ink, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun CategoryChips() {
    val cats = listOf("Movies", "Series", "Anime", "Drama", "Cartoon", "LIVE")
    LazyRow(
        modifier = Modifier.padding(top = 20.dp, bottom = 4.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(cats) { i, c ->
            if (i == 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(BitCyan)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = c,
                        color = Ink,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Chip(c)
            }
        }
    }
}

@Composable
private fun PosterRow(
    items: List<Title>,
    land: Boolean = false,
    onClick: (String) -> Unit
) {
    LazyRow(
        modifier = Modifier.padding(top = 12.dp, bottom = 14.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        itemsIndexed(items) { i, t ->
            Pressable(onClick = { onClick(t.id) }) {
                PosterCard(
                    title = t.name,
                    subtitle = "${t.year} • ${t.rating}",
                    index = i,
                    width = if (land) 200.dp else 132.dp
                )
            }
        }
    }
}