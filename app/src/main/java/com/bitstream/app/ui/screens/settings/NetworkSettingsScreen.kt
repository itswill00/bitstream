package com.bitstream.app.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextAlign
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.bitstream.app.ui.tv.leaveField
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.R
import com.bitstream.app.data.NetworkPrefs
import com.bitstream.app.engine.ConnectionTransport
import com.bitstream.app.engine.Diagnosis
import com.bitstream.app.engine.Network
import com.bitstream.app.engine.NetworkDiagnostics
import com.bitstream.app.engine.NetworkFormat
import com.bitstream.app.engine.TimedCheck
import com.bitstream.app.ui.components.switchRow
import com.bitstream.app.ui.components.BackPill
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.SectionLabel
import com.bitstream.app.ui.components.SettingsIcon
import com.bitstream.app.ui.components.SettingsMasonry
import com.bitstream.app.ui.components.SettingsPageHeader
import com.bitstream.app.ui.components.BitToggle
import com.bitstream.app.ui.components.Haptic
import com.bitstream.app.ui.components.NoticeBus
import com.bitstream.app.ui.components.rememberHaptics
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudFaint
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape

private val DNS_LABELS = listOf(
    "Off", "Google", "Cloudflare", "AdGuard", "DNS.WATCH", "Quad9", "DNS.SB", "Canadian Shield"
)

