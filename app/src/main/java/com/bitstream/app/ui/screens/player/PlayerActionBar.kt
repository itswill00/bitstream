package com.bitstream.app.ui.screens.player

import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop

/**
 * The button row under the seek bar, split by what a button acts on: the screen
 * (lock, aspect ratio) sits under the left thumb, and what is being watched
 * (tracks, source, episodes) under the right one. When both halves do not fit,
 * as in portrait, the row scrolls instead of squeezing the buttons.
 */
@Composable
internal fun PlayerActionBar(
    screenActions: @Composable RowScope.() -> Unit,
    contentActions: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    /** The row was scrolled: keep the controls up. */
    onScroll: () -> Unit = {}
) {
    val scroll = rememberScrollState()
    val touched by rememberUpdatedState(onScroll)
    LaunchedEffect(scroll) {
        snapshotFlow { scroll.isScrollInProgress }.drop(1).collect { touched() }
    }
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val available = maxWidth
        Row(
            modifier = Modifier
                .drawWithContent {
                    drawContent()
                    // Edge fades hint that more buttons are a swipe away.
                    val fade = 28.dp.toPx()
                    val rtl = layoutDirection == LayoutDirection.Rtl
                    val before = scroll.value > 0
                    val after = scroll.value < scroll.maxValue
                    if (if (rtl) after else before) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color(0xF2000000), Color.Transparent),
                                startX = 0f,
                                endX = fade
                            ),
                            size = Size(fade, size.height)
                        )
                    }
                    if (if (rtl) before else after) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, Color(0xF2000000)),
                                startX = size.width - fade,
                                endX = size.width
                            ),
                            topLeft = Offset(size.width - fade, 0f),
                            size = Size(fade, size.height)
                        )
                    }
                }
                .horizontalScroll(scroll)
                .widthIn(min = available),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = screenActions
            )
            // Keeps the two halves apart once the row starts to scroll.
            Spacer(Modifier.width(24.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = contentActions
            )
        }
    }
}
