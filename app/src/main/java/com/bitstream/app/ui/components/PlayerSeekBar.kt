package com.bitstream.app.ui.components

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import com.bitstream.app.ui.theme.BitCyan

/**
 * A slim, unobtrusive seek bar: a 4dp rounded track with three layers, the
 * unloaded grey, the buffered (loaded but not yet played) lighter grey, and the
 * played fill on top. The thumb only appears while scrubbing so it does not
 * cover the video, and the whole 26dp row is draggable (a tap also seeks). The
 * node exposes slider semantics, so TalkBack and other accessibility services
 * can read the position and scrub it.
 */
@Composable
fun PlayerSeekBar(
    positionMs: Long,
    durationMs: Long,
    modifier: Modifier = Modifier,
    bufferedMs: Long = 0L,
    enabled: Boolean = true,
    contentDescription: String? = null,
    /** Called with the position under the finger while dragging, then null. */
    onScrub: ((Long?) -> Unit)? = null,
    onSeek: (Long) -> Unit
) {
    val duration = durationMs.coerceAtLeast(1L)
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(enabled) {
        if (!enabled && dragFraction != null) {
            dragFraction = null
            onScrub?.invoke(null)
        }
    }
    val fraction = dragFraction ?: (positionMs.toFloat() / duration).coerceIn(0f, 1f)
    // How far ahead the buffer reaches. Never behind the played edge, so the two
    // layers cannot cross and show a backwards buffer.
    val bufferedFraction = maxOf(fraction, (bufferedMs.toFloat() / duration).coerceIn(0f, 1f))

    Box(
        modifier = modifier
            .fillMaxWidth()
            // Tall enough to hit; a near miss fell through to the swipe gestures.
            .height(36.dp)
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                if (enabled) {
                    setProgress { target ->
                        onSeek((target.coerceIn(0f, 1f) * duration).toLong())
                        true
                    }
                }
            }
            .then(
                // No interactive left: a stream with no known duration must not be
                // scrubbable, or a tap or drag would jump it back to the start.
                if (!enabled) Modifier else Modifier
                    .pointerInput(duration) {
                        // A plain tap seeks too, like the Material slider it replaced.
                        detectTapGestures { offset ->
                            onSeek(((offset.x / size.width).coerceIn(0f, 1f) * duration).toLong())
                        }
                    }
                    .pointerInput(duration) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                                dragFraction = fraction
                                onScrub?.invoke((fraction * duration).toLong())
                            },
                            onDrag = { change, _ ->
                                val fraction = (change.position.x / size.width).coerceIn(0f, 1f)
                                dragFraction = fraction
                                onScrub?.invoke((fraction * duration).toLong())
                            },
                            onDragEnd = {
                                dragFraction?.let { onSeek((it * duration).toLong()) }
                                dragFraction = null
                                onScrub?.invoke(null)
                            },
                            onDragCancel = {
                                dragFraction = null
                                onScrub?.invoke(null)
                            }
                        )
                    }
            )
            .drawBehind {
                val trackHeight = 4.dp.toPx()
                val centerY = size.height / 2f
                val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)
                val left = Offset(0f, centerY - trackHeight / 2f)

                // Unloaded.
                drawRoundRect(
                    color = Color(0x40FFFFFF),
                    topLeft = left,
                    size = Size(size.width, trackHeight),
                    cornerRadius = corner
                )
                // Buffered: loaded but not yet played.
                if (bufferedFraction > fraction) {
                    drawRoundRect(
                        color = Color(0x73FFFFFF),
                        topLeft = left,
                        size = Size(size.width * bufferedFraction, trackHeight),
                        cornerRadius = corner
                    )
                }
                // Played.
                drawRoundRect(
                    color = BitCyan,
                    topLeft = left,
                    size = Size(size.width * fraction, trackHeight),
                    cornerRadius = corner
                )
                if (dragFraction != null) {
                    drawCircle(
                        color = Color.White,
                        radius = 6.dp.toPx(),
                        center = Offset(size.width * fraction, centerY)
                    )
                }
            }
    )
}
