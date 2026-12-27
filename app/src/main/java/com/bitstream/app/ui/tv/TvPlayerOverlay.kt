package com.bitstream.app.ui.tv

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.bitstream.app.R
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.CloudWhite
import com.bitstream.app.ui.theme.InkOutline
import java.util.Locale
import kotlinx.coroutines.delay

private fun formatTvTime(ms: Long): String {
    if (ms <= 0) return "00:00"
    val total = ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}

private fun seekStepMs(repeatCount: Int): Long = when {
    repeatCount <= 1 -> 10_000L
    repeatCount <= 4 -> 20_000L
    repeatCount <= 8 -> 30_000L
    else -> 60_000L
}

/**
 * Remote-first player overlay. Touch gestures and the small phone chips are
 * replaced by large focusable controls: transport, seek bar and the panels for
 * subtitles, audio, episodes, sources and playback settings.
 */
@Composable
fun TvPlayerControls(
    visible: Boolean,
    exo: Player,
    isPlaying: Boolean,
    buffering: Boolean,
    title: String,
    subtitle: String?,
    resolution: String?,
    hasSubtitles: Boolean,
    hasAudio: Boolean,
    hasEpisodes: Boolean,
    hasNextEpisode: Boolean,
    hasSources: Boolean,
    onPlayPause: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onSubtitles: () -> Unit,
    onAudio: () -> Unit,
    onEpisodes: () -> Unit,
    onNextEpisode: () -> Unit,
    onSources: () -> Unit,
    onSettings: () -> Unit,
    playRequester: FocusRequester
) {
    val s = LocalStrings.current
    LaunchedEffect(visible) {
        if (visible) {
            withFrameNanos { }
            runCatching { playRequester.requestFocus() }
        }
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(160)),
        exit = fadeOut(tween(120)),
        modifier = Modifier.fillMaxSize()
    ) {
        var position by remember { mutableLongStateOf(0L) }
        var duration by remember { mutableLongStateOf(0L) }
        var live by remember { mutableStateOf(false) }
        LaunchedEffect(exo) {
            while (true) {
                position = exo.currentPosition.coerceAtLeast(0L)
                duration = exo.duration.coerceAtLeast(0L)
                live = exo.isCurrentMediaItemLive
                delay(250)
            }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xE6000000), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xF2000000))
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(horizontal = TvDimens.OverscanHorizontal, vertical = 26.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CloudMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (!resolution.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x99000000))
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = resolution,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(30.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvRoundControl(
                    iconRes = R.drawable.ic_player_replay,
                    contentDescription = s.extra.rewind,
                    size = 64.dp,
                    onClick = { onSeekBy(-10_000L) }
                )
                TvRoundControl(
                    iconRes = if (isPlaying) R.drawable.ic_player_pause else R.drawable.ic_player_play,
                    contentDescription = if (isPlaying) s.extra.playerPause else s.extra.playerPlay,
                    size = 86.dp,
                    onClick = onPlayPause,
                    modifier = Modifier.focusRequester(playRequester),
                    busy = buffering
                )
                TvRoundControl(
                    iconRes = R.drawable.ic_player_forward,
                    contentDescription = s.extra.forward,
                    size = 64.dp,
                    onClick = { onSeekBy(10_000L) }
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = TvDimens.OverscanHorizontal, vertical = 26.dp)
            ) {
                if (live) {
                    // A live stream has no length to show or scrub.
                    Text(
                        text = s.extra3.liveBadge,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xCCB3261E))
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                } else Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatTvTime(position),
                        style = MaterialTheme.typography.labelLarge,
                        color = CloudWhite,
                        modifier = Modifier.width(72.dp)
                    )
                    TvSeekBar(
                        positionMs = position,
                        durationMs = duration,
                        onSeekBy = onSeekBy,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatTvTime(duration),
                        style = MaterialTheme.typography.labelLarge,
                        color = CloudWhite,
                        modifier = Modifier.width(72.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvActionButton(
                        iconRes = R.drawable.ic_player_cc,
                        label = s.subtitles,
                        active = hasSubtitles,
                        onClick = onSubtitles
                    )
                    if (hasAudio) {
                        TvActionButton(
                            iconRes = R.drawable.ic_player_audio,
                            label = s.audio,
                            active = false,
                            onClick = onAudio
                        )
                    }
                    if (hasEpisodes) {
                        TvActionButton(
                            iconRes = R.drawable.ic_player_episodes,
                            label = s.episodes,
                            active = false,
                            onClick = onEpisodes
                        )
                    }
                    if (hasNextEpisode) {
                        TvActionButton(
                            iconRes = R.drawable.ic_player_next,
                            label = s.nextEpisode,
                            active = false,
                            onClick = onNextEpisode
                        )
                    }
                    if (hasSources) {
                        TvActionButton(
                            iconRes = R.drawable.ic_player_sources,
                            label = s.source,
                            active = false,
                            onClick = onSources
                        )
                    }
                    TvActionButton(
                        iconRes = R.drawable.ic_player_settings,
                        label = s.extra2.playbackSettings,
                        active = false,
                        onClick = onSettings
                    )
                }
            }
        }
    }
}

@Composable
private fun TvRoundControl(
    iconRes: Int,
    contentDescription: String,
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false
) {
    TvFocusable(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        focusedScale = 1.06f
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .background(Color(0xCC101218)),
            contentAlignment = Alignment.Center
        ) {
            if (busy) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(size * 0.42f)
                )
            } else {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = contentDescription,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.46f)
                )
            }
        }
    }
}

@Composable
private fun TvActionButton(
    iconRes: Int,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    TvFocusable(
        onClick = onClick,
        modifier = Modifier.width(124.dp).fillMaxHeight(),
        shape = RoundedCornerShape(14.dp),
        focusedScale = 1.05f
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(if (active) Color(0xE61A1D26) else Color(0xCC12141A))
                .padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (active) CloudWhite else Color.White,
                modifier = Modifier.size(23.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                color = if (active) CloudWhite else Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                fontSize = 15.sp,
                maxLines = 2,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
            // A mark that shows when the option is in use, such as subtitles.
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .size(width = 18.dp, height = 3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (active) CloudWhite else Color.Transparent)
            )
        }
    }
}

@Composable
private fun TvSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeekBy: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val fraction = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Box(
        modifier = modifier
            .height(44.dp)
            .onFocusChanged { focused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> {
                        onSeekBy(-seekStepMs(event.nativeKeyEvent.repeatCount))
                        true
                    }
                    Key.DirectionRight -> {
                        onSeekBy(seekStepMs(event.nativeKeyEvent.repeatCount))
                        true
                    }
                    else -> false
                }
            }
            .focusable()
            .then(
                if (focused) {
                    Modifier.border(TvDimens.FocusRing, TvFocusColor, shape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val trackHeight = 6.dp.toPx()
            val radius = trackHeight / 2f
            val top = cy - radius
            drawRoundRect(
                color = InkOutline,
                topLeft = Offset(0f, top),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(radius, radius)
            )
            val fillWidth = size.width * fraction
            if (fillWidth > 0f) {
                drawRoundRect(
                    color = CloudWhite,
                    topLeft = Offset(0f, top),
                    size = Size(fillWidth, trackHeight),
                    cornerRadius = CornerRadius(radius, radius)
                )
            }
            drawCircle(
                color = CloudWhite,
                radius = 8.dp.toPx(),
                center = Offset(fillWidth.coerceIn(0f, size.width), cy)
            )
        }
    }
}
