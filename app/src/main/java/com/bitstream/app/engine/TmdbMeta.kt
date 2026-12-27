package com.bitstream.app.engine

import com.bitstream.app.data.TmdbPrefs
import com.lagradost.cloudstream3.Actor
import com.lagradost.cloudstream3.ActorData
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.metaproviders.TmdbProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Small TMDB client that fills in what providers often omit: per-episode stills
 * and the cast list. This mirrors how CloudStream enriches a `LoadResponse` with
 * its bundled TMDB meta provider, without pulling in the whole meta-provider
 * machinery.
 *
 * The default credential is the public TMDB v3 key already shipped inside the
 * vendored `library` module (CloudStream, GPL-3.0). Users can override it with
 * their own v3 API key or v4 Read Access Token in Settings > TMDB metadata.
 */
object TmdbMeta {
    private const val HOST = "https://api.themoviedb.org/3"
    private const val DEFAULT_API_KEY = TmdbProvider.API_KEY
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
    private val matchCache = ConcurrentHashMap<String, Pair<Int, Boolean>>()

    /** Clears a cache once it fills up, so a long session cannot grow it forever. */
    private fun <K, V> ConcurrentHashMap<K, V>.boundedPut(key: K, value: V) {
        if (size >= MAX_CACHE && !containsKey(key)) clear()
        put(key, value)
    }

    private data class Auth(val apiKey: String?, val bearer: String?)

    private fun authFor(key: String): Auth {
        // v4 Read Access Tokens are long JWTs; v3 API keys are 32 hex characters.
        val bearer = key.length > 60 && key.count { it == '.' } >= 2
        return if (bearer) Auth(null, key) else Auth(key, null)
    }

    /**
     * One TMDB GET path with the user's credential, falling back to the bundled
     * key when a custom key is rejected. Non-2xx responses throw so callers do
     * not cache an empty cast or empty genre list after an auth failure.
     */
    internal suspend fun getJson(
        path: String,
        params: Map<String, String> = emptyMap()
    ): JSONObject {
        val configured = TmdbPrefs.currentKey().trim()
        val attempts = if (configured.isNotBlank() && configured != DEFAULT_API_KEY) {
            listOf(configured, DEFAULT_API_KEY)
        } else {
            listOf(DEFAULT_API_KEY)
        }
        var lastError: Throwable? = null
        for ((index, key) in attempts.withIndex()) {
            val auth = authFor(key)
            try {
                val requestParams = if (auth.apiKey != null) {
                    params + ("api_key" to auth.apiKey)
                } else {
                    params
                }
                val headers = auth.bearer?.let { mapOf("Authorization" to "Bearer $it") } ?: emptyMap()
                val response = app.get("$HOST/$path", params = requestParams, headers = headers)
                if (response.code in 200..299) {
                    return JSONObject(response.text)
                }
                lastError = IllegalStateException("TMDB HTTP ${response.code}")
                val authFailure = response.code == 401 || response.code == 403
                if (!authFailure || index == attempts.lastIndex) break
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                lastError = t
                if (index == attempts.lastIndex) break
            }
        }
        throw lastError ?: IllegalStateException("TMDB request failed")
    }

    /** Drops cached lookups after the user changes or clears their TMDB key. */
    fun clearCache() {
        cache.clear()
        imdbCache.clear()
        idCache.clear()
        matchCache.clear()
        StremioTmdb.clearCache()
    }

    /**
     * Fills missing provider cast photos from TMDB, matching names loosely so
     * punctuation and accents do not block a match. When the provider cast has no
     * usable photos at all, TMDB's cast becomes the primary list.
     */
    internal fun mergeCast(provider: List<ActorData>, tmdb: List<ActorData>): List<ActorData> {
        if (provider.isEmpty()) return tmdb
        if (tmdb.isEmpty()) return provider
        val byName = tmdb.groupBy { normalizeActorName(it.actor.name) }
        val filled = provider.map { data ->
            if (!data.actor.image.isNullOrBlank()) {
                data
            } else {
                val match = byName[normalizeActorName(data.actor.name)]
                    ?.firstOrNull { !it.actor.image.isNullOrBlank() }
                if (match == null) data else data.copy(actor = data.actor.copy(image = match.actor.image))
            }
        }
        val anyImage = filled.any { !it.actor.image.isNullOrBlank() }
        val tmdbHasImage = tmdb.any { !it.actor.image.isNullOrBlank() }
        return if (!anyImage && tmdbHasImage) tmdb else filled
    }

