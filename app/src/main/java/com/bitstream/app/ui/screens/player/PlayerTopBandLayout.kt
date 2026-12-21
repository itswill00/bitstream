package com.bitstream.app.ui.screens.player

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Three-slot top band: the title is centred on the full band width and only
 * slides inside the free gap when a long title would touch the left or right
 * controls. Keeping the title out of a weighted middle cell stops the wider
 * right-hand controls from pulling it off the centre of the screen.
 */
@Composable
internal fun PlayerTopBandLayout(
    modifier: Modifier = Modifier,
    gap: Dp = 12.dp,
    left: @Composable () -> Unit,
    title: @Composable () -> Unit,
    right: @Composable () -> Unit
) {
    Layout(
        modifier = modifier,
        content = {
            Box { left() }
            Box { title() }
            Box { right() }
        }
    ) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        val leftPlaceable = measurables[0].measure(Constraints())
        val rightPlaceable = measurables[2].measure(Constraints())
        val width = constraints.maxWidth
        val maxTitleWidth = (width - leftPlaceable.width - rightPlaceable.width - gapPx * 2)
            .coerceAtLeast(0)
        val titlePlaceable = measurables[1].measure(Constraints(maxWidth = maxTitleWidth))
        val height = maxOf(leftPlaceable.height, rightPlaceable.height, titlePlaceable.height)
        val leftEnd = leftPlaceable.width
        val rightStart = width - rightPlaceable.width
        val minTitleX = leftEnd + if (leftPlaceable.width > 0) gapPx else 0
        val maxTitleX = rightStart - titlePlaceable.width -
            if (rightPlaceable.width > 0) gapPx else 0
        val centeredX = (width - titlePlaceable.width) / 2
        val titleX = if (minTitleX <= maxTitleX) {
            centeredX.coerceIn(minTitleX, maxTitleX)
        } else {
            centeredX
        }
        layout(width, height) {
            leftPlaceable.place(0, (height - leftPlaceable.height) / 2)
            titlePlaceable.place(titleX, (height - titlePlaceable.height) / 2)
            rightPlaceable.place(rightStart, (height - rightPlaceable.height) / 2)
        }
    }
}
