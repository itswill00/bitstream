package com.bitstream.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.InkSurfaceVariant
import kotlin.math.abs
import kotlin.math.roundToLong

/** Maximum subtitle delay the user can dial in, in either direction. */
const val SUBTITLE_SYNC_RANGE_MS = 30_000L

/** "+1.20 s" / "-0.50 s" / "0.00 s" — the shared readout format. */
fun subtitleOffsetText(ms: Long): String {
    if (ms == 0L) return "0.00 s"
    val sign = if (ms > 0) "+" else "\u2212"
    return "%s%.2f s".format(sign, abs(ms) / 1000.0)
}

private fun snap(value: Float): Long =
    (value / 50f).roundToLong() * 50L

private fun clamp(value: Long): Long =
    value.coerceIn(-SUBTITLE_SYNC_RANGE_MS, SUBTITLE_SYNC_RANGE_MS)

/**
 * CloudStream-style subtitle delay editor, made friendlier: a large live readout,
 * a slider that only commits when released (so the player is not re-parsed on
 * every pixel), and quick nudges from 0.1s up to 5s with a one-tap reset.
 */
@Composable
fun SubtitleSyncEditor(
    offsetMs: Long,
    onOffsetChange: (Long) -> Unit
) {
    val s = LocalStrings.current
    // While dragging, show the in-progress value without committing it.
    var drag by remember { mutableStateOf<Float?>(null) }
    val shown = drag ?: offsetMs.toFloat()
    val shownMs = shown.roundToLong()

    val status = when {
        shownMs > 0 -> s.subtitleLater(abs(shownMs))
        shownMs < 0 -> s.subtitleEarlier(abs(shownMs))
        else -> s.subtitleInSync
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(InkSurfaceVariant)
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = subtitleOffsetText(shownMs),
                style = MaterialTheme.typography.headlineMedium,
                color = if (shownMs == 0L) MaterialTheme.colorScheme.onSurface else BitCyan,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(text = status, style = MaterialTheme.typography.bodyMedium, color = CloudMuted)
        }

        Spacer(Modifier.height(12.dp))
        Slider(
            value = shown,
            onValueChange = { drag = it },
            onValueChangeFinished = {
                drag?.let { onOffsetChange(clamp(snap(it))) }
                drag = null
            },
            valueRange = -SUBTITLE_SYNC_RANGE_MS.toFloat()..SUBTITLE_SYNC_RANGE_MS.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = BitCyan,
                activeTrackColor = BitCyan,
                inactiveTrackColor = Color(0x55FFFFFF)
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "\u221230 s",
                color = CloudMuted,
                style = MaterialTheme.typography.bodySmall
            )
            Text(text = "0", color = CloudMuted, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "+30 s",
                color = CloudMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SyncPill("\u22125s") { onOffsetChange(clamp(offsetMs - 5000)) }
            SyncPill("\u22121s") { onOffsetChange(clamp(offsetMs - 1000)) }
            SyncPill("\u22120.5s") { onOffsetChange(clamp(offsetMs - 500)) }
            SyncPill("\u22120.1s") { onOffsetChange(clamp(offsetMs - 100)) }
            ResetPill(s.reset) { onOffsetChange(0) }
            SyncPill("+0.1s") { onOffsetChange(clamp(offsetMs + 100)) }
            SyncPill("+0.5s") { onOffsetChange(clamp(offsetMs + 500)) }
            SyncPill("+1s") { onOffsetChange(clamp(offsetMs + 1000)) }
            SyncPill("+5s") { onOffsetChange(clamp(offsetMs + 5000)) }
        }
    }
}

@Composable
private fun SyncPill(label: String, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(InkSurfaceVariant)
                .padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun ResetPill(label: String, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(BitCyan.copy(alpha = 0.18f))
                .padding(horizontal = 16.dp, vertical = 9.dp)
        ) {
            Text(text = label, color = BitCyan, style = MaterialTheme.typography.labelLarge)
        }
    }
}
