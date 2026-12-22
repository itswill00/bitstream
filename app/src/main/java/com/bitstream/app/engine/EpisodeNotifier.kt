package com.bitstream.app.engine

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.bitstream.app.MainActivity
import com.bitstream.app.data.AppLanguage
import com.bitstream.app.data.WatchlistEntry
import com.bitstream.app.data.WatchlistStore
import com.bitstream.app.ui.i18n.stringsFor
import com.lagradost.cloudstream3.app
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Checks the watchlist for episodes that aired since the last check and posts a
 * notification for each, so a series you follow shows up on your phone without
 * opening the app.
 *
 * Backed by TMDB's `last_episode_to_air`, which TMDB only fills in for series
 * that are currently airing. The "already notified" position is kept per entry,
 * so a series that airs weekly pings once per episode, not repeatedly.
 */
object EpisodeNotifier {
    private const val TAG = "EpisodeNotifier"
    const val CHANNEL_ID = "bitstream_episodes"
    private const val PREFS = "bitstream_episode_notify"
    private const val KEY_POS = "last_notified"

    /** TMDB air dates are zero-padded ISO, so a strict pattern makes string compare safe. */
    private val AIR_DATE = Regex("""\d{4}-\d{2}-\d{2}""")

    /** Stored "S{season}E{episode}" position. */
    private val POSITION = Regex("""S(\d+)E(\d+)""")


    /** At most this many alerts for one series in a single run. */
    private const val MAX_PER_RUN = 3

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

    /** Drops remembered positions for watchlist keys that are no longer followed. */
    private fun pruneOrphans(context: Context, liveKeys: Set<String>) {
        runCatching {
            val store = prefs(context)
            val prefix = "$KEY_POS:"
            val stale = store.all.keys
                .filter { it.startsWith(prefix) }
                .map { it.removePrefix(prefix) }
                .filterNot { it in liveKeys }
            if (stale.isNotEmpty()) {
                store.edit().apply { stale.forEach { remove("$prefix$it") } }.apply()
            }
        }
    }

