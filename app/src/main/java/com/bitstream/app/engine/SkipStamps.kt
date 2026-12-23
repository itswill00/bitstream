package com.bitstream.app.engine

import com.lagradost.cloudstream3.app
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Intro / recap / credits timestamps for the "Skip intro" and "Skip credits"
 * buttons, fetched from the same keyless sources CloudStream uses: AniSkip,
 * TheIntroDB and IntroDb. Best effort: anything that fails yields no stamps.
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
    private const val INTRODB_HOST = "https://api.introdb.app"
    private const val MAX_CACHE = 200
    private const val END_GUARD_MS = 301L
    private val cache = ConcurrentHashMap<String, List<Stamp>>()

    fun clearCache() {
        cache.clear()
    }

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
     * Skip timestamps for the current title/episode. Sources are tried in
     * CloudStream order and the first non-empty result wins: AniSkip for anime
     * (via [malId] and [episodeNumber]), TheIntroDB via [tmdbId], then IntroDb
     * via [resolveImdbId] when the earlier sources had nothing.
     */
    suspend fun load(
        tmdbId: Int,
        isTv: Boolean,
        season: Int?,
        episode: Int?,
        malId: Int? = null,
        episodeNumber: Int? = null,
        durationMs: Long = 0L,
        resolveImdbId: (suspend () -> String?)? = null
    ): List<Stamp> = withContext(Dispatchers.IO) {
        val introId = tmdbId.takeIf { it > 0 }
        val aniMal = malId?.takeIf { it > 0 }
        val aniEp = episodeNumber?.takeIf { it > 0 }
        val canIntro = introId != null && (!isTv || (season != null && episode != null))
        val canAni = aniMal != null && aniEp != null
        val canIntroDb = isTv && season != null && episode != null &&
            resolveImdbId != null
        if (!canIntro && !canAni && !canIntroDb) return@withContext emptyList()

        // AniSkip takes the episode length when known, so a lookup made before
        // the player reported duration must not be reused after it arrives.
        val lengthBucket = if (durationMs > 0) durationMs / 1_000L else 0L
        val key = "tmdb=$introId&tv=$isTv&s=$season&e=$episode&mal=$aniMal&an=$aniEp&len=$lengthBucket"
        cache[key]?.let { return@withContext it }

        val stamps = catchingCancellation {
            val ani = if (canAni) aniSkip(aniMal, aniEp, durationMs) else emptyList()
            val intro = if (ani.isEmpty() && canIntro) {
                theIntroDb(introId, isTv, season, episode, durationMs)
            } else {
                emptyList()
            }
            val fallback = if (ani.isEmpty() && intro.isEmpty() && canIntroDb) {
                val imdb = catchingCancellation { resolveImdbId() }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                if (imdb != null) {
                    introDb(imdb, season, episode, durationMs)
                } else {
                    emptyList()
                }
            } else {
                emptyList()
            }
            (ani.ifEmpty { intro }).ifEmpty { fallback }.sortedBy { it.startMs }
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

    /** IntroDb (introdb.app), a keyless IMDB-keyed fallback CloudStream uses. */
    private suspend fun introDb(
        imdbId: String,
        season: Int,
        episode: Int,
        durationMs: Long
    ): List<Stamp> = catchingCancellation {
        val url = "$INTRODB_HOST/segments?imdb_id=$imdbId&season=$season&episode=$episode"
        val root = JSONObject(app.get(url).text)
        listOfNotNull(
            parseIntroDbSegment(root.optJSONObject("intro"), Kind.Intro, durationMs),
            parseIntroDbSegment(root.optJSONObject("recap"), Kind.Recap, durationMs),
            parseIntroDbSegment(root.optJSONObject("outro"), Kind.Credits, durationMs)
        ).sortedBy { it.startMs }
    }.getOrDefault(emptyList())

    internal fun parseIntroDbSegment(
        obj: JSONObject?,
        kind: Kind,
        durationMs: Long
    ): Stamp? {
        if (obj == null) return null
        val start = when {
            obj.has("start_ms") -> obj.optLong("start_ms")
            obj.has("start_sec") -> obj.optDouble("start_sec", Double.NaN)
                .takeUnless { it.isNaN() }?.times(1000.0)?.toLong() ?: -1L
            else -> -1L
        }
        val end = when {
            obj.has("end_ms") -> obj.optLong("end_ms")
            obj.has("end_sec") -> obj.optDouble("end_sec", Double.NaN)
                .takeUnless { it.isNaN() }?.times(1000.0)?.toLong() ?: durationMs
            else -> durationMs
        }
        if (start < 0 || end <= start) return null
        return Stamp(kind, start, end)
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
