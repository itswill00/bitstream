package com.bitstream.app.engine

import com.lagradost.cloudstream3.Actor
import com.lagradost.cloudstream3.ActorData
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.metaproviders.TmdbProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Small TMDB client that fills in what providers often omit: per-episode stills
 * and the cast list. This mirrors how CloudStream enriches a `LoadResponse` with
 * its bundled TMDB meta provider, without pulling in the whole meta-provider
 * machinery.
 *
 * The API key is the public TMDB v3 key already shipped inside the vendored
 * `library` module (CloudStream, GPL-3.0).
 */
object TmdbMeta {
    private const val HOST = "https://api.themoviedb.org/3"
    // Single source of truth: the key already shipped in the vendored library.
    const val API_KEY = TmdbProvider.API_KEY
    private const val STILL_BASE = "https://image.tmdb.org/t/p/w300"
    private const val PROFILE_BASE = "https://image.tmdb.org/t/p/w185"
    private const val POSTER_BASE = "https://image.tmdb.org/t/p/w342"
    private const val MAX_CAST = 20
    private const val MAX_CACHE = 300

    data class Enrichment(
        /** (season, episode) -> still image URL. */
        val stills: Map<Pair<Int, Int>, String> = emptyMap(),
        val actors: List<ActorData> = emptyList(),
        /** Provider-omitted synopsis, filled from TMDB. */
        val overview: String? = null,
        val genres: List<String> = emptyList(),
        /** Titles TMDB considers related, used when the provider sends none. */
        val suggestions: List<Suggestion> = emptyList()
    )

    /** A related title from TMDB. There is no TMDB provider in the app, so tapping
     * one runs a search for its name rather than opening a provider page. */
    data class Suggestion(
        val name: String,
        val posterUrl: String?,
        val rating: Double?,
        val year: Int?
    )

    private data class Details(
        val cast: List<ActorData>,
        val overview: String?,
        val genres: List<String>,
        val suggestions: List<Suggestion>
    )

    private val cache = ConcurrentHashMap<String, Enrichment>()
    private val imdbCache = ConcurrentHashMap<String, String>()
    private val idCache = ConcurrentHashMap<String, Int>()

    /** Clears a cache once it fills up, so a long session cannot grow it forever. */
    private fun <K, V> ConcurrentHashMap<K, V>.boundedPut(key: K, value: V) {
        if (size >= MAX_CACHE && !containsKey(key)) clear()
        put(key, value)
    }

    /**
     * Resolves [title] on TMDB and returns the episode stills, cast, synopsis,
     * genres and related titles. Safe to call on every detail open: results are
     * cached and all failures are swallowed.
     */
    suspend fun enrich(
        title: String,
        year: Int?,
        isTv: Boolean,
        seasons: List<Int>,
        includeStills: Boolean = true
    ): Enrichment = withContext(Dispatchers.IO) {
        val clean = title.trim()
        if (clean.isBlank()) return@withContext Enrichment()
        // Stills are fetched per season, so a title opened once with fewer
        // known seasons must not be served that partial result forever.
        val seasonKey = if (includeStills) {
            seasons.distinct().sorted().joinToString(",")
        } else {
            ""
        }
        val cacheKey = "$clean|$year|$isTv|$includeStills|$seasonKey"
        cache[cacheKey]?.let { return@withContext it }

        val match = runCatching { findBestMatch(clean, isTv, year) }.getOrNull()
            ?: return@withContext Enrichment()
        val (id, tv) = match

        val details = runCatching { fetchDetails(id, tv) }.getOrNull()
        val stills = if (tv && includeStills) {
            runCatching { fetchStills(id, seasons.ifEmpty { listOf(1) }) }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }

        val enrichment = Enrichment(
            stills = stills,
            actors = details?.cast.orEmpty(),
            overview = details?.overview,
            genres = details?.genres.orEmpty(),
            suggestions = details?.suggestions.orEmpty()
        )
        // A failed details request is transient; caching an empty result would
        // hide the cast, synopsis and genres for the rest of the session.
        if (details != null) cache.boundedPut(cacheKey, enrichment)
        enrichment
    }

    /** IMDb id for a title, resolved through TMDB (used for exact subtitle search). */
    suspend fun imdbId(title: String, year: Int?, isTv: Boolean): String? =
        withContext(Dispatchers.IO) {
            val clean = title.trim()
            if (clean.isBlank()) return@withContext null
            val cacheKey = "$clean|$year|$isTv"
            imdbCache[cacheKey]?.let { return@withContext it.ifBlank { null } }

            val match = runCatching { findBestMatch(clean, isTv, year) }.getOrNull()
                ?: return@withContext null
            val (id, tv) = match
            val kind = if (tv) "tv" else "movie"
            val imdb = runCatching {
                val body = app.get(
                    "$HOST/$kind/$id/external_ids",
                    params = mapOf("api_key" to API_KEY)
                ).text
                JSONObject(body).optString("imdb_id").takeIf { it.isNotBlank() }
            }.getOrNull()
            // Only cache a real id; a transient failure must be retryable.
            if (imdb != null) imdbCache.boundedPut(cacheKey, imdb)
            imdb
        }

