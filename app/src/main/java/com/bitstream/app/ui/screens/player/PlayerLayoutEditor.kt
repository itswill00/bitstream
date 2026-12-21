package com.bitstream.app.ui.screens.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.bitstream.app.R
import com.bitstream.app.data.PlayerControlAction
import com.bitstream.app.data.PlayerControlPlacement
import com.bitstream.app.data.PlayerControlSlot
import com.bitstream.app.ui.components.PickerDialog
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.glass.GlassTint
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.BitStrings
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import kotlin.math.abs
import kotlin.math.roundToInt

/** One physical slot rendered by the freeform player layout. */
internal data class PlayerControlSpec(
    val slot: PlayerControlSlot,
    val action: PlayerControlAction,
    val icon: Int,
    val label: String? = null,
    val title: String = "",
    val contentDescription: String? = null,
    val circle: Boolean = false,
    val large: Boolean = false,
    val active: Boolean = false,
    val hidden: Boolean = false,
    val pillText: String? = null,
    val sizeDp: Int = 42,
    val onClick: () -> Unit = {}
)

internal data class PlayerActionOption(
    val id: PlayerControlAction,
    val icon: Int,
    val title: String
)

@Composable
internal fun playerActionOptions(): List<PlayerActionOption> {
    val s = LocalStrings.current
    return remember(s) {
        listOf(
            PlayerActionOption(PlayerControlAction.BACK, R.drawable.ic_player_back, s.back),
            PlayerActionOption(PlayerControlAction.LOCK, R.drawable.ic_player_lock, s.extra.lock),
            PlayerActionOption(PlayerControlAction.SETTINGS, R.drawable.ic_player_settings, s.extra4.playerSettings),
            PlayerActionOption(PlayerControlAction.REWIND, R.drawable.ic_player_replay, s.extra.rewind),
            PlayerActionOption(PlayerControlAction.PLAY, R.drawable.ic_player_play, s.extra.playerPlay),
            PlayerActionOption(PlayerControlAction.FORWARD, R.drawable.ic_player_forward, s.extra.forward),
            PlayerActionOption(PlayerControlAction.SMOOTH, R.drawable.ic_player_smooth, s.extra2.smoothMotion),
            PlayerActionOption(PlayerControlAction.SUBTITLES, R.drawable.ic_player_cc, s.subtitles),
            PlayerActionOption(PlayerControlAction.AUDIO, R.drawable.ic_player_audio, s.audio),
            PlayerActionOption(PlayerControlAction.SPEED, R.drawable.ic_player_speed, s.speed),
            PlayerActionOption(PlayerControlAction.ASPECT, R.drawable.ic_player_aspect, s.extra2.aspectLabel),
            PlayerActionOption(PlayerControlAction.QUALITY, R.drawable.ic_player_quality, s.quality),
            PlayerActionOption(PlayerControlAction.SOURCE, R.drawable.ic_player_sources, s.source),
            PlayerActionOption(PlayerControlAction.NEXT, R.drawable.ic_player_next, s.nextEpisode),
            PlayerActionOption(PlayerControlAction.EPISODES, R.drawable.ic_player_episodes, s.episodes),
            PlayerActionOption(PlayerControlAction.SUBTITLE_STYLE, R.drawable.ic_player_subtitle_style, s.subtitleStyle),
            PlayerActionOption(PlayerControlAction.SYNC, R.drawable.ic_player_sync, s.subtitleSync),
            PlayerActionOption(PlayerControlAction.VOLUME, R.drawable.ic_player_volume, s.extra.volumeBoost),
            PlayerActionOption(PlayerControlAction.DOWNLOAD, R.drawable.ic_player_download, s.extra.download),
            PlayerActionOption(PlayerControlAction.SLEEP, R.drawable.ic_player_sleep, s.extra.sleepTimer),
            PlayerActionOption(PlayerControlAction.PIP, R.drawable.ic_player_pip, s.extra.pictureInPicture),
            PlayerActionOption(PlayerControlAction.EXTERNAL, R.drawable.ic_player_external, s.extra.externalPlayer),
            PlayerActionOption(PlayerControlAction.RESOLUTION, R.drawable.ic_player_quality, s.extra4.playerResolutionBadge)
        )
    }
}

