package com.bitstream.app.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.engine.SubtitlePrefs
import com.bitstream.app.engine.SubtitleStyle
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.SubtitleStyleEditor
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurfaceVariant

@Composable
fun SubtitleSettingsScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    var style by remember { mutableStateOf(SubtitlePrefs.style(context)) }
    var offset by remember { mutableLongStateOf(SubtitlePrefs.offsetMs(context)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Pressable(onClick = onBack) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(InkSurfaceVariant)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "‹ ${s.back}",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = s.subtitleSettings,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = s.subtitleSettingsDesc,
            style = MaterialTheme.typography.bodyMedium,
            color = CloudMuted
        )
        Spacer(Modifier.height(16.dp))

        SubtitleStyleEditor(
            style = style,
            offsetMs = offset,
            onStyleChange = {
                style = it
                SubtitlePrefs.saveStyle(context, it)
            },
            onOffsetChange = {
                val clamped = it.coerceIn(-30_000L, 30_000L)
                offset = clamped
                SubtitlePrefs.saveOffset(context, clamped)
            }
        )

        Spacer(Modifier.height(24.dp))
        Text(
            text = buildString {
                append(s.brand)
                append(" • ")
                append(s.subtitleSettings)
            },
            style = MaterialTheme.typography.bodySmall,
            color = BitCyan
        )
        Spacer(Modifier.height(120.dp))
    }
}
