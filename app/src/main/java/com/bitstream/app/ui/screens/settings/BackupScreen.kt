package com.bitstream.app.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.annotation.DrawableRes
import com.bitstream.app.R
import com.bitstream.app.data.BackupManager
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.data.SettingsPrefs
import com.bitstream.app.engine.EpisodeCheckScheduler
import com.bitstream.app.engine.HomeFeedCache
import com.bitstream.app.engine.Network
import com.bitstream.app.engine.PlaybackResolver
import com.bitstream.app.engine.ProviderCatalogCache
import com.bitstream.app.engine.ProviderPrefs
import com.bitstream.app.ui.components.BackPill
import com.bitstream.app.ui.components.SettingsMasonry
import com.bitstream.app.ui.components.ConfirmDialog
import com.bitstream.app.ui.components.NoticeBus
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.SettingsIcon
import com.bitstream.app.ui.components.SettingsPageHeader
import com.bitstream.app.ui.components.findActivity
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BackupScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current
    // Restoring overwrites settings, lists and history, so confirm after the file
    // has been picked and before anything is applied.
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun toast(message: String) {
        NoticeBus.show(message)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null || busy) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val data = BackupManager.export(context).toByteArray()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(data) }
                        ?: error("no output stream")
                    true
                }.getOrDefault(false)
            }
            busy = false
            toast(if (ok) s.extra.backupExported else s.extra.backupFailed)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        pendingImport = uri
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = window.contentPadding)
    ) {
        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 4.dp else 12.dp))
        BackPill(label = "‹ ${s.back}", onClick = onBack)
        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 12.dp else 20.dp))
        SettingsPageHeader(R.drawable.ic_set_archive, s.extra.backupTitle, s.extra.backupDesc)
        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 12.dp else 20.dp))

        SettingsMasonry(
            columns = if (window.isLandscape && window.width >= 720.dp) 2 else 1,
            gap = 0.dp,
            columnGap = 12.dp
        ) {
            BackupAction(
                icon = R.drawable.ic_set_upload,
                title = s.extra.backupExport,
                subtitle = s.extra.backupExportDesc
            ) {
                // Many TVs ship without a file picker.
                if (!busy) runCatching { exportLauncher.launch("bitstream-backup.json") }
                    .onFailure { toast(s.extra4.noFilePicker) }
            }

            BackupAction(
                icon = R.drawable.ic_set_download,
                title = s.extra.backupImport,
                subtitle = s.extra.backupImportDesc
            ) {
                if (!busy) runCatching {
                    importLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                }.onFailure { toast(s.extra4.noFilePicker) }
            }
        }

        Spacer(Modifier.height(window.overlayBottomPadding))
    }

    pendingImport?.let { uri ->
        ConfirmDialog(
            title = s.extra.backupImport,
            message = s.extra.importBackupConfirm,
            confirmLabel = s.confirm,
            cancelLabel = s.cancel,
            onConfirm = {
                pendingImport = null
                if (busy) return@ConfirmDialog
                busy = true
                scope.launch {
                    val oldLanguage = com.bitstream.app.data.AppLanguage.tag(context)
                    val ok = withContext(Dispatchers.IO) {
                        runCatching {
                            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                                readLimited(input, MAX_BACKUP_BYTES)
                            } ?: error("no input stream")
                            BackupManager.import(context, bytes.decodeToString())
                            true
                        }.getOrDefault(false)
                    }
                    if (ok) {
                        // Restoring writes SharedPreferences directly, so runtime copies of
                        // these settings must be refreshed before the activity is rebuilt.
                        InterfacePrefs.syncNsfw(context)
                        InterfacePrefs.bumpRevision()
                        Network.apply(context)
                        HomeFeedCache.clear(context)
                        ProviderCatalogCache.clear()
                        PlaybackResolver.clear()
                        ProviderPrefs.bumpVersion()
                        if (SettingsPrefs.episodeNotifications(context)) {
                            EpisodeCheckScheduler.schedule(context)
                        } else {
                            EpisodeCheckScheduler.cancel(context)
                        }
                        // Only a language change needs a full activity rebuild; keeping
                        // the screen alive otherwise lets the imported notice stay visible.
                        if (com.bitstream.app.data.AppLanguage.tag(context) != oldLanguage) {
                            context.findActivity()?.recreate()
                        } else {
                            toast(s.extra.backupImported)
                        }
                    } else {
                        toast(s.extra.backupFailed)
                    }
                    busy = false
                }
            },
            onCancel = { pendingImport = null }
        )
    }
}

private const val MAX_BACKUP_BYTES = 8 * 1024 * 1024

/** Reads at most [maxBytes] from a picked backup; null when the file is larger. */
private fun readLimited(input: java.io.InputStream, maxBytes: Int): ByteArray? {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    var total = 0
    while (true) {
        val read = input.read(buffer)
        if (read <= 0) break
        total += read
        if (total > maxBytes) return null
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}

@Composable
private fun BackupAction(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Pressable(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SmoothCornerShape(18.dp))
                .background(InkSurface)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsIcon(icon)
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = CloudMuted)
            }
        }
    }
}
