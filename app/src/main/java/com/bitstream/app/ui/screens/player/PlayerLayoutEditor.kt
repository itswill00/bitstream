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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.bitstream.app.data.PlayerControlId
import com.bitstream.app.data.PlayerControlPlacement
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.glass.GlassTint
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.LocalBitWindow
import kotlin.math.abs
import kotlin.math.roundToInt

/** One button slot rendered by the freeform player layout. */
internal data class PlayerControlSpec(
    val id: PlayerControlId,
    val icon: Int,
    val label: String? = null,
    val title: String = "",
    val contentDescription: String? = null,
    val circle: Boolean = false,
    val large: Boolean = false,
    val active: Boolean = false,
    val sizeDp: Int = 42,
    val onClick: () -> Unit = {}
)

private enum class ControlSlot { TopLeft, TopRight, Center, BottomChip }

private fun slotFor(id: PlayerControlId): ControlSlot = when (id) {
    PlayerControlId.BACK -> ControlSlot.TopLeft
    PlayerControlId.LOCK, PlayerControlId.SETTINGS -> ControlSlot.TopRight
    PlayerControlId.REWIND, PlayerControlId.PLAY, PlayerControlId.FORWARD -> ControlSlot.Center
    else -> ControlSlot.BottomChip
}

private val CHIP_ORDER = listOf(
    PlayerControlId.SMOOTH,
    PlayerControlId.SUBTITLES,
    PlayerControlId.AUDIO,
    PlayerControlId.SPEED,
    PlayerControlId.ASPECT,
    PlayerControlId.QUALITY,
    PlayerControlId.SOURCE,
    PlayerControlId.NEXT,
    PlayerControlId.EPISODES
)

/**
 * Places controls that have no saved override using the same bands as the
 * default player: top corners, centre transport, and the action bar stack above
 * the seek bar. Overridden controls use their normalized saved position.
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
        overrides[spec.id.key]?.let { saved ->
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
        if (slotFor(spec.id) == ControlSlot.TopLeft) {
            setCenter(index, padH + widths[index] / 2f, padTop + heights[index] / 2f)
        }
    }

    val settingsIndex = specs.indexOfFirst { it.id == PlayerControlId.SETTINGS }
    val lockIndex = specs.indexOfFirst { it.id == PlayerControlId.LOCK }
    var rightEdge = width - padH
    if (settingsIndex >= 0) {
        setCenter(settingsIndex, rightEdge - widths[settingsIndex] / 2f, padTop + heights[settingsIndex] / 2f)
        rightEdge -= widths[settingsIndex] + gap
    }
    if (lockIndex >= 0) {
        setCenter(lockIndex, rightEdge - widths[lockIndex] / 2f, padTop + heights[lockIndex] / 2f)
    }

    val centerIds = listOf(PlayerControlId.REWIND, PlayerControlId.PLAY, PlayerControlId.FORWARD)
    val centerIndices = centerIds.mapNotNull { id ->
        specs.indexOfFirst { it.id == id }.takeIf { it >= 0 }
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
        specs.indexOfFirst { it.id == id }.takeIf { it >= 0 }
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
        val bottomPadding = with(density) {
            if (showProgress) (18f + 44f + 10f).dp.toPx() else 18.dp.toPx()
        }
        val bottomY = height - bottomPadding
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
    var values: Map<PlayerControlId, PlayerControlPlacement> = emptyMap()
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
                val scale = placements[spec.id.key]?.scale ?: 1f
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
 * Fullscreen editor for the player's movable buttons. It sits above the paused
 * player, keeps the player's band geometry as the starting point, and lets each
 * button be dragged and resized. The parent owns the draft map so closing the
 * editor (Done or system Back) saves the same state.
 */
