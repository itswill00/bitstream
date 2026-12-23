package com.bitstream.app.engine

import com.lagradost.cloudstream3.app
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Intro / recap / credits timestamps for the "Skip intro" and "Skip credits"
 * buttons, fetched from TheIntroDB (https://theintrodb.org), the same keyless API
 * CloudStream uses. Best effort: anything that fails simply yields no stamps, and
 * the player falls back to its manual "Skip intro" seconds.
 */
object SkipStamps {
    enum class Kind(val prefKey: String) {
        Intro("intro"),
        Recap("recap"),
        Credits("credits"),
        Preview("preview")
    }

    data class Stamp(val kind: Kind, val startMs: Long, val endMs: Long)

    private const val HOST = "https://api.theintrodb.org"
    private const val ANI_HOST = "https://api.aniskip.com"
    private const val MAX_CACHE = 200
    private const val END_GUARD_MS = 301L
    private val cache = ConcurrentHashMap<String, List<Stamp>>()

    /** The stamp under the playhead, stopping just before its end. */
    fun activeAt(stamps: List<Stamp>, positionMs: Long): Stamp? =
        stamps.firstOrNull {
            positionMs >= it.startMs && positionMs + END_GUARD_MS < it.endMs
        }

    /** Whether the auto-skip timer may fire for [stamp] right now. */
    fun autoSkipAllowed(
        stamp: Stamp?,
        declined: Stamp?,
        enabled: Boolean,
        allowedTypes: Set<String>
    ): Boolean =
        enabled && stamp != null && stamp != declined &&
            stamp.kind.prefKey in allowedTypes

    /**
     * Skip timestamps for the current title/episode from both sources, merged and
     * sorted. [tmdbId] drives TheIntroDB; [malId] plus [episodeNumber] drives
     * AniSkip for anime. Either source may be missing and is then skipped.
     */
    suspend fun load(
        tmdbId: Int,
        isTv: Boolean,
        season: Int?,
        episode: Int?,
        malId: Int? = null,
        episodeNumber: Int? = null,
        durationMs: Long = 0L
    ): List<Stamp> = withContext(Dispatchers.IO) {
        val introId = tmdbId.takeIf { it > 0 }
        val aniMal = malId?.takeIf { it > 0 }
        val aniEp = episodeNumber?.takeIf { it > 0 }
        val canIntro = introId != null && (!isTv || (season != null && episode != null))
        val canAni = aniMal != null && aniEp != null
        if (!canIntro && !canAni) return@withContext emptyList()

        // AniSkip takes the episode length when known, so a lookup made before
        // the player reported duration must not be reused after it arrives.
        val lengthBucket = if (durationMs > 0) durationMs / 1_000L else 0L
        val key = "tmdb=$introId&tv=$isTv&s=$season&e=$episode&mal=$aniMal&an=$aniEp&len=$lengthBucket"
        cache[key]?.let { return@withContext it }

        val stamps = catchingCancellation {
            // Match CloudStream: use the first source with results instead of
            // merging two databases, which could stack different ranges for the
            // same opening/ending.
            val ani = if (canAni) aniSkip(aniMal, aniEp, durationMs) else emptyList()
            val picked = if (ani.isNotEmpty()) {
                ani
            } else if (canIntro) {
                theIntroDb(introId, isTv, season, episode, durationMs)
            } else {
                emptyList()
            }
            picked.sortedBy { it.startMs }
        }.getOrDefault(emptyList())

        // Do not cache an empty result: it may just be a transient network error,
        // and the next open should be allowed to load the stamps. Bound the
        // in-memory cache so a long session cannot keep every episode forever.
        if (stamps.isNotEmpty()) {
            if (cache.size >= MAX_CACHE && !cache.containsKey(key)) cache.clear()
            cache[key] = stamps
        }
        stamps
    }

    /** TheIntroDB (theintrodb.org), keyed by TMDB id. */
    private suspend fun theIntroDb(
        tmdbId: Int,
        isTv: Boolean,
        season: Int?,
        episode: Int?,
        durationMs: Long
    ): List<Stamp> {
        val query = if (isTv) {
            "tmdb_id=$tmdbId&season=$season&episode=$episode"
        } else {
            "tmdb_id=$tmdbId"
        }
        return catchingCancellation {
            val root = JSONObject(app.get("$HOST/v4/media?$query").text)
            fun read(key: String, kind: Kind): List<Stamp> {
                val arr = root.optJSONArray(key) ?: return emptyList()
                return (0 until arr.length()).mapNotNull { i ->
                    val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                    val start = obj.optLong("start_ms", 0L)
                    val end = if (obj.has("end_ms")) obj.optLong("end_ms") else durationMs
                    if (start < 0 || end <= start) null else Stamp(kind, start, end)
                }
            }
            buildList {
                addAll(read("intro", Kind.Intro))
                addAll(read("recap", Kind.Recap))
                addAll(read("credits", Kind.Credits))
                addAll(read("preview", Kind.Preview))
            }.sortedBy { it.startMs }
        }.getOrDefault(emptyList())
    }

    /**
     * AniSkip (api.aniskip.com), the anime community database CloudStream also
     * queries. Needs the MyAnimeList id, which extensions hand over through the
     * load response. `episodeLength` is sent only when it is known, since a zero
     * would be wrong.
     */
    private suspend fun aniSkip(malId: Int, episode: Int, durationMs: Long): List<Stamp> {
        val length = if (durationMs > 0) "&episodeLength=${durationMs / 1000L}" else ""
        val url = "$ANI_HOST/v2/skip-times/$malId/$episode" +
            "?types[]=op&types[]=ed&types[]=recap&types[]=mixed-op&types[]=mixed-ed$length"
        return catchingCancellation {
            val root = JSONObject(app.get(url).text)
            if (!root.optBoolean("found", false)) return@catchingCancellation emptyList()
            val results = root.optJSONArray("results") ?: return@catchingCancellation emptyList()
            (0 until results.length()).mapNotNull { i ->
                val obj = results.optJSONObject(i) ?: return@mapNotNull null
                val kind = when (obj.optString("skipType")) {
                    "op", "mixed-op" -> Kind.Intro
                    "ed", "mixed-ed" -> Kind.Credits
                    "recap" -> Kind.Recap
                    else -> return@mapNotNull null
                }
                val interval = obj.optJSONObject("interval") ?: return@mapNotNull null
                val start = (interval.optDouble("startTime", -1.0) * 1000.0).toLong()
                val end = (interval.optDouble("endTime", -1.0) * 1000.0).toLong()
                if (start < 0 || end <= start) null else Stamp(kind, start, end)
            }.sortedBy { it.startMs }
        }.getOrDefault(emptyList())
    }
}