    fun createChannel(context: Context) {
        // NotificationChannel only exists on Android 8.0+, and this runs in a
        // background worker on every device, so the API call must be guarded.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val s = stringsFor(AppLanguage.current(context))
        val nm = context.getSystemService(NotificationManager::class.java)
        nm?.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                s.extra2.notifEpisodeChannel,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = s.extra2.notifEpisodeChannelDesc }
        )
    }

    /**
     * Scans the watchlist and posts notifications for episodes that aired since
     * the last check. Returns how many notifications were posted (best effort).
     */
    suspend fun check(context: Context): Int = withContext(Dispatchers.IO) {
        createChannel(context)
        val watchlist = WatchlistStore.all(context)
        // Forget the remembered position of titles no longer followed, otherwise the
        // prefs blob grows for every title ever followed.
        pruneOrphans(context, watchlist.map { it.key }.toSet())
        var posted = 0
        watchlist
            .filter { isSeries(it) }
            .forEach { entry ->
                val aired = catchingCancellation { airedSince(context, entry) }
                    .getOrNull()
                    .orEmpty()
                if (aired.isEmpty()) return@forEach
                // Post oldest-first and stop at the first failure. Mark only the
                // last episode actually posted, so a failed alert is retried next
                // run and an earlier episode is never skipped by takeLast().
                var lastPosted: Aired? = null
                for (episode in aired.take(MAX_PER_RUN)) {
                    if (!postNotification(context, entry, episode)) break
                    lastPosted = episode
                    posted++
                }
                if (lastPosted != null) {
                    markNotified(context, entry.key, position(lastPosted))
                }
            }
        posted
    }

    private fun isSeries(entry: WatchlistEntry): Boolean =
        entry.type?.let { it in SERIES_TYPES } ?: false

    private data class Aired(val season: Int, val episode: Int)

    private fun position(aired: Aired): String = "S${aired.season}E${aired.episode}"

    private fun parsePosition(raw: String?): Aired? {
        val match = POSITION.matchEntire(raw ?: return null) ?: return null
        val season = match.groupValues[1].toIntOrNull() ?: return null
        val episode = match.groupValues[2].toIntOrNull() ?: return null
        return Aired(season, episode)
    }

    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    /**
     * Episodes that aired on or before today and come after the last one the user
     * was told about. A missed week yields every episode since, so a two-week
     * absence is not collapsed to the newest alone. TMDB's `next_episode_to_air`
     * is by definition not aired yet, so `last_episode_to_air` is the anchor.
     */
    private suspend fun airedSince(context: Context, entry: WatchlistEntry): List<Aired> {
        val id = TmdbMeta.tmdbId(entry.title, entry.year, isTv = true) ?: return emptyList()
        val root = catchingCancellation {
            TmdbMeta.getJson("tv/$id", mapOf("language" to "en-US"))
        }.getOrNull() ?: return emptyList()
        val last = root.optJSONObject("last_episode_to_air") ?: return emptyList()
        val season = last.optInt("season_number", 0)
        val episode = last.optInt("episode_number", 0)
        if (season <= 0 || episode <= 0) return emptyList()
        // ISO dates compare correctly as plain strings, which avoids java.time
        // (absent below Android 8.0; minSdk is 23).
        val airDate = last.optString("air_date")
        if (!AIR_DATE.matches(airDate) || airDate > today()) return emptyList()

        val from = parsePosition(lastNotified(context, entry.key))
        if (from == null) {
            // First sighting of a followed series: remember the newest aired
            // episode without alerting for back catalogue the user never followed.
            markNotified(context, entry.key, position(Aired(season, episode)))
            return emptyList()
        }
        run {
            if (season < from.season || (season == from.season && episode <= from.episode)) {
                return emptyList()
            }
            // Same season: list every episode between the last notified one and the
            // newest. A season jump just reports the newest, which is what is known.
            if (season == from.season) {
                val episodes = catchingCancellation {
                    TmdbMeta.getJson(
                        "tv/$id/season/$season",
                        mapOf("language" to "en-US")
                    ).optJSONArray("episodes")
                }.getOrNull()
                val out = mutableListOf<Aired>()
                for (i in 0 until (episodes?.length() ?: 0)) {
                    val e = episodes!!.optJSONObject(i) ?: continue
                    val number = e.optInt("episode_number", 0)
                    val date = e.optString("air_date")
                    if (number > from.episode && number <= episode &&
                        AIR_DATE.matches(date) && date <= today()
                    ) {
                        out.add(Aired(season, number))
                    }
                }
                if (out.isNotEmpty()) return out
            }
        }
        return listOf(Aired(season, episode))
    }

    private suspend fun postNotification(
        context: Context,
        entry: WatchlistEntry,
        aired: Aired
    ): Boolean = catchingCancellation {
        val manager = NotificationManagerCompat.from(context)
        // A missing runtime permission (Android 13+) or a disabled channel would
        // silently drop the notification, yet the caller would still mark the
        // episode as notified. Returning false keeps it eligible for the next run.
        val channelBlocked = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            context.getSystemService(NotificationManager::class.java)
                ?.getNotificationChannel(CHANNEL_ID)
                ?.importance == NotificationManager.IMPORTANCE_NONE
        val allowed = manager.areNotificationsEnabled() && !channelBlocked &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED)
        if (!allowed) return@catchingCancellation false
        // Tapping the alert now opens the series itself instead of the bare app,
        // so the user lands on the episode list they just got told about.
        val deepLink = if (!entry.apiName.isNullOrBlank() && entry.url.isNotBlank()) {
            Uri.Builder().scheme("bitstream").authority("detail")
                .appendQueryParameter("api", entry.apiName)
                .appendQueryParameter("url", entry.url)
                .build()
        } else {
            null
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (deepLink != null) data = deepLink
        }
        val pending = PendingIntent.getActivity(
            context,
            episodeNotificationId(entry.key, aired.season, aired.episode),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = stringsFor(AppLanguage.current(context))
            .extra2.notifNewEpisode(aired.season, aired.episode)
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(com.bitstream.app.R.drawable.ic_notification)
            .setContentTitle(entry.title)
            .setContentText(text)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        // Best effort: a missing or unreachable poster still posts a text alert.
        loadPoster(entry.posterUrl)?.let { builder.setLargeIcon(it) }
        manager.notify(episodeNotificationId(entry.key, aired.season, aired.episode), builder.build())
        true
    }.getOrDefault(false)

    /**
     * A stable notification id for a watchlist key, kept out of the ranges used
     * by the playback (0x8B17) and download (0x1E9E) notifications so an episode
     * alert can never replace them.
     */
    private fun episodeNotificationId(key: String, season: Int, episode: Int): Int =
        0x2000_0000 + ("$key|$season|$episode".hashCode() and 0x0FFF_FFFF)

    /** Downloads a small bitmap for the notification; null on any failure. */
    private suspend fun loadPoster(url: String?): Bitmap? {
        if (url.isNullOrBlank()) return null
        return catchingCancellation {
            // Use the shared client so DoH/proxy settings apply, and bound the
            // payload before decoding so a huge image cannot exhaust memory.
            val bytes = SubtitleFiles.readLimited(
                app.get(url).okhttpResponse.body,
                maxBytes = 2 * 1024 * 1024
            ) ?: return@catchingCancellation null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val largest = maxOf(bounds.outWidth, bounds.outHeight)
            val sample = if (largest > 256) largest / 256 else 1
            BitmapFactory.decodeByteArray(
                bytes,
                0,
                bytes.size,
                BitmapFactory.Options().apply { inSampleSize = maxOf(1, sample) }
            )
        }.getOrNull()
    }

    /** Clears stored positions so a re-run can notify again (used by tests/debug). */
    fun reset(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
