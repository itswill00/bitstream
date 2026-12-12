package com.bitstream.app.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bitstream.app.R
import com.bitstream.app.engine.SubtitleCue
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant

/**
 * CloudStream-style subtitle sync screen, drawn inline over the player (not in a
 * system Dialog: a Dialog is a separate window over the player's SurfaceView,
 * which made this screen stutter and ignore scroll gestures).
 *
 * Left: every subtitle line, with the active one highlighted and a progress bar,
 * and tapping a line aligns it to the current playback position. Right: the
 * delay in milliseconds with -1s/-0.1s/+0.1s/+1s nudges and Apply/Reset/Cancel.
 */
@Composable
fun SubtitleSyncDialog(
    cues: List<SubtitleCue>,
    loading: Boolean,
    positionMs: Long,
    offsetMs: Long,
    isPlaying: Boolean,
    onOffsetChange: (Long) -> Unit,
    onAlignCue: (SubtitleCue) -> Unit,
    onTogglePlay: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onApply: () -> Unit,
    onReset: () -> Unit,
    onCancel: () -> Unit
) {
    val effectivePosition = positionMs + offsetMs
    val activeIndex = cues.indexOfLast { it.startMs <= effectivePosition }
    // The line that would be on screen with the pending delay, so the offset can
    // be judged without leaving this screen.
    val currentLine = (cues.lastOrNull { effectivePosition >= it.startMs && effectivePosition < it.endMs }
        ?: cues.lastOrNull { effectivePosition >= it.startMs && it.durationMs <= 0L })?.text

    val wide = LocalConfiguration.current.screenWidthDp >= 640

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            // Own every touch so the player's gesture layer underneath never
            // reacts to taps on the empty parts of this screen.
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                CueList(
                    cues = cues,
                    loading = loading,
                    effectivePosition = effectivePosition,
                    activeIndex = activeIndex,
                    onAlignCue = onAlignCue,
                    modifier = Modifier.weight(1f)
                )
                Controls(
                    offsetMs = offsetMs,
                    isPlaying = isPlaying,
                    currentLine = currentLine,
                    onOffsetChange = onOffsetChange,
                    onTogglePlay = onTogglePlay,
                    onSeekBy = onSeekBy,
                    onApply = onApply,
                    onReset = onReset,
                    onCancel = onCancel,
                    modifier = Modifier
                        .width(360.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                )
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                // List first (like CloudStream's portrait layout), so it always
                // gets the height that matters; the controls sit under it and are
                // capped and scrollable.
                CueList(
                    cues = cues,
                    loading = loading,
                    effectivePosition = effectivePosition,
                    activeIndex = activeIndex,
                    onAlignCue = onAlignCue,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(InkSurfaceVariant)
                )
                Controls(
                    offsetMs = offsetMs,
                    isPlaying = isPlaying,
                    currentLine = currentLine,
                    onOffsetChange = onOffsetChange,
                    onTogglePlay = onTogglePlay,
                    onSeekBy = onSeekBy,
                    onApply = onApply,
                    onReset = onReset,
                    onCancel = onCancel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                )
            }
        }
    }
}

