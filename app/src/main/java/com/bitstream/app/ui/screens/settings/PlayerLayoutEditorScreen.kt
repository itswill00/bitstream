package com.bitstream.app.ui.screens.settings

import android.content.pm.ActivityInfo
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.data.PlayerControlAction
import com.bitstream.app.data.PlayerControlPlacement
import com.bitstream.app.data.PlayerControlSlot
import com.bitstream.app.data.PlayerLayoutPrefs
import com.bitstream.app.data.SettingsPrefs
import com.bitstream.app.ui.components.FitTitle
import com.bitstream.app.ui.components.PlayerSeekBar
import com.bitstream.app.ui.components.findActivity
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.screens.player.EditorControlVisual
import com.bitstream.app.ui.screens.player.PlayerControlSpec
import com.bitstream.app.ui.screens.player.PlayerLayoutEditorOverlay
import com.bitstream.app.ui.screens.player.PlayerTopBandLayout
import com.bitstream.app.ui.screens.player.playerControlSpec
import com.bitstream.app.ui.screens.player.rememberSymmetricSafeDrawing
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.LocalBitWindow
import io.github.ivorisnoob.smoothmotion.core.FrameInterpolationSupport

private val CHIP_SLOTS = listOf(
    PlayerControlSlot.SMOOTH,
    PlayerControlSlot.SUBTITLES,
    PlayerControlSlot.AUDIO,
    PlayerControlSlot.SPEED,
    PlayerControlSlot.ASPECT,
    PlayerControlSlot.QUALITY,
    PlayerControlSlot.SOURCE,
    PlayerControlSlot.NEXT,
    PlayerControlSlot.EPISODES
)

/**
 * Standalone entry point for the player button layout editor, reachable from
 * Interface settings before a video is open. It opens in landscape and edits
 * the landscape layout, showing the same band preview and control visuals as
 * the in-player editor.
 */
