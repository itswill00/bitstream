package com.bitstream.app.ui.glass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.bitstream.app.R
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.ui.glass.Backdrop
import com.bitstream.app.ui.components.BitTab
import com.bitstream.app.ui.components.Haptic
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.rememberHaptics
import com.bitstream.app.ui.glass.backdrops.LayerBackdrop
import com.bitstream.app.ui.glass.backdrops.layerBackdrop
import com.bitstream.app.ui.glass.backdrops.rememberLayerBackdrop
import com.bitstream.app.ui.glass.drawBackdrop
import com.bitstream.app.ui.glass.effects.blur
import com.bitstream.app.ui.glass.effects.lens
import com.bitstream.app.ui.glass.effects.vibrancy
import com.bitstream.app.ui.glass.highlight.Highlight
import com.bitstream.app.ui.glass.shadow.Shadow
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.Motion
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Remembers the app-content backdrop that glass surfaces sample behind them.
 *
 * The recording gets the window background as a floor before the page draws.
 * Pages paint no background in several places (the Home feed, the gaps between
 * poster rows, the Search grid), so without the floor the layer was transparent
 * there. Glass over artwork looked right, but over a movie or series title the
 * sharp text came straight through the bar untouched and the liquid glass
 * appeared to switch off. Drawing the floor makes the recording as opaque as
 * the screen, which is what the reference app does in its `paintBackdrop`.
 */
@Composable
fun rememberAppBackdrop(): LayerBackdrop =
    rememberLayerBackdrop(onDraw = {
        drawRect(Ink)
        drawContent()
    })

/** Marks a composable's subtree as the source content the glass samples. */
fun Modifier.appBackdrop(backdrop: LayerBackdrop): Modifier =
    if (isRenderEffectSupported()) layerBackdrop(backdrop) else this

/** The glass tint is shared with every other glass surface (see GlassSurface.kt). */
private val GlassIndicator = Color.White.copy(alpha = 0.16f)
private val GlassPillRim = Color.White.copy(alpha = 0.22f)
private val GlassSolidFallback = Color(0xF212141A)

/**
 * The nav pill's glass, matched to BitChord's (and Echo's GlassEffectConfig,
 * which itself matches Apple): an 8dp blur, a lens of 24dp height and amount,
 * the backdrop sampled at a third, and a 0xFF121212 tint at 40%.
 */
private val GlassNavTint = Color(0xFF121212).copy(alpha = 0.40f)

private val BarHeight = 66.dp
private val PillHeight = 42.dp

/**
 * The bar's motion. The pill crosses on the shared travel spring and its width
 * follows the measured tab on a faster, critically damped one: close enough that
 * the text never leaves the glass, and never a snap. The label itself opens once
 * the pill has mostly arrived, which is what keeps the two from running apart.
 */
private val NavTravelSpring = Motion.travel<Float>()
private val NavWidthSpring = spring<Float>(dampingRatio = 1f, stiffness = 2_400f)

/**
 * How much closer another tab has to be before the pill switches to it while
 * dragging. The tab that lights up expands its label, which shifts the row under
 * the finger; without the margin the pill could flip back and forth at a
 * boundary.
 */
private val NavSwitchHysteresis = 10.dp

/** The selection pill's contact shadow, a touch tighter than the bar's. */
private val PillShadow = Shadow(
    radius = 12.dp,
    offset = DpOffset(0.dp, 2.dp),
    color = Color.Black.copy(alpha = 0.28f)
)

/**
 * Floating liquid-glass navigation pill with a draggable selection.
 *
 * When RenderEffect is available (Android 12+) the bar draws a real blurred,
 * refracted sample of the page content behind it, with a directional glass rim
 * and a soft shadow (Kyant0/backdrop). On older devices it falls back to a
 * solid translucent surface so the labels stay legible.
 *
 * The selected tab's pill is a single overlay that moves with the selection.
 * Tapping a tab springs it across, and a horizontal drag picks it up: it follows
 * the finger, ticks with haptics as it crosses tab boundaries, and settles on the
 * nearest tab when released. This is the behaviour of BitChord's nav bar, brought
 * over to the five-tab layout here.
 */