@Composable
private fun CueList(
    cues: List<SubtitleCue>,
    loading: Boolean,
    effectivePosition: Long,
    activeIndex: Int,
    onAlignCue: (SubtitleCue) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val listState = rememberLazyListState()
    var jumped by remember(cues) { mutableStateOf(false) }

    LaunchedEffect(activeIndex, cues.size) {
        if (activeIndex !in cues.indices) return@LaunchedEffect
        if (!jumped) {
            // The active line can be hundreds of items in, and animating a scroll
            // through all of them from the top is what made opening the sync
            // screen stutter. Jump straight to it on the first layout.
            jumped = true
            listState.scrollToItem(activeIndex)
            return@LaunchedEffect
        }
        // Later, only pull the list when the active line scrolled out of view, so
        // a manual scroll while syncing is not yanked back on every tick.
        val visible = listState.layoutInfo.visibleItemsInfo.any { it.index == activeIndex }
        if (!visible) listState.animateScrollToItem(activeIndex)
    }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            loading -> CircularProgressIndicator(
                color = BitCyan,
                modifier = Modifier.align(Alignment.Center)
            )
            cues.isEmpty() -> Text(
                text = s.extra.noSubtitlesLoaded,
                color = CloudMuted,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.align(Alignment.Center)
            )
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(vertical = 8.dp)
            ) {
                itemsIndexed(cues) { _, cue ->
                    val started = effectivePosition >= cue.startMs
                    val withinCue = cue.durationMs > 0 &&
                        effectivePosition >= cue.startMs &&
                        effectivePosition < cue.startMs + cue.durationMs
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAlignCue(cue) }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = cue.text,
                            color = Color.White.copy(alpha = if (started) 1f else 0.5f),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                        // Progress is only shown while the position is inside this
                        // cue, like CloudStream; otherwise a gap would leave a
                        // full bar stuck on the previous line.
                        if (withinCue) {
                            Spacer(Modifier.height(4.dp))
                            val fraction =
                                ((effectivePosition - cue.startMs).toFloat() / cue.durationMs)
                                    .coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { fraction },
                                color = BitCyan,
                                trackColor = Color(0x33FFFFFF),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Controls(
    offsetMs: Long,
    isPlaying: Boolean,
    currentLine: String?,
    onOffsetChange: (Long) -> Unit,
    onTogglePlay: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onApply: () -> Unit,
    onReset: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val hint = when {
        offsetMs > 0 -> s.extra.subtitleDelayTooLate(offsetMs)
        offsetMs < 0 -> s.extra.subtitleDelayTooEarly(-offsetMs)
        else -> s.extra.subtitleDelayNone
    }

    Column(
        modifier = modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Live preview: the line the current delay would put on screen, so the
        // timing can be judged here instead of behind the overlay.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(InkSurfaceVariant)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = currentLine?.takeIf { it.isNotBlank() } ?: s.extra.noSubtitlesLoaded,
                color = if (currentLine.isNullOrBlank()) CloudMuted else Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = s.extra.subtitleDelayTitle,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = CloudMuted,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SyncPill("\u22121s") { onOffsetChange(offsetMs - 1000) }
            Spacer(Modifier.width(8.dp))
            SyncPill("\u22120.1s") { onOffsetChange(offsetMs - 100) }
            Spacer(Modifier.width(8.dp))
            OffsetField(offsetMs, onOffsetChange, Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            SyncPill("+0.1s") { onOffsetChange(offsetMs + 100) }
            Spacer(Modifier.width(8.dp))
            SyncPill("+1s") { onOffsetChange(offsetMs + 1000) }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SyncCircleButton(R.drawable.ic_player_replay) { onSeekBy(-5_000) }
            SyncPlayPause(isPlaying = isPlaying) { onTogglePlay() }
            SyncCircleButton(R.drawable.ic_player_forward) { onSeekBy(5_000) }
        }

        Spacer(Modifier.height(16.dp))
        PrimaryButton(s.extra.applyBtn, onClick = onApply)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton(s.reset, onClick = onReset)
            GhostButton(s.cancel, onClick = onCancel)
        }
    }
}

@Composable
private fun OffsetField(
    offsetMs: Long,
    onOffsetChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    var text by remember(offsetMs) { mutableStateOf(offsetMs.toString()) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(InkSurfaceVariant)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        if (text.isEmpty()) {
            Text(s.extra.subtitleOffsetMsHint, color = CloudMuted, style = MaterialTheme.typography.bodyLarge)
        }
        BasicTextField(
            value = text,
            onValueChange = { raw ->
                text = raw.filter { it.isDigit() || it == '-' }.take(8)
                text.toLongOrNull()?.let(onOffsetChange)
            },
            singleLine = true,
            textStyle = TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(BitCyan),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SyncCircleButton(icon: Int, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(50))
                .background(InkSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun SyncPlayPause(isPlaying: Boolean, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(50))
                .background(BitCyan),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(
                    if (isPlaying) R.drawable.ic_player_pause else R.drawable.ic_player_play
                ),
                contentDescription = null,
                tint = Ink,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun SyncPill(label: String, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(InkSurfaceVariant)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun PrimaryButton(label: String, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(BitCyan)
                .padding(vertical = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = Ink,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun GhostButton(label: String, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(InkSurface)
                .padding(horizontal = 20.dp, vertical = 11.dp)
        ) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
