package com.bitstream.app.ui.screens.player

import android.media.MediaMetadata
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.session.MediaSession
import android.media.session.PlaybackState
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerNotificationManager
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.bitstream.app.MainActivity
import com.bitstream.app.R

private const val CHANNEL_ID = "bitstream_playback"
private const val NOTIFICATION_ID = 0x8B17

/**
 * Posts a media-style playback notification and keeps a platform [MediaSession]
 * in sync, so the lock screen and Bluetooth buttons drive the ExoPlayer that
 * lives in the Compose tree.
 *
 * [PlayerNotificationManager] is deprecated upstream in favour of a
 * `MediaSessionService`; moving playback into a service is a much larger change
 * than the player needs today, so the notification stays self-contained here.
 */
@OptIn(UnstableApi::class)
class PlaybackNotification(
    private val context: Context,
    private val player: Player,
    /** Artwork for the lock screen and the shade, or null for none. */
    posterUrl: String?,
    private val title: () -> CharSequence
) {
    @Volatile
    private var released = false

    private var art: Bitmap? = null
    private var published = ""

    private val session = MediaSession(context, CHANNEL_ID).apply {
        setCallback(object : MediaSession.Callback() {
            override fun onPlay() = player.play()
            override fun onPause() = player.pause()
            override fun onStop() = player.pause()
            override fun onSeekTo(pos: Long) = player.seekTo(pos)
        })
        isActive = true
    }

    private val manager = PlayerNotificationManager.Builder(context, NOTIFICATION_ID, CHANNEL_ID)
        .setChannelNameResourceId(R.string.app_name)
        .setMediaDescriptionAdapter(object : PlayerNotificationManager.MediaDescriptionAdapter {
            override fun getCurrentContentTitle(player: Player): CharSequence = title()
            override fun createCurrentContentIntent(player: Player): PendingIntent? = contentIntent()
            override fun getCurrentContentText(player: Player): CharSequence? = null
            override fun getCurrentLargeIcon(
                player: Player,
                callback: PlayerNotificationManager.BitmapCallback
            ): Bitmap? = art
        })
        .setNotificationListener(object : PlayerNotificationManager.NotificationListener {
            override fun onNotificationPosted(
                notificationId: Int,
                notification: Notification,
                ongoing: Boolean
            ) {
                // Promote the media notification to a foreground one so the process
                // survives the app going to the background. Only while playback is
                // ongoing: a paused player must not hold a foreground slot.
                if (ongoing) {
                    PlaybackService.start(context, notificationId, notification)
                } else {
                    // Keep the paused notification visible; removing it made the
                    // lock-screen/notification controls vanish the moment playback
                    // paused, so the user could not resume from the shade.
                    PlaybackService.stop(context, keepNotification = true)
                }
            }

            override fun onNotificationCancelled(notificationId: Int, dismissedByUser: Boolean) {
                PlaybackService.stop(context)
                // release() delivers this callback too, with dismissedByUser false.
                // Pausing there hit the player while the screen was being torn down;
                // the released flag also covers a callback arriving after release.
                if (!released && dismissedByUser) player.pause()
            }
        })
        .build()

    init {
        manager.setMediaSessionToken(session.sessionToken)
        // The player holds a single item, so there is no playlist to seek through.
        manager.setUseRewindAction(false)
        manager.setUseFastForwardAction(false)
        manager.setUseNextAction(false)
        manager.setUsePreviousAction(false)
        manager.setPlayer(player)
        if (!posterUrl.isNullOrBlank()) loadArt(posterUrl)
    }

    private fun loadArt(url: String) {
        SingletonImageLoader.get(context).enqueue(
            ImageRequest.Builder(context)
                .data(url)
                .size(512)
                // The notification cannot draw a hardware bitmap.
                .allowHardware(false)
                .target(onSuccess = { image ->
                    if (!released) {
                        art = image.toBitmap()
                        publishMetadata()
                        manager.invalidate()
                    }
                })
                .build()
        )
    }

    /** Title, length and artwork; the length gives the lock screen its seek bar. */
    private fun publishMetadata() {
        val name = title().toString()
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: -1L
        val key = "$name|$duration|${art != null}"
        if (key == published) return
        published = key
        val metadata = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, name)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, duration)
        art?.let { metadata.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, it) }
        session.setMetadata(metadata.build())
    }

    /** Mirror live playback into the session so the lock screen shows it. */
    fun sync(playing: Boolean, positionMs: Long) {
        publishMetadata()
        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SEEK_TO or
                        PlaybackState.ACTION_STOP
                )
                .setState(
                    if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                    positionMs,
                    1f
                )
                .build()
        )
    }

    fun release() {
        released = true
        session.setCallback(null)
        manager.setPlayer(null)
        PlaybackService.stop(context)
        // The manager normally cancels its notification on setPlayer(null); cancel
        // explicitly too so a paused notification never outlives the player screen.
        runCatching {
            androidx.core.app.NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
        session.release()
    }

    private fun contentIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
}
