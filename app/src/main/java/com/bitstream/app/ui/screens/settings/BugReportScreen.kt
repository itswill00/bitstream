package com.bitstream.app.ui.screens.settings

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.BuildConfig
import com.bitstream.app.R
import com.bitstream.app.data.AppInfo
import com.bitstream.app.engine.AppLog
import com.bitstream.app.engine.CrashLog
import com.bitstream.app.engine.DeviceInfo
import com.bitstream.app.ui.components.switchRow
import com.bitstream.app.ui.components.BackPill
import com.bitstream.app.ui.components.BitToggle
import com.bitstream.app.ui.components.Haptic
import com.bitstream.app.ui.components.NoticeBus
import com.bitstream.app.ui.components.rememberHaptics
import com.bitstream.app.ui.components.SettingsIcon
import com.bitstream.app.ui.components.SettingsPageHeader
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BugReportScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current
    val haptics = rememberHaptics()
    var description by rememberSaveable { mutableStateOf("") }
    var includeLogs by rememberSaveable { mutableStateOf(true) }

    val revision = AppLog.revision
    val logText = remember(revision) { AppLog.text(300) }
    val crash = remember(revision) { CrashLog.read(context) }
    val deviceSummary = remember { DeviceInfo.summary(context) }

    fun buildReport(): String = buildString {
        append(description.trim().ifBlank { "(no description)" })
        append("\n\n--- device ---\n")
        append(deviceSummary)
        if (includeLogs) {
            append("\n\n--- app log ---\n")
            append(logText.ifBlank { "(empty)" })
            if (crash != null) {
                append("\n\n--- last crash ---\n")
                append(crash.take(6000))
            }
        }
    }
    val previewReport = remember(description, includeLogs, logText, crash) {
        buildString {
            append(description.trim().ifBlank { "(no description)" })
            append("\n\n--- device ---\n")
            append(deviceSummary)
            if (includeLogs) {
                append("\n\n--- app log (preview) ---\n")
                // The newest lines: those show what just went wrong.
                append(logText.lines().takeLast(40).joinToString("\n").ifBlank { "(empty)" })
                if (crash != null) {
                    append("\n\n--- last crash ---\n")
                    append(crash.take(1200))
                }
            }
        }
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
        SettingsPageHeader(R.drawable.ic_set_bug, s.reportBug, s.bugReportHint)

        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 10.dp else 16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((window.height * 0.24f).coerceIn(104.dp, 150.dp))
                .clip(SmoothCornerShape(16.dp))
                .background(InkSurface)
                .padding(14.dp)
        ) {
            if (description.isEmpty()) {
                Text(
                    text = s.bugReportPlaceholder,
                    color = CloudMuted,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            BasicTextField(
                value = description,
                onValueChange = { description = it },
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize
                ),
                cursorBrush = SolidColor(BitCyan),
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = s.bugReportPlaceholder }
            )
        }

        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 8.dp else 14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SmoothCornerShape(16.dp))
                .background(InkSurface)
                .switchRow(
                    checked = includeLogs,
                    onChange = {
                        haptics.play(if (it) Haptic.ToggleOn else Haptic.ToggleOff)
                        includeLogs = it
                    }
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsIcon(R.drawable.ic_set_terminal)
            Spacer(Modifier.width(13.dp))
            Text(
                text = s.bugReportIncludeLogs,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            BitToggle(
                checked = includeLogs,
                onCheckedChange = {},
                visualOnly = true
            )
        }

        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 8.dp else 14.dp))
        Text(
            text = s.bugReportPreview,
            color = CloudMuted,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 240.dp)
                .clip(SmoothCornerShape(14.dp))
                .background(InkSurfaceVariant)
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
        ) {
            Text(
                text = previewReport,
                color = CloudMuted,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 10.dp else 16.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionPill(s.copy, R.drawable.ic_set_copy) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("bug report", buildReport()))
                NoticeBus.show(s.extra2.copied)
            }
            ActionPill(s.btnShare, R.drawable.ic_set_share) {
                share(context, "BitStream bug report", buildReport())
            }
            ActionPill(s.openGithub, R.drawable.ic_set_code) {
                val title = "[Bug] " + (description.lineSequence()
                    .firstOrNull { it.isNotBlank() }
                    ?.take(80)
                    .orEmpty())
                // The crash file ends with its own copy of the log; the stack
                // trace above it is what must survive.
                val trace = crash?.takeIf { includeLogs }?.let {
                    "--- last crash ---\n" + it.substringBefore("\n\n--- app log ---").take(6000)
                }.orEmpty()
                val (url, trimmed) =
                    issueUrl(title, description.trim(), if (includeLogs) logText else "", trace)
                if (trimmed) {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("bug report", buildReport()))
                    // A toast, so it shows over the browser that opens next.
                    Toast.makeText(context, s.extra4.bugReportCopied, Toast.LENGTH_LONG).show()
                }
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }.onFailure { NoticeBus.show(AppInfo.GITHUB_REPO_URL + "/issues") }
            }
        }

        Spacer(Modifier.height(window.overlayBottomPadding))
    }
}

/** GitHub answers an error for long issue URLs, somewhere past 8000 characters. */
private const val MAX_ISSUE_URL = 6000

/**
 * The bug report form, prefilled. Blank issues are turned off, so the fields of
 * `.github/ISSUE_TEMPLATE/bug_report.yml` are filled instead of a body. Only the
 * newest log lines that fit beside the crash trace are kept; the second value says
 * whether anything was cut.
 */
private fun issueUrl(
    title: String,
    what: String,
    logs: String,
    trace: String
): Pair<String, Boolean> {
    val device = "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}"
    fun url(description: String, log: String) =
        "${AppInfo.GITHUB_REPO_URL}/issues/new?template=bug_report.yml" +
            "&title=${Uri.encode(title)}" +
            "&version=${Uri.encode(BuildConfig.VERSION_NAME)}" +
            "&device=${Uri.encode(device)}" +
            "&what=${Uri.encode(description)}" +
            "&logs=${Uri.encode(log)}"
    fun body(lines: List<String>, crash: String) =
        listOf(lines.joinToString("\n"), crash).filter { it.isNotBlank() }.joinToString("\n\n")
    var description = what
    var crash = trace
    var lines = logs.lines()
    var result = url(description, body(lines, crash))
    if (result.length <= MAX_ISSUE_URL) return result to false
    while (result.length > MAX_ISSUE_URL && lines.isNotEmpty()) {
        lines = lines.drop((lines.size / 5).coerceAtLeast(1))
        result = url(description, body(lines, crash))
    }
    // The top of a stack trace names the failure, so cut from its end.
    while (result.length > MAX_ISSUE_URL && crash.length > 300) {
        crash = crash.take(crash.length * 3 / 4)
        result = url(description, body(lines, crash))
    }
    while (result.length > MAX_ISSUE_URL && description.isNotEmpty()) {
        description = description.take(description.length * 3 / 4)
        result = url(description, body(lines, crash))
    }
    return result to true
}
