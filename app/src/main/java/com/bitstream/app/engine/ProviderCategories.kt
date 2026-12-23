package com.bitstream.app.engine

/**
 * Groups the provider catalog into the buckets the setup wizard and the Sources
 * screen show, so a user can tell at a glance what a provider carries instead of
 * reading every name.
 *
 * The buckets are deliberately broad and overlap-safe: a provider with anime
 * types goes to Anime, one with Asian drama to Asian, everything with only
 * movies/series to Movies, and providers that cover most buckets (the big
 * multi-purpose ones) to Multi so they do not crowd the smaller categories.
 */
object ProviderCategories {
    /** Display categories in the order the UI shows them. */
    val ORDER = listOf("indonesian", "anime", "asian", "movies", "multi", "other")

    fun categoryFor(tvTypes: List<String>, language: String?): String = when {
        language == "id" -> "indonesian"
        tvTypes.isEmpty() -> "other"
        // Check breadth before the single-genre buckets so a provider that
        // covers many types lands in Multi instead of crowding Anime or Asian.
        tvTypes.size >= MULTI_THRESHOLD -> "multi"
        tvTypes.any { it in ANIME_TYPES } -> "anime"
        tvTypes.any { it in ASIAN_TYPES } -> "asian"
        tvTypes.all { it in MOVIE_SERIES_TYPES } -> "movies"
        else -> "other"
    }

    /** Human-readable content description, e.g. "movies, series, anime". */
    fun describe(tvTypes: List<String>): List<String> {
        val out = mutableListOf<String>()
        fun add(key: String, set: Set<String>) {
            if (out.size >= 3) return
            if (tvTypes.any { it in set }) out.add(key)
        }
        add("anime", ANIME_TYPES)
        add("asian", ASIAN_TYPES)
        add("movies", setOf("Movie", "Torrent", "Video"))
        add("series", setOf("TvSeries"))
        add("cartoons", setOf("Cartoon"))
        return out
    }

    private const val MULTI_THRESHOLD = 4
    private val ANIME_TYPES = setOf("Anime", "AnimeMovie", "OVA")
    private val ASIAN_TYPES = setOf("AsianDrama")
    private val MOVIE_SERIES_TYPES =
        setOf("Movie", "TvSeries", "Torrent", "Video", "Cartoon", "Documentary", "Live", "Music")
}