@Composable
fun NetworkSettingsScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current
    val haptics = rememberHaptics()

    var dns by remember { mutableIntStateOf(NetworkPrefs.dnsProvider(context)) }
    var proxyEnabled by remember { mutableStateOf(NetworkPrefs.proxyEnabled(context)) }
    var proxyType by remember { mutableIntStateOf(NetworkPrefs.proxyType(context)) }
    var host by remember { mutableStateOf(NetworkPrefs.proxyHost(context)) }
    var port by remember { mutableStateOf(NetworkPrefs.proxyPort(context).toString()) }
    val parsedPort = port.toIntOrNull()
    val proxyValid = host.trim().isNotBlank() && parsedPort != null && parsedPort in 1..65535
    fun saveProxyIfValid(h: String = host, p: String = port, t: Int = proxyType) {
        val number = p.toIntOrNull() ?: return
        if (h.trim().isBlank() || number !in 1..65535) return
        NetworkPrefs.setProxy(context, t, h.trim(), number)
    }
    // A cleared host stays cleared after leaving the page.
    LaunchedEffect(host) {
        if (host.isBlank()) NetworkPrefs.setProxy(context, proxyType, "", parsedPort ?: 8080)
    }
    val latestProxy = rememberUpdatedState(Triple(host, port, proxyType))
    LaunchedEffect(host, port, proxyType) {
        if (host.trim().isNotBlank() && parsedPort != null && parsedPort in 1..65535) {
            delay(350)
            saveProxyIfValid()
            if (proxyEnabled) Network.apply(context)
        }
    }

    // Live connection + traffic, refreshed while this page is open. The
    // counters are per-UID, so they measure this app only.
    val scope = rememberCoroutineScope()
    var connInfo by remember {
        mutableStateOf(NetworkDiagnostics.connectionInfo(context))
    }
    var liveDown by remember { mutableLongStateOf(0L) }
    var liveUp by remember { mutableLongStateOf(0L) }
    var sessionDown by remember { mutableLongStateOf(0L) }
    var sessionUp by remember { mutableLongStateOf(0L) }
    var trafficOk by remember { mutableStateOf(true) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var prev = NetworkDiagnostics.trafficSnapshot()
            var prevAt = System.currentTimeMillis()
            trafficOk = prev.rxBytes >= 0 && prev.txBytes >= 0
            while (true) {
                delay(1_000)
                val now = NetworkDiagnostics.trafficSnapshot()
                val at = System.currentTimeMillis()
                val elapsed = at - prevAt
                if (now.rxBytes >= 0 && prev.rxBytes >= 0) {
                    val dRx = (now.rxBytes - prev.rxBytes).coerceAtLeast(0)
                    val dTx = (now.txBytes - prev.txBytes).coerceAtLeast(0)
                    liveDown = NetworkFormat.bytesPerSecond(dRx, elapsed)
                    liveUp = NetworkFormat.bytesPerSecond(dTx, elapsed)
                    sessionDown += dRx
                    sessionUp += dTx
                    connInfo = NetworkDiagnostics.connectionInfo(context)
                } else {
                    trafficOk = false
                }
                prev = now
                prevAt = at
            }
        }
    }

    var diagnosis by remember { mutableStateOf<Diagnosis?>(null) }
    var diagnosing by remember { mutableStateOf(false) }

    // Rebuild the shared clients when leaving, so host/port edits do not fire a
    // rebuild per keystroke. Persist the latest valid draft at the same time.
    DisposableEffect(Unit) {
        onDispose {
            val (h, p, t) = latestProxy.value
            val number = p.toIntOrNull()
            if (h.trim().isNotBlank() && number != null && number in 1..65535) {
                NetworkPrefs.setProxy(context, t, h.trim(), number)
            }
            Network.apply(context)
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
        Spacer(Modifier.height(if (window.isCompactLandscape) 4.dp else 12.dp))
        BackPill(label = "‹ ${s.back}", onClick = onBack)
        Spacer(Modifier.height(if (window.isCompactLandscape) 12.dp else 20.dp))
        SettingsPageHeader(R.drawable.ic_set_wifi, s.extra.network, s.extra.networkDesc)
        Spacer(Modifier.height(if (window.isCompactLandscape) 12.dp else 22.dp))

        SettingsMasonry(
            columns = if (window.isLandscape && window.width >= 720.dp) 2 else 1,
            gap = if (window.isCompactLandscape) 12.dp else 18.dp,
            columnGap = 16.dp
        ) {
            // ---- Live connection status ----
            Column(Modifier.fillMaxWidth()) {
                SectionLabel(s.extra4.netConnectionSection, R.drawable.ic_set_wifi)
                ConnectionCard(
                    online = connInfo.online,
                    validated = connInfo.validated,
                    transportLabel = when (connInfo.transport) {
                        ConnectionTransport.WIFI -> s.extra4.netTransportWifi
                        ConnectionTransport.CELLULAR -> s.extra4.netTransportCellular
                        ConnectionTransport.ETHERNET -> s.extra4.netTransportEthernet
                        ConnectionTransport.VPN -> s.extra4.netTransportVpn
                        ConnectionTransport.OTHER -> s.extra4.netTransportOther
                        ConnectionTransport.NONE -> s.extra4.netOffline
                    },
                    meteredLabel = if (connInfo.metered) s.extra4.netMetered else s.extra4.netUnmetered,
                    validatedLabel = if (connInfo.validated) s.extra4.netValidated else s.extra4.netNotValidated,
                    localIp = connInfo.localIp.orEmpty().ifBlank { "-" },
                    dnsServers = connInfo.dnsServers.joinToString(", ").ifBlank { "-" },
                    linkDown = NetworkFormat.linkKbps(connInfo.linkDownKbps),
                    linkUp = NetworkFormat.linkKbps(connInfo.linkUpKbps),
                    liveDown = NetworkFormat.speed(liveDown),
                    liveUp = NetworkFormat.speed(liveUp),
                    sessionDown = NetworkFormat.traffic(sessionDown),
                    sessionUp = NetworkFormat.traffic(sessionUp),
                    trafficOk = trafficOk,
                    labels = Triple(s.extra4.netLocalIp, s.extra4.netDnsServers, s.extra4.netLinkSpeed),
                    liveLabels = Triple(s.extra4.netLiveDown, s.extra4.netLiveUp, s.extra4.netRefreshStatus),
                    sessionLabels = Pair(s.extra4.netSessionDown, s.extra4.netSessionUp),
                    unsupportedLabel = s.extra4.netTrafficUnsupported,
                    onRefresh = { connInfo = NetworkDiagnostics.connectionInfo(context) }
                )
            }

            // ---- Diagnosis ----
            Column(Modifier.fillMaxWidth()) {
                SectionLabel(s.extra4.netDiagnosticsSection, R.drawable.ic_set_stats)
                DiagnosticsCard(
                    diagnosis = diagnosis,
                    running = diagnosing,
                    runLabel = s.extra4.netRunDiagnostics,
                    runningLabel = s.extra4.netRunningDiagnostics,
                    copyLabel = s.extra4.netCopyResults,
                    emptyHint = s.extra4.netNoDiagnosis,
                    healthyVerdict = s.extra4.netVerdictHealthy,
                    issuesVerdict = { count -> s.extra4.netVerdictIssues(count) },
                    checkLabels = DiagnosisLabels(
                        dns = s.extra4.netCheckDns,
                        doh = s.extra4.netCheckDoh,
                        https = s.extra4.netCheckHttps,
                        download = s.extra4.netCheckDownload,
                        proxy = s.extra4.netCheckProxy
                    ),
                    onRun = {
                        if (!diagnosing) {
                            diagnosing = true
                            scope.launch {
                                val result = NetworkDiagnostics.diagnose(context)
                                diagnosis = result
                                connInfo = result.connection
                                diagnosing = false
                            }
                        }
                    },
                    onCopy = {
                        val result = diagnosis ?: return@DiagnosticsCard
                        val text = buildDiagnosisText(result, s)
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("bitstream-diagnostics", text))
                        NoticeBus.show(s.extra4.netCopied)
                    }
                )
            }

            Column(Modifier.fillMaxWidth()) {
                SectionLabel(s.extra.dnsOverHttps, R.drawable.ic_set_shield)
                DNS_LABELS.forEachIndexed { index, label ->
                    ChoiceRow(
                        label = if (index == 0) s.extra.dnsOff else label,
                        selected = dns == index
                    ) {
                        dns = index
                        NetworkPrefs.setDnsProvider(context, index)
                        Network.apply(context)
                    }
                }
            }

            Column(Modifier.fillMaxWidth()) {
                SectionLabel(s.extra.proxy, R.drawable.ic_set_route)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassSurface(SmoothCornerShape(18.dp), tint = InkSurface)
                        .switchRow(
                            checked = proxyEnabled,
                            onChange = {
                                haptics.play(if (it) Haptic.ToggleOn else Haptic.ToggleOff)
                                proxyEnabled = it
                                NetworkPrefs.setProxyEnabled(context, it)
                                saveProxyIfValid()
                                Network.apply(context)
                            }
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIcon(R.drawable.ic_set_route)
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = s.extra.proxy,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            s.extra.proxyDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = CloudMuted
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    BitToggle(
                        checked = proxyEnabled,
                        onCheckedChange = {},
                        visualOnly = true
                    )
                }

                if (proxyEnabled) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TypeChip(
                            s.extra.proxyTypeHttp,
                            proxyType == NetworkPrefs.PROXY_HTTP,
                            Modifier.weight(1f)
                        ) {
                            proxyType = NetworkPrefs.PROXY_HTTP
                            saveProxyIfValid(t = proxyType)
                            Network.apply(context)
                        }
                        TypeChip(
                            s.extra.proxyTypeSocks,
                            proxyType == NetworkPrefs.PROXY_SOCKS,
                            Modifier.weight(1f)
                        ) {
                            proxyType = NetworkPrefs.PROXY_SOCKS
                            saveProxyIfValid(t = proxyType)
                            Network.apply(context)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LabeledField(s.extra.proxyHost, host, "127.0.0.1") {
                        // "http://1.2.3.4/" pasted as a host broke every request.
                        host = it.substringAfter("://").substringBefore('/').filterNot(Char::isWhitespace)
                    }
                    Spacer(Modifier.height(10.dp))
                    LabeledField(s.extra.proxyPort, port, "8080", numeric = true) {
                        port = it.filter { c -> c.isDigit() }.take(5)
                    }
                    if (!proxyValid) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = s.extra3.netProxyInvalid,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(window.overlayBottomPadding))
    }
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Pressable(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .semantics { this.selected = selected }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(SmoothCornerShape(16.dp), tint = InkSurface)
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (selected) {
                Text(
                    text = "✓",
                    style = MaterialTheme.typography.titleMedium,
                    color = BitCyan,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun TypeChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Pressable(onClick = onClick, modifier = modifier.semantics { this.selected = selected }) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(SmoothCornerShape(14.dp), tint = if (selected) BitCyan.copy(alpha = 0.24f) else InkSurface)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) BitCyan else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun LabeledField(
    label: String,
    value: String,
    placeholder: String,
    numeric: Boolean = false,
    onValueChange: (String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val isTv = LocalIsTv.current
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = CloudMuted)
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(SmoothCornerShape(14.dp), tint = InkSurfaceVariant)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            if (value.isEmpty()) {
                Text(placeholder, color = CloudFaint, style = MaterialTheme.typography.bodyLarge)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    showKeyboardOnFocus = !isTv,
                    keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Uri,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.leaveField(isTv, keyboard) }
                ),
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize
                ),
                cursorBrush = SolidColor(BitCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    // The label only while empty, or it hides the typed text from TalkBack.
                    .then(if (value.isEmpty()) Modifier.semantics { contentDescription = label } else Modifier)
            )
        }
    }
}

