package com.bitstream.app.ui.screens.settings

import android.widget.Toast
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.BuildConfig
import com.bitstream.app.data.EpisodeProgressStore
import com.bitstream.app.data.RecentSearches
import com.bitstream.app.data.WatchStore
import com.bitstream.app.data.WatchlistStore
import com.bitstream.app.engine.Engine
import com.bitstream.app.engine.HomeFeedCache
import com.bitstream.app.engine.PlaybackResolver
import com.bitstream.app.engine.UpdateBus
import com.bitstream.app.ui.components.BitstreamMark
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitBlue
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.BitMagenta
import com.bitstream.app.ui.theme.BitViolet
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
fun SettingsScreen(
    onOpenProviders: () -> Unit,
    onOpenPlayerSettings: () -> Unit,
    onOpenSubtitleSettings: () -> Unit,
    onOpenOnlineSubtitles: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenBugReport: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val engineState by Engine.state.collectAsState()

    var cacheLabel by remember { mutableStateOf("") }
    var cacheRev by remember { mutableIntStateOf(0) }
    var listCount by remember { mutableIntStateOf(0) }
    // Risky actions ask for confirmation first.
    var confirmTitle by remember { mutableStateOf<String?>(null) }
    var confirmAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    LaunchedEffect(cacheRev) {
        listCount = withContext(Dispatchers.IO) { WatchlistStore.all(context).size }
        val bytes = withContext(Dispatchers.IO) { dirSize(context.cacheDir) }
        cacheLabel = formatBytes(bytes)
    }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text(
            text = s.settingsTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(16.dp))
        HeroCard(onOpenAbout)

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatTile(
                value = engineState.providers.toString(),
                label = s.sectionPlayback,
                accent = BitCyan,
                modifier = Modifier.weight(1f)
            )
            StatTile(
                value = listCount.toString(),
                label = s.libraryList,
                accent = BitViolet,
                modifier = Modifier.weight(1f)
            )
            StatTile(
                value = cacheLabel.ifBlank { "-" },
                label = s.clearCache,
                accent = BitBlue,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(20.dp))
        SettingsSection(title = s.sectionPlayback, emoji = "▶️", accent = BitCyan) {
            SettingsRow("📡", s.sourceProvider, s.sourceProviderDesc, onOpenProviders)
            RowDivider()
            SettingsRow("🎮", s.player, s.playerDesc, onOpenPlayerSettings)
            RowDivider()
            SettingsRow("🎨", s.subtitleSettings, s.subtitleSettingsDesc, onOpenSubtitleSettings)
            RowDivider()
            SettingsRow("💬", s.onlineSubtitles, s.onlineSubtitlesDesc, onOpenOnlineSubtitles)
        }

        Spacer(Modifier.height(18.dp))
        SettingsSection(title = s.sectionApp, emoji = "✨", accent = BitViolet) {
            SettingsRow("🗣️", s.extra.appLanguage, s.extra.appLanguageDesc, onOpenLanguage)
            RowDivider()
            SettingsRow("🛡️", s.extra.network, s.extra.networkDesc, onOpenNetwork)
            RowDivider()
            SettingsRow("⬆️", s.checkUpdates, s.checkUpdatesDesc) { UpdateBus.requestCheck() }
        }

        Spacer(Modifier.height(18.dp))
        SettingsSection(title = s.dataStorage, emoji = "💾", accent = BitBlue) {
            SettingsRow("📦", s.extra.backupTitle, s.extra.backupDesc, onOpenBackup)
            RowDivider()
            SettingsRow("🕘", s.clearWatchHistory, s.clearWatchHistoryDesc) {
                confirmTitle = s.clearWatchHistory
                confirmAction = {
                    WatchStore.clear(context)
                    EpisodeProgressStore.clear(context)
                    cacheRev++
                    toast(s.done)
                }
            }
            RowDivider()
            SettingsRow("🔎", s.clearSearches, s.clearSearchesDesc) {
                confirmTitle = s.clearSearches
                confirmAction = {
                    RecentSearches.clear(context)
                    toast(s.done)
                }
            }
            RowDivider()
            SettingsRow(
                "🧹",
                s.clearCache,
                if (cacheLabel.isBlank()) s.clearCacheDesc else "${s.clearCacheDesc} · ${s.cacheUsage(cacheLabel)}"
            ) {
                confirmTitle = s.clearCache
                confirmAction = {
                    HomeFeedCache.clear(context)
                    PlaybackResolver.clear()
                    toast(s.done)
                    cacheRev++
                }
            }
            RowDivider()
            SettingsRow("🗑️", s.clearMyList, s.clearMyListDesc) {
                confirmTitle = s.clearMyList
                confirmAction = {
                    WatchlistStore.all(context).forEach { WatchlistStore.remove(context, it.key) }
                    cacheRev++
                    toast(s.done)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        SettingsSection(title = s.sectionDebug, emoji = "🐞", accent = BitMagenta) {
            SettingsRow("📜", s.settingsLogs, s.settingsLogsDesc, onOpenLogs)
            RowDivider()
            SettingsRow("🐛", s.reportBug, s.reportBugDesc, onOpenBugReport)
        }

        Spacer(Modifier.height(120.dp))
    }

    if (confirmTitle != null) {
        AlertDialog(
            onDismissRequest = {
                confirmTitle = null
                confirmAction = null
            },
            title = { Text(confirmTitle.orEmpty()) },
            text = { Text(s.confirmUndo) },
            confirmButton = {
                TextButton(onClick = {
                    confirmAction?.invoke()
                    confirmTitle = null
                    confirmAction = null
                }) { Text(s.confirm) }
            },
            dismissButton = {
                TextButton(onClick = {
                    confirmTitle = null
                    confirmAction = null
                }) { Text(s.cancel) }
            }
        )
    }
}

/** The app banner: brand mark on a soft gradient, opening the About screen. */
@Composable
private fun HeroCard(onOpenAbout: () -> Unit) {
    val s = LocalStrings.current
    Pressable(onClick = onOpenAbout, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            BitBlue.copy(alpha = 0.55f),
                            BitViolet.copy(alpha = 0.45f),
                            InkSurface
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(RoundedCornerShape(22.dp), tint = Color.Transparent, rim = true)
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BitstreamMark(size = 54.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = s.appName,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = s.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BitCyan
                    )
                }
                Text(text = "›", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, accent: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .glassSurface(RoundedCornerShape(16.dp), tint = InkSurface)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = accent,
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

/** A titled card holding a group of rows, with an emoji badge and accent colour. */
@Composable
private fun SettingsSection(
    title: String,
    emoji: String,
    accent: Color,
    content: @Composable () -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(RoundedCornerShape(20.dp), tint = InkSurface)
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsRow(emoji: String, title: String, subtitle: String, onClick: () -> Unit) {
    Pressable(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(InkSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = CloudMuted,
                    maxLines = 2
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(text = "›", color = Color(0xFF5F6675), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun RowDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 62.dp)
            .height(1.dp)
            .background(Color(0x14FFFFFF))
    )
}

/** Total size of a directory tree, used for the "cache" figure in Data & storage. */
private fun dirSize(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    return runCatching {
        dir.walkTopDown().filter { it.isFile }.map { it.length() }.sum()
    }.getOrDefault(0L)
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}
