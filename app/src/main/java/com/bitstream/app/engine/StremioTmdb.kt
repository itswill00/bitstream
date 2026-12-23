package com.bitstream.app.engine

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Fallback metadata for Stremio catalog items when none of the installed addons
 * provides a usable /meta response. Many Stremio setups install a catalog addon
 * and a stream addon without a meta addon; TMDB fills the title, posters and
 * episode list so those stream addons are still reachable.
 */
internal object StremioTmdb {
    private const val POSTER_BASE = "https://image.tmdb.org/t/p/w500"
    private const val BACKDROP_BASE = "https://image.tmdb.org/t/p/w780"
    private const val STILL_BASE = "https://image.tmdb.org/t/p/w300"
    private const val MAX_CAST = 20
    private const val MAX_SEASONS = 40
    private const val MAX_CACHE = 64

    private data class Target(val id: Int, val tv: Boolean)

    private val cache = ConcurrentHashMap<String, StremioMeta>()
    private val seasonGate = Semaphore(4)

    /** Drops cached fallback metadata, e.g. after a TMDB key change. */
    fun clearCache() {
        cache.clear()
    }

    suspend fun fetch(type: String, id: String): StremioMeta? = withContext(Dispatchers.IO) {
        val cacheKey = "$type|$id"
        cache[cacheKey]?.let { return@withContext it }
        val isSeries = type.equals("series", true) || type.equals("anime", true)
        val target = resolveTarget(id, isSeries) ?: return@withContext null
        val meta = if (target.tv) fetchSeries(target, id) else fetchMovie(target, id)
        if (meta != null) {
            if (cache.size >= MAX_CACHE && !cache.containsKey(cacheKey)) cache.clear()
            cache[cacheKey] = meta
        }
        meta
    }

    private suspend fun getJson(
        path: String,
        params: Map<String, String> = emptyMap()
    ): JSONObject? = try {
        TmdbMeta.getJson(path, params + ("language" to "en-US"))
    } catch (c: CancellationException) {
        throw c
    } catch (_: Throwable) {
        null
    }

    private suspend fun resolveTarget(id: String, isSeries: Boolean): Target? {
        val raw = id.trim()
        if (raw.startsWith("tmdb:", ignoreCase = true)) {
            val parts = raw.split(':')
            val explicit = parts.getOrNull(1)?.lowercase()
            val numeric = when (explicit) {
                "tv", "movie" -> parts.getOrNull(2)
                else -> parts.getOrNull(1)
            }?.substringBefore('?')?.toIntOrNull()?.takeIf { it > 0 } ?: return null
            val tv = when (explicit) {
                "tv" -> true
                "movie" -> false
                else -> isSeries
            }
            return Target(numeric, tv)
        }
        if (!raw.startsWith("tt")) return null
        val root = getJson(
            "find/$raw",
            mapOf("external_source" to "imdb_id")
        ) ?: return null
        val movieId = root.optJSONArray("movie_results")
            ?.optJSONObject(0)?.optInt("id", 0)?.takeIf { it > 0 }
        val tvId = root.optJSONArray("tv_results")
            ?.optJSONObject(0)?.optInt("id", 0)?.takeIf { it > 0 }
        return if (isSeries) {
            tvId?.let { Target(it, true) } ?: movieId?.let { Target(it, false) }
        } else {
            movieId?.let { Target(it, false) } ?: tvId?.let { Target(it, true) }
        }
    }

    private suspend fun fetchMovie(target: Target, originalId: String): StremioMeta? {
        val root = getJson(
            "movie/${target.id}",
            mapOf("append_to_response" to "credits")
        ) ?: return null
        val name = root.optString("title").trim()
            .ifBlank { root.optString("name").trim() }
        if (name.isBlank()) return null
        val release = root.optString("release_date").takeIf { it.length >= 4 }
        return StremioMeta(
            id = originalId,
            type = "movie",
            name = name,
            poster = image(root.optString("poster_path"), POSTER_BASE),
            background = image(root.optString("backdrop_path"), BACKDROP_BASE),
            logo = null,
            description = root.optString("overview").trim().takeIf { it.isNotBlank() },
            releaseInfo = release?.take(4),
            year = release?.take(4)?.toIntOrNull(),
            imdbRating = root.optDouble("vote_average", 0.0).takeIf { it > 0.0 },
            genres = genreNames(root),
            runtimeMinutes = root.optInt("runtime", 0).takeIf { it > 0 },
            cast = castNames(root),
            videos = emptyList()
        )
    }

