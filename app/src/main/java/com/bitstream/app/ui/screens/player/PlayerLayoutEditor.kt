package com.bitstream.app.ui.screens.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.bitstream.app.data.PlayerControlId
import com.bitstream.app.data.PlayerControlPlacement
import com.bitstream.app.data.PlayerLayoutPrefs
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import kotlin.math.abs
import kotlin.math.roundToInt

/** One button slot rendered by the freeform player layout. */
internal data class PlayerControlSpec(
    val id: PlayerControlId,
    val icon: Int,
    val label: String? = null,
    val contentDescription: String? = null,
    val circle: Boolean = false,
    val large: Boolean = false,
    val active: Boolean = false,
    val onClick: () -> Unit = {}
)

private fun resolveAll(
    specs: List<PlayerControlSpec>,
    placements: Map<String, PlayerControlPlacement>,
    landscape: Boolean
): Map<PlayerControlId, PlayerControlPlacement> = specs.associate { spec ->
    spec.id to PlayerLayoutPrefs.resolve(placements, spec.id, landscape)
}

/** Draws player buttons at their saved normalized positions, scaled per button. */
@Composable
internal fun PlayerControlCanvas(
    items: List<PlayerControlSpec>,
    placements: Map<String, PlayerControlPlacement>,
    landscape: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (PlayerControlSpec) -> Unit
) {
    val resolved = resolveAll(items, placements, landscape)
    Layout(
        content = {
            items.forEach { spec ->
                val placement = resolved.getValue(spec.id)
                Box(
                    modifier = Modifier.graphicsLayer {
                        scaleX = placement.scale
                        scaleY = placement.scale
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
        layout(width, height) {
            placeables.forEachIndexed { index, placeable ->
                val spec = items[index]
                val placement = resolved.getValue(spec.id)
                val scaledWidth = placeable.width * placement.scale
                val scaledHeight = placeable.height * placement.scale
                val minX = scaledWidth / 2f
                val maxX = (width - scaledWidth / 2f).coerceAtLeast(minX)
                val minY = scaledHeight / 2f
                val maxY = (height - scaledHeight / 2f).coerceAtLeast(minY)
                val centerX = (placement.x * width).coerceIn(minX, maxX)
                val centerY = (placement.y * height).coerceIn(minY, maxY)
                placeable.place(
                    x = (centerX - placeable.width / 2f).roundToInt(),
                    y = (centerY - placeable.height / 2f).roundToInt()
                )
            }
        }
    }
}

/**
 * Fullscreen editor for the player's movable buttons. It sits above the paused
 * player, shows a grid, and lets each button be dragged and resized. The parent
 * owns the draft map so closing the editor (Done or system Back) saves the same
 * state.
 */
@Composable
internal fun PlayerLayoutEditorOverlay(
    specs: List<PlayerControlSpec>,
    placements: Map<String, PlayerControlPlacement>,
    landscape: Boolean,
    onMove: (PlayerControlId, Float, Float) -> Unit,
    onResize: (PlayerControlId, Float) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    var selectedId by remember { mutableStateOf<PlayerControlId?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnResize by rememberUpdatedState(onResize)
    val resolved = resolveAll(specs, placements, landscape)
    val selectedPlacement = selectedId?.let { resolved[it] }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xED000000))
            .windowInsetsPadding(rememberSymmetricSafeDrawing())
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { selectedId = null } }
        ) {
            val stepX = size.width / 8f
            val stepY = size.height / 8f
            for (i in 1..7) {
                val color = if (i == 4) Color.White.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.06f)
                drawLine(color, Offset(stepX * i, 0f), Offset(stepX * i, size.height), 1f)
                drawLine(color, Offset(0f, stepY * i), Offset(size.width, stepY * i), 1f)
            }
        }

        Layout(
            content = {
                specs.forEach { spec ->
                    val placement = resolved.getValue(spec.id)
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = placement.scale
                                scaleY = placement.scale
                            }
                            .pointerInput(spec.id, canvasSize, placement.scale) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    selectedId = spec.id
                                    var dragging = false
                                    var total = Offset.Zero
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
                                            currentOnMove(
                                                spec.id,
                                                delta.x * placement.scale / width,
                                                delta.y * placement.scale / height
                                            )
                                        }
                                    }
                                }
                            }
                    ) {
                        EditorControlTile(spec, selected = selectedId == spec.id)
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
            layout(width, height) {
                placeables.forEachIndexed { index, placeable ->
                    val spec = specs[index]
                    val placement = resolved.getValue(spec.id)
                    val scaledWidth = placeable.width * placement.scale
                    val scaledHeight = placeable.height * placement.scale
                    val minX = scaledWidth / 2f
                    val maxX = (width - scaledWidth / 2f).coerceAtLeast(minX)
                    val minY = scaledHeight / 2f
                    val maxY = (height - scaledHeight / 2f).coerceAtLeast(minY)
                    val centerX = (placement.x * width).coerceIn(minX, maxX)
                    val centerY = (placement.y * height).coerceIn(minY, maxY)
                    placeable.place(
                        x = (centerX - placeable.width / 2f).roundToInt(),
                        y = (centerY - placeable.height / 2f).roundToInt()
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xF2000000), Color(0xAA000000))
                    )
                )
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = s.extra4.playerLayoutTitle,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = s.extra4.playerLayoutHint,
                    color = CloudMuted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            EditorPill(s.extra4.playerLayoutReset, primary = false, onClick = onReset)
            Spacer(Modifier.width(6.dp))
            EditorPill(s.extra4.playerLayoutDone, primary = true, onClick = onDone)
        }

        val activeSelected = selectedId
        if (activeSelected != null && selectedPlacement != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xE61A1D26))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.extra4.playerLayoutSize,
                    color = CloudMuted,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(10.dp))
                EditorSizePill(
                    label = s.extra4.playerLayoutSizeSmall,
                    selected = abs(selectedPlacement.scale - 0.8f) < 0.02f
                ) { currentOnResize(activeSelected, 0.8f) }
                Spacer(Modifier.width(6.dp))
                EditorSizePill(
                    label = s.extra4.playerLayoutSizeNormal,
                    selected = abs(selectedPlacement.scale - 1f) < 0.02f
                ) { currentOnResize(activeSelected, 1f) }
                Spacer(Modifier.width(6.dp))
                EditorSizePill(
                    label = s.extra4.playerLayoutSizeLarge,
                    selected = abs(selectedPlacement.scale - 1.25f) < 0.02f
                ) { currentOnResize(activeSelected, 1.25f) }
            }
        }
    }
}

@Composable
private fun EditorControlTile(spec: PlayerControlSpec, selected: Boolean) {
    // Circular controls stay compact in the editor; their icon already identifies
    // them, while chip controls keep a label so they can be told apart.
    val label = if (spec.circle) null else spec.label ?: spec.contentDescription
    val shape = RoundedCornerShape(50)
    val fg = if (selected) BitCyan else Color.White
    Row(
        modifier = Modifier
            .widthIn(max = 150.dp)
            .clip(shape)
            .background(if (selected) BitCyan.copy(alpha = 0.22f) else Color(0xCC1A1D26))
            .border(if (selected) 2.dp else 1.dp, if (selected) BitCyan else Color(0x55FFFFFF), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(spec.icon),
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(if (spec.large) 26.dp else 20.dp)
        )
        if (!label.isNullOrBlank()) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EditorPill(label: String, primary: Boolean, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Text(
            text = label,
            color = if (primary) Ink else Color.White,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (primary) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (primary) BitCyan else Color(0x33FFFFFF))
                .padding(horizontal = 12.dp, vertical = 8.dp)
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
