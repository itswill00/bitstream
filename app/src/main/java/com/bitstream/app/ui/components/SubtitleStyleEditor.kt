package com.bitstream.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bitstream.app.engine.SubtitleStyle
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.InkSurfaceVariant
import kotlin.math.abs

private val SUBTITLE_COLORS = listOf(
    0xFFFFFFFF.toInt(), // white
    0xFFFFEB3B.toInt(), // yellow
    0xFF22D3EE.toInt(), // cyan
    0xFF69F0AE.toInt(), // green
    0xFFFF80AB.toInt(), // pink
    0xFFFFB74D.toInt()  // orange
)


/** Shared subtitle appearance + sync editor, used by the player and Settings. */
@Composable
fun SubtitleStyleEditor(
    style: SubtitleStyle,
    offsetMs: Long,
    onStyleChange: (SubtitleStyle) -> Unit,
    onOffsetChange: (Long) -> Unit
) {
    val s = LocalStrings.current

    // Sync: same concept as CloudStream — shift cue times, shown as
    // "earlier / later", stepped by 100ms and 1000ms.
    val offsetLabel = when {
        offsetMs > 0 -> s.subtitleEarlier(abs(offsetMs))
        offsetMs < 0 -> s.subtitleLater(abs(offsetMs))
        else -> s.subtitleInSync
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = s.sync,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyLarge
        )
        Text(
            text = offsetLabel,
            color = if (offsetMs == 0L) CloudMuted else BitCyan,
            style = MaterialTheme.typography.labelLarge
        )
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SyncStep("−1s") { onOffsetChange(offsetMs - 1000) }
        SyncStep("−0.1s") { onOffsetChange(offsetMs - 100) }
        SyncStep(s.reset) { onOffsetChange(0) }
        SyncStep("+0.1s") { onOffsetChange(offsetMs + 100) }
        SyncStep("+1s") { onOffsetChange(offsetMs + 1000) }
    }

    SliderRow(
        label = s.textSize,
        valueLabel = "${style.fontSizeSp.toInt()} sp",
        value = style.fontSizeSp,
        range = 12f..34f,
        steps = 21
    ) { onStyleChange(style.copy(fontSizeSp = it)) }

    SliderRow(
        label = s.position,
        valueLabel = "${style.elevationDp} dp",
        value = style.elevationDp.toFloat(),
        range = 0f..100f,
        steps = 19
    ) { onStyleChange(style.copy(elevationDp = it.toInt())) }

    Spacer(Modifier.height(6.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = s.textColor,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyLarge
        )
        ResetPill(s.reset) { onStyleChange(SubtitleStyle()) }
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SUBTITLE_COLORS.forEach { color ->
            ColorSwatch(color, selected = style.textColor == color) {
                onStyleChange(style.copy(textColor = color))
            }
        }
    }

    Spacer(Modifier.height(18.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SubtitleToggle(s.bold, style.bold) { onStyleChange(style.copy(bold = it)) }
        SubtitleToggle(s.uppercase, style.uppercase) { onStyleChange(style.copy(uppercase = it)) }
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SubtitleToggle(s.outline, style.outline) { onStyleChange(style.copy(outline = it)) }
        SubtitleToggle(s.background, style.background) { onStyleChange(style.copy(background = it)) }
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(top = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(text = valueLabel, color = BitCyan, style = MaterialTheme.typography.labelLarge)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = BitCyan,
                activeTrackColor = BitCyan,
                inactiveTrackColor = Color(0x55FFFFFF)
            )
        )
    }
}

@Composable
private fun ColorSwatch(color: Int, selected: Boolean, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(color))
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) BitCyan else Color(0x55FFFFFF),
                    shape = RoundedCornerShape(50)
                )
        )
    }
}

@Composable
private fun SubtitleToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Pressable(onClick = { onChange(!checked) }) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (checked) BitCyan.copy(alpha = 0.18f) else InkSurfaceVariant)
                .padding(horizontal = 16.dp, vertical = 9.dp)
        ) {
            Text(
                text = label,
                color = if (checked) BitCyan else Color.White,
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
                .background(InkSurfaceVariant)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                color = CloudMuted,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun SyncStep(label: String, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(InkSurfaceVariant)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}
