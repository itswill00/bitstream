package com.bitstream.app.engine

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.bitstream.app.data.SettingsPrefs

/**
 * Periodic worker that checks the watchlist for newly aired episodes and posts a
 * notification. Runs on a schedule (not while the app is open) so a new episode
 * of something you follow surfaces on its own.
 */
class EpisodeCheckWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!SettingsPrefs.episodeNotifications(applicationContext)) return Result.success()
        val posted = EpisodeNotifier.check(applicationContext)
        AppLog.i("EpisodeNotifier", "checked watchlist, $posted notifications")
        return Result.success()
    }
}