    private val COMBINING_MARKS = Regex("\\p{M}+")
    private val NON_ALNUM = Regex("[^a-z0-9]")

    private fun normalizeActorName(name: String): String {
        val decomposed = Normalizer.normalize(name, Normalizer.Form.NFD)
        return NON_ALNUM.replace(
            COMBINING_MARKS.replace(decomposed, "").lowercase(Locale.ROOT),
            ""
        )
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
        includeStills: Boolean = true,
        /** App language code; the synopsis and genres are shown in it. */
        appLang: String = "en"
    ): Enrichment = withContext(Dispatchers.IO) {
        val lang = TmdbGenres.tmdbLanguage(appLang)
        val clean = title.trim()
        if (clean.isBlank()) return@withContext Enrichment()
        // Stills are fetched per season, so a title opened once with fewer
        // known seasons must not be served that partial result forever.
        val seasonKey = if (includeStills) {
            seasons.distinct().sorted().joinToString(",")
        } else {
            ""
        }
        val cacheKey = "$clean|$year|$isTv|$includeStills|$seasonKey|$lang"
        cache[cacheKey]?.let { return@withContext it }

        val match = catchingCancellation { findBestMatch(clean, isTv, year) }.getOrNull()
            ?: return@withContext Enrichment()
        val (id, tv) = match

        // Cast and related titles stay English: sources are searched by them.
        val details = catchingCancellation { fetchDetails(id, tv) }.getOrNull()
        val local = if (lang == "en-US" || details == null) {
            null
        } else {
            catchingCancellation { fetchLocalized(id, tv, lang) }.getOrNull()
        }
        val stills = if (tv && includeStills) {
            catchingCancellation {
                fetchStills(id, seasons.ifEmpty { listOf(1) })
            }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }

        val enrichment = Enrichment(
            stills = stills,
            actors = details?.cast.orEmpty(),
            overview = local?.overview ?: details?.overview,
            genres = local?.genres?.takeIf { it.isNotEmpty() } ?: details?.genres.orEmpty(),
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

            val match = catchingCancellation { findBestMatch(clean, isTv, year) }.getOrNull()
                ?: return@withContext null
            val (id, tv) = match
            val kind = if (tv) "tv" else "movie"
            val imdb = catchingCancellation {
                val root = getJson("$kind/$id/external_ids")
                root.optString("imdb_id").takeIf { it.isNotBlank() }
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
            val id = catchingCancellation { findBestMatch(clean, isTv, year)?.first }.getOrNull()
            if (id != null && id > 0) idCache.boundedPut(cacheKey, id)
            id
        }

    private suspend fun findBestMatch(
        title: String,
        isTv: Boolean,
        year: Int?
    ): Pair<Int, Boolean>? {
        val clean = title.trim()
        if (clean.isBlank()) return null
        val cacheKey = "$clean|$year|$isTv"
        matchCache[cacheKey]?.let { return it }
        val root = getJson(
            "search/multi",
            mapOf(
                "query" to clean,
                "language" to "en-US",
                "include_adult" to "false"
            )
        )
        val results = root.optJSONArray("results") ?: return null
        val match = pickBestTmdbMatch(results, isTv, year) ?: return null
        matchCache.boundedPut(cacheKey, match)
        return match
    }

    private suspend fun fetchLocalized(id: Int, tv: Boolean, lang: String): Details {
        val root = getJson("${if (tv) "tv" else "movie"}/$id", mapOf("language" to lang))
        return Details(
            cast = emptyList(),
            overview = root.text("overview"),
            genres = genreNames(root),
            suggestions = emptyList()
        )
    }

    private fun genreNames(root: JSONObject): List<String> =
        root.optJSONArray("genres")?.let { array ->
            (0 until array.length()).mapNotNull { array.optJSONObject(it)?.text("name") }
        }.orEmpty()

    /** Android's optString returns the word "null" for a JSON null. */
    private fun JSONObject.text(name: String): String? =
        if (isNull(name)) null else optString(name).takeIf { it.isNotBlank() }

    private suspend fun fetchDetails(id: Int, tv: Boolean): Details {
        val kind = if (tv) "tv" else "movie"
        val root = getJson(
            "$kind/$id",
            mapOf(
                "language" to "en-US",
                "append_to_response" to "credits,recommendations"
            )
        )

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

        val genres = genreNames(root)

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
            val root = catchingCancellation {
                getJson("tv/$id/season/$season", mapOf("language" to "en-US"))
            }.getOrNull() ?: continue

            val episodes = root.optJSONArray("episodes") ?: continue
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