    private suspend fun fetchSeries(target: Target, originalId: String): StremioMeta? {
        val root = getJson(
            "tv/${target.id}",
            mapOf("append_to_response" to "credits")
        ) ?: return null
        val name = root.optString("name").trim()
            .ifBlank { root.optString("title").trim() }
        if (name.isBlank()) return null
        val release = root.optString("first_air_date").takeIf { it.length >= 4 }
        val seasons = root.optJSONArray("seasons")?.let { arr ->
            (0 until arr.length()).mapNotNull { index ->
                val season = arr.optJSONObject(index) ?: return@mapNotNull null
                val number = season.optInt("season_number", -1)
                val count = season.optInt("episode_count", 0)
                if (number < 0 || count <= 0) null else number
            }.distinct().sorted().take(MAX_SEASONS)
        }.orEmpty()
        val videos = coroutineScope {
            seasons.map { season ->
                async {
                    seasonGate.withPermit { fetchSeason(target.id, originalId, season) }
                }
            }.awaitAll().flatten()
        }
        val runtimeList = root.optJSONArray("episode_run_time")
        val runtime = root.optInt("runtime", 0).takeIf { it > 0 }
            ?: runtimeList?.optInt(0, 0)?.takeIf { it > 0 }
        return StremioMeta(
            id = originalId,
            type = "series",
            name = name,
            poster = image(root.optString("poster_path"), POSTER_BASE),
            background = image(root.optString("backdrop_path"), BACKDROP_BASE),
            logo = null,
            description = root.optString("overview").trim().takeIf { it.isNotBlank() },
            releaseInfo = release?.take(4),
            year = release?.take(4)?.toIntOrNull(),
            imdbRating = root.optDouble("vote_average", 0.0).takeIf { it > 0.0 },
            genres = genreNames(root),
            runtimeMinutes = runtime,
            cast = castNames(root),
            videos = videos
        )
    }

    private suspend fun fetchSeason(
        tmdbId: Int,
        originalId: String,
        seasonNumber: Int
    ): List<StremioVideo> {
        val root = getJson("tv/$tmdbId/season/$seasonNumber") ?: return emptyList()
        val episodes = root.optJSONArray("episodes") ?: return emptyList()
        val out = ArrayList<StremioVideo>(episodes.length())
        for (i in 0 until episodes.length()) {
            val ep = episodes.optJSONObject(i) ?: continue
            val number = ep.optInt("episode_number", -1)
            if (number < 0) continue
            val season = ep.optInt("season_number", seasonNumber)
            val title = ep.optString("name").trim().takeIf { it.isNotBlank() }
                ?: "S$season E$number"
            out.add(
                StremioVideo(
                    id = "$originalId:$season:$number",
                    title = title,
                    season = season,
                    episode = number,
                    released = ep.optString("air_date").trim().takeIf { it.isNotBlank() },
                    thumbnail = image(ep.optString("still_path"), STILL_BASE),
                    overview = ep.optString("overview").trim().takeIf { it.isNotBlank() }
                )
            )
        }
        return out
    }

    private fun image(path: String?, base: String): String? =
        path?.trim()?.takeIf { it.isNotBlank() }?.let { "$base$it" }

    private fun genreNames(root: JSONObject): List<String> {
        val arr = root.optJSONArray("genres") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { index ->
            arr.optJSONObject(index)?.optString("name")?.trim()?.takeIf { it.isNotBlank() }
        }
    }

    private fun castNames(root: JSONObject): List<String> {
        val arr = root.optJSONObject("credits")?.optJSONArray("cast") ?: return emptyList()
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) {
            if (out.size >= MAX_CAST) break
            val name = arr.optJSONObject(i)?.optString("name")?.trim()
                ?.takeIf { it.isNotBlank() } ?: continue
            out.add(name)
        }
        return out
    }
}
