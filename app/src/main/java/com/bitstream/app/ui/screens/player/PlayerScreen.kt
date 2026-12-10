package com.bitstream.app.ui.screens.player

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.bitstream.app.data.SettingsPrefs
import com.bitstream.app.data.WatchEntry
import com.bitstream.app.data.WatchStore
import com.bitstream.app.engine.decodeHeaders
import com.bitstream.app.engine.decodeSubtitles
import com.bitstream.app.engine.watchKey
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.InkSurfaceVariant
import kotlinx.coroutines.delay

private fun mimeFor(url: String): String = when {
    url.contains(".srt", true) -> MimeTypes.APPLICATION_SUBRIP
    url.contains(".ass", true) || url.contains(".ssa", true) -> MimeTypes.TEXT_SSA
    else -> MimeTypes.TEXT_VTT
}

private fun formatTime(ms: Long): String {
    if (ms <= 0) return "00:00"
    val total = ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

@Composable
fun PlayerScreen(
    title: String,
    url: String,
    referer: String?,
    headers: String?,
    subtitles: String?,
    key: String?,
    posterUrl: String?,
    apiName: String?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val watchKeyValue = key ?: watchKey(apiName, title)

    val dataSourceFactory = remember(headers, referer) {
        DefaultHttpDataSource.Factory().apply {
            val props = decodeHeaders(headers).toMutableMap()
            if (!referer.isNullOrBlank() && props.keys.none { it.equals("referer", true) }) {
                props["Referer"] = referer
            }
            if (props.isNotEmpty()) setDefaultRequestProperties(props)
        }
    }

    val mediaItem = remember(url, subtitles) {
        val subs = decodeSubtitles(subtitles).mapNotNull { (u, lang) ->
            runCatching {
                MediaItem.SubtitleConfiguration.Builder(Uri.parse(u))
                    .setMimeType(mimeFor(u))
                    .setLanguage(lang.takeIf { it.isNotBlank() })
                    .setLabel(lang.ifBlank { "Subtitle" })
                    .build()
            }.getOrNull()
        }
        MediaItem.Builder()
            .setUri(url)
            .setSubtitleConfigurations(subs)
            .build()
    }

    val exo = remember {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()
            .apply {
                setMediaItem(mediaItem)
                prepare()
                playWhenReady = true
            }
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }

    LaunchedEffect(exo) {
        if (SettingsPrefs.resume(context)) {
            val saved = WatchStore.get(context, watchKeyValue)
            if (saved != null && saved.positionMs > 5_000) {
                exo.seekTo(saved.positionMs)
            }
        }
    }

    LaunchedEffect(exo) {
        while (true) {
            isPlaying = exo.isPlaying
            position = exo.currentPosition.coerceAtLeast(0)
            duration = exo.duration.coerceAtLeast(0)
            delay(500)
        }
    }

    fun persistProgress() {
        val d = exo.duration
        val p = exo.currentPosition
        if (d > 0 && p > 0) {
            WatchStore.save(
                context,
                WatchEntry(
                    key = watchKeyValue,
                    title = title,
                    url = url,
                    referer = referer,
                    headers = headers,
                    posterUrl = posterUrl,
                    apiName = apiName,
                    positionMs = p,
                    durationMs = d,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    LaunchedEffect(exo) {
        while (true) {
            delay(5_000)
            persistProgress()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            persistProgress()
            exo.release()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = exo
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Gesture layer: tap toggles controls, double-tap seeks ±10s.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { controlsVisible = !controlsVisible },
                        onDoubleTap = { offset ->
                            val delta = if (offset.x < size.width / 2) -10_000 else 10_000
                            exo.seekTo((exo.currentPosition + delta).coerceIn(0, exo.duration.coerceAtLeast(0)))
                        }
                    )
                }
        )

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xCC000000), Color.Transparent)))
                    .systemBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x66000000))
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "‹", color = Color.White, style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomStart)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD000000))))
                    .systemBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Slider(
                    value = if (duration > 0) position.toFloat() else 0f,
                    onValueChange = { exo.seekTo(it.toLong()) },
                    valueRange = 0f..(if (duration > 0) duration.toFloat() else 1f),
                    colors = SliderDefaults.colors(
                        thumbColor = BitCyan,
                        activeTrackColor = BitCyan,
                        inactiveTrackColor = Color(0x55FFFFFF)
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = formatTime(position), color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    Text(text = formatTime(duration), color = CloudMuted, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ControlChip("⏪ 10") {
                        exo.seekTo((exo.currentPosition - 10_000).coerceAtLeast(0))
                    }
                    ControlChip(if (isPlaying) "❚❚" else "▶") {
                        if (exo.isPlaying) exo.pause() else exo.play()
                    }
                    ControlChip("⏩ 10") {
                        exo.seekTo((exo.currentPosition + 10_000).coerceAtMost(exo.duration.coerceAtLeast(0)))
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(InkSurfaceVariant.copy(alpha = 0.8f))
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, color = Color.White, style = MaterialTheme.typography.labelLarge)
    }
}