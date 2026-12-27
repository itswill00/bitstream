package com.bitstream.app.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.annotation.DrawableRes
import com.bitstream.app.ui.tv.remoteScroll
import com.bitstream.app.R
import com.bitstream.app.engine.AppLog
import com.bitstream.app.engine.CrashLog
import com.bitstream.app.engine.LogcatReader
import com.bitstream.app.ui.components.BackPill
import com.bitstream.app.ui.components.ConfirmDialog
import com.bitstream.app.ui.components.NoticeBus
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.SettingsIcon
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape
import kotlinx.coroutines.launch

/** Longest text handed to the clipboard or a share target. */
private const val MAX_EXPORT_CHARS = 100_000

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogsScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current
    val scope = rememberCoroutineScope()

    val revision = AppLog.revision
    var tab by remember { mutableIntStateOf(0) } // 0 = app, 1 = system
    var systemLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var onlyApp by remember { mutableStateOf(true) }
    var loading by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var confirmClear by remember { mutableStateOf(false) }

    val appLines = remember(revision) { AppLog.snapshot() }
    val crash = remember(revision) { CrashLog.read(context) }
    // Built only when the user copies or shares, so a burst of log lines while
    // this screen is open does not reformat the whole ring buffer on each update.
    fun appReport(): String = buildString {
        crash?.let { append(it).append("\n\n") }
        // The crash stays whole; the newest log lines fill the rest.
        append(AppLog.text().takeLast((MAX_EXPORT_CHARS - length).coerceAtLeast(0)))
    }

    LaunchedEffect(tab, onlyApp, reload) {
        if (tab != 1) return@LaunchedEffect
        loading = true
        try {
            systemLines = LogcatReader.read(onlyThisApp = onlyApp, context = context)
        } finally {
            loading = false
        }
    }

    fun toast(message: String) {
        NoticeBus.show(message)
    }

    fun copyText(text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        // A full system log is too large for the clipboard; keep the newest part.
        runCatching {
            cm.setPrimaryClip(ClipData.newPlainText("log", text.takeLast(MAX_EXPORT_CHARS)))
        }
        // Android 13 and later show their own confirmation.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) toast(s.extra2.copied)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = window.contentPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackPill(label = "‹ ${s.back}", onClick = onBack)
            Spacer(Modifier.width(14.dp))
            SettingsIcon(R.drawable.ic_set_terminal, size = 34.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                text = s.settingsLogs,
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = window.contentPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TabPill(label = s.logsAppTab, selected = tab == 0) { tab = 0 }
            TabPill(label = s.logsSystemTab, selected = tab == 1) { tab = 1 }
        }

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = window.contentPadding, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (tab == 0) {
                ActionPill(s.copy, R.drawable.ic_set_copy) {
                    copyText(appReport())
                }
                ActionPill(s.btnShare, R.drawable.ic_set_share) {
                    share(context, "${s.settingsLogs} (BitStream)", appReport())
                }
                ActionPill(s.clear, R.drawable.ic_set_trash) { confirmClear = true }
            } else {
                ActionPill(s.copy, R.drawable.ic_set_copy) { copyText(systemLines.joinToString("\n")) }
                ActionPill(s.btnShare, R.drawable.ic_set_share) {
                    share(context, "${s.settingsLogs} (BitStream)", systemLines.joinToString("\n"))
                }
                ActionPill(s.refresh, R.drawable.ic_set_refresh) { reload++ }
                ActionPill(s.clear, R.drawable.ic_set_trash) { confirmClear = true }
            }
        }

        if (tab == 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = window.contentPadding, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TabPill(label = s.logsOnlyApp, selected = onlyApp) { onlyApp = !onlyApp }
                Spacer(Modifier.weight(1f))
                if (loading) {
                    CircularProgressIndicator(
                        color = BitCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.width(18.dp).height(18.dp)
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (tab) {
                0 -> AppLogList(appLines, crash)
                else -> SystemLogList(systemLines, loading)
            }
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = s.clear,
            message = s.confirmUndo,
            confirmLabel = s.clear,
            cancelLabel = s.cancel,
            onConfirm = {
                confirmClear = false
                if (tab == 0) {
                    AppLog.clear()
                    CrashLog.clear(context)
                    toast(s.done)
                } else {
                    scope.launch {
                        val cleared = LogcatReader.clear()
                        reload++
                        toast(if (cleared) s.done else s.extra4.logClearFailed)
                    }
                }
            },
            onCancel = { confirmClear = false }
        )
    }
}

@Composable
private fun AppLogList(lines: List<AppLog.Line>, crash: String?) {
    val s = LocalStrings.current
    val window = LocalBitWindow.current
    // Open on the newest entries.
    val listState = rememberLazyListState()
    LaunchedEffect(lines.isNotEmpty()) {
        if (lines.isNotEmpty()) listState.scrollToItem(lines.size)
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().remoteScroll(listState),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = window.contentPadding,
            end = window.contentPadding,
            top = 4.dp,
            bottom = window.overlayBottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (crash != null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SmoothCornerShape(14.dp))
                        .background(Color(0x33FF5252))
                        .padding(12.dp)
                ) {
                    Text(
                        text = s.crashTitle,
                        color = Color(0xFFFF8A80),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = crash.take(4000),
                        color = Color(0xFFE0E0E0),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
        if (lines.isEmpty()) {
            item {
                Text(
                    text = s.logsEmpty,
                    color = CloudMuted,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            }
        }
        items(lines.size) { i ->
            val line = lines[i]
            Text(
                text = AppLog.format(line),
                color = when (line.level) {
                    AppLog.Level.ERROR -> Color(0xFFFF8A80)
                    AppLog.Level.WARN -> Color(0xFFFFD180)
                    AppLog.Level.INFO -> Color(0xFF9BE7FF)
                    AppLog.Level.DEBUG -> CloudMuted
                },
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun SystemLogList(lines: List<String>, loading: Boolean) {
    val s = LocalStrings.current
    val window = LocalBitWindow.current
    if (lines.isEmpty() && !loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = s.logsEmpty,
                color = CloudMuted,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        return
    }
    val listState = rememberLazyListState()
    // Each load, including the first that arrives after this list, opens on the newest line.
    LaunchedEffect(lines) { if (lines.isNotEmpty()) listState.scrollToItem(lines.lastIndex) }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().remoteScroll(listState),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = window.contentPadding,
            end = window.contentPadding,
            top = 4.dp,
            bottom = window.overlayBottomPadding
        )
    ) {
        items(lines) { line ->
            Text(
                text = line,
                color = when {
                    line.contains(" E ") -> Color(0xFFFF8A80)
                    line.contains(" W ") -> Color(0xFFFFD180)
                    else -> CloudMuted
                },
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun TabPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Pressable(
        onClick = onClick,
        modifier = Modifier.semantics { this.selected = selected }
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (selected) BitCyan else InkSurfaceVariant)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                color = if (selected) Ink else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
internal fun ActionPill(label: String, @DrawableRes icon: Int? = null, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(InkSurface)
                .padding(
                    start = if (icon == null) 14.dp else 11.dp,
                    end = 14.dp,
                    top = 8.dp,
                    bottom = 8.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

internal fun share(context: Context, subject: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text.takeLast(MAX_EXPORT_CHARS))
    }
    runCatching { context.startActivity(Intent.createChooser(intent, subject)) }
}
