package com.bitstream.app.ui.components

import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.semantics.heading
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.theme.BitBlue
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudFaint
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.CloudWhite
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkOutline
import com.bitstream.app.ui.theme.Motion
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.ui.tv.tvFocusEffect
import com.bitstream.app.ui.tv.tvInitialFocus

/**
 * Lays settings blocks out in [columns] balanced columns, so a landscape page
 * uses its width instead of stacking every card in one tall portrait column.
 *
 * Children are measured at the column width and placed into whichever column is
 * currently shortest. That keeps groups of different heights dense, which a
 * plain two-column row cannot do: a short card next to a tall one would leave a
 * hole under it. One column falls back to a normal spaced column.
 */
@Composable
fun SettingsMasonry(
    columns: Int,
    gap: Dp,
    modifier: Modifier = Modifier,
    columnGap: Dp = gap,
    content: @Composable () -> Unit
) {
    // One layout for any column count: switching layouts on rotation rebuilt the
    // children and lost typed input.
    Layout(content = content, modifier = modifier.fillMaxWidth()) { measurables, constraints ->
        val rowGapPx = gap.roundToPx()
        val columnGapPx = columnGap.roundToPx()
        val colWidth = ((constraints.maxWidth - columnGapPx * (columns - 1)) / columns)
            .coerceAtLeast(1)
        val placeables = measurables.map { it.measure(Constraints.fixedWidth(colWidth)) }
        val heights = IntArray(columns)
        val positions = ArrayList<Pair<Int, Int>>(placeables.size)
        placeables.forEach { placeable ->
            val column = heights.indices.minBy { heights[it] }
            positions += (column * (colWidth + columnGapPx)) to heights[column]
            heights[column] += placeable.height + rowGapPx
        }
        val contentHeight = ((heights.maxOrNull() ?: 0) - rowGapPx).coerceAtLeast(0)
        layout(constraints.maxWidth, contentHeight) {
            placeables.forEachIndexed { index, placeable ->
                val (x, y) = positions[index]
                // Mirrored in right-to-left layouts.
                placeable.placeRelative(x, y)
            }
        }
    }
}

/**
 * Shared building blocks for the settings-style screens.
 *
 * These were copy-pasted per screen (sometimes byte for byte), which is how the
 * settings pages drifted apart in radius, spacing and title style. They live here
 * so a change lands everywhere at once.
 */

