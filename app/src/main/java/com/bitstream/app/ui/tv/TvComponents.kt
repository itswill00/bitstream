package com.bitstream.app.ui.tv

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bitstream.app.ui.theme.BrandBlue
import com.bitstream.app.ui.theme.CloudWhite
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurfaceVariant

/** Shared TV measurements, kept in one place so focus and overscan match. */
object TvDimens {
    val OverscanHorizontal = 48.dp
    val OverscanVertical = 32.dp
    val FocusRing: Dp = 3.dp
    val FocusScale = 1.04f
    val CardShape = RoundedCornerShape(14.dp)
    val ButtonShape = RoundedCornerShape(12.dp)
}

/** Focus colour is the one place TV uses the brand blue for interaction state. */
val TvFocusColor = BrandBlue

/**
 * Scales and outlines a focusable surface. The interaction source must be the
 * same one passed to clickable or combinedClickable so focus and press share a
 * single state.
 */
@Composable
fun Modifier.tvFocusEffect(
    interactionSource: MutableInteractionSource,
    shape: Shape = TvDimens.CardShape,
    focusedScale: Float = TvDimens.FocusScale,
    enabled: Boolean = true
): Modifier {
    val focused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && focused) focusedScale else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "tvFocusScale"
    )
    val ring by animateColorAsState(
        targetValue = if (enabled && focused) TvFocusColor else Color.Transparent,
        animationSpec = tween(durationMillis = 120),
        label = "tvFocusRing"
    )
    val strokePx = with(LocalDensity.current) { TvDimens.FocusRing.toPx() }
    val paint = remember {
        Paint().apply {
            style = PaintingStyle.Stroke
            isAntiAlias = true
        }
    }
    return this
        .graphicsLayer {
            // Read the animated values in the layer/draw phase so focus changes
            // do not recompose the card or button content.
            scaleX = scale
            scaleY = scale
        }
        .drawWithContent {
            drawContent()
            if (enabled && focused) {
                val outline = shape.createOutline(size, layoutDirection, this)
                paint.color = ring
                paint.strokeWidth = strokePx
                drawIntoCanvas { canvas -> canvas.drawOutline(outline, paint) }
            }
        }
}

/**
 * Generic remote-first clickable. D-pad center and Enter activate it through
 * Compose clickable, while focus draws the ring and scale above.
 */
@Composable
fun TvFocusable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = TvDimens.CardShape,
    focusedScale: Float = TvDimens.FocusScale,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onClick = onClick,
            onLongClick = onLongClick
        )
    } else {
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick
        )
    }
    Box(
        modifier = modifier
            .tvFocusEffect(interaction, shape, focusedScale, enabled)
            .clip(shape)
            .then(clickModifier)
            .semantics { role = Role.Button }
    ) {
        content()
    }
}

/** Primary or secondary TV button with a large target and visible focus. */
@Composable
fun TvButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
    iconRes: Int? = null
) {
    val shape = TvDimens.ButtonShape
    val background = when {
        !enabled -> InkSurfaceVariant.copy(alpha = 0.55f)
        primary -> CloudWhite
        else -> InkSurfaceVariant
    }
    val foreground = when {
        !enabled -> CloudWhite.copy(alpha = 0.45f)
        primary -> Ink
        else -> CloudWhite
    }
    TvFocusable(
        onClick = onClick,
        modifier = modifier,
        shape = shape,
        enabled = enabled
    ) {
        Row(
            modifier = Modifier
                .background(background)
                .padding(horizontal = 26.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(20.dp)
                )
                androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
            }
            Text(
                text = text,
                color = foreground,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

/** Square icon button for TV headers and toolbars. */
@Composable
fun TvIconButton(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    TvFocusable(
        onClick = onClick,
        modifier = modifier.semantics { this.contentDescription = contentDescription },
        shape = TvDimens.ButtonShape,
        focusedScale = 1.06f
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .background(InkSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = CloudWhite,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}

/**
 * Requests focus once the node is attached. A frame is awaited so the request
 * does not race with the first layout pass when a page enters.
 */
@Composable
fun Modifier.tvInitialFocus(
    requester: FocusRequester,
    enabled: Boolean = true
): Modifier {
    // Once per showing: a list row scrolled back into view must not take focus
    // again, but a tab or page shown again must.
    var taken by remember { mutableStateOf(false) }
    LaunchedEffect(enabled, requester) {
        if (!enabled) {
            taken = false
            return@LaunchedEffect
        }
        if (taken) return@LaunchedEffect
        withFrameNanos { }
        runCatching { requester.requestFocus() }
        taken = true
    }
    return this.focusRequester(requester)
}

/**
 * Ignores the OK release that opened a surface with a long press; without this
 * the release clicked the first action the moment the sheet appeared.
 */
@Composable
fun Modifier.swallowHeldSelect(): Modifier {
    var armed by remember { mutableStateOf(false) }
    return onPreviewKeyEvent { event ->
        val select = event.key == Key.DirectionCenter || event.key == Key.Enter ||
            event.key == Key.NumPadEnter
        if (!select) return@onPreviewKeyEvent false
        if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) {
            armed = true
        }
        !armed
    }
}