@Composable
internal fun PlayerLayoutEditorOverlay(
    specs: List<PlayerControlSpec>,
    placements: Map<String, PlayerControlPlacement>,
    showProgress: Boolean,
    onPlacementChange: (PlayerControlId, PlayerControlPlacement) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val window = LocalBitWindow.current
    var selectedId by remember { mutableStateOf<PlayerControlId?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val draft = remember(placements) {
        mutableStateMapOf<String, PlayerControlPlacement>().apply { putAll(placements) }
    }
    val resolvedHolder = remember { ResolvedPlacements() }
    val currentOnPlacementChange by rememberUpdatedState(onPlacementChange)
    val toolbarMaxWidth = (window.width - 216.dp).coerceIn(136.dp, 240.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x99000000))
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
            // Faint progress-bar guide so buttons are not dropped over the seek bar.
            val barPad = 18.dp.toPx()
            val barTop = size.height - 26.dp.toPx()
            drawRoundRect(
                color = Color.White.copy(alpha = 0.14f),
                topLeft = Offset(barPad, barTop),
                size = Size((size.width - barPad * 2f).coerceAtLeast(1f), 3.dp.toPx()),
                cornerRadius = CornerRadius(1.5f.dp.toPx())
            )
        }

        Layout(
            content = {
                specs.forEach { spec ->
                    val scale = draft[spec.id.key]?.scale ?: 1f
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .pointerInput(spec.id, canvasSize) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    selectedId = spec.id
                                    val start = resolvedHolder.values[spec.id]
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
                                            val width = canvasSize.width.coerceAtLeast(1)
                                            val height = canvasSize.height.coerceAtLeast(1)
                                            var nx = (start.x + total.x * start.scale / width)
                                                .coerceIn(0.02f, 0.98f)
                                            var ny = (start.y + total.y * start.scale / height)
                                                .coerceIn(0.04f, 0.96f)
                                            if (abs(nx - 0.5f) < 0.02f) nx = 0.5f
                                            if (abs(ny - 0.5f) < 0.02f) ny = 0.5f
                                            latest = start.copy(x = nx, y = ny)
                                            draft[spec.id.key] = latest
                                        }
                                    }
                                    if (dragging) {
                                        currentOnPlacementChange(spec.id, latest)
                                    }
                                }
                            }
                    ) {
                        EditorControlVisual(spec, selected = selectedId == spec.id)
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
                overrides = draft,
                showProgress = showProgress,
                density = this
            )
            resolvedHolder.values = specs.indices.associate { index ->
                specs[index].id to resolved[index]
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

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
                .widthIn(max = toolbarMaxWidth)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xCC12151C))
                .border(1.dp, Color(0x24FFFFFF), RoundedCornerShape(20.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = s.extra4.playerLayoutTitle,
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.size(2.dp))
            Text(
                text = s.extra4.playerLayoutHint,
                color = CloudMuted,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.size(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EditorPill(s.extra4.playerLayoutReset, primary = false) {
                    draft.clear()
                    onReset()
                }
                EditorPill(s.extra4.playerLayoutDone, primary = true, onClick = onDone)
            }
        }

        val activeSelected = selectedId
        val selectedSpec = specs.firstOrNull { it.id == activeSelected }
        if (activeSelected != null && selectedSpec != null) {
            val selectedScale = draft[activeSelected.key]?.scale ?: 1f
            val selectedTitle = selectedSpec.title.ifBlank {
                selectedSpec.label ?: selectedSpec.contentDescription.orEmpty()
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xCC12151C))
                    .border(1.dp, Color(0x24FFFFFF), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectedTitle.isNotBlank()) {
                    Text(
                        text = selectedTitle,
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 100.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                }
                EditorSizePill(
                    label = s.extra4.playerLayoutSizeSmall,
                    selected = abs(selectedScale - 0.8f) < 0.02f
                ) {
                    val base = resolvedHolder.values[activeSelected]
                        ?: draft[activeSelected.key]
                        ?: PlayerControlPlacement(0.5f, 0.5f, 1f)
                    val next = base.copy(scale = 0.8f)
                    draft[activeSelected.key] = next
                    currentOnPlacementChange(activeSelected, next)
                }
                Spacer(Modifier.width(6.dp))
                EditorSizePill(
                    label = s.extra4.playerLayoutSizeNormal,
                    selected = abs(selectedScale - 1f) < 0.02f
                ) {
                    val base = resolvedHolder.values[activeSelected]
                        ?: draft[activeSelected.key]
                        ?: PlayerControlPlacement(0.5f, 0.5f, 1f)
                    val next = base.copy(scale = 1f)
                    draft[activeSelected.key] = next
                    currentOnPlacementChange(activeSelected, next)
                }
                Spacer(Modifier.width(6.dp))
                EditorSizePill(
                    label = s.extra4.playerLayoutSizeLarge,
                    selected = abs(selectedScale - 1.25f) < 0.02f
                ) {
                    val base = resolvedHolder.values[activeSelected]
                        ?: draft[activeSelected.key]
                        ?: PlayerControlPlacement(0.5f, 0.5f, 1f)
                    val next = base.copy(scale = 1.25f)
                    draft[activeSelected.key] = next
                    currentOnPlacementChange(activeSelected, next)
                }
            }
        }
    }
}

@Composable
private fun EditorControlVisual(spec: PlayerControlSpec, selected: Boolean) {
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
    if (spec.circle) {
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
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
