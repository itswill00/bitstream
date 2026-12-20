package com.bitstream.app.ui.screens.player

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.bitstream.app.engine.AppLog

/**
 * Keeps the playback process alive while the app is in the background.
 *
 * The player itself stays in the Compose tree (a `MediaSessionService` would have
 * to own it, which is a much larger change and would put the subtitle pipeline at
 * risk). This service only promotes the media notification that
 * [PlaybackNotification] already posts into a foreground notification, so Android
 * stops treating the process as a background one and leaves the decoder alone
 * when the user switches apps or turns the screen off.
 *
 * The notification is supplied by the caller because media3 owns its content; the
 * service just holds the same id so later updates keep working.
 */
class PlaybackService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getIntExtra(EXTRA_NOTIFICATION_ID, 0) ?: 0
        val notification: Notification? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(EXTRA_NOTIFICATION, Notification::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_NOTIFICATION)
        }

        if (notification == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(id, notification)
            }
        }.onFailure {
            AppLog.w(TAG, "Could not enter foreground: ${it.message}")
            stopSelf()
        }
        // Not sticky: if the process dies there is no player left to keep alive.
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        running = false
        runCatching {
            if (keepNotification) {
                // Paused playback: leave the media notification in the shade so it
                // can be tapped to resume, while dropping the foreground slot.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_DETACH)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(false)
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
        super.onDestroy()
    }

    companion object {
        private const val TAG = "PlaybackService"
        private const val EXTRA_NOTIFICATION_ID = "notification_id"
        private const val EXTRA_NOTIFICATION = "notification"

        // stopService() does not deliver an Intent to onStartCommand, so the
        // keep-on-stop decision must be a process-local flag read by onDestroy.
        @Volatile
        private var keepNotification = false

        // Notification updates arrive for every player event. Calling
        // startForeground again for each one reposts the notification and makes
        // Android shed the rapid updates, so only start or stop on transitions.
        @Volatile
        private var running = false

        fun start(context: Context, notificationId: Int, notification: Notification) {
            if (running) return
            keepNotification = false
            running = true
            val intent = Intent(context, PlaybackService::class.java).apply {
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(EXTRA_NOTIFICATION, notification)
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
                .onFailure {
                    running = false
                    AppLog.w(TAG, "Could not start: ${it.message}")
                }
        }

        fun stop(context: Context, keepNotification: Boolean = false) {
            this.keepNotification = keepNotification
            if (!running) return
            running = false
            val intent = Intent(context, PlaybackService::class.java)
            runCatching { context.stopService(intent) }
        }
    }
}
