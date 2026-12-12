package com.bitstream.app.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bitstream.app.MainActivity
import com.bitstream.app.data.WatchlistEntry
import com.bitstream.app.data.WatchlistStore
import com.lagradost.cloudstream3.app
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Checks the watchlist for episodes that aired since the last check and posts a
 * notification for each, so a series you follow shows up on your phone without
 * opening the app.
 *
 * Backed by TMDB's `next_episode_to_air`, which TMDB only fills in for series
 * that are currently airing. The "already notified" position is kept per entry,
 * so a series that airs weekly pings once per episode, not repeatedly.
 */
object EpisodeNotifier {
    private const val TAG = "EpisodeNotifier"
    const val CHANNEL_ID = "bitstream_episodes"
    private const val PREFS = "bitstream_episode_notify"
    private const val KEY_POS = "last_notified"

    /** TvType names that represent continuing series (not movies / one-offs). */
    private val SERIES_TYPES = setOf(
        "TvSeries", "Anime", "AsianDrama", "Cartoon", "OVA", "Documentary"
    )

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Last notified "S{season}E{episode}" for a watchlist key, or null. */
    fun lastNotified(ctx: Context, key: String): String? =
        prefs(ctx).getString(KEY_POS + ":$key", null)

    private fun markNotified(ctx: Context, key: String, position: String) {
        prefs(ctx).edit().putString(KEY_POS + ":$key", position).apply()
    }

    fun createChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm?.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "New episodes",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Notifies when a series in your list airs a new episode" }
        )
    }

    /**
     * Scans the watchlist and posts notifications for episodes that aired since
     * the last check. Returns how many notifications were posted (best effort).
     */
    suspend fun check(context: Context): Int = withContext(Dispatchers.IO) {
        createChannel(context)
        var posted = 0
        WatchlistStore.all(context)
            .filter { isSeries(it) }
            .forEach { entry ->
                val aired = runCatching { nextEpisode(context, entry) }.getOrNull() ?: return@forEach
                if (aired.season > 0 && aired.episode > 0) {
                    val position = "S${aired.season}E${aired.episode}"
                    if (position != lastNotified(context, entry.key)) {
                        if (postNotification(context, entry, aired)) {
                            markNotified(context, entry.key, position)
                            posted++
                        }
                    }
                }
            }
        posted
    }

    private fun isSeries(entry: WatchlistEntry): Boolean =
        entry.type?.let { it in SERIES_TYPES } ?: false

    private data class Aired(val season: Int, val episode: Int)

    /** TMDB's next-to-air position for a watchlist entry, resolved by title. */
    private suspend fun nextEpisode(context: Context, entry: WatchlistEntry): Aired {
        val id = TmdbMeta.tmdbId(entry.title, null, isTv = true) ?: return Aired(0, 0)
        val body = app.get(
            "https://api.themoviedb.org/3/tv/$id",
            params = mapOf("api_key" to TmdbMeta.API_KEY, "language" to "en-US")
        ).text
        val next = JSONObject(body).optJSONObject("next_episode_to_air") ?: return Aired(0, 0)
        val airDate = next.optString("air_date")
        // Only alert for episodes that have actually aired; TMDB pre-fills the next
        // scheduled episode weeks ahead, and announcing it early is wrong.
        if (airDate.isBlank()) return Aired(0, 0)
        val aired = runCatching { java.time.LocalDate.parse(airDate) }.getOrNull()
            ?: return Aired(0, 0)
        if (aired.isAfter(java.time.LocalDate.now())) return Aired(0, 0)
        return Aired(
            season = next.optInt("season_number", 0),
            episode = next.optInt("episode_number", 0)
        )
    }

    private fun postNotification(
        context: Context,
        entry: WatchlistEntry,
        aired: Aired
    ): Boolean = runCatching {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            entry.key.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification: Notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(com.bitstream.app.R.drawable.ic_notification)
            .setContentTitle(entry.title)
            .setContentText("New episode S${aired.season}E${aired.episode} is available")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(entry.key.hashCode(), notification)
        true
    }.getOrDefault(false)

    /** Clears stored positions so a re-run can notify again (used by tests/debug). */
    fun reset(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