/** Builds the visual spec for a slot's currently assigned action. */
internal fun playerControlSpec(
    slot: PlayerControlSlot,
    action: PlayerControlAction,
    s: BitStrings,
    iconsOnly: Boolean = false,
    hidden: Boolean = false,
    labelOverrides: Map<PlayerControlAction, String> = emptyMap(),
    activeActions: Set<PlayerControlAction> = emptySet(),
    onClick: (PlayerControlAction) -> Unit = {}
): PlayerControlSpec {
    val click = { onClick(action) }
    fun chipLabel(text: String): String? =
        if (iconsOnly) null else labelOverrides[action] ?: text
    val active = action in activeActions
    val spec = when (action) {
        PlayerControlAction.BACK -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_back,
            title = s.back, contentDescription = s.back,
            circle = true, sizeDp = 42, onClick = click
        )
        PlayerControlAction.LOCK -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_lock,
            title = s.extra.lock, contentDescription = s.extra.lock,
            circle = true, sizeDp = 40, onClick = click
        )
        PlayerControlAction.SETTINGS -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_settings,
            title = s.extra4.playerSettings, contentDescription = s.extra4.playerSettings,
            circle = true, sizeDp = 40, onClick = click
        )
        PlayerControlAction.REWIND -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_replay,
            title = s.extra.rewind, contentDescription = s.extra.rewind,
            circle = true, sizeDp = 56, onClick = click
        )
        PlayerControlAction.PLAY -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_play,
            title = s.extra.playerPlay, contentDescription = s.extra.playerPlay,
            circle = true, large = true, sizeDp = 74, onClick = click
        )
        PlayerControlAction.FORWARD -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_forward,
            title = s.extra.forward, contentDescription = s.extra.forward,
            circle = true, sizeDp = 56, onClick = click
        )
        PlayerControlAction.SMOOTH -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_smooth,
            title = s.extra2.smoothMotion, contentDescription = s.extra2.smoothMotion,
            active = active, onClick = click
        )
        PlayerControlAction.SUBTITLES -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_cc,
            label = chipLabel("CC"), title = s.subtitles,
            contentDescription = s.subtitles, active = active, onClick = click
        )
        PlayerControlAction.AUDIO -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_audio,
            label = chipLabel(s.audio), title = s.audio,
            contentDescription = s.audio, active = active, onClick = click
        )
        PlayerControlAction.SPEED -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_speed,
            label = chipLabel(labelOverrides[action] ?: s.speed), title = s.speed,
            contentDescription = s.speed, active = active, onClick = click
        )
        PlayerControlAction.ASPECT -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_aspect,
            label = chipLabel(labelOverrides[action] ?: s.extra2.aspectLabel),
            title = s.extra2.aspectLabel, contentDescription = s.extra2.aspectLabel,
            active = active, onClick = click
        )
        PlayerControlAction.QUALITY -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_quality,
            label = chipLabel(labelOverrides[action] ?: s.quality), title = s.quality,
            contentDescription = s.quality, active = active, onClick = click
        )
        PlayerControlAction.SOURCE -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_sources,
            label = chipLabel(s.source), title = s.source,
            contentDescription = s.source, active = active, onClick = click
        )
        PlayerControlAction.NEXT -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_next,
            label = chipLabel(s.nextEpisode), title = s.nextEpisode,
            contentDescription = s.nextEpisode, active = active, onClick = click
        )
        PlayerControlAction.EPISODES -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_episodes,
            label = chipLabel(s.episodes), title = s.episodes,
            contentDescription = s.episodes, active = active, onClick = click
        )
        PlayerControlAction.SUBTITLE_STYLE -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_subtitle_style,
            label = chipLabel(s.subtitleStyle), title = s.subtitleStyle,
            contentDescription = s.subtitleStyle, active = active, onClick = click
        )
        PlayerControlAction.SYNC -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_sync,
            label = chipLabel(s.subtitleSync), title = s.subtitleSync,
            contentDescription = s.subtitleSync, active = active, onClick = click
        )
        PlayerControlAction.VOLUME -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_volume,
            label = chipLabel(s.extra.volumeBoost), title = s.extra.volumeBoost,
            contentDescription = s.extra.volumeBoost, active = active, onClick = click
        )
        PlayerControlAction.DOWNLOAD -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_download,
            label = chipLabel(s.extra.download), title = s.extra.download,
            contentDescription = s.extra.download, active = active, onClick = click
        )
        PlayerControlAction.SLEEP -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_sleep,
            label = chipLabel(s.extra.sleepTimer), title = s.extra.sleepTimer,
            contentDescription = s.extra.sleepTimer, active = active, onClick = click
        )
        PlayerControlAction.PIP -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_pip,
            label = chipLabel(s.extra.pictureInPicture), title = s.extra.pictureInPicture,
            contentDescription = s.extra.pictureInPicture, active = active, onClick = click
        )
        PlayerControlAction.EXTERNAL -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_external,
            label = chipLabel(s.extra.externalPlayer), title = s.extra.externalPlayer,
            contentDescription = s.extra.externalPlayer, active = active, onClick = click
        )
        PlayerControlAction.RESOLUTION -> PlayerControlSpec(
            slot, action, R.drawable.ic_player_quality,
            title = s.extra4.playerResolutionBadge,
            contentDescription = s.extra4.playerResolutionBadge,
            active = active,
            pillText = labelOverrides[action] ?: "1080p",
            onClick = click
        )
    }
    return spec.copy(hidden = hidden)
}

