package com.bitstream.app.ui.components

import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.Alignment
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.ui.glass.GlassPolicy
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.Motion
import com.bitstream.app.ui.theme.SmoothCornerShape
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.ui.tv.TvFocusColor

/** Wraps content with a subtle press-scale micro-interaction. */
/** Fully rounded on small controls such as pills and round buttons, else 14dp. */
private val FocusRingShape = object : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val radius = with(density) {
            if (size.height <= 52.dp.toPx()) size.height / 2f else 14.dp.toPx()
        }
        return Outline.Rounded(RoundRect(size.toRect(), CornerRadius(radius)))
    }
}

@Composable
fun Pressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pressedScale: Float = 0.96f,
    onLongClick: (() -> Unit)? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val isTv = LocalIsTv.current
    val haptics = rememberHaptics()
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> pressedScale
            isTv && focused -> 1.035f
            else -> 1f
        },
        animationSpec = Motion.press(),
        label = "pressScale"
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = Motion.fade(Motion.Fast),
        label = "pressAlpha"
    )

    Box(
        modifier = modifier
            .semantics { role = Role.Button }
            .graphicsLayer {
                // A full-width row must not grow past its parent, which cuts
                // the sides of the TV focus ring.
                val grown = if (scale > 1f && size.width > 0f) {
                    minOf(scale, 1f + 12.dp.toPx() / size.width)
                } else {
                    scale
                }
                scaleX = grown
                scaleY = grown
                alpha = pressAlpha
            }
            // Existing screens become usable with a remote before they get a
            // dedicated TV layout: focus gets a ring and a small lift, while the
            // clickable node inside keeps handling D-pad center and Enter.
            .then(
                if (isTv) {
                    Modifier.border(
                        width = if (focused) 3.dp else 0.dp,
                        color = if (focused) TvFocusColor else Color.Transparent,
                        shape = FocusRingShape
                    )
                } else {
                    Modifier
                }
            )
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interaction,
                        // The scale and the alpha are the feedback. A ripple on
                        // top of them reads as Android and doubles the animation
                        // the touch starts.
                        indication = null,
                        onClick = onClick,
                        // The app's own buzz, so the Haptics setting applies.
                        hapticFeedbackEnabled = false,
                        onLongClick = {
                            haptics.play(Haptic.Select)
                            onLongClick()
                        }
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick
                    )
                }
            ),
        contentAlignment = contentAlignment
    ) {
        content()
    }
}

/** Animated shimmer placeholder, or a flat block when effects are reduced. */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    corner: Dp = 12.dp
) {
    val context = LocalContext.current
    val animate = remember(InterfacePrefs.revision) { GlassPolicy.effectsEnabled(context) }
    if (!animate) {
        Box(
            modifier = modifier
                .clip(SmoothCornerShape(corner))
                .background(InkSurfaceVariant)
        )
        return
    }
    val transition = rememberInfiniteTransition(label = "shimmer")
    // The animated value is read inside drawBehind, so the box redraws instead of
    // recomposing on every frame. With dozens of placeholder boxes on screen that
    // is the difference between a smooth and a stuttering first paint.
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerProgress"
    )
    val bandBrush = remember {
        Brush.linearGradient(
            colors = listOf(InkSurface, InkSurfaceVariant, InkSurface),
            start = Offset.Zero,
            end = Offset(400f, 0f)
        )
    }
    Box(
        modifier = modifier
            .clip(SmoothCornerShape(corner))
            .drawBehind {
                // Keep one gradient brush and slide it instead of building a
                // new shader for every skeleton box on every frame.
                drawRect(color = InkSurface)
                // Sweep the whole width, however wide the box is.
                translate(left = progress.value * (size.width + 400f) - 400f) {
                    drawRect(brush = bandBrush, size = Size(400f, size.height))
                }
            }
    )
}

@Composable
fun ShimmerPosterCard(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f),
            corner = 18.dp
        )
        Spacer(Modifier.height(8.dp))
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(14.dp), corner = 6.dp)
        Spacer(Modifier.height(6.dp))
        ShimmerBox(modifier = Modifier.fillMaxWidth(0.6f).height(11.dp), corner = 6.dp)
    }
}

