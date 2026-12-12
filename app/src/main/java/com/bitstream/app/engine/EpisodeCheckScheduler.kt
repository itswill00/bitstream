package com.bitstream.app.engine

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.bitstream.app.data.SettingsPrefs
import java.util.concurrent.TimeUnit

/**
 * Schedules the periodic new-episode check. WorkManager keeps the schedule across
 * app restarts and device reboots, so it is set up once at launch.
 */
object EpisodeCheckScheduler {
    private const val NAME = "episode_check"
    private const val INTERVAL_HOURS = 12L

    fun schedule(context: Context) {
        if (!SettingsPrefs.episodeNotifications(context)) return
        val request = PeriodicWorkRequestBuilder<EpisodeCheckWorker>(
            INTERVAL_HOURS, TimeUnit.HOURS
        ).build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(NAME)
    }
}