@Composable
fun PlayerLayoutEditorScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val window = LocalBitWindow.current
    val activity = remember(context) { context.findActivity() }

    DisposableEffect(activity) {
        val previous = activity?.requestedOrientation
        if (activity != null) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        onDispose {
            activity?.requestedOrientation =
                previous ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val placements = remember {
        mutableStateMapOf<String, PlayerControlPlacement>().apply {
            putAll(PlayerLayoutPrefs.load(context, landscape = true))
        }
    }
    val defaults = remember { PlayerLayoutPrefs.defaultAssignments() }
    var assignments by remember { mutableStateOf(PlayerLayoutPrefs.loadAssignments(context)) }
    var hiddenSlots by remember { mutableStateOf(PlayerLayoutPrefs.loadHidden(context)) }

    val showSource = remember { InterfacePrefs.playerShowSource(context) }
    val showTitle = remember { InterfacePrefs.playerShowTitle(context) }
    val showResolution = remember { InterfacePrefs.playerShowResolution(context) }
    val showProgress = remember { InterfacePrefs.playerShowProgress(context) }
    val showChips = remember { InterfacePrefs.playerShowChips(context) }
    val showLock = remember { InterfacePrefs.playerShowLock(context) }
    val showSettings = remember { InterfacePrefs.playerShowMore(context) }
    val iconsOnly = remember { InterfacePrefs.playerIconsOnly(context) }
    val showSmooth = remember { InterfacePrefs.playerShowSmooth(context) }
    val pipEnabled = remember { SettingsPrefs.pipEnabled(context) }
    val smoothSupported = remember {
        runCatching { FrameInterpolationSupport.isSupported(context) }.getOrDefault(false)
    }

    fun actionAvailable(action: PlayerControlAction): Boolean = when (action) {
        PlayerControlAction.BACK,
        PlayerControlAction.REWIND,
        PlayerControlAction.PLAY,
        PlayerControlAction.FORWARD,
        PlayerControlAction.SUBTITLE_STYLE,
        PlayerControlAction.VOLUME,
        PlayerControlAction.DOWNLOAD,
        PlayerControlAction.SLEEP,
        PlayerControlAction.EXTERNAL,
        PlayerControlAction.SYNC -> true
        PlayerControlAction.LOCK -> showLock
        PlayerControlAction.SETTINGS -> showSettings
        PlayerControlAction.SMOOTH -> showChips && showSmooth && smoothSupported
        PlayerControlAction.SUBTITLES,
        PlayerControlAction.SPEED,
        PlayerControlAction.ASPECT,
        PlayerControlAction.AUDIO,
        PlayerControlAction.QUALITY,
        PlayerControlAction.SOURCE,
        PlayerControlAction.NEXT,
        PlayerControlAction.EPISODES -> showChips
        PlayerControlAction.PIP ->
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && pipEnabled
        PlayerControlAction.RESOLUTION -> showResolution
    }

    val labelOverrides = remember(s) {
        mapOf(
            PlayerControlAction.SPEED to "1x",
            PlayerControlAction.ASPECT to s.extra4.aspectFit,
            PlayerControlAction.QUALITY to s.auto,
            PlayerControlAction.RESOLUTION to "1920×1080"
        )
    }

    val specs = PlayerControlSlot.values().mapNotNull { slot ->
        val action = assignments[slot] ?: defaults.getValue(slot)
        val hidden = slot in hiddenSlots
        if (!actionAvailable(action) && !hidden) return@mapNotNull null
        playerControlSpec(
            slot = slot,
            action = action,
            s = s,
            iconsOnly = iconsOnly,
            hidden = hidden,
            labelOverrides = labelOverrides
        )
    }
    val availableActions = PlayerControlAction.values()
        .filter { actionAvailable(it) }
        .toSet()

    var safeBounds by remember { mutableStateOf(ComposeRect(0f, 0f, 0f, 0f)) }
    val rawCenters = remember {
        mutableStateMapOf<PlayerControlSlot, Offset>()
    }
    fun Modifier.controlMeasureModifier(slot: PlayerControlSlot): Modifier =
        onGloballyPositioned { coordinates ->
            val position = coordinates.positionInRoot()
            rawCenters[slot] = Offset(
                position.x + coordinates.size.width / 2f,
                position.y + coordinates.size.height / 2f
            )
        }
    val baseline = if (safeBounds.width > 0f && safeBounds.height > 0f) {
        rawCenters.entries.mapNotNull { (slot, center) ->
            val nx = (center.x - safeBounds.left) / safeBounds.width
            val ny = (center.y - safeBounds.top) / safeBounds.height
            if (nx in 0f..1f && ny in 0f..1f) {
                slot.key to PlayerControlPlacement(nx, ny, 1f)
            } else {
                null
            }
        }.toMap()
    } else {
        emptyMap()
    }

    fun close() {
        val willUseCustomLayout = placements.isNotEmpty() ||
            assignments != defaults ||
            hiddenSlots.isNotEmpty()
        if (willUseCustomLayout && placements.isEmpty() && baseline.isNotEmpty()) {
            baseline.forEach { (key, placement) -> placements[key] = placement }
        }
        PlayerLayoutPrefs.save(context, landscape = true, placements.toMap())
        PlayerLayoutPrefs.saveAssignments(context, assignments)
        PlayerLayoutPrefs.saveHidden(context, hiddenSlots)
        onClose()
    }

    fun setPlacement(id: PlayerControlSlot, placement: PlayerControlPlacement) {
        if (placements.isEmpty() && baseline.isNotEmpty()) {
            baseline.forEach { (key, measured) -> placements[key] = measured }
        }
        placements[id.key] = PlayerLayoutPrefs.sanitize(placement)
    }

    fun assignAction(slot: PlayerControlSlot, action: PlayerControlAction) {
        assignments = PlayerLayoutPrefs.reassign(assignments, slot, action)
    }

    fun toggleVisibility(slot: PlayerControlSlot) {
        hiddenSlots = PlayerLayoutPrefs.toggleHidden(hiddenSlots, slot)
    }

    BackHandler { close() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Safe-area probe used to normalize measured default controls, matching
        // the player's own measurement space.
        Box(
            modifier = Modifier
                .matchParentSize()
                .windowInsetsPadding(rememberSymmetricSafeDrawing())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { safeBounds = it.boundsInRoot() }
            )
        }
        if (window.isLandscape) {
            PlayerEditorPreview(
                title = s.extra4.playerLayoutTitle,
                source = if (showSource) "Bitstream" else null,
                showTitle = showTitle,
                showResolution = showResolution,
                showProgress = showProgress,
                showChips = showChips,
                showLock = showLock,
                showSettings = showSettings,
                specs = specs,
                measureModifier = { slot -> Modifier.controlMeasureModifier(slot) }
            )
            if (baseline.isNotEmpty()) {
                PlayerLayoutEditorOverlay(
                    specs = specs,
                    placements = placements,
                    showProgress = showProgress,
                    baseline = baseline,
                    availableActions = availableActions,
                    onPlacementChange = { id, placement -> setPlacement(id, placement) },
                    onActionChange = { slot, action -> assignAction(slot, action) },
                    onVisibilityToggle = { slot -> toggleVisibility(slot) },
                    onReset = {
                        placements.clear()
                        assignments = defaults
                        hiddenSlots = emptySet()
                    },
                    onDone = { close() }
                )
            }
        }
    }
}

