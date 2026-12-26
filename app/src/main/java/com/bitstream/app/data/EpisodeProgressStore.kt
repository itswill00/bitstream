package com.bitstream.app.data

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import org.json.JSONObject

/** Playback progress for a single episode, used to mark episodes on the detail page. */
data class EpisodeProgress(
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long = 0L
) {
    val fraction: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    /** Almost at the end: treat as watched. Matches [WatchEntry.isFinished]. */
    val isFinished: Boolean get() = durationMs > 0 && fraction >= WatchEntry.WATCHED_FRACTION
}

/**
 * Per-episode progress, so the detail page can show a progress bar on an episode
 * you are partway through and a tick on one you finished.
 *
 * The series-level [WatchStore] only remembers the latest episode; this store
 * keys each episode separately. The key pairs the series watch key with the
 * episode's resolve-data string, which is stable between the detail page and the
 * player, so no season/episode numbering has to line up.
 */
object EpisodeProgressStore {
    private const val PREFS = "bitstream_episode_progress"
    private const val KEY = "entries"
    // Long-running series pass a thousand episodes on their own.
    private const val MAX = 2000
    private const val FIELD = "\u0002"

    private val revisionState = mutableIntStateOf(0)
    private val lock = Any()

    /** Read this in Compose to recompose when progress changes. */
    val revision: Int get() = revisionState.intValue

    fun key(seriesKey: String, data: String?): String =
        seriesKey + FIELD + data.orEmpty()

    /** Progress for one episode of a series, or null when it has none. */
    fun get(ctx: Context, seriesKey: String, data: String?): EpisodeProgress? =
        forSeries(ctx, seriesKey)[data.orEmpty()]

    /** Progress for every stored episode of one series, keyed by its resolve data. */
    fun forSeries(ctx: Context, seriesKey: String): Map<String, EpisodeProgress> {
        val prefix = seriesKey + FIELD
        return all(ctx)
            .filterKeys { it.startsWith(prefix) }
            .mapKeys { it.key.removePrefix(prefix) }
    }

    fun save(
        ctx: Context,
        key: String,
        positionMs: Long,
        durationMs: Long,
        updatedAt: Long = System.currentTimeMillis()
    ) {
        if (durationMs <= 0L || positionMs <= 0L) return
        runCatching {
            synchronized(lock) {
                val map = all(ctx).toMutableMap()
                val existing = map[key]
                if (existing != null && existing.updatedAt > updatedAt) return
                map.remove(key) // re-insert so the newest stays last for trimming
                map[key] = EpisodeProgress(positionMs, durationMs, updatedAt)
                persist(ctx, trim(map))
            }
        }
    }

    fun clear(ctx: Context) {
        synchronized(lock) {
            prefs(ctx).edit().remove(KEY).apply()
            revisionState.intValue++
        }
    }

    /** Marks an episode as watched by storing a finished 1:1 progress. */
    fun markWatched(ctx: Context, key: String) {
        save(ctx, key, positionMs = 1L, durationMs = 1L)
    }

    /**
     * Marks every given episode watched in one write. Used by "mark watched up to
     * this episode" so a whole season is not persisted one entry at a time.
     */
    fun markWatchedRange(ctx: Context, keys: List<String>) {
        if (keys.isEmpty()) return
        runCatching {
            synchronized(lock) {
                val map = all(ctx).toMutableMap()
                val now = System.currentTimeMillis()
                keys.forEach {
                    map.remove(it) // re-insert so the newest stays last for trimming
                    map[it] = EpisodeProgress(positionMs = 1L, durationMs = 1L, updatedAt = now)
                }
                persist(ctx, trim(map))
            }
        }
    }

    /** Drops the stored progress of every given episode in one write. */
    fun clearRange(ctx: Context, keys: List<String>) {
        if (keys.isEmpty()) return
        runCatching {
            synchronized(lock) {
                val map = all(ctx).toMutableMap()
                var changed = false
                keys.forEach { if (map.remove(it) != null) changed = true }
                if (changed) persist(ctx, map)
            }
        }
    }

    /** Drops an episode's stored progress, so it shows as unwatched again. */
    fun clearEpisode(ctx: Context, key: String) {
        runCatching {
            synchronized(lock) {
                val map = all(ctx).toMutableMap()
                if (map.remove(key) != null) persist(ctx, map)
            }
        }
    }

    private fun trim(map: Map<String, EpisodeProgress>): Map<String, EpisodeProgress> =
        if (map.size > MAX) {
            map.entries.drop(map.size - MAX).associate { it.key to it.value }
        } else {
            map
        }

    private fun all(ctx: Context): Map<String, EpisodeProgress> {
        val raw = prefs(ctx).getString(KEY, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                for (key in obj.keys()) {
                    val entry = obj.optJSONObject(key) ?: continue
                    put(
                        key,
                        EpisodeProgress(
                            entry.optLong("p"),
                            entry.optLong("d"),
                            entry.optLong("u")
                        )
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun persist(ctx: Context, map: Map<String, EpisodeProgress>) {
        val obj = JSONObject()
        map.forEach { (k, v) ->
            obj.put(
                k,
                JSONObject().put("p", v.positionMs).put("d", v.durationMs).put("u", v.updatedAt)
            )
        }
        prefs(ctx).edit().putString(KEY, obj.toString()).apply()
        revisionState.intValue++
    }

    private fun prefs(ctx: Context) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
