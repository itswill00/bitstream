package com.bitstream.app.ui.components

import com.bitstream.app.ui.tv.tvFocusOutline
import com.bitstream.app.ui.theme.Ink
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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

private val SUBTITLE_COLORS = listOf(
    0xFFFFFFFF.toInt(), // white
    0xFFFFEB3B.toInt(), // yellow
    0xFF22D3EE.toInt(), // cyan
    0xFF69F0AE.toInt(), // green
    0xFFFF80AB.toInt(), // pink
    0xFFFFB74D.toInt()  // orange
)

/** Subtitle appearance editor (size, position, color, emphasis), no sync. */
@Composable
fun SubtitleStyleEditor(
    style: SubtitleStyle,
    onStyleChange: (SubtitleStyle) -> Unit
) {
    val s = LocalStrings.current

    val sliders: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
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
        }
    }
    val appearance: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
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
                SubtitleToggle(s.uppercase, style.uppercase) {
                    onStyleChange(style.copy(uppercase = it))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SubtitleToggle(s.outline, style.outline) {
                    onStyleChange(style.copy(outline = it))
                }
                SubtitleToggle(s.background, style.background) {
                    onStyleChange(style.copy(background = it))
                }
            }
            // Reset restores every setting, so it sits apart from any one of them.
            Spacer(Modifier.height(18.dp))
            ResetPill(s.reset) { onStyleChange(SubtitleStyle()) }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth >= 560.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(Modifier.weight(1f)) { sliders() }
                Column(Modifier.weight(1f)) { appearance() }
            }
        } else {
            Column(Modifier.fillMaxWidth()) {
                sliders()
                Spacer(Modifier.height(6.dp))
                appearance()
            }
        }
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
            modifier = Modifier
                .tvFocusOutline()
                .semantics { contentDescription = label },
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
    // A colour name; a screen reader would spell out a hex code.
    val names = LocalStrings.current.extra4
    val description = when (color) {
        SUBTITLE_COLORS[0] -> names.colorWhite
        SUBTITLE_COLORS[1] -> names.colorYellow
        SUBTITLE_COLORS[2] -> names.colorCyan
        SUBTITLE_COLORS[3] -> names.colorGreen
        SUBTITLE_COLORS[4] -> names.colorPink
        else -> names.colorOrange
    }
    Pressable(
        onClick = onClick,
        modifier = Modifier.semantics {
            this.selected = selected
            contentDescription = description
        }
    ) {
        // The ring keeps a gap, so it shows around the white swatch too.
        Box(
            modifier = Modifier
                .size(38.dp)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) BitCyan else Color(0x55FFFFFF),
                    shape = RoundedCornerShape(50)
                )
                .padding(if (selected) 5.dp else 1.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(color))
        )
    }
}

@Composable
private fun SubtitleToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Pressable(
        onClick = { onChange(!checked) },
        modifier = Modifier.semantics { this.selected = checked }
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (checked) BitCyan else InkSurfaceVariant)
                .padding(horizontal = 16.dp, vertical = 9.dp)
        ) {
            Text(
                text = label,
                color = if (checked) Ink else Color.White,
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
