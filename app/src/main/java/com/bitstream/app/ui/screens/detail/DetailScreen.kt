package com.bitstream.app.ui.screens.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import com.bitstream.app.ui.components.Chip
import com.bitstream.app.ui.components.GhostButton
import com.bitstream.app.ui.components.GradientButton
import com.bitstream.app.ui.components.PosterCard
import com.bitstream.app.ui.components.SectionHeader
import com.bitstream.app.ui.theme.BitBlue
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.BitViolet
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant

@Composable
fun DetailScreen(
    titleId: String,
    onBack: () -> Unit,
    onPlay: (String) -> Unit
) {
    val title = SampleData.byId(titleId)
    val accent = listOf(BitBlue, BitCyan, BitViolet)[title.id.hashCode().mod(3)]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .verticalScroll(rememberScrollState())
    ) {
        Backdrop(title.name, accent, onBack)

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = title.name,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Chip(title.kind)
                Chip(title.year)
                Chip(title.runtime)
                Chip("★ ${title.rating}")
            }

            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GradientButton(text = "▶  Tonton", modifier = Modifier.weight(1f)) {
                    onPlay(title.id)
                }
                GhostButton(text = "+ Daftar") {}
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton(text = "⬇ Download", modifier = Modifier.weight(1f)) {}
                GhostButton(text = "↗ Bagikan") {}
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Sumber",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                title.providers.forEach { Chip(it) }
            }

            Spacer(Modifier.height(20.dp))
            SectionHeader(title = "Sinopsis")
            Spacer(Modifier.height(8.dp))
            Text(
                text = title.synopsis,
                style = MaterialTheme.typography.bodyLarge,
                color = CloudMuted
            )

            if (title.episodes.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                SectionHeader(title = "Episode", action = "${title.episodes.size} total")
                Spacer(Modifier.height(12.dp))
                title.episodes.forEachIndexed { i, episode ->
                    EpisodeRow(
                        number = episode.number,
                        name = episode.name,
                        duration = episode.duration,
                        index = i,
                        onPlay = { onPlay(title.id) }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            SectionHeader(title = "Serupa")
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                SampleData.popular.take(3).forEachIndexed { i, t ->
                    PosterCard(
                        title = t.name,
                        subtitle = "${t.year} • ${t.rating}",
                        index = i,
                        width = 120.dp,
                        modifier = Modifier.clickable { } // same-screen nav handled by parent later
                    )
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun Backdrop(name: String, accent: Color, onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF171B2C), accent.copy(alpha = 0.85f)),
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
                        colors = listOf(Color(0x66000000), Color.Transparent, Ink)
                    )
                )
        )

        // Back button
        Box(
            modifier = Modifier
                .systemBarsPadding()
                .padding(start = 16.dp, top = 8.dp)
                .size(40.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x66000000))
                .clickable { onBack() },
            contentAlignment = Alignment.Center
        ) {
            Text(text = "‹", color = Color.White, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun EpisodeRow(
    number: Int,
    name: String,
    duration: String,
    index: Int,
    onPlay: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(InkSurface)
            .clickable { onPlay() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(InkSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$number",
                color = BitCyan,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = duration,
                style = MaterialTheme.typography.bodyMedium,
                color = CloudMuted
            )
        }
        Text(text = "▶", color = CloudMuted)
    }
}