private data class DiagnosisLabels(
    val dns: String,
    val doh: String,
    val https: String,
    val download: String,
    val proxy: String,
)

@Composable
private fun ConnectionCard(
    online: Boolean,
    validated: Boolean,
    transportLabel: String,
    meteredLabel: String,
    validatedLabel: String,
    localIp: String,
    dnsServers: String,
    linkDown: String,
    linkUp: String,
    liveDown: String,
    liveUp: String,
    sessionDown: String,
    sessionUp: String,
    trafficOk: Boolean,
    labels: Triple<String, String, String>,
    liveLabels: Triple<String, String, String>,
    sessionLabels: Pair<String, String>,
    unsupportedLabel: String,
    onRefresh: () -> Unit
) {
    val dotColor = when {
        !online -> Color(0xFFE2574C)
        validated -> Color(0xFF7BD88F)
        else -> Color(0xFFFFB74D)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(SmoothCornerShape(18.dp), tint = InkSurface)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = transportLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$validatedLabel · $meteredLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = CloudMuted
                )
            }
            Pressable(onClick = onRefresh) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(InkSurfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_set_refresh),
                        contentDescription = liveLabels.third,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 4.dp else 12.dp))
        InfoLine(labels.first, localIp)
        InfoLine(labels.second, dnsServers)
        InfoLine(labels.third, "↓ $linkDown · ↑ $linkUp")
        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 4.dp else 12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            LiveStat(liveLabels.first, liveDown, Modifier.weight(1f))
            LiveStat(liveLabels.second, liveUp, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            LiveStat(sessionLabels.first, sessionDown, Modifier.weight(1f), muted = true)
            LiveStat(sessionLabels.second, sessionUp, Modifier.weight(1f), muted = true)
        }
        if (!trafficOk) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = unsupportedLabel,
                style = MaterialTheme.typography.bodySmall,
                color = CloudMuted
            )
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = CloudMuted,
            modifier = Modifier.weight(1f)
        )
        // A weight of its own, so a long value wraps instead of squeezing the label.
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun LiveStat(label: String, value: String, modifier: Modifier = Modifier, muted: Boolean = false) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = CloudMuted)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = if (muted) {
                MaterialTheme.typography.bodyMedium
            } else {
                MaterialTheme.typography.titleMedium
            },
            color = if (muted) CloudMuted else BitCyan,
            fontWeight = if (muted) FontWeight.Normal else FontWeight.Bold
        )
    }
}

