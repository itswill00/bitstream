package com.bitstream.app.engine

import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadNotificationHelper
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
    OfflineStore.DOWNLOAD_NOTIFICATION_ID,
    DEFAULT_FOREGROUND_NOTIFICATION_UPDATE_INTERVAL,
    "bitstream_downloads",
    R.string.download_channel_name,
    R.string.download_channel_desc
) {
    private var notificationHelper: DownloadNotificationHelper? = null

    override fun onCreate() {
        super.onCreate()
        // The helper needs a fully attached context, so it is created here
        // (after attachBaseContext) and not as a field initializer.
        notificationHelper = DownloadNotificationHelper(this, "bitstream_downloads")
    }

    override fun getDownloadManager(): DownloadManager = OfflineStore.manager(this)

    override fun getScheduler(): Scheduler = PlatformScheduler(this, 0)

    override fun getForegroundNotification(
        downloads: MutableList<Download>,
        notMetRequirements: Int
    ): Notification {
        val pending = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return notificationHelper!!.buildProgressNotification(
            this,
            R.drawable.ic_notification,
            pending,
            getString(R.string.download_channel_name),
            downloads,
            notMetRequirements
        )
    }
}