    /** TMDB id for a title, resolved through TMDB (used to look up skip timestamps). */
    suspend fun tmdbId(title: String, year: Int?, isTv: Boolean): Int? =
        withContext(Dispatchers.IO) {
            val clean = title.trim()
            if (clean.isBlank()) return@withContext null
            val cacheKey = "$clean|$year|$isTv"
            idCache[cacheKey]?.takeIf { it > 0 }?.let { return@withContext it }
            val id = runCatching { findBestMatch(clean, isTv, year)?.first }.getOrNull()
            if (id != null && id > 0) idCache.boundedPut(cacheKey, id)
            id
        }

    private suspend fun findBestMatch(
        title: String,
        isTv: Boolean,
        year: Int?
    ): Pair<Int, Boolean>? {
        val json = app.get(
            "$HOST/search/multi",
            params = mapOf(
                "api_key" to API_KEY,
                "query" to title,
                "language" to "en-US",
                "include_adult" to "false"
            )
        ).text
        val results = JSONObject(json).optJSONArray("results") ?: return null
        return pickBestTmdbMatch(results, isTv, year)
    }

    private suspend fun fetchDetails(id: Int, tv: Boolean): Details {
        val kind = if (tv) "tv" else "movie"
        val json = app.get(
            "$HOST/$kind/$id",
            params = mapOf(
                "api_key" to API_KEY,
                "language" to "en-US",
                "append_to_response" to "credits,recommendations"
            )
        ).text
        val root = JSONObject(json)

        val cast = root.optJSONObject("credits")?.optJSONArray("cast")
        val actors = mutableListOf<ActorData>()
        if (cast != null) {
            for (i in 0 until cast.length()) {
                if (actors.size >= MAX_CAST) break
                val member = cast.optJSONObject(i) ?: continue
                val name = member.optString("name").takeIf { it.isNotBlank() } ?: continue
                val profile = member.optString("profile_path").takeIf { it.isNotBlank() }
                val role = member.optString("character").takeIf { it.isNotBlank() }
                actors.add(
                    ActorData(
                        actor = Actor(name, profile?.let { "$PROFILE_BASE$it" }),
                        roleString = role
                    )
                )
            }
        }

        val genres = root.optJSONArray("genres")?.let { array ->
            (0 until array.length()).mapNotNull {
                array.optJSONObject(it)?.optString("name")?.takeIf { name -> name.isNotBlank() }
            }
        }.orEmpty()

        val suggestions = root.optJSONObject("recommendations")?.optJSONArray("results")?.let { array ->
            (0 until array.length()).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                val name = item.optString("title").ifBlank { item.optString("name") }
                    .takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val poster = item.optString("poster_path").takeIf { it.isNotBlank() }
                val date = item.optString("release_date").ifBlank { item.optString("first_air_date") }
                Suggestion(
                    name = name,
                    posterUrl = poster?.let { "$POSTER_BASE$it" },
                    rating = item.optDouble("vote_average", 0.0).takeIf { it > 0.0 },
                    year = date.take(4).toIntOrNull()
                )
            }
        }.orEmpty()

        val overview = root.optString("overview").takeIf { it.isNotBlank() }
        return Details(actors, overview, genres, suggestions)
    }

    /** Picks the best result of the requested media type, never the opposite one. */
    internal fun pickBestTmdbMatch(
        results: JSONArray,
        isTv: Boolean,
        year: Int?
    ): Pair<Int, Boolean>? {
        var best: Pair<Int, Boolean>? = null
        var bestScore = Int.MIN_VALUE
        for (i in 0 until results.length()) {
            val obj = results.optJSONObject(i) ?: continue
            val mediaType = obj.optString("media_type")
            if (mediaType != "movie" && mediaType != "tv") continue
            val tv = mediaType == "tv"
            if (tv != isTv) continue
            val id = obj.optInt("id")
            if (id <= 0) continue
            val date = obj.optString("release_date").ifBlank { obj.optString("first_air_date") }
            val resultYear = date.take(4).toIntOrNull()

            var score = 4
            if (year != null && resultYear != null) {
                score += when (abs(resultYear - year)) {
                    0 -> 4
                    1 -> 3
                    2 -> 1
                    else -> 0
                }
            }
            if (score > bestScore) {
                bestScore = score
                best = id to tv
            }
        }
        return best
    }

    private suspend fun fetchStills(id: Int, seasons: List<Int>): Map<Pair<Int, Int>, String> {
        val out = mutableMapOf<Pair<Int, Int>, String>()
        for (season in seasons) {
            val json = runCatching {
                app.get(
                    "$HOST/tv/$id/season/$season",
                    params = mapOf("api_key" to API_KEY, "language" to "en-US")
                ).text
            }.getOrNull() ?: continue

            val episodes = runCatching { JSONObject(json).optJSONArray("episodes") }.getOrNull()
                ?: continue
            for (i in 0 until episodes.length()) {
                val episode = episodes.optJSONObject(i) ?: continue
                val seasonNumber = episode.optInt("season_number", season)
                val episodeNumber = episode.optInt("episode_number", -1)
                val still = episode.optString("still_path").takeIf { it.isNotBlank() } ?: continue
                if (episodeNumber > 0) out[seasonNumber to episodeNumber] = "$STILL_BASE$still"
            }
        }
        return out
    }
}