@Composable
fun BitGlassNavigationBar(
    backdrop: LayerBackdrop,
    active: BitTab,
    homeLabel: String,
    searchLabel: String,
    libraryLabel: String,
    sourcesLabel: String,
    settingsLabel: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    vertical: Boolean = false,
    onSelect: (BitTab) -> Unit
) {
    val shape = remember(vertical) {
        if (vertical) RoundedCornerShape(28.dp) else RoundedCornerShape(percent = 50)
    }
    val pillShape = remember(vertical) {
        if (vertical) RoundedCornerShape(18.dp) else RoundedCornerShape(percent = 50)
    }
    val density = LocalDensity.current
    val context = LocalContext.current
    val haptics = rememberHaptics()
    // The bar exports its glass here so the selection pill can sample and refract
    // it, instead of the pill being a flat translucent fill over the glass.
    val barGlass = rememberLayerBackdrop()
    val pillBackdrop = remember(backdrop, barGlass) {
        SelectionPillBackdrop(backdrop, barGlass) { GlassIndicator }
    }

    val items = listOf(
        Triple(BitTab.Home, homeLabel, R.drawable.ic_nav_home),
        Triple(BitTab.Search, searchLabel, R.drawable.ic_nav_search),
        Triple(BitTab.Library, libraryLabel, R.drawable.ic_nav_library),
        Triple(BitTab.Sources, sourcesLabel, R.drawable.ic_nav_sources),
        Triple(BitTab.Settings, settingsLabel, R.drawable.ic_nav_settings)
    )
    val tabCount = items.size
    val activeIndex = items.indexOfFirst { it.first == active }.coerceAtLeast(0)

    val glassSupported = remember(InterfacePrefs.revision) {
        GlassPolicy.effectsEnabled(context)
    }
    val glassModifier = if (glassSupported) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(with(density) { 8.dp.toPx() } * NavBackdropScale)
                lens(
                    refractionHeight = with(density) { 24.dp.toPx() } * NavBackdropScale,
                    refractionAmount = with(density) { 24.dp.toPx() } * NavBackdropScale,
                    depthEffect = true,
                    chromaticAberration = true
                )
            },
            highlight = { Highlight.Default },
            shadow = { Shadow.Default },
            // The bar's resulting glass is recorded into its own layer so the
            // selection pill can refract it in turn (see SelectionPillBackdrop).
            exportedBackdrop = barGlass,
            backdropScale = NavBackdropScale,
            onDrawSurface = {
                drawRect(color = GlassNavTint, size = size)
            }
        )
    } else {
        Modifier
            .clip(shape)
            .background(GlassSolidFallback)
    }

    // Geometry of each tab, measured in the bar's own coordinate space. The pill
    // is placed from these, so it can sit behind the icons without taking part in
    // the row's layout.
    val centers = remember(tabCount) {
        mutableStateListOf<Float>().apply { repeat(tabCount) { add(0f) } }
    }
    val widths = remember(tabCount) {
        mutableStateListOf<Float>().apply { repeat(tabCount) { add(0f) } }
    }
    // Cross-axis size per item (width in the rail, height in the bar), so the
    // pill can hug the item's real box on both axes instead of a fixed guess.
    val crossWidths = remember(tabCount) {
        mutableStateListOf<Float>().apply { repeat(tabCount) { add(0f) } }
    }
    var barPos by remember { mutableStateOf(Offset.Zero) }
    val measured = centers.all { it > 0f } && barPos != Offset.Zero

    // Item centers are measured in window space; the pill and the drag live in the
    // bar's own space, so shift by the bar's window position. The rail reports
    // centres along Y instead of X; everything downstream stays axis-agnostic.
    fun localCenter(index: Int): Float =
        centers.getOrElse(index) { 0f } - if (vertical) barPos.y else barPos.x

    var dragX by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var hovering by remember { mutableIntStateOf(activeIndex) }
    // What the bar shows as selected. While dragging it is the tab under the
    // pill, so the label and the bright icon travel with it instead of staying
    // behind on the old tab; the page only changes when the drag is released.
    val visualIndex = if (dragging) hovering else activeIndex

    val switchHysteresisPx = with(density) { NavSwitchHysteresis.toPx() }

    fun nearestIndex(x: Float, from: Int = -1): Int {
        var best = 0
        var bestDistance = Float.MAX_VALUE
        for (i in 0 until tabCount) {
            val d = abs(localCenter(i) - x)
            if (d < bestDistance) {
                bestDistance = d
                best = i
            }
        }
        // Only leave [from] when another tab is clearly closer, otherwise the
        // label that expands under the finger could bounce the choice back.
        if (from in 0 until tabCount && best != from &&
            abs(localCenter(from) - x) - bestDistance < switchHysteresisPx
        ) {
            return from
        }
        return best
    }

    // A phone in landscape cannot spare the full portrait bar height. Keep the
    // same geometry, just shorter and with a tighter item box. The vertical
    // rail is wide enough for the selected label to sit under its icon without
    // truncating (the longest labels need roughly 80 dp), and its height wraps
    // the items: fixing a guessed height made the stack overflow and overlap
    // whenever the real item height differed from the guess.
    val barHeight = if (compact) 54.dp else BarHeight
    val pillHeight = if (compact) 38.dp else PillHeight
    val barWidth = if (compact) 84.dp else 88.dp
    // Every rail item occupies the same full-width row so the highlight is a
    // stable rounded row, not a blob that grows and shrinks with the label.
    val railItemWidth = barWidth - 12.dp
    val barCross = if (vertical) barWidth else barHeight
    val pillCross = if (vertical) railItemWidth else pillHeight
    val barHeightPx = with(density) { barCross.toPx() }
    val pillHeightPx = with(density) { pillCross.toPx() }
    val railGap = if (compact) 4.dp else 5.dp
    val railPadding = if (compact) 6.dp else 10.dp
    // The pill follows the measured centre every frame, so when the selected
    // label expands and every tab shifts, it stays aligned. While dragging it
    // tracks the finger on a stiff spring; once released it eases to the active
    // tab on the same spring as the label, so the two settle together.
    val pillCenter by animateFloatAsState(
        targetValue = if (dragging) dragX else localCenter(activeIndex),
        animationSpec = if (dragging) {
            spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessHigh)
        } else {
            NavTravelSpring
        },
        label = "navPillCenter"
    )
    // The width comes from the measured tab so the pill wraps the label exactly,
    // but through a fast spring: reading it raw snapped the pill to the new
    // tab's collapsed width the instant the selection changed, before the pill
    // had moved, and stepped at every tab boundary while dragging.
    val pillWidth by animateFloatAsState(
        targetValue = widths.getOrElse(visualIndex) { 0f }.coerceAtLeast(1f),
        animationSpec = NavWidthSpring,
        label = "navPillWidth"
    )
    val pillCrossAnimated by animateFloatAsState(
        targetValue = crossWidths.getOrElse(visualIndex) { 0f }
            .coerceAtLeast(pillHeightPx),
        animationSpec = NavWidthSpring,
        label = "navPillCross"
    )
    val lift by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "navPillLift"
    )

    Box(
        modifier = modifier
            .then(glassModifier)
            .onGloballyPositioned { barPos = it.positionInWindow() }
            .pointerInput(tabCount, measured, activeIndex, vertical) {
                if (!measured) return@pointerInput
                fun dragStart() {
                    dragging = true
                    hovering = activeIndex
                    dragX = localCenter(activeIndex)
                }
                fun dragMove(position: Float) {
                    val left = localCenter(0)
                    val right = localCenter(tabCount - 1)
                    dragX = position.coerceIn(minOf(left, right), maxOf(left, right))
                    val nearest = nearestIndex(dragX, from = hovering)
                    if (nearest != hovering) {
                        hovering = nearest
                        haptics.play(Haptic.Tick)
                    }
                }
                fun dragEnd() {
                    dragging = false
                    // The label already moved to the tab under the pill, so
                    // commit what the bar is showing rather than recomputing
                    // it from the finger position.
                    if (hovering != activeIndex) onSelect(items[hovering].first)
                }
                if (vertical) {
                    detectVerticalDragGestures(
                        onDragStart = { dragStart() },
                        onDragEnd = { dragEnd() },
                        onDragCancel = { dragging = false },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            dragMove(change.position.y)
                        }
                    )
                } else {
                    detectHorizontalDragGestures(
                        onDragStart = { dragStart() },
                        onDragEnd = { dragEnd() },
                        onDragCancel = { dragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragMove(change.position.x)
                        }
                    )
                }
            }
    ) {
        // The moving selection pill, behind the icons. Hidden until the tabs are
        // measured, otherwise the first frames draw a one-pixel sliver at the
        // left edge of the bar.
        Box(
            modifier = Modifier
                .pillPlacement(
                    center = {
                        if (vertical) Offset(barHeightPx / 2f, pillCenter)
                        else Offset(pillCenter, barHeightPx / 2f)
                    },
                    size = {
                        if (vertical) Size(pillCrossAnimated, pillWidth)
                        else Size(pillWidth, pillHeightPx)
                    }
                )
                .graphicsLayer {
                    alpha = if (measured) 1f else 0f
                    scaleX = 1f + 0.06f * lift
                    scaleY = 1f + 0.10f * lift
                }
                .then(
                    if (glassSupported) {
                        // A lens over a sample of the bar's own glass: the pill
                        // bends what is behind it rather than covering it, which is
                        // the look the flat fill could not reach.
                        Modifier.drawBackdrop(
                            backdrop = pillBackdrop,
                            shape = { pillShape },
                            effects = {
                                lens(
                                    refractionHeight = with(density) { 12.dp.toPx() },
                                    refractionAmount = with(density) { 14.dp.toPx() },
                                    chromaticAberration = true
                                )
                            },
                            highlight = { Highlight.Default },
                            shadow = { PillShadow }
                        )
                    } else {
                        Modifier
                            .shadow(6.dp, pillShape)
                            .clip(pillShape)
                            .background(GlassIndicator)
                            .border(1.dp, GlassPillRim, pillShape)
                    }
                )
        )

        if (vertical) {
            Column(
                modifier = Modifier
                    .width(barWidth)
                    .wrapContentHeight()
                    .padding(vertical = railPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(railGap)
            ) {
                items.forEachIndexed { index, (tab, label, icon) ->
                    GlassNavItem(
                        icon = icon,
                        label = label,
                        selected = visualIndex == index,
                        compact = compact,
                        vertical = true,
                        itemWidth = railItemWidth,
                        onMeasured = { center, size, cross ->
                            centers[index] = center
                            widths[index] = size
                            crossWidths[index] = cross
                        }
                    ) { onSelect(tab) }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, (tab, label, icon) ->
                    GlassNavItem(
                        icon = icon,
                        label = label,
                        selected = visualIndex == index,
                        compact = compact,
                        vertical = false,
                        onMeasured = { centerX, width, cross ->
                            centers[index] = centerX
                            widths[index] = width
                            crossWidths[index] = cross
                        }
                    ) { onSelect(tab) }
                }
            }
        }
    }
}

