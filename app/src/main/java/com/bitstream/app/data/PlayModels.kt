package com.bitstream.app.data

import org.json.JSONArray
import org.json.JSONObject

/** A single episode, kept so the player can auto-advance to the next one. */
data class EpisodeRef(
    val title: String,
    val data: String,
    val season: Int? = null,
    val episode: Int? = null,
    val posterUrl: String? = null
)

/** Serializes the episode list for transport through the navigation route. */
fun encodeEpisodes(list: List<EpisodeRef>): String? {
    if (list.isEmpty()) return null
    val arr = JSONArray()
    list.forEach {
        arr.put(
            JSONObject()
                .put("t", it.title)
                .put("d", it.data)
                .put("s", it.season ?: -1)
                .put("e", it.episode ?: -1)
                .put("p", it.posterUrl.orEmpty())
        )
    }
    return arr.toString()
}

fun decodeEpisodes(raw: String?): List<EpisodeRef> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val data = obj.optString("d")
            if (data.isBlank()) null else EpisodeRef(
                title = obj.optString("t"),
                data = data,
                season = obj.optInt("s", -1).takeIf { it > 0 },
                episode = obj.optInt("e", -1).takeIf { it > 0 },
                posterUrl = obj.optString("p").takeIf { it.isNotBlank() }
            )
        }
    }.getOrDefault(emptyList())
}

/**
 * What a download was made from, so playing it later behaves like the title:
 * the same history entry, poster, subtitles and episode info.
 */
data class DownloadMeta(
    val title: String,
    val posterUrl: String? = null,
    val apiName: String? = null,
    val source: String? = null,
    val type: String? = null,
    val key: String? = null,
    val resolveData: String? = null,
    val detailUrl: String? = null,
    val episodes: String? = null,
    val episodeIndex: Int = 0,
    val season: Int? = null,
    val episode: Int? = null,
    val year: Int? = null,
    val malId: Int? = null,
    val headers: String? = null,
    val referer: String? = null
) {
    fun toJson(): String = JSONObject()
        .put("title", title)
        .put("posterUrl", posterUrl.orEmpty())
        .put("apiName", apiName.orEmpty())
        .put("source", source.orEmpty())
        .put("type", type.orEmpty())
        .put("key", key.orEmpty())
        .put("resolveData", resolveData.orEmpty())
        .put("detailUrl", detailUrl.orEmpty())
        .put("episodes", episodes.orEmpty())
        .put("episodeIndex", episodeIndex)
        .put("season", season ?: -1)
        .put("episode", episode ?: -1)
        .put("year", year ?: -1)
        .put("malId", malId ?: -1)
        .put("headers", headers.orEmpty())
        .put("referer", referer.orEmpty())
        .toString()

    fun toPlayRequest(url: String, nsfw: Boolean): PlayRequest = PlayRequest(
        title = title,
        url = url,
        referer = referer,
        headers = headers,
        key = key,
        posterUrl = posterUrl,
        apiName = apiName,
        source = source,
        type = type,
        resolveData = resolveData,
        detailUrl = detailUrl,
        episodes = episodes,
        episodeIndex = episodeIndex,
        season = season,
        episode = episode,
        year = year,
        malId = malId,
        isNsfw = nsfw
    )

    companion object {
        fun fromJson(raw: String?): DownloadMeta? = runCatching {
            val o = JSONObject(raw ?: return null)
            val title = o.optString("title").takeIf { it.isNotBlank() } ?: return null
            fun text(name: String) = o.optString(name).ifBlank { null }
            DownloadMeta(
                title = title,
                posterUrl = text("posterUrl"),
                apiName = text("apiName"),
                source = text("source"),
                type = text("type"),
                key = text("key"),
                resolveData = text("resolveData"),
                detailUrl = text("detailUrl"),
                episodes = text("episodes"),
                episodeIndex = o.optInt("episodeIndex", 0),
                season = o.optInt("season", -1).takeIf { it >= 0 },
                episode = o.optInt("episode", -1).takeIf { it >= 0 },
                year = o.optInt("year", -1).takeIf { it >= 0 },
                malId = o.optInt("malId", -1).takeIf { it >= 0 },
                headers = text("headers"),
                referer = text("referer")
            )
        }.getOrNull()
    }
}

/** Everything needed to start playback (and to persist for resume). */
data class PlayRequest(
    val title: String,
    val url: String,
    val referer: String? = null,
    val headers: String? = null,
    val subtitles: String? = null,
    val key: String? = null,
    val posterUrl: String? = null,
    val apiName: String? = null,
    val source: String? = null,
    val type: String? = null,
    /** The provider's resolve-data URL, so the player can reload/switch sources. */
    val resolveData: String? = null,
    /** The provider's detail-page URL, so continue watching can re-resolve. */
    val detailUrl: String? = null,
    /** Encoded episode list (see [encodeEpisodes]) for auto-play next episode. */
    val episodes: String? = null,
    /** Index of the currently playing episode within [episodes]. */
    val episodeIndex: Int = 0,
    /** Season / episode of the current stream, for accurate subtitle search. */
    val season: Int? = null,
    val episode: Int? = null,
    /** Release year, for accurate subtitle search. */
    val year: Int? = null,
    /** MyAnimeList id when the provider exposes one, for AniSkip. */
    val malId: Int? = null,
    /** Adult-content flag, carried into watch history so the NSFW switch hides it. */
    val isNsfw: Boolean = false
)
