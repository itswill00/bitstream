package com.bitstream.app.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.data.SampleData
import com.bitstream.app.data.Title
import com.bitstream.app.engine.Engine
import com.bitstream.app.engine.LiveResult
import com.bitstream.app.engine.providerNames
import com.bitstream.app.engine.searchLive
import com.bitstream.app.ui.components.BitBottomBar
import com.bitstream.app.ui.components.BitTab
import com.bitstream.app.ui.components.Chip
import com.bitstream.app.ui.components.PosterCard
import com.bitstream.app.ui.components.RemotePosterCard
import com.bitstream.app.ui.components.SearchGlyph
import com.bitstream.app.ui.components.SectionHeader
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudFaint
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurfaceVariant
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    onOpenDetail: (String) -> Unit,
    onOpenLive: (String, String) -> Unit,
    onSelectTab: (BitTab) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var live by remember { mutableStateOf<List<LiveResult>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    val engineState by Engine.state.collectAsState()
    val hasProviders = engineState.providers > 0 || providerNames().isNotEmpty()

    val sampleResults: List<Title> = remember(query) {
        if (query.isBlank()) emptyList()
        else SampleData.all.filter { it.name.contains(query, ignoreCase = true) }
    }

    LaunchedEffect(query, hasProviders) {
        if (query.length >= 2 && hasProviders) {
            loading = true
            delay(350)
            live = searchLive(query)
            loading = false
        } else {
            live = emptyList()
            loading = false
        }
    }

    Scaffold(
        containerColor = Ink,
        bottomBar = { BitBottomBar(active = BitTab.Search, onSelect = onSelectTab) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .systemBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Cari",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (hasProviders) "${engineState.providers} provider aktif" else "Menyiapkan provider…",
                color = CloudMuted,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(14.dp))
            SearchBar(query = query, onQueryChange = { query = it })
            Spacer(Modifier.height(20.dp))

            when {
                query.isBlank() -> DefaultContent(onOpenDetail)
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    CircularProgressIndicator(color = BitCyan)
                }
                live.isNotEmpty() -> {
                    Text(
                        text = "${live.size} hasil dari provider",
                        color = CloudMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(live) { i, item ->
                            RemotePosterCard(
                                title = item.name,
                                subtitle = item.apiName,
                                posterUrl = item.posterUrl,
                                index = i,
                                fillWidth = true,
                                onClick = { onOpenLive(item.apiName, item.url) }
                            )
                        }
                    }
                }
                sampleResults.isNotEmpty() -> {
                    Text(
                        text = "${sampleResults.size} hasil (contoh)",
                        color = CloudMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    SampleGrid(sampleResults, onOpenDetail)
                }
                else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Text(
                        text = "Nggak ada hasil untuk \"$query\"",
                        color = CloudMuted,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun DefaultContent(onOpenDetail: (String) -> Unit) {
    SectionHeader(title = "Pencarian terakhir")
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Chip("Midnight Signal")
        Chip("Neon Harbor")
        Chip("Anime")
    }
    Spacer(Modifier.height(24.dp))
    SectionHeader(title = "Jelajahi genre")
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Chip("Aksi")
        Chip("Sci-Fi")
        Chip("Drama")
    }
    Spacer(Modifier.height(24.dp))
    SectionHeader(title = "Trending")
    Spacer(Modifier.height(12.dp))
    SampleGrid(SampleData.popular, onOpenDetail)
}

@Composable
private fun SampleGrid(items: List<Title>, onOpenDetail: (String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        itemsIndexed(items) { i, item ->
            PosterCard(
                title = item.name,
                subtitle = "${item.year} • ${item.rating}",
                index = i,
                fillWidth = true,
                modifier = Modifier.clickable { onOpenDetail(item.id) }
            )
        }
    }
}

@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(InkSurfaceVariant)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchGlyph(size = 20.dp, color = CloudMuted)
        Spacer(Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = "Cari film, series, anime…",
                    color = CloudFaint,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = CloudMuted,
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(CloudMuted),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