@Composable
private fun DiagnosticsCard(
    diagnosis: Diagnosis?,
    running: Boolean,
    runLabel: String,
    runningLabel: String,
    copyLabel: String,
    emptyHint: String,
    healthyVerdict: String,
    issuesVerdict: (Int) -> String,
    checkLabels: DiagnosisLabels,
    onRun: () -> Unit,
    onCopy: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(SmoothCornerShape(18.dp), tint = InkSurface)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Pressable(onClick = onRun) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (running) InkSurfaceVariant else BitCyan)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (running) {
                        CircularProgressIndicator(
                            color = BitCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = if (running) runningLabel else runLabel,
                        color = if (running) MaterialTheme.colorScheme.onSurface else Ink,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (diagnosis != null && !running) {
                Spacer(Modifier.width(10.dp))
                Pressable(onClick = onCopy) {
                    Text(
                        text = copyLabel,
                        color = BitCyan,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                    )
                }
            }
        }

        val result = diagnosis
        if (result == null) {
            Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 4.dp else 12.dp))
            Text(
                text = emptyHint,
                style = MaterialTheme.typography.bodySmall,
                color = CloudMuted
            )
            return@Column
        }

        Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 8.dp else 14.dp))
        val issues = diagnosisIssues(result).size
        Text(
            text = if (issues == 0) healthyVerdict else issuesVerdict(issues),
            style = MaterialTheme.typography.titleSmall,
            color = if (issues == 0) Color(0xFF7BD88F) else Color(0xFFFFB74D),
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(10.dp))
        result.dnsChecks.forEach { check ->
            CheckRow(checkLabels.dns, check)
        }
        result.dohCheck?.let { check ->
            CheckRow(checkLabels.doh, check)
        }
        result.endpointChecks.forEach { check ->
            CheckRow(checkLabels.https, check)
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = checkLabels.download,
                style = MaterialTheme.typography.bodySmall,
                color = CloudMuted,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = result.downloadMbps?.let { NetworkFormat.megabits(it) } ?: "-",
                style = MaterialTheme.typography.titleMedium,
                color = if (result.downloadMbps != null) BitCyan else Color(0xFFE2574C),
                fontWeight = FontWeight.Bold
            )
        }
        if (result.downloadBytes > 0) {
            Text(
                text = "${NetworkFormat.traffic(result.downloadBytes)} · ${result.downloadMs} ms",
                style = MaterialTheme.typography.bodySmall,
                color = CloudMuted
            )
        }
        result.proxyCheck?.let { check ->
            Spacer(Modifier.height(6.dp))
            CheckRow(checkLabels.proxy, check)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = java.text.DateFormat.getDateTimeInstance(
                java.text.DateFormat.SHORT,
                java.text.DateFormat.MEDIUM
            ).format(java.util.Date(result.checkedAtMs)),
            style = MaterialTheme.typography.labelSmall,
            color = CloudFaint
        )
    }
}

