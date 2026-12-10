package com.bitstream.app.ui.screens.update

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.BuildConfig
import com.bitstream.app.data.UpdatePrefs
import com.bitstream.app.engine.Updater
import com.bitstream.app.engine.UpdateBus
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import kotlinx.coroutines.launch

private const val AUTO_CHECK_INTERVAL_MS = 12 * 60 * 60 * 1000L // 12 hours

/**
 * Hosts the in-app updater. Auto-checks at most every 12 hours on launch, and
 * exposes a manual trigger through [UpdateBus] (Settings → Check for updates).
 */
@Composable
fun UpdateHost() {
    val context = LocalContext.current
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()

    var checking by remember { mutableStateOf(false) }
    var available by remember { mutableStateOf<Updater.UpdateInfo?>(null) }
    var progress by remember { mutableStateOf<Float?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var upToDate by remember { mutableStateOf(false) }
    var permissionNeeded by remember { mutableStateOf(false) }

    fun check(force: Boolean) {
        if (checking) return
        checking = true
        error = null
        upToDate = false
        scope.launch {
            val info = runCatching { Updater.latestRelease() }.getOrNull()
            checking = false
            UpdatePrefs.setLastCheck(context, System.currentTimeMillis())
            when {
                info == null -> if (force) error = s.updateFailed
                Updater.isNewer(info.version, BuildConfig.VERSION_NAME) -> {
                    if (!force && UpdatePrefs.skippedVersion(context) == info.version) return@launch
                    available = info
                }
                force -> upToDate = true
            }
        }
    }

    fun startUpdate(info: Updater.UpdateInfo) {
        if (!Updater.canInstall(context)) {
            permissionNeeded = true
            return
        }
        error = null
        progress = 0f
        scope.launch {
            val file = Updater.download(context, info) { p -> progress = p }
            progress = null
            if (file == null) {
                error = s.updateFailed
            } else {
                available = null
                Updater.install(context, file)
            }
        }
    }

    // Auto-check on first composition, throttled.
    LaunchedEffect(Unit) {
        if (UpdatePrefs.autoCheck(context) &&
            System.currentTimeMillis() - UpdatePrefs.lastCheck(context) > AUTO_CHECK_INTERVAL_MS
        ) {
            check(force = false)
        }
    }
    // Manual trigger from Settings.
    val forceRequest by UpdateBus.force.collectAsState()
    LaunchedEffect(forceRequest) {
        if (forceRequest > 0) check(force = true)
    }

    available?.let { info ->
        AlertDialog(
            onDismissRequest = { if (progress == null) available = null },
            title = {
                Column {
                    Text(s.updateAvailable)
                    Text(
                        text = "v${info.version}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BitCyan
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 340.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (info.notes.isNotBlank()) {
                        Text(
                            text = s.whatsNew,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = info.notes.trim(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = CloudMuted
                        )
                    }
                    if (info.apkSize > 0) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = info.sizeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = CloudMuted
                        )
                    }
                    if (progress != null) {
                        Spacer(Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { progress ?: 0f },
                            modifier = Modifier.fillMaxWidth(),
                            color = BitCyan
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${s.downloadingUpdate} ${((progress ?: 0f) * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = CloudMuted
                        )
                    }
                    if (permissionNeeded) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = s.installPermission,
                            style = MaterialTheme.typography.bodySmall,
                            color = BitCyan
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (permissionNeeded) {
                            Updater.openInstallPermission(context)
                            permissionNeeded = false
                        } else {
                            startUpdate(info)
                        }
                    },
                    enabled = progress == null
                ) {
                    Text(if (permissionNeeded) s.updateNow else if (progress == null) s.updateNow else s.downloadingUpdate)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        UpdatePrefs.setSkippedVersion(context, info.version)
                        available = null
                    },
                    enabled = progress == null
                ) {
                    Text(s.updateSkip)
                }
            }
        )
    }

    if (upToDate) {
        MessageDialog(
            title = s.checkUpdates,
            message = s.upToDate,
            action = s.close,
            onDismiss = { upToDate = false }
        )
    }

    error?.let { message ->
        MessageDialog(
            title = s.updateFailed,
            message = message,
            action = s.close,
            onDismiss = { error = null }
        )
    }
}

@Composable
private fun MessageDialog(title: String, message: String, action: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(action) } }
    )
}