private enum class ControlSlot { TopLeft, TopRight, Center, BottomChip }

private fun slotFor(id: PlayerControlSlot): ControlSlot = when (id) {
    PlayerControlSlot.BACK -> ControlSlot.TopLeft
    PlayerControlSlot.LOCK, PlayerControlSlot.SETTINGS, PlayerControlSlot.RESOLUTION -> ControlSlot.TopRight
    PlayerControlSlot.REWIND, PlayerControlSlot.PLAY, PlayerControlSlot.FORWARD -> ControlSlot.Center
    else -> ControlSlot.BottomChip
}

private val CHIP_ORDER = listOf(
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
 * Places controls that have no saved override using the same bands as the
 * default player: top corners, centre transport, and the action bar stack above
 * the seek bar. Slots keep their band positions even when actions are swapped.
 */
private fun computePlacements(
    specs: List<PlayerControlSpec>,
    widths: IntArray,
    heights: IntArray,
    canvasWidth: Int,
    canvasHeight: Int,
    overrides: Map<String, PlayerControlPlacement>,
    showProgress: Boolean,
    density: Density
): Array<PlayerControlPlacement> {
    val result = arrayOfNulls<PlayerControlPlacement>(specs.size)
    specs.forEachIndexed { index, spec ->
        overrides[spec.slot.key]?.let { saved ->
            result[index] = PlayerControlPlacement(
                x = saved.x.coerceIn(0.02f, 0.98f),
                y = saved.y.coerceIn(0.04f, 0.96f),
                scale = saved.scale.coerceIn(0.75f, 1.35f)
            )
        }
    }
    val width = canvasWidth.coerceAtLeast(1)
    val height = canvasHeight.coerceAtLeast(1)

    fun setCenter(index: Int, cx: Float, cy: Float) {
        if (result[index] != null) return
        result[index] = PlayerControlPlacement(
            x = (cx / width).coerceIn(0.02f, 0.98f),
            y = (cy / height).coerceIn(0.04f, 0.96f),
            scale = 1f
        )
    }

    val padH = with(density) { 16.dp.toPx() }
    val padTop = with(density) { 10.dp.toPx() }
    val gap = with(density) { 10.dp.toPx() }

    specs.forEachIndexed { index, spec ->
        if (slotFor(spec.slot) == ControlSlot.TopLeft) {
            setCenter(index, padH + widths[index] / 2f, padTop + heights[index] / 2f)
        }
    }

    val settingsIndex = specs.indexOfFirst { it.slot == PlayerControlSlot.SETTINGS }
    val lockIndex = specs.indexOfFirst { it.slot == PlayerControlSlot.LOCK }
    var rightEdge = width - padH
    if (settingsIndex >= 0) {
        setCenter(settingsIndex, rightEdge - widths[settingsIndex] / 2f, padTop + heights[settingsIndex] / 2f)
        rightEdge -= widths[settingsIndex] + gap
    }
    if (lockIndex >= 0) {
        setCenter(lockIndex, rightEdge - widths[lockIndex] / 2f, padTop + heights[lockIndex] / 2f)
        rightEdge -= widths[lockIndex] + gap
    }
    val resolutionIndex = specs.indexOfFirst { it.slot == PlayerControlSlot.RESOLUTION }
    if (resolutionIndex >= 0) {
        setCenter(
            resolutionIndex,
            rightEdge - widths[resolutionIndex] / 2f,
            padTop + heights[resolutionIndex] / 2f
        )
    }

    val centerIds = listOf(PlayerControlSlot.REWIND, PlayerControlSlot.PLAY, PlayerControlSlot.FORWARD)
    val centerIndices = centerIds.mapNotNull { id ->
        specs.indexOfFirst { it.slot == id }.takeIf { it >= 0 }
    }
    if (centerIndices.isNotEmpty()) {
        val spacing = with(density) { 28.dp.toPx() }
        val totalWidth = centerIndices.sumOf { widths[it].toDouble() }.toFloat() +
            spacing * (centerIndices.size - 1)
        var x = width / 2f - totalWidth / 2f
        centerIndices.forEach { index ->
            setCenter(index, x + widths[index] / 2f, height / 2f)
            x += widths[index] + spacing
        }
    }

    val chipIndices = CHIP_ORDER.mapNotNull { id ->
        specs.indexOfFirst { it.slot == id }.takeIf { it >= 0 }
    }
    if (chipIndices.isNotEmpty()) {
        val spacing = with(density) { 10.dp.toPx() }
        val chipPad = with(density) { 18.dp.toPx() }
        val available = (width - chipPad * 2f).coerceAtLeast(1f)
        val rows = mutableListOf<MutableList<Int>>()
        var row = mutableListOf<Int>()
        var rowWidth = 0f
        chipIndices.forEach { index ->
            val chipWidth = widths[index].toFloat()
            val nextWidth = if (row.isEmpty()) chipWidth else rowWidth + spacing + chipWidth
            if (row.isNotEmpty() && nextWidth > available) {
                rows += row
                row = mutableListOf(index)
                rowWidth = chipWidth
            } else {
                row += index
                rowWidth = nextWidth
            }
        }
        if (row.isNotEmpty()) rows += row

        val rowHeights = rows.map { r -> r.maxOf { heights[it] }.toFloat() }
        val rowGap = with(density) { 10.dp.toPx() }
        val totalHeight = rowHeights.sum() + rowGap * (rows.size - 1)
        // Action chips sit below the seek bar in the default band, so their
        // default freeform row is anchored to the bottom padding too.
        val bottomY = height - with(density) { 18.dp.toPx() }
        var y = bottomY - totalHeight
        rows.forEachIndexed { rowIndex, rowItems ->
            val rowHeight = rowHeights[rowIndex]
            val totalWidth = rowItems.sumOf { widths[it].toDouble() }.toFloat() +
                spacing * (rowItems.size - 1)
            var x = (width - totalWidth) / 2f
            rowItems.forEach { index ->
                setCenter(index, x + widths[index] / 2f, y + rowHeight / 2f)
                x += widths[index] + spacing
            }
            y += rowHeight + rowGap
        }
    }

    specs.indices.forEach { index ->
        if (result[index] == null) {
            result[index] = PlayerControlPlacement(0.5f, 0.5f, 1f)
        }
    }
    return Array(specs.size) { result[it]!! }
}

private fun placementOffset(
    placement: PlayerControlPlacement,
    canvasWidth: Int,
    canvasHeight: Int,
    itemWidth: Int,
    itemHeight: Int
): IntOffset {
    val scaledWidth = itemWidth * placement.scale
    val scaledHeight = itemHeight * placement.scale
    val minX = scaledWidth / 2f
    val maxX = (canvasWidth - scaledWidth / 2f).coerceAtLeast(minX)
    val minY = scaledHeight / 2f
    val maxY = (canvasHeight - scaledHeight / 2f).coerceAtLeast(minY)
    val centerX = (placement.x * canvasWidth).coerceIn(minX, maxX)
    val centerY = (placement.y * canvasHeight).coerceIn(minY, maxY)
    return IntOffset(
        x = (centerX - itemWidth / 2f).roundToInt(),
        y = (centerY - itemHeight / 2f).roundToInt()
    )
}

private class ResolvedPlacements {
    var values: Map<PlayerControlSlot, PlayerControlPlacement> = emptyMap()
    var sizes: Map<PlayerControlSlot, Pair<Int, Int>> = emptyMap()
}

/** Draws player buttons at their saved positions and scale, using band defaults. */
@Composable
internal fun PlayerControlCanvas(
    items: List<PlayerControlSpec>,
    placements: Map<String, PlayerControlPlacement>,
    showProgress: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (PlayerControlSpec) -> Unit
) {
    Layout(
        content = {
            items.forEach { spec ->
                val scale = placements[spec.slot.key]?.scale ?: 1f
                Box(
                    modifier = Modifier.graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                ) {
                    content(spec)
                }
            }
        },
        modifier = modifier
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val placeables = measurables.map { it.measure(Constraints()) }
        val resolved = computePlacements(
            specs = items,
            widths = IntArray(placeables.size) { placeables[it].width },
            heights = IntArray(placeables.size) { placeables[it].height },
            canvasWidth = width,
            canvasHeight = height,
            overrides = placements,
            showProgress = showProgress,
            density = this
        )
        layout(width, height) {
            placeables.forEachIndexed { index, placeable ->
                val offset = placementOffset(
                    resolved[index], width, height, placeable.width, placeable.height
                )
                placeable.place(offset.x, offset.y)
            }
        }
    }
}

/**
 * Fullscreen editor for the player's movable and remappable buttons. It sits
 * above the paused player, keeps the player's band geometry as the starting
 * point, snaps to other controls and guides while dragging, and lets each slot
 * change its action.
 */
@Composable
internal fun PlayerLayoutEditorOverlay(
    specs: List<PlayerControlSpec>,
    placements: Map<String, PlayerControlPlacement>,
    showProgress: Boolean,
    baseline: Map<String, PlayerControlPlacement> = emptyMap(),
    availableActions: Set<PlayerControlAction>? = null,
    onPlacementChange: (PlayerControlSlot, PlayerControlPlacement) -> Unit,
    onActionChange: (PlayerControlSlot, PlayerControlAction) -> Unit,
    onVisibilityToggle: (PlayerControlSlot) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val density = LocalDensity.current
    val actionOptions = playerActionOptions()
    var selectedId by remember { mutableStateOf<PlayerControlSlot?>(null) }
    var showActionPicker by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var snapX by remember { mutableStateOf<Float?>(null) }
    var snapY by remember { mutableStateOf<Float?>(null) }
    val draft = remember(placements) {
        mutableStateMapOf<String, PlayerControlPlacement>().apply { putAll(placements) }
    }
    val effectivePlacements = buildMap {
        putAll(baseline)
        putAll(draft)
    }
    val resolvedHolder = remember { ResolvedPlacements() }
    val currentOnPlacementChange by rememberUpdatedState(onPlacementChange)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .windowInsetsPadding(rememberSymmetricSafeDrawing())
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { selectedId = null } }
        ) {
            val stepX = size.width / 10f
            val stepY = size.height / 10f
            for (i in 1..9) {
                val color = if (i == 5) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.07f)
                drawLine(color, Offset(stepX * i, 0f), Offset(stepX * i, size.height), 1f)
                drawLine(color, Offset(0f, stepY * i), Offset(size.width, stepY * i), 1f)
            }
        }

        Layout(
            content = {
                specs.forEach { spec ->
                    val scale = effectivePlacements[spec.slot.key]?.scale ?: 1f
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                alpha = if (spec.hidden && selectedId != spec.slot) 0.35f else 1f
                            }
                            .pointerInput(spec.slot, canvasSize, density) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    selectedId = spec.slot
                                    val start = resolvedHolder.values[spec.slot]
                                        ?: PlayerControlPlacement(0.5f, 0.5f, 1f)
                                    var dragging = false
                                    var total = Offset.Zero
                                    var latest = start
                                    val slop = viewConfiguration.touchSlop
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) break
                                        val delta = change.positionChange()
                                        total += delta
                                        if (!dragging && total.getDistance() > slop) dragging = true
                                        if (dragging) {
                                            change.consume()
                                            val widthPx = canvasSize.width.coerceAtLeast(1)
                                            val heightPx = canvasSize.height.coerceAtLeast(1)
                                            val rawCx = start.x * widthPx + total.x * start.scale
                                            val rawCy = start.y * heightPx + total.y * start.scale
                                            val ownSize = resolvedHolder.sizes[spec.slot]
                                            val ownW = (ownSize?.first ?: spec.sizeDp).toFloat()
                                            val ownH = (ownSize?.second ?: spec.sizeDp).toFloat()
                                            val halfW = ownW * start.scale / 2f
                                            val halfH = ownH * start.scale / 2f
                                            val threshold = with(density) { 12.dp.toPx() }
                                            fun dpPx(value: Float): Float = with(density) { value.dp.toPx() }

                                            var bestX = rawCx
                                            var guideX: Float? = null
                                            var bestDistX = threshold
                                            fun considerX(target: Float, guide: Float) {
                                                val dist = abs(rawCx - target)
                                                if (dist <= bestDistX) {
                                                    bestDistX = dist
                                                    bestX = target
                                                    guideX = guide
                                                }
                                            }
                                            var bestY = rawCy
                                            var guideY: Float? = null
                                            var bestDistY = threshold
                                            fun considerY(target: Float, guide: Float) {
                                                val dist = abs(rawCy - target)
                                                if (dist <= bestDistY) {
                                                    bestDistY = dist
                                                    bestY = target
                                                    guideY = guide
                                                }
                                            }

                                            considerX(widthPx / 2f, widthPx / 2f)
                                            considerX(dpPx(16f) + halfW, dpPx(16f))
                                            considerX(widthPx - dpPx(16f) - halfW, widthPx - dpPx(16f))
                                            considerY(heightPx / 2f, heightPx / 2f)
                                            considerY(dpPx(10f) + halfH, dpPx(10f))
                                            considerY(heightPx - dpPx(18f) - halfH, heightPx - dpPx(18f))

                                            for ((otherSlot, otherPlacement) in resolvedHolder.values) {
                                                if (otherSlot == spec.slot) continue
                                                val otherSize = resolvedHolder.sizes[otherSlot] ?: continue
                                                val otherHalfW = otherSize.first * otherPlacement.scale / 2f
                                                val otherHalfH = otherSize.second * otherPlacement.scale / 2f
                                                val ox = otherPlacement.x * widthPx
                                                val oy = otherPlacement.y * heightPx
                                                considerX(ox, ox)
                                                considerX(ox - otherHalfW + halfW, ox - otherHalfW)
                                                considerX(ox + otherHalfW - halfW, ox + otherHalfW)
                                                considerY(oy, oy)
                                                considerY(oy - otherHalfH + halfH, oy - otherHalfH)
                                                considerY(oy + otherHalfH - halfH, oy + otherHalfH)
                                            }

                                            val nx = (bestX / widthPx).coerceIn(0.02f, 0.98f)
                                            val ny = (bestY / heightPx).coerceIn(0.04f, 0.96f)
                                            snapX = guideX?.div(widthPx)
                                            snapY = guideY?.div(heightPx)
                                            latest = start.copy(x = nx, y = ny)
                                            draft[spec.slot.key] = latest
                                        }
                                    }
                                    snapX = null
                                    snapY = null
                                    if (dragging) {
                                        currentOnPlacementChange(spec.slot, latest)
                                    }
                                }
                            }
                    ) {
                        EditorControlVisual(spec, selected = selectedId == spec.slot)
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
        ) { measurables, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val placeables = measurables.map { it.measure(Constraints()) }
            val resolved = computePlacements(
                specs = specs,
                widths = IntArray(placeables.size) { placeables[it].width },
                heights = IntArray(placeables.size) { placeables[it].height },
                canvasWidth = width,
                canvasHeight = height,
                overrides = effectivePlacements,
                showProgress = showProgress,
                density = this
            )
            resolvedHolder.values = specs.indices.associate { index ->
                specs[index].slot to resolved[index]
            }
            resolvedHolder.sizes = specs.indices.associate { index ->
                specs[index].slot to (placeables[index].width to placeables[index].height)
            }
            layout(width, height) {
                placeables.forEachIndexed { index, placeable ->
                    val offset = placementOffset(
                        resolved[index], width, height, placeable.width, placeable.height
                    )
                    placeable.place(offset.x, offset.y)
                }
            }
        }

        val guideX = snapX
        val guideY = snapY
        if (guideX != null || guideY != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (guideX != null) {
                    val x = size.width * guideX
                    drawLine(
                        color = BitCyan.copy(alpha = 0.22f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 4.dp.toPx()
                    )
                    drawLine(
                        color = BitCyan.copy(alpha = 0.85f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1.5f.dp.toPx()
                    )
                }
                if (guideY != null) {
                    val y = size.height * guideY
                    drawLine(
                        color = BitCyan.copy(alpha = 0.22f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 4.dp.toPx()
                    )
                    drawLine(
                        color = BitCyan.copy(alpha = 0.85f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.5f.dp.toPx()
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xCC12151C))
                .border(1.dp, Color(0x24FFFFFF), RoundedCornerShape(50))
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EditorPill(s.extra4.playerLayoutReset, primary = false) {
                draft.clear()
                onReset()
            }
            EditorPill(s.extra4.playerLayoutDone, primary = true, onClick = onDone)
        }

        val activeSelected = selectedId
        val selectedSpec = specs.firstOrNull { it.slot == activeSelected }
        if (activeSelected != null && selectedSpec != null) {
            val selectedScale = effectivePlacements[activeSelected.key]?.scale ?: 1f
            val selectedTitle = selectedSpec.title.ifBlank {
                selectedSpec.label ?: selectedSpec.contentDescription.orEmpty()
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 58.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xCC12151C))
                    .border(1.dp, Color(0x24FFFFFF), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Pressable(onClick = { showActionPicker = true }) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(BitCyan.copy(alpha = 0.18f))
                            .border(1.dp, BitCyan.copy(alpha = 0.55f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedTitle,
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 80.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "▾",
                            color = BitCyan,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                EditorSizePill(
                    label = s.extra4.playerLayoutSizeSmall,
                    selected = abs(selectedScale - 0.8f) < 0.02f
                ) {
                    val base = resolvedHolder.values[activeSelected]
                        ?: effectivePlacements[activeSelected.key]
                        ?: PlayerControlPlacement(0.5f, 0.5f, 1f)
                    val next = base.copy(scale = 0.8f)
                    draft[activeSelected.key] = next
                    currentOnPlacementChange(activeSelected, next)
                }
                Spacer(Modifier.width(4.dp))
                EditorSizePill(
                    label = s.extra4.playerLayoutSizeNormal,
                    selected = abs(selectedScale - 1f) < 0.02f
                ) {
                    val base = resolvedHolder.values[activeSelected]
                        ?: effectivePlacements[activeSelected.key]
                        ?: PlayerControlPlacement(0.5f, 0.5f, 1f)
                    val next = base.copy(scale = 1f)
                    draft[activeSelected.key] = next
                    currentOnPlacementChange(activeSelected, next)
                }
                Spacer(Modifier.width(4.dp))
                EditorSizePill(
                    label = s.extra4.playerLayoutSizeLarge,
                    selected = abs(selectedScale - 1.25f) < 0.02f
                ) {
                    val base = resolvedHolder.values[activeSelected]
                        ?: effectivePlacements[activeSelected.key]
                        ?: PlayerControlPlacement(0.5f, 0.5f, 1f)
                    val next = base.copy(scale = 1.25f)
                    draft[activeSelected.key] = next
                    currentOnPlacementChange(activeSelected, next)
                }
                Spacer(Modifier.width(6.dp))
                Pressable(onClick = { onVisibilityToggle(activeSelected) }) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selectedSpec.hidden) BitCyan.copy(alpha = 0.24f)
                                else Color(0x33FFFFFF)
                            )
                            .border(
                                1.dp,
                                if (selectedSpec.hidden) BitCyan.copy(alpha = 0.55f)
                                else Color(0x33FFFFFF),
                                RoundedCornerShape(50)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(
                                if (selectedSpec.hidden) R.drawable.ic_eye else R.drawable.ic_eye_off
                            ),
                            contentDescription = if (selectedSpec.hidden) {
                                s.extra4.playerLayoutShow
                            } else {
                                s.extra4.playerLayoutHide
                            },
                            tint = if (selectedSpec.hidden) BitCyan else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 58.dp, start = 16.dp, end = 16.dp)
                    .widthIn(max = 330.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x9912151C))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = s.extra4.playerLayoutHint,
                    color = CloudMuted,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (showActionPicker && activeSelected != null) {
            PickerDialog(
                windowInsets = rememberSymmetricSafeDrawing(),
                title = s.extra4.playerLayoutPickAction,
                subtitle = selectedSpec?.title,
                maxWidth = 480.dp,
                onClose = { showActionPicker = false }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    actionOptions.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { option ->
                                val enabled = availableActions?.contains(option.id) ?: true
                                ActionPickerCell(
                                    option = option,
                                    selected = option.id == selectedSpec?.action,
                                    enabled = enabled,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (enabled) {
                                        showActionPicker = false
                                        onActionChange(activeSelected, option.id)
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionPickerCell(
    option: PlayerActionOption,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Pressable(onClick = onClick, modifier = modifier.alpha(if (enabled) 1f else 0.38f)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    if (selected) BitCyan.copy(alpha = 0.22f)
                    else Color(0x1AFFFFFF)
                )
                .border(
                    1.dp,
                    if (selected) BitCyan.copy(alpha = 0.55f)
                    else Color(0x14FFFFFF),
                    shape
                )
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(option.icon),
                contentDescription = null,
                tint = if (selected) BitCyan else Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = option.title,
                color = if (selected) BitCyan else Color.White,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun EditorControlVisual(spec: PlayerControlSpec, selected: Boolean) {
    val shape = RoundedCornerShape(50)
    val ring = Modifier.drawBehind {
        if (selected) {
            val pad = 2.dp.toPx()
            drawRoundRect(
                color = BitCyan,
                topLeft = Offset(-pad, -pad),
                size = Size(size.width + pad * 2f, size.height + pad * 2f),
                cornerRadius = CornerRadius(size.height / 2f + pad, size.height / 2f + pad),
                style = DrawStroke(width = 2.dp.toPx())
            )
        }
    }
    if (spec.pillText != null) {
        Box(
            modifier = ring
                .glassSurface(shape, tint = if (spec.active) BitCyan.copy(alpha = 0.22f) else Color(0x59000000))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = spec.pillText,
                color = if (spec.active) BitCyan else Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    } else if (spec.circle) {
        Box(
            modifier = ring
                .size(spec.sizeDp.dp)
                .glassSurface(shape, tint = if (spec.large) GlassTint else Color(0x59000000)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(spec.icon),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(if (spec.large) 34.dp else (spec.sizeDp * 0.52f).dp)
            )
        }
    } else {
        val iconOnly = spec.label == null
        val bg = when {
            spec.active -> BitCyan.copy(alpha = if (iconOnly) 0.34f else 0.22f)
            iconOnly -> Color(0x73000000)
            else -> Color(0x40000000)
        }
        val fg = if (spec.active) BitCyan else Color.White
        Row(
            modifier = ring
                .glassSurface(shape, tint = bg)
                .padding(
                    horizontal = if (iconOnly) 13.dp else 15.dp,
                    vertical = if (iconOnly) 11.dp else 10.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(spec.icon),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(if (iconOnly) 22.dp else 20.dp)
            )
            if (!iconOnly) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = spec.label.orEmpty(),
                    color = fg,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun EditorPill(label: String, primary: Boolean, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Text(
            text = label,
            color = if (primary) Ink else Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (primary) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (primary) BitCyan else Color(0x33FFFFFF))
                .border(
                    1.dp,
                    if (primary) Color.Transparent else Color(0x33FFFFFF),
                    RoundedCornerShape(50)
                )
                .padding(horizontal = 9.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun EditorSizePill(label: String, selected: Boolean, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Text(
            text = label,
            color = if (selected) Ink else Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (selected) BitCyan else Color(0x33FFFFFF))
                .padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}