@Composable
private fun CheckRow(category: String, check: TimedCheck) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (check.ok) Color(0xFF7BD88F) else Color(0xFFE2574C))
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = check.target.ifBlank { check.name },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = "$category · ${check.detail}",
                style = MaterialTheme.typography.bodySmall,
                color = CloudMuted,
                maxLines = 1
            )
        }
        Text(
            text = "${check.elapsedMs} ms",
            style = MaterialTheme.typography.bodySmall,
            color = CloudMuted
        )
    }
}

/** Failed probes in a run, as UI-neutral keys the verdict line counts. */
private fun diagnosisIssues(result: Diagnosis): List<String> = buildList {
    if (!result.connection.online) add("offline")
    if (!result.connection.validated) add("unvalidated")
    result.dnsChecks.filter { !it.ok }.forEach { add("dns:${it.target}") }
    result.dohCheck?.takeIf { !it.ok }?.let { add("doh") }
    result.endpointChecks.filter { !it.ok }.forEach { add("https:${it.target}") }
    if (result.downloadMbps == null) add("download")
    result.proxyCheck?.takeIf { !it.ok }?.let { add("proxy") }
}

private fun buildDiagnosisText(
    result: Diagnosis,
    s: com.bitstream.app.ui.i18n.BitStrings
): String = buildString {
    appendLine("Bitstream network diagnostics")
    appendLine("Checked: ${java.util.Date(result.checkedAtMs)}")
    appendLine("Connection: ${result.connection.transport} validated=${result.connection.validated} metered=${result.connection.metered}")
    appendLine("Local IP: ${result.connection.localIp ?: "-"}  DNS: ${result.connection.dnsServers.joinToString(", ").ifBlank { "-" }}")
    appendLine("Link: down ${NetworkFormat.linkKbps(result.connection.linkDownKbps)} up ${NetworkFormat.linkKbps(result.connection.linkUpKbps)}")
    appendLine()
    appendLine("${s.extra4.netCheckDns}:")
    result.dnsChecks.forEach { appendLine("  ${it.target} ok=${it.ok} ${it.elapsedMs}ms ${it.detail}") }
    result.dohCheck?.let { appendLine("${s.extra4.netCheckDoh}: ${it.target} ok=${it.ok} ${it.elapsedMs}ms ${it.detail}") }
    appendLine("${s.extra4.netCheckHttps}:")
    result.endpointChecks.forEach { appendLine("  ${it.target} ok=${it.ok} ${it.elapsedMs}ms ${it.detail}") }
    appendLine("${s.extra4.netCheckDownload}: ${result.downloadMbps?.let { NetworkFormat.megabits(it) } ?: "-"} (${NetworkFormat.traffic(result.downloadBytes)} in ${result.downloadMs}ms)")
    result.proxyCheck?.let { appendLine("${s.extra4.netCheckProxy}: ${it.target} ok=${it.ok} ${it.elapsedMs}ms ${it.detail}") }
}
