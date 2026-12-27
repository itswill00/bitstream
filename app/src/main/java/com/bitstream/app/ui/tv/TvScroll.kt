package com.bitstream.app.ui.tv

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private val OutlineShape = RoundedCornerShape(12.dp)

/** A ring around controls, such as sliders, that draw no focus of their own. */
@Composable
fun Modifier.tvFocusOutline(): Modifier {
    if (!LocalIsTv.current) return this
    var focused by remember { mutableStateOf(false) }
    return onFocusChanged { focused = it.hasFocus }
        .then(
            if (focused) Modifier.border(TvDimens.FocusRing, TvFocusColor, OutlineShape)
            else Modifier
        )
}

/**
 * Lets a remote scroll a block with nothing to focus, such as a log or release
 * notes: while it has focus, Up and Down scroll it until it reaches the end.
 */
@Composable
fun Modifier.remoteScroll(state: ScrollableState): Modifier {
    if (!LocalIsTv.current) return this
    val scope = rememberCoroutineScope()
    val step = with(LocalDensity.current) { 120.dp.toPx() }
    var focused by remember { mutableStateOf(false) }
    return onFocusChanged { focused = it.isFocused }
        .then(
            if (focused) Modifier.border(TvDimens.FocusRing, TvFocusColor, OutlineShape)
            else Modifier
        )
        .onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val forward = when (event.key) {
                Key.DirectionDown -> true
                Key.DirectionUp -> false
                else -> return@onPreviewKeyEvent false
            }
            val canMove = if (forward) state.canScrollForward else state.canScrollBackward
            if (canMove) scope.launch { state.animateScrollBy(if (forward) step else -step) }
            canMove
        }
        .focusable()
}

/**
 * On TV, scrolls only as far as needed to show the focused item, keeping a
 * margin. The default pulls it to a fixed point, which opened title pages
 * already scrolled past their artwork.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TvMinimalScroll(content: @Composable () -> Unit) {
    if (!LocalIsTv.current) {
        content()
        return
    }
    val margin = with(LocalDensity.current) { 48.dp.toPx() }
    val spec = remember(margin) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(
                offset: Float,
                size: Float,
                containerSize: Float
            ): Float {
                val before = offset - margin
                val after = offset + size + margin - containerSize
                return when {
                    before < 0f && after < 0f -> before
                    after > 0f && before > 0f -> minOf(after, before)
                    else -> 0f
                }
            }
        }
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides spec, content = content)
}
