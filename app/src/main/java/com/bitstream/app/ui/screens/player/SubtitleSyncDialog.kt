package com.bitstream.app.ui.screens.player

import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.shape.RoundedCornerShape
import com.bitstream.app.ui.theme.LocalBitWindow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitstream.app.R
import com.bitstream.app.engine.SubtitleCue
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.SmoothCornerShape
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.ui.tv.TvFocusColor
import com.bitstream.app.ui.tv.tvInitialFocus

/**
 * CloudStream-style subtitle sync screen.
 *
 * Always left/right: the cue list fills the left, the delay panel sits on the
 * right. Playback is paused while this is open; tapping a cue line aligns it to
 * the current position, which is how the delay is set.
 */
@Composable
fun SubtitleSyncDialog(
    cues: List<SubtitleCue>,
    loading: Boolean,
    positionMs: Long,
    offsetMs: Long,
    onOffsetChange: (Long) -> Unit,
    onAlignCue: (SubtitleCue) -> Unit,
    onApply: () -> Unit,
    onReset: () -> Unit,
    onCancel: () -> Unit
) {
    val effectivePosition = positionMs + offsetMs
    // Binary search instead of indexOfLast: the ticker runs often and the cue
    // list can be thousands of lines.
    val activeIndex = remember(cues, effectivePosition) {
        var lo = 0
        var hi = cues.size - 1
        var found = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (cues[mid].startMs <= effectivePosition) {
                found = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        found
    }

    val panelWidth = (LocalBitWindow.current.width.value * 0.44f).coerceIn(280f, 400f).dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            // Drawn over the player: empty space must not reach its controls.
            .pointerInput(Unit) { detectTapGestures { } }
            .windowInsetsPadding(rememberSymmetricSafeDrawing())
    ) {
        Row(Modifier.fillMaxSize()) {
            CueList(
                cues = cues,
                loading = loading,
                effectivePosition = effectivePosition,
                activeIndex = activeIndex,
                scrollKey = offsetMs,
                onAlignCue = onAlignCue,
                modifier = Modifier.weight(1f)
            )
            DelayPanel(
                offsetMs = offsetMs,
                onOffsetChange = onOffsetChange,
                onApply = onApply,
                onReset = onReset,
                onCancel = onCancel,
                modifier = Modifier
                    .width(panelWidth)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun CueList(
    cues: List<SubtitleCue>,
    loading: Boolean,
    effectivePosition: Long,
    activeIndex: Int,
    scrollKey: Long,
    onAlignCue: (SubtitleCue) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val isTv = LocalIsTv.current
    val listState = rememberLazyListState()

    // Re-centre on the active line only when the delay changes (or on open), like
    // CloudStream. Following the live position instead would fight a manual drag.
    LaunchedEffect(scrollKey, cues.size) {
        // Keep a couple of earlier lines in view above the current one.
        if (activeIndex in cues.indices) listState.scrollToItem((activeIndex - 2).coerceAtLeast(0))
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
                modifier = Modifier.fillMaxSize().padding(vertical = 10.dp)
            ) {
                itemsIndexed(cues, key = { index, cue -> "$index:${cue.startMs}" }) { _, cue ->
                    val started = effectivePosition >= cue.startMs
                    val withinCue = cue.durationMs > 0 &&
                        effectivePosition >= cue.startMs &&
                        effectivePosition < cue.startMs + cue.durationMs
                    var focused by remember { mutableStateOf(false) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isTv && focused) {
                                    Modifier.border(
                                        width = 3.dp,
                                        color = TvFocusColor,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .onFocusChanged { focused = it.isFocused }
                            .clickable { onAlignCue(cue) }
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = cue.text,
                            color = Color.White.copy(alpha = if (started) 1f else 0.5f),
                            fontSize = 18.sp,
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
                                    .height(5.dp)
                                    .clip(SmoothCornerShape(2.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DelayPanel(
    offsetMs: Long,
    onOffsetChange: (Long) -> Unit,
    onApply: () -> Unit,
    onReset: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val isTv = LocalIsTv.current
    val applyFocus = remember { FocusRequester() }
    val hint = when {
        offsetMs > 0 -> s.extra.subtitleDelayTooLate(offsetMs)
        offsetMs < 0 -> s.extra.subtitleDelayTooEarly(-offsetMs)
        else -> s.extra.subtitleDelayNone
    }

    BoxWithConstraints(modifier = modifier) {
        // On a short landscape phone the panel is narrow, and one row of four
        // 44dp buttons left the offset field too thin to read. Stack the field
        // above the buttons there; wider panels keep the original single row.
        val compactControls = maxWidth < 320.dp
        val hPad = if (compactControls) 14.dp else 20.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = hPad, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))

            Text(
                text = s.extra.subtitleDelayTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = CloudMuted,
                textAlign = TextAlign.Center
            )

            // Positive offset adds to the playback position, which shows a cue
            // earlier. Buttons follow the number: minus lowers it (later), plus
            // raises it (earlier).
            Spacer(Modifier.height(18.dp))
            if (compactControls) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OffsetField(offsetMs, onOffsetChange, Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SyncIconButton(R.drawable.ic_sync_left, s.extra2.offsetLater(1000)) { onOffsetChange(offsetMs - 1000) }
                        SyncIconButton(R.drawable.ic_sync_minus, s.extra2.offsetLater(100)) { onOffsetChange(offsetMs - 100) }
                        SyncIconButton(R.drawable.ic_sync_plus, s.extra2.offsetEarlier(100)) { onOffsetChange(offsetMs + 100) }
                        SyncIconButton(R.drawable.ic_sync_right, s.extra2.offsetEarlier(1000)) { onOffsetChange(offsetMs + 1000) }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SyncIconButton(R.drawable.ic_sync_left, s.extra2.offsetLater(1000)) { onOffsetChange(offsetMs - 1000) }
                    SyncIconButton(R.drawable.ic_sync_minus, s.extra2.offsetLater(100)) { onOffsetChange(offsetMs - 100) }
                    OffsetField(offsetMs, onOffsetChange, Modifier.weight(1f))
                    SyncIconButton(R.drawable.ic_sync_plus, s.extra2.offsetEarlier(100)) { onOffsetChange(offsetMs + 100) }
                    SyncIconButton(R.drawable.ic_sync_right, s.extra2.offsetEarlier(1000)) { onOffsetChange(offsetMs + 1000) }
                }
            }

            Spacer(Modifier.weight(1f))

            // Equal-width actions, primary first.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PrimaryButton(
                    s.extra.applyBtn,
                    Modifier
                        .weight(1f)
                        .tvInitialFocus(applyFocus, enabled = isTv),
                    onClick = onApply
                )
                GhostButton(s.reset, Modifier.weight(1f), onClick = onReset)
                GhostButton(s.cancel, Modifier.weight(1f), onClick = onCancel)
            }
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
    var text by remember { mutableStateOf(offsetMs.toString()) }
    var focused by remember { mutableStateOf(false) }
    // Nudges and cue taps change the delay while the field is focused too.
    LaunchedEffect(offsetMs) {
        if (!focused || (text.toLongOrNull() != null && text.toLongOrNull() != offsetMs)) {
            text = offsetMs.toString()
        }
    }
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(SmoothCornerShape(12.dp))
            .background(InkSurface)
            .semantics { contentDescription = s.extra2.offsetFieldLabel },
        contentAlignment = Alignment.Center
    ) {
        if (text.isEmpty()) {
            Text(s.extra.subtitleOffsetMsHint, color = CloudMuted, style = MaterialTheme.typography.bodyMedium)
        }
        BasicTextField(
            value = text,
            onValueChange = { raw ->
                text = raw.filter { it.isDigit() || it == '-' }.take(8)
                text.toLongOrNull()?.let { value ->
                    onOffsetChange(value.coerceIn(-30_000L, 30_000L))
                }
            },
            singleLine = true,
            // Text rather than a phone pad, which has no minus key.
            keyboardOptions = KeyboardOptions(
                showKeyboardOnFocus = !LocalIsTv.current,
                keyboardType = KeyboardType.Text,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done
            ),
            textStyle = TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(BitCyan),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { state ->
                    focused = state.isFocused
                    if (!state.isFocused) text = offsetMs.toString()
                }
        )
    }
}

@Composable
private fun SyncIconButton(icon: Int, contentDescription: String, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(SmoothCornerShape(12.dp))
                .background(InkSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun PrimaryButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Pressable(onClick = onClick, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(SmoothCornerShape(12.dp))
                .background(BitCyan),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = Ink,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GhostButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Pressable(onClick = onClick, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(SmoothCornerShape(12.dp))
                .background(InkSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                textAlign = TextAlign.Center
            )
        }
    }
}
