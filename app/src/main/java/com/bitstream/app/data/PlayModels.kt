package com.bitstream.app.data

import org.json.JSONArray
import org.json.JSONObject

/** A single episode, kept so the player can auto-advance to the next one. */
data class EpisodeRef(
    val title: String,
    val data: String,
    val season: Int? = null,
    val episode: Int? = null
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
                episode = obj.optInt("e", -1).takeIf { it > 0 }
            )
        }
    }.getOrDefault(emptyList())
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
