package com.bitstream.app.ui.screens.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.R
import com.bitstream.app.engine.AppCaches
import com.bitstream.app.engine.StorageSnapshot
import com.bitstream.app.ui.components.BackPill
import com.bitstream.app.ui.components.ConfirmDialog
import com.bitstream.app.ui.components.NoticeBus
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.SettingsIcon
import com.bitstream.app.ui.components.SettingsMasonry
import com.bitstream.app.ui.components.SettingsPageHeader
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun StorageScreen(onBack: () -> Unit, onOpenDownloads: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current
    val scope = rememberCoroutineScope()

    var snapshot by remember { mutableStateOf<StorageSnapshot?>(null) }
    var busy by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        snapshot = AppCaches.snapshot(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = window.contentPadding)
    ) {
        Spacer(Modifier.height(if (window.isCompactLandscape) 4.dp else 12.dp))
        BackPill(label = "‹ ${s.back}", onClick = onBack)
        Spacer(Modifier.height(if (window.isCompactLandscape) 12.dp else 20.dp))
        SettingsPageHeader(R.drawable.ic_set_storage, s.extra4.storageTitle, s.extra4.storageDesc)
        Spacer(Modifier.height(if (window.isCompactLandscape) 12.dp else 20.dp))

        val current = snapshot
        SettingsMasonry(
            columns = if (window.isLandscape && window.width >= 720.dp) 2 else 1,
            gap = 0.dp,
            columnGap = 12.dp
        ) {
            StorageCard(
                icon = R.drawable.ic_set_trash,
                title = s.extra4.storageCacheTitle,
                value = current?.let { formatBytes(it.cacheBytes) } ?: s.loading,
                desc = s.extra4.storageCacheDesc,
                breakdown = current?.let {
                    listOf(
                        s.extra4.storagePosterCache to formatBytes(it.imageCacheBytes),
                        s.extra4.storageSubtitleCache to formatBytes(it.subtitleCacheBytes),
                        s.extra4.storageOtherCache to formatBytes(it.otherCacheBytes)
                    )
                }.orEmpty(),
                actionLabel = s.extra4.storageClearCache,
                actionEnabled = current != null && !busy,
                onAction = { confirmClear = true }
            )

            StorageCard(
                icon = R.drawable.ic_set_download,
                title = s.extra4.storageDownloadsTitle,
                value = current?.let {
                    s.extra4.storageDownloadSummary(it.downloadCount, formatBytes(it.downloadBytes))
                } ?: s.loading,
                desc = s.extra4.storageDownloadsDesc,
                actionLabel = s.extra4.storageOpenDownloads,
                actionEnabled = true,
                onAction = onOpenDownloads
            )

            StorageCard(
                icon = R.drawable.ic_set_storage,
                title = s.extra4.storageFreeTitle,
                value = current?.let { formatBytes(it.freeBytes) } ?: s.loading,
                desc = s.extra4.storageFreeDesc
            )
        }

        Spacer(Modifier.height(window.overlayBottomPadding))
    }

    if (confirmClear) {
        ConfirmDialog(
            title = s.extra4.storageClearCache,
            message = s.extra4.storageClearCacheConfirm,
            confirmLabel = s.confirm,
            cancelLabel = s.cancel,
            onConfirm = {
                confirmClear = false
                if (busy) return@ConfirmDialog
                busy = true
                scope.launch {
                    AppCaches.clear(context)
                    busy = false
                    reload++
                    NoticeBus.show(s.done)
                }
            },
            onCancel = { confirmClear = false }
        )
    }
}

@Composable
private fun StorageCard(
    @DrawableRes icon: Int,
    title: String,
    value: String,
    desc: String,
    breakdown: List<Pair<String, String>> = emptyList(),
    actionLabel: String? = null,
    actionEnabled: Boolean = true,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(SmoothCornerShape(18.dp))
            .background(InkSurface)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingsIcon(icon, size = 42.dp)
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    color = BitCyan,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = desc,
            style = MaterialTheme.typography.bodySmall,
            color = CloudMuted
        )
        if (breakdown.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                breakdown.forEach { (label, size) ->
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = size,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = CloudMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            val button: @Composable () -> Unit = {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(InkSurfaceVariant)
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = actionLabel,
                        color = BitCyan,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (actionEnabled) {
                Pressable(onClick = onAction) { button() }
            } else {
                Box(Modifier.alpha(0.5f)) { button() }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}
