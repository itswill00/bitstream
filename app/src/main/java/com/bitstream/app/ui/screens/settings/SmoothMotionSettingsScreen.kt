package com.bitstream.app.ui.screens.settings

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.view.Display
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.bitstream.app.R
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.data.SettingsPrefs
import com.bitstream.app.ui.components.BackPill
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.RowDivider
import com.bitstream.app.ui.components.SettingsGroup
import com.bitstream.app.ui.components.SettingsIcon
import com.bitstream.app.ui.components.SettingsPageHeader
import com.bitstream.app.ui.components.SettingsToggleRow
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.CloudWhite
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkOutline
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape
import io.github.ivorisnoob.smoothmotion.core.FrameInterpolationSupport
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The dedicated smooth motion page: support and panel status, the master
 * switches, and the frame rate cap. Frame interpolation itself is the
 * interpolation library's compute engine behind Media3's effect pipeline.
 */
@Composable
fun SmoothMotionSettingsScreen(onBack: () -> Unit) {
    if (!BuildConfig.DEBUG) {
        // A restored navigation state from a debug build can still point here
        // after an update; leave immediately instead of showing a dead page.
        LaunchedEffect(Unit) { onBack() }
        Box(Modifier.fillMaxSize().background(Ink))
        return
    }
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current

    val supported = remember { FrameInterpolationSupport.isSupported(context) }
    var enabled by remember { mutableStateOf(SettingsPrefs.smoothMotion(context)) }
    var cap by remember { mutableIntStateOf(SettingsPrefs.smoothMotionMaxFps(context)) }
    var showStats by remember { mutableStateOf(InterfacePrefs.playerShowStats(context)) }
    val panelHz = rememberPanelHz(context)
    val maxHz = remember { maxPanelHz(context) }

    val maxRounded = maxHz
    val lowRam = remember {
        (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)
            ?.isLowRamDevice == true
    }
    val matchStart = if (lowRam) min(60, maxRounded) else maxRounded
    val effective = when {
        cap == 0 -> matchStart
        maxRounded <= 0 -> cap
        else -> min(cap, maxRounded)
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 340.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding(),
        contentPadding = PaddingValues(
            start = window.contentPadding,
            end = window.contentPadding,
            top = 12.dp,
            bottom = window.overlayBottomPadding
        ),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "sm-header") {
            Column {
                BackPill(label = "‹ ${s.back}", onClick = onBack)
                Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 12.dp else 20.dp))
                SettingsPageHeader(
                    R.drawable.ic_set_motion,
                    s.extra2.smoothMotion,
                    s.extra2.smoothMotionDesc
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }, key = "sm-status") {
            SettingsGroup(s.extra2.smStatusSection, R.drawable.ic_set_screen) {
                InfoRow(
                    icon = R.drawable.ic_set_bolt,
                    label = s.extra2.smoothMotion,
                    value = if (supported) s.extra2.smSupportedDevice else s.extra2.smoothMotionUnsupported,
                    accent = supported
                )
                RowDivider()
                InfoRow(
                    icon = R.drawable.ic_set_screen,
                    label = s.extra2.smScreen,
                    value = s.extra2.smPanelNow(panelHz.roundToInt().toString()) +
                        "  ·  " + s.extra2.smPanelMax(maxRounded.toString())
                )
                RowDivider()
                InfoRow(
                    icon = R.drawable.ic_set_gauge,
                    label = s.extra2.smRateCap,
                    value = s.extra2.smCapEffective(effective)
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }, key = "sm-master") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(SmoothCornerShape(20.dp), tint = InkSurface)
            ) {
                SettingsToggleRow(
                    icon = R.drawable.ic_set_motion,
                    title = s.extra2.smoothMotion,
                    desc = if (supported) {
                        s.extra2.smToggleDesc
                    } else {
                        s.extra2.smoothMotionUnsupported
                    },
                    checked = enabled,
                    enabled = supported
                ) {
                    enabled = it
                    SettingsPrefs.setSmoothMotion(context, it)
                }
                RowDivider()
                SettingsToggleRow(
                    icon = R.drawable.ic_set_stats,
                    title = s.extra2.smShowStats,
                    desc = s.extra2.smToggleStatsDesc,
                    checked = showStats,
                    enabled = true
                ) {
                    showStats = it
                    InterfacePrefs.setPlayerShowStats(context, it)
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }, key = "sm-cap") {
            SettingsGroup(s.extra2.smRateCap, R.drawable.ic_set_gauge) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CapPill(
                            label = s.extra2.smMatchScreen,
                            selected = cap == 0
                        ) {
                            cap = 0
                            SettingsPrefs.setSmoothMotionMaxFps(context, 0)
                        }
                        listOf(60, 90, 120).forEach { value ->
                            CapPill(
                                label = "$value",
                                selected = cap == value
                            ) {
                                cap = value
                                SettingsPrefs.setSmoothMotionMaxFps(context, value)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = s.extra2.smCapEffective(effective),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = s.extra2.smCapOptionDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = CloudMuted
                    )
                    if (cap != 0 && maxRounded > cap) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = s.extra2.smCapJudder(cap, maxRounded),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFB74D)
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }, key = "sm-notes") {
            SettingsGroup(s.extra2.smNotesSection, R.drawable.ic_set_info) {
                SectionText(s.extra4.smExperimentalNote)
                RowDivider()
                SectionText(s.extra2.smStaysOnNote)
                RowDivider()
                SectionText(s.extra2.smPixelHint)
                RowDivider()
                SectionText(s.extra2.smBatteryNote)
                RowDivider()
                SectionText(s.extra2.smEngineNote(TESTED_MEDIA3))
            }
        }
    }
}