@Composable
private fun PlayerEditorPreview(
    title: String,
    source: String?,
    showTitle: Boolean,
    showResolution: Boolean,
    showProgress: Boolean,
    showChips: Boolean,
    showLock: Boolean,
    showSettings: Boolean,
    specs: List<PlayerControlSpec>,
    measureModifier: (PlayerControlSlot) -> Modifier,
    modifier: Modifier = Modifier
) {
    val visible = remember(specs) { specs.filter { !it.hidden }.associateBy { it.slot } }
    Box(modifier = modifier.fillMaxSize()) {
        PlayerTopBandLayout(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color(0xE6000000), Color.Transparent))
                )
                .windowInsetsPadding(rememberSymmetricSafeDrawing())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            left = {
                val back = visible[PlayerControlSlot.BACK]
                when {
                    back != null -> Box(measureModifier(PlayerControlSlot.BACK).alpha(0f)) {
                        EditorControlVisual(back, selected = false)
                    }
                    showTitle -> Spacer(Modifier.size(42.dp))
                    else -> Spacer(Modifier.size(0.dp))
                }
            },
            title = {
                if (showTitle) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FitTitle(
                            text = title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            minFontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        if (source != null) {
                            Text(
                                text = source,
                                color = CloudMuted,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            },
            right = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showResolution) {
                        visible[PlayerControlSlot.RESOLUTION]?.let { res ->
                            Box(measureModifier(PlayerControlSlot.RESOLUTION).alpha(0f)) {
                                EditorControlVisual(res, selected = false)
                            }
                            Spacer(Modifier.width(10.dp))
                        }
                    }
                    if (showLock) {
                        val lock = visible[PlayerControlSlot.LOCK]
                        if (lock != null) {
                            Box(measureModifier(PlayerControlSlot.LOCK).alpha(0f)) {
                                EditorControlVisual(lock, selected = false)
                            }
                        } else {
                            Spacer(Modifier.size(40.dp))
                        }
                    }
                    if (showSettings) {
                        Spacer(Modifier.width(10.dp))
                        val settings = visible[PlayerControlSlot.SETTINGS]
                        if (settings != null) {
                            Box(measureModifier(PlayerControlSlot.SETTINGS).alpha(0f)) {
                                EditorControlVisual(settings, selected = false)
                            }
                        } else {
                            Spacer(Modifier.size(40.dp))
                        }
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color(0xF2000000)))
                )
                .windowInsetsPadding(rememberSymmetricSafeDrawing())
                .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 18.dp)
        ) {
            if (showProgress) {
                PlayerSeekBar(
                    positionMs = 0L,
                    durationMs = 0L,
                    enabled = false,
                    onSeek = {}
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "00:00",
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "00:00",
                        color = CloudMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            if (showChips) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CHIP_SLOTS.forEach { slot ->
                            val spec = visible[slot] ?: return@forEach
                            Box(measureModifier(slot).alpha(0f)) {
                                EditorControlVisual(spec, selected = false)
                            }
                        }
                    }
                }
            }
        }
    }
}
