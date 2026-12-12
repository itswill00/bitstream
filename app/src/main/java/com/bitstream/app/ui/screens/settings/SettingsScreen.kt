package com.bitstream.app.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.BuildConfig
import com.bitstream.app.data.EpisodeProgressStore
import com.bitstream.app.data.RecentSearches
import com.bitstream.app.data.WatchStore
import com.bitstream.app.data.WatchlistStore
import com.bitstream.app.engine.HomeFeedCache
import com.bitstream.app.engine.PlaybackResolver
import com.bitstream.app.engine.UpdateBus
import com.bitstream.app.ui.components.BitstreamMark
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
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
    onOpenBackup: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenBugReport: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current

    var cacheLabel by remember { mutableStateOf("") }
    var cacheRev by remember { mutableIntStateOf(0) }
    // Risky actions ask for confirmation first.
    var confirmTitle by remember { mutableStateOf<String?>(null) }
    var confirmAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    LaunchedEffect(cacheRev) {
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

        // About app, first thing on the page, with its own screen.
        Spacer(Modifier.height(16.dp))
        AboutCard(onOpenAbout)

        Spacer(Modifier.height(22.dp))
        SectionLabel(s.sectionPlayback)
        SettingItem(s.sourceProvider, s.sourceProviderDesc, onClick = onOpenProviders)
        SettingItem(s.player, s.playerDesc, onClick = onOpenPlayerSettings)
        SettingItem(s.subtitleSettings, s.subtitleSettingsDesc, onClick = onOpenSubtitleSettings)
        SettingItem(s.onlineSubtitles, s.onlineSubtitlesDesc, onClick = onOpenOnlineSubtitles)

        Spacer(Modifier.height(22.dp))
        SectionLabel(s.sectionApp)
        SettingItem(s.extra.appLanguage, s.extra.appLanguageDesc, onClick = onOpenLanguage)
        SettingItem(s.checkUpdates, s.checkUpdatesDesc, onClick = { UpdateBus.requestCheck() })

        Spacer(Modifier.height(22.dp))
        SectionLabel(s.dataStorage)
        SettingItem(s.extra.backupTitle, s.extra.backupDesc, onClick = onOpenBackup)
        SettingItem(s.clearWatchHistory, s.clearWatchHistoryDesc) {
            confirmTitle = s.clearWatchHistory
            confirmAction = {
                WatchStore.clear(context)
                EpisodeProgressStore.clear(context)
                toast(s.done)
            }
        }
        SettingItem(s.clearSearches, s.clearSearchesDesc) {
            confirmTitle = s.clearSearches
            confirmAction = {
                RecentSearches.clear(context)
                toast(s.done)
            }
        }
        SettingItem(s.clearCache, if (cacheLabel.isBlank()) s.clearCacheDesc else "${s.clearCacheDesc} · ${s.cacheUsage(cacheLabel)}") {
            confirmTitle = s.clearCache
            confirmAction = {
                HomeFeedCache.clear(context)
                PlaybackResolver.clear()
                toast(s.done)
                cacheRev++
            }
        }
        SettingItem(s.clearMyList, s.clearMyListDesc) {
            confirmTitle = s.clearMyList
            confirmAction = {
                WatchlistStore.all(context).forEach { WatchlistStore.remove(context, it.key) }
                toast(s.done)
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionLabel(s.sectionDebug)
        SettingItem(s.settingsLogs, s.settingsLogsDesc, onClick = onOpenLogs)
        SettingItem(s.reportBug, s.reportBugDesc, onClick = onOpenBugReport)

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

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = CloudMuted,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun AboutCard(onOpenAbout: () -> Unit) {
    val s = LocalStrings.current
    Pressable(onClick = onOpenAbout, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(RoundedCornerShape(18.dp), tint = InkSurface)
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BitstreamMark(size = 52.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = s.appName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BitCyan
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = s.aboutApp,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(text = "›", color = Color(0xFF5F6675), style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@Composable
private fun SettingItem(title: String, subtitle: String, onClick: () -> Unit) {
    Pressable(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(RoundedCornerShape(18.dp), tint = InkSurface)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = CloudMuted)
            }
            Text(text = "›", color = Color(0xFF5F6675), style = MaterialTheme.typography.titleLarge)
        }
    }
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
