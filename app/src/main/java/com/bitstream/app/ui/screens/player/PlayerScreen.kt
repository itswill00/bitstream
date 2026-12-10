package com.bitstream.app.ui.screens.player

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.bitstream.app.data.SettingsPrefs
import com.bitstream.app.data.WatchEntry
import com.bitstream.app.data.WatchStore
import com.bitstream.app.engine.Engine
import com.bitstream.app.engine.decodeHeaders
import com.bitstream.app.engine.decodeSubtitles
import com.bitstream.app.engine.watchKey
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudFaint
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.USER_AGENT
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import kotlinx.coroutines.delay

private val SPEEDS = listOf(1.0f, 1.25f, 1.5f, 2.0f)

private fun mimeForType(type: String?): String? = when (type) {
    "M3U8" -> MimeTypes.APPLICATION_M3U8
    "DASH" -> MimeTypes.APPLICATION_MPD
    else -> null
}

private fun mimeForSubtitle(url: String): String = when {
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
    source: String?,
    type: String?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val watchKeyValue = key ?: watchKey(apiName, title)

    // Mirror CloudStream: use the app OkHttp client (+provider interceptor), real UA.
    val dataSourceFactory = remember(url) {
        val link = runCatching {
            @Suppress("DEPRECATION")
            ExtractorLink(
                source = source ?: "Bitstream",
                name = title,
                url = url,
                referer = referer ?: "",
                quality = 0,
                headers = decodeHeaders(headers),
                type = when (type) {
                    "M3U8" -> ExtractorLinkType.M3U8
                    "DASH" -> ExtractorLinkType.DASH
                    else -> ExtractorLinkType.VIDEO
                }
            )
        }.getOrNull()

        val interceptor = runCatching {
            apiName?.let { APIHolder.getApiFromNameNull(it)?.getVideoInterceptor(link!!) }
        }.getOrNull()

        val client = if (interceptor != null) {
            app.baseClient.newBuilder().addInterceptor(interceptor).build()
        } else {
            app.baseClient
        }

        val userAgent = decodeHeaders(headers).entries
            .firstOrNull { it.key.equals("User-Agent", true) }?.value ?: USER_AGENT

        val props = decodeHeaders(headers).toMutableMap()
        if (!referer.isNullOrBlank() && props.keys.none { it.equals("referer", true) }) {
            props["referer"] = referer
        }

        OkHttpDataSource.Factory(client).setUserAgent(userAgent).apply {
            if (props.isNotEmpty()) setDefaultRequestProperties(props)
        }
    }

    val mediaItem = remember(url, subtitles, type) {
        val subs = decodeSubtitles(subtitles).mapNotNull { (u, lang) ->
            runCatching {
                MediaItem.SubtitleConfiguration.Builder(Uri.parse(u))
                    .setMimeType(mimeForSubtitle(u))
                    .setLanguage(lang.takeIf { it.isNotBlank() })
                    .setLabel(lang.ifBlank { "Subtitle" })
                    .build()
            }.getOrNull()
        }
        MediaItem.Builder()
            .setUri(url)
            .apply { mimeForType(type)?.let { setMimeType(it) } }
            .setSubtitleConfigurations(subs)
            .build()
    }

    val exo = remember {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(15_000, 50_000, 2_500, 5_000)
                    .build()
            )
            .setHandleAudioBecomingNoisy(true)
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
    var buffering by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var speedIndex by remember { mutableStateOf(0) }
    var zoomed by remember { mutableStateOf(false) }
    var captionsOn by remember { mutableStateOf(true) }

    DisposableEffect(exo) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playbackError = "${error.errorCodeName}: ${error.message}"
                Engine.note("Player error: ${error.errorCodeName} ${error.message} @ $url")
            }

            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == Player.STATE_BUFFERING
            }
        }
        exo.addListener(listener)
        onDispose { exo.removeListener(listener) }
    }

    LaunchedEffect(exo) {
        if (SettingsPrefs.resume(context)) {
            val saved = WatchStore.get(context, watchKeyValue)
            if (saved != null && saved.positionMs > 5_000) exo.seekTo(saved.positionMs)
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

    LaunchedEffect(captionsOn, exo) {
        exo.trackSelectionParameters = exo.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !captionsOn)
            .build()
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
                    updatedAt = System.currentTimeMillis(),
                    source = source,
                    type = type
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
                    keepScreenOn = true
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    player = exo
                }
            },
            update = { view ->
                view.resizeMode = if (zoomed) {
                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                } else {
                    AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            modifier = Modifier.fillMaxSize()
        )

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

        if (buffering && playbackError == null) {
            CircularProgressIndicator(
                color = BitCyan,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        playbackError?.let { message ->
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Playback error",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = message,
                    color = CloudMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = url,
                    color = CloudFaint,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ErrorButton("Copy link") {
                        runCatching {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("link", url))
                        }
                    }
                    ErrorButton("Open in browser") {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    }
                }
            }
        }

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
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                SmallChip(if (SPEEDS[speedIndex] == 1.0f) "1x" else "${SPEEDS[speedIndex]}x") {
                    speedIndex = (speedIndex + 1) % SPEEDS.size
                    exo.setPlaybackSpeed(SPEEDS[speedIndex])
                }
                Spacer(Modifier.width(8.dp))
                SmallChip(if (zoomed) "⛶+" else "⛶") { zoomed = !zoomed }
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
                    ControlChip("CC", active = captionsOn) { captionsOn = !captionsOn }
                }
            }
        }
    }
}

@Composable
private fun ErrorButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(InkSurfaceVariant)
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(label, color = Color.White, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun SmallChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x66000000))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, color = Color.White, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun ControlChip(label: String, active: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) BitCyan.copy(alpha = 0.25f) else InkSurfaceVariant.copy(alpha = 0.8f))
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) BitCyan else Color.White,
            style = MaterialTheme.typography.labelLarge
        )
    }
}