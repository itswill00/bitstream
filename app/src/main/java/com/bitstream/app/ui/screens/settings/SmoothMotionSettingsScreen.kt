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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.annotation.DrawableRes
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bitstream.app.R
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.data.SettingsPrefs
import com.bitstream.app.ui.components.BackPill
import com.bitstream.app.ui.components.SettingsIcon
import com.bitstream.app.ui.components.SettingsPageHeader
import com.bitstream.app.ui.components.SettingsToggleRow
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.RowDivider
import com.bitstream.app.ui.components.SettingsGroup
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.screens.player.motion.MotionTuning
import com.bitstream.app.ui.screens.player.motion.SmoothMotionEstimate
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.CloudWhite
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkOutline
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.SmoothCornerShape
import io.github.ivorisnoob.smoothmotion.core.FrameInterpolationSupport
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The dedicated smooth motion page, laid out as a dense control surface:
 * a status summary with a load estimate, the master switches, one-tap
 * presets, and a single engine group holding backend, smoothness and cap.
 * Blocks flow into two columns on wide windows. The player sheet remains
 * the quick remote while a video plays.
 */
@Composable
fun SmoothMotionSettingsScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current

    val supported = remember { FrameInterpolationSupport.isSupported(context) }
    var enabled by remember { mutableStateOf(SettingsPrefs.smoothMotion(context)) }
    var cap by remember { mutableIntStateOf(SettingsPrefs.smoothMotionMaxFps(context)) }
    var showStats by remember { mutableStateOf(InterfacePrefs.playerShowStats(context)) }
    var smoothness by remember { mutableIntStateOf(SettingsPrefs.smoothMotionSmoothness(context)) }
    var backend by remember { mutableIntStateOf(SettingsPrefs.smoothMotionBackend(context)) }
    val panelHz = rememberPanelHz(context)
    val maxHz = remember { maxPanelHz(context) }

    fun applyPreset(newBackend: Int, newSmoothness: Int, newCap: Int) {
        backend = newBackend
        SettingsPrefs.setSmoothMotionBackend(context, newBackend)
        smoothness = newSmoothness
        SettingsPrefs.setSmoothMotionSmoothness(context, newSmoothness)
        cap = newCap
        SettingsPrefs.setSmoothMotionMaxFps(context, newCap)
    }

    val presets = listOf(
        SmoothPreset(s.extra4.smPresetLite, MotionTuning.BACKEND_GPU, MotionTuning.BALANCED, 60),
        SmoothPreset(s.extra4.smPresetSmooth, MotionTuning.BACKEND_GPU, MotionTuning.SMOOTHER, 0),
        SmoothPreset(s.extra4.smPresetMaximum, MotionTuning.BACKEND_GPU, MotionTuning.SMOOTHEST, 0),
        SmoothPreset(s.extra4.smPresetCpuFallback, MotionTuning.BACKEND_CPU, MotionTuning.BALANCED, 60)
    )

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
    val estimate = SmoothMotionEstimate.estimate(backend, smoothness, effective, maxRounded)
    val costLabel = when (estimate.level) {
        SmoothMotionEstimate.LEVEL_MEDIUM -> s.extra4.smCostMedium
        SmoothMotionEstimate.LEVEL_HIGH -> s.extra4.smCostHigh
        SmoothMotionEstimate.LEVEL_VERY_HIGH -> s.extra4.smCostVeryHigh
        else -> s.extra4.smCostLow
    }
    val costColor = when (estimate.level) {
        SmoothMotionEstimate.LEVEL_HIGH -> Color(0xFFFFB74D)
        SmoothMotionEstimate.LEVEL_VERY_HIGH -> Color(0xFFE2574C)
        else -> BitCyan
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
            bottom = window.bottomPadding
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
                RowDivider()
                InfoRow(
                    icon = R.drawable.ic_set_motion,
                    label = s.extra2.smBackendCurrent,
                    value = if (backend == MotionTuning.BACKEND_CPU) {
                        s.extra2.smBackendCpu
                    } else {
                        s.extra2.smBackendGpu
                    },
                    accent = backend == MotionTuning.BACKEND_CPU
                )
                RowDivider()
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingsIcon(R.drawable.ic_set_stats, size = 38.dp)
                        Spacer(Modifier.width(13.dp))
                        Text(
                            text = s.extra4.smCostLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = costLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = costColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(InkOutline)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((estimate.level + 1) / 4f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(costColor)
                        )
                    }
                }
            }
        }

        item(key = "sm-master") {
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

        item(key = "sm-presets") {
            SettingsGroup(s.extra4.smPresetSection, R.drawable.ic_set_sparkles) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { preset ->
                            val selected = backend == preset.backend &&
                                smoothness == preset.smoothness && cap == preset.cap
                            CapPill(label = preset.label, selected = selected) {
                                applyPreset(preset.backend, preset.smoothness, preset.cap)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = s.extra4.smPresetDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = CloudMuted
                    )
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }, key = "sm-engine") {
            SettingsGroup(s.extra2.smInterpolationSection, R.drawable.ic_set_motion) {
                Column(Modifier.padding(16.dp)) {
                    SegmentLabel(s.extra2.smBackendSection)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CapPill(
                            label = s.extra2.smBackendGpu,
                            selected = backend == MotionTuning.BACKEND_GPU
                        ) {
                            backend = MotionTuning.BACKEND_GPU
                            SettingsPrefs.setSmoothMotionBackend(context, MotionTuning.BACKEND_GPU)
                        }
                        CapPill(
                            label = s.extra2.smBackendCpu,
                            selected = backend == MotionTuning.BACKEND_CPU
                        ) {
                            backend = MotionTuning.BACKEND_CPU
                            SettingsPrefs.setSmoothMotionBackend(context, MotionTuning.BACKEND_CPU)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (backend == MotionTuning.BACKEND_CPU) {
                            s.extra4.smBackendCpuDesc
                        } else {
                            s.extra4.smBackendGpuDesc
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = CloudMuted
                    )

                    Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 11.dp else 18.dp))
                    SegmentLabel(s.extra2.smSmoothnessSection)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            s.extra2.smSmoothnessBalanced to MotionTuning.BALANCED,
                            s.extra2.smSmoothnessSmoother to MotionTuning.SMOOTHER,
                            s.extra2.smSmoothnessSmoothest to MotionTuning.SMOOTHEST,
                        ).forEach { (label, value) ->
                            CapPill(label = label, selected = smoothness == value) {
                                smoothness = value
                                SettingsPrefs.setSmoothMotionSmoothness(context, value)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = s.extra2.smSmoothnessDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = CloudMuted
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = s.extra2.smSmoothnessApplyNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = CloudMuted
                    )

                    Spacer(Modifier.height(if (LocalBitWindow.current.isCompactLandscape) 11.dp else 18.dp))
                    SegmentLabel(s.extra2.smRateCap)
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
                    Spacer(Modifier.height(8.dp))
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

private data class SmoothPreset(
    val label: String,
    val backend: Int,
    val smoothness: Int,
    val cap: Int,
)

@Composable
private fun SegmentLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun InfoRow(@DrawableRes icon: Int, label: String, value: String, accent: Boolean = false) {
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