@Composable
private fun InfoRow(
    icon: Int,
    label: String,
    value: String,
    accent: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIcon(icon)
        Spacer(Modifier.width(13.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = if (accent) BitCyan else CloudWhite,
            fontWeight = if (accent) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun SectionText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = CloudWhite,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    )
}

@Composable
private fun CapPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (selected) BitCyan else InkSurfaceVariant)
                .border(
                    1.dp,
                    if (selected) Color.Transparent else InkOutline,
                    RoundedCornerShape(50)
                )
                .padding(horizontal = 16.dp, vertical = 9.dp)
        ) {
            Text(
                text = label,
                color = if (selected) Ink else CloudWhite,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

/** The highest refresh rate the panel advertises at its current resolution. */
private fun maxPanelHz(context: Context): Int {
    val display = context.getSystemService(DisplayManager::class.java)
        ?.getDisplay(Display.DEFAULT_DISPLAY) ?: return 120
    return runCatching {
        val current = display.mode
        display.supportedModes
            .filter {
                it.physicalWidth == current.physicalWidth &&
                    it.physicalHeight == current.physicalHeight
            }
            .maxOf { it.refreshRate }
            .roundToInt()
    }.getOrDefault(120)
}

/** The panel's current refresh rate, updated when the system switches modes. */
@Composable
private fun rememberPanelHz(context: Context): Float {
    val manager = remember(context) { context.getSystemService(DisplayManager::class.java) }
    var hz by remember {
        mutableFloatStateOf(
            manager?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate ?: 0f
        )
    }
    DisposableEffect(manager) {
        if (manager == null) return@DisposableEffect onDispose { }
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
            override fun onDisplayChanged(displayId: Int) {
                if (displayId == Display.DEFAULT_DISPLAY) {
                    hz = manager.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate ?: hz
                }
            }
        }
        manager.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
        onDispose { manager.unregisterDisplayListener(listener) }
    }
    return hz
}

/** The Media3 version the interpolation library is built and tested against. */
private const val TESTED_MEDIA3 = "1.11.0"
