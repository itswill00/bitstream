package com.bitstream.app.ui.screens.update

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bitstream.app.engine.Updater
import com.bitstream.app.ui.components.BitstreamMark
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant

/**
 * In-app update prompt, styled to match the rest of Bitstream (Ink surfaces,
 * the app mark and a cyan primary action) instead of the stock Material dialog.
 *
 * @param progress 0..1 while downloading, or null when idle.
 * @param permissionNeeded when true the primary action opens the install
 *   permission settings instead of starting the download.
 */
@Composable
fun UpdateDialog(
    info: Updater.UpdateInfo,
    progress: Float?,
    permissionNeeded: Boolean,
    onUpdate: () -> Unit,
    onSkip: () -> Unit,
    onLater: () -> Unit
) {
    val s = LocalStrings.current
    val downloading = progress != null

    Dialog(
        onDismissRequest = { if (!downloading) onLater() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 380.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(InkSurface)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BitstreamMark(size = 56.dp)

            Spacer(Modifier.height(14.dp))
            Text(
                text = s.updateAvailable,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "v${info.version}",
                style = MaterialTheme.typography.bodyMedium,
                color = BitCyan,
                fontWeight = FontWeight.SemiBold
            )

            if (info.notes.isNotBlank()) {
                Spacer(Modifier.height(18.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Ink)
                        .padding(14.dp)
                ) {
                    Text(
                        text = s.whatsNew,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = info.notes.trim(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CloudMuted,
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    )
                }
            }

            if (info.apkSize > 0) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = info.sizeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = CloudMuted
                )
            }

            if (permissionNeeded) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = s.installPermission,
                    style = MaterialTheme.typography.bodySmall,
                    color = BitCyan,
                    textAlign = TextAlign.Center
                )
            }

            if (downloading) {
                Spacer(Modifier.height(18.dp))
                LinearProgressIndicator(
                    progress = { progress ?: 0f },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)),
                    color = BitCyan,
                    trackColor = InkSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${s.downloadingUpdate} ${((progress ?: 0f) * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = CloudMuted
                )
            }

            Spacer(Modifier.height(22.dp))
            PrimaryPill(
                label = if (downloading) s.downloadingUpdate else s.updateNow,
                enabled = !downloading,
                onClick = onUpdate
            )

            if (!downloading) {
                Spacer(Modifier.height(10.dp))
                Pressable(onClick = onSkip) {
                    Text(
                        text = s.updateSkip,
                        style = MaterialTheme.typography.labelLarge,
                        color = CloudMuted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

/** Small, consistent notice used for "up to date" and error feedback. */
@Composable
fun UpdateNoticeDialog(
    title: String,
    message: String,
    action: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 380.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(InkSurface)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = CloudMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(22.dp))
            PrimaryPill(label = action, enabled = true, onClick = onDismiss)
        }
    }
}

@Composable
private fun PrimaryPill(label: String, enabled: Boolean, onClick: () -> Unit) {
    Pressable(onClick = { if (enabled) onClick() }) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(if (enabled) BitCyan else InkSurfaceVariant)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (enabled) Ink else CloudMuted,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