@Composable
private fun GlassNavItem(
    icon: Int,
    label: String,
    selected: Boolean,
    compact: Boolean,
    vertical: Boolean,
    itemWidth: Dp = 0.dp,
    onMeasured: (centerAlongAxisInWindow: Float, sizeAlongAxis: Float, sizeCrossAxis: Float) -> Unit,
    onClick: () -> Unit
) {
    val haptics = rememberHaptics()
    val color by animateColorAsState(
        targetValue = if (selected) Color.White else Color.White.copy(alpha = 0.62f),
        animationSpec = tween(Motion.Standard),
        label = "glassNavColor"
    )
    val scale by animateFloatAsState(
        // The rail keeps its labels steady; scaling them with the selection
        // made the whole column look like it was breathing on every tap.
        targetValue = if (selected || vertical) 1f else 0.94f,
        animationSpec = NavTravelSpring,
        label = "glassNavScale"
    )

    Pressable(
        onClick = {
            haptics.play(Haptic.Select)
            onClick()
        },
        modifier = Modifier.semantics {
            this.selected = selected
            role = Role.Tab
        }
    ) {
        if (vertical) {
            // Rail item: icon over a persistent label in a fixed-width row.
            // Every item has the same box, so selecting a tab only moves the
            // pill; nothing above or below jumps and the labels never vanish.
            Column(
                modifier = Modifier
                    .width(itemWidth)
                    .onGloballyPositioned { coords ->
                        val position = coords.positionInWindow()
                        onMeasured(
                            position.y + coords.size.height / 2f,
                            coords.size.height.toFloat(),
                            coords.size.width.toFloat()
                        )
                    }
                    .scale(scale)
                    .clip(RoundedCornerShape(18.dp))
                    .padding(
                        horizontal = 4.dp,
                        vertical = if (compact) 6.dp else 8.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    painter = painterResource(icon),
                    // The label below is visible in the rail, so avoid reading it twice.
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(if (compact) 20.dp else 22.dp)
                )
                Spacer(Modifier.height(if (compact) 2.dp else 3.dp))
                Text(
                    text = label,
                    color = color,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            return@Pressable
        }
        Row(
            modifier = Modifier
                .onGloballyPositioned { coords ->
                    val position = coords.positionInWindow()
                    onMeasured(
                        position.x + coords.size.width / 2f,
                        coords.size.width.toFloat(),
                        coords.size.height.toFloat()
                    )
                }
                .scale(scale)
                .clip(RoundedCornerShape(percent = 50))
                .padding(
                    horizontal = if (selected) 15.dp else 13.dp,
                    vertical = if (compact) 7.dp else 10.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(icon),
                // When selected, the visible label already names the tab.
                contentDescription = if (selected) null else label,
                tint = color,
                modifier = Modifier.size(if (compact) 20.dp else 22.dp)
            )
            AnimatedVisibility(
                visible = selected,
                // The label opens after the pill has mostly arrived, so the pill
                // slides as one compact object and then wraps the label instead
                // of a label expanding at a destination the pill has not reached.
                enter = expandHorizontally(
                    animationSpec = tween(Motion.Standard, delayMillis = 90),
                    expandFrom = Alignment.Start
                ) + fadeIn(tween(Motion.Fast, delayMillis = 90)),
                exit = shrinkHorizontally(
                    animationSpec = tween(Motion.Fast),
                    shrinkTowards = Alignment.Start
                ) + fadeOut(tween(Motion.Fast))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = label,
                        color = color,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** A third of the surface resolution, matched to BitChord. */
private const val NavBackdropScale = 0.33f

/**
 * Places a pill-sized child centred on [center] at [size], inside a parent it
 * matches the size of, so the pill can move and grow past that parent's edges
 * without ever changing its measured size. Both read on layout, not composition.
 */
private fun Modifier.pillPlacement(center: () -> Offset, size: () -> Size): Modifier =
    layout { measurable, constraints ->
        val s = size()
        val w = s.width.roundToInt().coerceAtLeast(1)
        val h = s.height.roundToInt().coerceAtLeast(1)
        val placeable = measurable.measure(Constraints.fixed(w, h))
        layout(constraints.minWidth, constraints.minHeight) {
            val c = center()
            placeable.place((c.x - w / 2f).roundToInt(), (c.y - h / 2f).roundToInt())
        }
    }

/**
 * What the pill refracts, bottom to top: the app backdrop and the bar's own
 * exported glass, then the selection fill. The glass sample already carries the
 * blur and tint the bar drew, so the pill's lens bends the finished bar rather
 * than a flat colour, which is what makes the selection read as a moving lens.
 *
 * The fill is painted past every edge because the recorded area includes the
 * lens padding, so the tint has to reach the padded corners too.
 */
private class SelectionPillBackdrop(
    private val page: Backdrop,
    private val bar: Backdrop,
    private val fill: () -> Color
) : Backdrop {

    override val isCoordinatesDependent: Boolean = true

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?
    ) {
        with(page) { drawBackdrop(density, coordinates, layerBlock) }
        with(bar) { drawBackdrop(density, coordinates, layerBlock) }
        val color = fill()
        if (color.alpha > 0f) {
            drawRect(
                color = color,
                topLeft = Offset(-size.width, -size.height),
                size = Size(size.width * 3, size.height * 3)
            )
        }
    }
}