/** Back affordance used at the top of every pushed settings screen. */
@Composable
fun BackPill(label: String, onClick: () -> Unit) {
    val compact = LocalBitWindow.current.isCompactLandscape
    val isTv = LocalIsTv.current
    val requester = remember { FocusRequester() }
    Pressable(
        onClick = onClick,
        modifier = Modifier.tvInitialFocus(requester, enabled = isTv)
    ) {
        Box(
            modifier = Modifier
                .glassSurface(RoundedCornerShape(50), tint = InkSurfaceVariant)
                .padding(horizontal = 16.dp, vertical = if (compact) 8.dp else 10.dp)
        ) {
            Text(
                label,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

/** Group heading above a settings card, with an optional leading glyph. */
@Composable
fun SettingsGroupLabel(text: String, @DrawableRes icon: Int? = null) {
    Row(
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = CloudMuted,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = CloudMuted,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp
        )
    }
}

/**
 * Plain section heading used by the list-style screens (providers, sources).
 * Lighter than [SettingsGroupLabel], which sits above a card.
 */
@Composable
fun SectionLabel(text: String, @DrawableRes icon: Int? = null) {
    Row(
        modifier = Modifier.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = CloudMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = CloudMuted
        )
    }
}

/**
 * The leading icon of a settings row: a line glyph on a soft frosted tile.
 *
 * The tile is a plain gradient with a hairline edge rather than the real glass
 * surface, so a screen with a dozen rows does not stack a dozen blur layers.
 */
@Composable
fun SettingsIcon(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    tint: Color? = null
) {
    val shape = SmoothCornerShape(size * 0.31f)
    val iconBrush = remember {
        Brush.verticalGradient(listOf(Color(0xFF262B37), Color(0xFF15171E)))
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(iconBrush)
            .border(1.dp, Color(0x14FFFFFF), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = tint ?: MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

/** A settings row that opens another screen, with a leading icon. */
@Composable
fun SettingsRow(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Pressable(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (LocalBitWindow.current.isCompactLandscape) 9.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsIcon(icon)
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = CloudMuted,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(text = "›", color = Color(0xFF5F6675), style = MaterialTheme.typography.titleLarge)
        }
    }
}

/** The same small press as [Pressable], so every row answers a touch alike. */
@Composable
private fun Modifier.pressLift(interaction: MutableInteractionSource): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = Motion.press(),
        label = "rowPress"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * [toggleable] for a whole switch row. On TV it also draws the focus ring; a bare
 * toggleable only showed a faint ripple, which a remote user cannot see.
 */
@Composable
fun Modifier.switchRow(
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    if (!LocalIsTv.current) {
        return pressLift(interaction).toggleable(
            value = checked,
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onChange
        )
    }
    return tvFocusEffect(interaction, RoundedCornerShape(14.dp), enabled = enabled)
        .toggleable(
            value = checked,
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onChange
        )
}

/** A settings row that ends in an on/off switch, with a leading icon. */
@Composable
fun SettingsToggleRow(
    @DrawableRes icon: Int,
    title: String,
    desc: String?,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    val haptics = rememberHaptics()
    val isTv = LocalIsTv.current
    val interaction = remember { MutableInteractionSource() }
    val onToggle: (Boolean) -> Unit = {
        haptics.play(if (it) Haptic.ToggleOn else Haptic.ToggleOff)
        onChange(it)
    }
    val base = Modifier
        .fillMaxWidth()
        .then(
            if (isTv) {
                Modifier.tvFocusEffect(
                    interactionSource = interaction,
                    shape = RoundedCornerShape(14.dp),
                    enabled = enabled
                )
            } else {
                Modifier.pressLift(interaction)
            }
        )
    val toggleModifier = base.toggleable(
        value = checked,
        interactionSource = interaction,
        indication = null,
        enabled = enabled,
        role = Role.Switch,
        onValueChange = onToggle
    )
    Row(
        modifier = toggleModifier.padding(
            horizontal = 14.dp,
            vertical = if (LocalBitWindow.current.isCompactLandscape) 9.dp else 12.dp
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIcon(icon)
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!desc.isNullOrBlank()) {
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = CloudMuted,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        BitToggle(
            checked = checked,
            onCheckedChange = onChange,
            enabled = enabled,
            visualOnly = true
        )
    }
}

/** The large icon and title at the top of a settings screen. */
@Composable
fun SettingsPageHeader(
    @DrawableRes icon: Int,
    title: String,
    desc: String? = null,
    modifier: Modifier = Modifier
) {
    val compactHeader = LocalBitWindow.current.isCompactLandscape
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SettingsIcon(icon, size = if (compactHeader) 38.dp else 46.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            if (!desc.isNullOrBlank()) {
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CloudMuted,
                    maxLines = if (compactHeader) 1 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * On/off switch used by every settings row.
 *
 * Deliberately monochrome: the app already uses cyan and gradients for actions
 * and progress, so colouring the switch as well made the settings pages noisy.
 * The state reads from the knob position and the track fill instead, which stays
 * legible in every theme.
 */
@Composable
fun BitToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    visualOnly: Boolean = false,
    contentDescription: String? = null
) {
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = Motion.press(),
        label = "toggleKnob"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) CloudWhite.copy(alpha = 0.92f) else InkSurfaceVariant,
        animationSpec = tween(Motion.Standard),
        label = "toggleTrack"
    )
    val knobColor by animateColorAsState(
        targetValue = if (checked) Ink else CloudFaint,
        animationSpec = tween(Motion.Standard),
        label = "toggleKnobColor"
    )
    val interaction = remember { MutableInteractionSource() }
    val haptics = rememberHaptics()
    val isTv = LocalIsTv.current

    Box(
        modifier = modifier
            .size(width = 46.dp, height = 26.dp)
            .then(
                if (isTv && !visualOnly) {
                    Modifier.tvFocusEffect(
                        interactionSource = interaction,
                        shape = RoundedCornerShape(50),
                        enabled = enabled
                    )
                } else {
                    Modifier
                }
            )
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .border(
                width = 1.dp,
                color = if (checked) Color.Transparent else InkOutline,
                shape = RoundedCornerShape(50)
            )
            .then(
                if (visualOnly) {
                    Modifier
                } else {
                    Modifier.toggleable(
                        value = checked,
                        enabled = enabled,
                        role = Role.Switch,
                        interactionSource = interaction,
                        indication = null,
                        onValueChange = {
                            haptics.play(if (it) Haptic.ToggleOn else Haptic.ToggleOff)
                            onCheckedChange(it)
                        }
                    )
                }
            )
            .then(
                if (contentDescription != null && !visualOnly) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.roundToPx(), 0) }
                .size(20.dp)
                .clip(CircleShape)
                .background(knobColor)
        )
    }
}

/** A titled group of rows sharing one glass card, with an optional header icon. */
@Composable
fun SettingsGroup(title: String, @DrawableRes icon: Int? = null, content: @Composable () -> Unit) {
    Column {
        SettingsGroupLabel(title, icon)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(SmoothCornerShape(20.dp), tint = InkSurface)
        ) {
            content()
        }
    }
}

/** Hairline between rows inside a [SettingsGroup]. */
@Composable
fun RowDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp)
            .height(1.dp)
            .background(Color(0x14FFFFFF))
    )
}

/**
 * Thin progress track used under posters, in continue-watching rows and on
 * episode lists. One implementation so the thickness and gradient match.
 */
@Composable
fun ProgressTrack(
    progress: Float,
    modifier: Modifier = Modifier,
    thickness: androidx.compose.ui.unit.Dp = 4.dp,
    gradient: Boolean = true
) {
    val value = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .clip(RoundedCornerShape(50))
            .background(Color(0x33FFFFFF))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(value)
                .height(thickness)
                .clip(RoundedCornerShape(50))
                .background(
                    if (gradient) {
                        Brush.horizontalGradient(listOf(BitBlue, BitCyan))
                    } else {
                        Brush.horizontalGradient(listOf(BitCyan, BitCyan))
                    }
                )
        )
    }
}
