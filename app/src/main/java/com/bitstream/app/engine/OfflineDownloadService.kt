package com.bitstream.app.engine

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.NotificationUtil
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

    override fun getDownloadManager(): DownloadManager = OfflineStore.manager(this).also {
        watchCompletions(applicationContext, it)
    }

    override fun getScheduler(): Scheduler = PlatformScheduler(this, 0)

    override fun getForegroundNotification(
        downloads: MutableList<Download>,
        notMetRequirements: Int
    ): Notification {
        val current = downloads.firstOrNull { it.state == Download.STATE_DOWNLOADING }
        return notificationHelper!!.buildProgressNotification(
            this,
            R.drawable.ic_notification,
            openDownloads(this),
            current?.let { OfflineStore.notificationTitle(this, it) }
                ?: getString(R.string.download_channel_name),
            downloads,
            notMetRequirements
        )
    }
}

private var watching = false

/** Posts a notification when a download finishes or fails, once per process. */
@OptIn(UnstableApi::class)
private fun watchCompletions(context: Context, manager: DownloadManager) {
    if (watching) return
    watching = true
    val helper = DownloadNotificationHelper(context, "bitstream_downloads")
    manager.addListener(object : DownloadManager.Listener {
        override fun onDownloadChanged(
            downloadManager: DownloadManager,
            download: Download,
            finalException: Exception?
        ) {
            val name = OfflineStore.notificationTitle(context, download)
                ?: context.getString(R.string.download_channel_name)
            val notification = when (download.state) {
                Download.STATE_COMPLETED -> helper.buildDownloadCompletedNotification(
                    context, R.drawable.ic_notification, openDownloads(context), name
                )
                Download.STATE_FAILED -> helper.buildDownloadFailedNotification(
                    context, R.drawable.ic_notification, openDownloads(context), name
                )
                else -> return
            }
            NotificationUtil.setNotification(context, download.request.id.hashCode(), notification)
        }
    })
}

private fun openDownloads(context: Context): PendingIntent = PendingIntent.getActivity(
    context,
    0,
    Intent(Intent.ACTION_VIEW, Uri.parse("bitstream://downloads"), context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
)
