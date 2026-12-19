package com.bitstream.app.ui.screens.player.motion

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Handler
import android.view.Display
import androidx.media3.common.C
import androidx.media3.common.ColorInfo
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import io.github.ivorisnoob.smoothmotion.core.FrameInterpolationPolicy
import io.github.ivorisnoob.smoothmotion.media3.FrameInterpolationControl
import io.github.ivorisnoob.smoothmotion.media3.FrameInterpolationStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

/**
 * Drives the interpolation engine and reports what it is doing.
 *
 * This replaces the library's `SmoothMotion` facade, whose governor pauses
 * interpolation on its own: a warm phone, battery saver, a handful of dropped
 * frames over ten seconds, or a screen that stays below the output rate. On a
 * phone that plays fine those trips are invisible and then sudden, and the
 * picture drops back to 24/30 fps with no warning. Here the only thing that
 * turns interpolation off is the user's own switch, a GPU that cannot run the
 * shaders, or a source that already plays at the output rate (where there is
 * nothing to draw).
 *
 * The clock, the shader program and the status types are still the library's;
 * only the decision to interpolate moves into the app.
 */
internal class MotionController(
    context: Context,
    private val player: ExoPlayer,
) {
    val control = FrameInterpolationControl()

    private val _status = MutableStateFlow<FrameInterpolationStatus>(FrameInterpolationStatus.Disabled)
    val status: StateFlow<FrameInterpolationStatus> = _status.asStateFlow()

    private val _videoAspectRatio = MutableStateFlow<Float?>(null)
    val videoAspectRatio: StateFlow<Float?> = _videoAspectRatio.asStateFlow()

    private val displayManager = context.getSystemService(DisplayManager::class.java)

    /** The user's switch. */
    var enabled: Boolean = true
        set(value) {
            field = value
            tick()
        }

    /**
     * True when the effect was installed before the player's first prepare.
     * Media3 decides that once per player, so turning the switch on afterwards
     * needs a fresh player; the status reports [FrameInterpolationStatus.NeedsRestart].
     */
    var effectInstalled: Boolean = false
        set(value) {
            field = value
            tick()
        }

    /** The stored cap; the display's own rate still wins when it is lower. */
    var maxFps: Int = 120
        set(value) {
            field = value
            tick()
        }

    private val handler = Handler(player.applicationLooper)

    private val poll = object : Runnable {
        override fun run() {
            tick()
            handler.postDelayed(this, POLL_MS)
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) = tick()
        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) = tick()
        override fun onTracksChanged(tracks: Tracks) = tick()
        override fun onVideoSizeChanged(videoSize: VideoSize) = tick()
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            _videoAspectRatio.value = null
            tick()
        }
    }

    init {
        player.addListener(playerListener)
        handler.post(poll)
    }

    fun release() {
        player.removeListener(playerListener)
        handler.removeCallbacksAndMessages(null)
        control.active = false
    }

    private fun tick() {
        updateAspectRatio()
        val speed = player.playbackParameters.speed
        val target = FrameInterpolationPolicy.targetFps(maxFps, displayMaxHz())
        val hdr = isHdrVideo()
        control.targetFps = target
        control.speed = speed
        val sourceFps = control.sourceFps
        val atTargetRate = isSourceAtTargetRate(sourceFps, speed, target)
        // The effect pipeline can wash HDR out or pump its brightness on some
        // GPUs, so HDR never enters interpolation even when the engine is
        // installed. With the switch off the effect is not installed at all.
        // A source already at the target rate has nothing to synthesize, so stop
        // the engine instead of letting it run its estimation passes for nothing.
        control.active = enabled && effectInstalled && !hdr && !atTargetRate

        val outputFps = control.outputFps
        _status.value = when {
            control.unsupported -> FrameInterpolationStatus.Unsupported
            !enabled -> FrameInterpolationStatus.Disabled
            !effectInstalled -> FrameInterpolationStatus.NeedsRestart
            hdr -> FrameInterpolationStatus.Hdr
            sourceFps <= 0f -> FrameInterpolationStatus.Measuring
            atTargetRate ->
                FrameInterpolationStatus.NotNeeded((sourceFps * speed).roundToInt())
            outputFps > 0 -> FrameInterpolationStatus.Active(
                sourceFps = (sourceFps * speed).roundToInt(),
                outputFps = outputFps,
                limit = when {
                    control.limitedByResolution -> FrameInterpolationStatus.RateLimit.RESOLUTION
                    target < maxFps -> FrameInterpolationStatus.RateLimit.SCREEN
                    else -> FrameInterpolationStatus.RateLimit.NONE
                },
                targetFps = target,
            )
            else -> FrameInterpolationStatus.Measuring
        }
    }

    private fun updateAspectRatio() {
        val size = player.videoSize
        val ratio = if (size.width > 0 && size.height > 0) {
            size.width * size.pixelWidthHeightRatio / size.height
        } else {
            player.videoFormat?.let { format ->
                if (format.width <= 0 || format.height <= 0) return@let null
                val r = format.width * format.pixelWidthHeightRatio / format.height
                // The effect pipeline applies the container's rotation.
                if (format.rotationDegrees == 90 || format.rotationDegrees == 270) 1f / r else r
            }
        }
        if (ratio != null && ratio.isFinite() && ratio > 0f && ratio != _videoAspectRatio.value) {
            _videoAspectRatio.value = ratio
        }
    }

    /**
     * An HDR transfer (PQ or HLG) has to stay out of the interpolation pipeline:
     * Media3 routes HDR through tone mapping differently per GPU and the picture
     * can wash out or pump brightness. The selected video track is authoritative
     * once the player is prepared; the fallback covers the first frames.
     */
    private fun isHdrVideo(): Boolean {
        val format = player.videoFormat
        val colorInfo = format?.colorInfo
        if (colorInfo != null && ColorInfo.isTransferHdr(colorInfo)) return true
        for (group in player.currentTracks.groups) {
            if (group.type != C.TRACK_TYPE_VIDEO) continue
            for (i in 0 until group.length) {
                if (!group.isTrackSelected(i)) continue
                val trackColor = group.getTrackFormat(i).colorInfo ?: continue
                if (ColorInfo.isTransferHdr(trackColor)) return true
            }
        }
        return false
    }

    private fun displayMaxHz(): Float {
        val display: Display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY) ?: return 60f
        val mode = display.mode
        return display.supportedModes
            .filter {
                it.physicalWidth == mode.physicalWidth &&
                    it.physicalHeight == mode.physicalHeight
            }
            .maxOfOrNull { it.refreshRate }
            ?: display.refreshRate
    }

    private companion object {
        const val POLL_MS = 500L
    }
}

internal fun isSourceAtTargetRate(sourceFps: Float, speed: Float, targetFps: Int): Boolean =
    sourceFps > 0f &&
        sourceFps * speed * FrameInterpolationPolicy.PASS_THROUGH_MARGIN >= targetFps