package com.bitstream.app.engine

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.PlatformScheduler
import androidx.media3.exoplayer.scheduler.Scheduler
import com.bitstream.app.MainActivity
import com.bitstream.app.R

/**
 * media3's foreground download service. It is started on-demand by [OfflineStore]
 * actions; while a download runs it posts the progress notification that keeps
 * the process alive, then stops itself.
 */
@OptIn(UnstableApi::class)
class OfflineDownloadService : DownloadService(
    FOREGROUND_NOTIFICATION_ID_NONE,
    DEFAULT_FOREGROUND_NOTIFICATION_UPDATE_INTERVAL,
    "bitstream_downloads",
    0,
    0
) {
    override fun getDownloadManager(): DownloadManager = OfflineStore.manager(this)

    override fun getScheduler(): Scheduler = PlatformScheduler(this, 0)

    override fun getForegroundNotification(
        downloads: MutableList<Download>,
        notMetRequirements: Int
    ): Notification {
        val active = downloads.count { it.state == Download.STATE_DOWNLOADING }
        val content = when {
            downloads.isEmpty() -> "Preparing download"
            active > 0 -> "Downloading $active item${if (active == 1) "" else "s"}"
            else -> "Downloads queued"
        }
        val pending = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, "bitstream_downloads")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Bitstream downloads")
            .setContentText(content)
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
    }
}
