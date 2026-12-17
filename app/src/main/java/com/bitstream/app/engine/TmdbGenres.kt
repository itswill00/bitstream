package com.bitstream.app.engine

import com.lagradost.cloudstream3.app
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Genre browsing backed by TMDB's discover endpoints.
 *
 * Providers do not expose a genre list in the CloudStream API (`MainPageRequest`
 * only carries a name and an opaque url), so the genre picker cannot be built
 * from them. TMDB is already the metadata source for the detail page, and its
 * discover endpoint returns titles by genre with paging and sorting.
 *
 * A TMDB title is not playable: the app has no TMDB provider, so tapping a
 * result runs a provider search for its name, the same way the detail page's
 * TMDB fallback works.
 */
object TmdbGenres {
    private const val HOST = "https://api.themoviedb.org/3"
    private const val POSTER_BASE = "https://image.tmdb.org/t/p/w342"
    // TMDB refuses page 501 and up; stop asking before it errors.
    internal const val MAX_PAGE = 500
    private const val MAX_CACHE = 120

    enum class Sort { Popular, TopRated, Newest }

    data class Genre(val id: Int, val name: String)

    data class Item(
        val name: String,
        val posterUrl: String?,
        val rating: Double?,
        val year: Int?
    )

    data class Page(val items: List<Item>, val hasNext: Boolean)

    private val genreCache = ConcurrentHashMap<String, List<Genre>>()
    private val pageCache = ConcurrentHashMap<String, Page>()

    // Known popular genres, in the order a shortcut row should offer them. TMDB
    // returns the list in its own alphabetical order, which puts Documentary
    // ahead of Horror and Romance.
    private val FEATURED_MOVIE_IDS = listOf(28, 35, 18, 27, 10749, 53)
    private val FEATURED_TV_IDS = listOf(10759, 35, 18, 9648, 80, 10764)

    /**
     * The first [limit] genres for quick shortcuts: the featured ids first, then
     * whatever else the list has. Unknown ids are skipped, so a language with a
     * shorter list still gets its own entries.
     */
    internal fun featured(genres: List<Genre>, isTv: Boolean, limit: Int): List<Genre> {
        if (genres.isEmpty() || limit <= 0) return emptyList()
        val order = if (isTv) FEATURED_TV_IDS else FEATURED_MOVIE_IDS
        val picked = order.mapNotNull { id -> genres.firstOrNull { it.id == id } }
        val rest = genres.filter { genre -> picked.none { it.id == genre.id } }
        return (picked + rest).take(limit)
    }

    /** Maps the app's language code to the tag TMDB expects. */
    fun tmdbLanguage(appLang: String): String = when (appLang.lowercase()) {
        "in", "id" -> "id-ID"
        "es" -> "es-ES"
        "pt" -> "pt-BR"
        "fr" -> "fr-FR"
        "de" -> "de-DE"
        "ru" -> "ru-RU"
        "it" -> "it-IT"
        "nl" -> "nl-NL"
        "pl" -> "pl-PL"
        "tr" -> "tr-TR"
        "zh" -> "zh-CN"
        "ja" -> "ja-JP"
        "ko" -> "ko-KR"
        "ar" -> "ar-SA"
        "hi" -> "hi-IN"
        "vi" -> "vi-VN"
        "th" -> "th-TH"
        "ms" -> "ms-MY"
        "ro" -> "ro-RO"
        "hu" -> "hu-HU"
        "cs" -> "cs-CZ"
        "sk" -> "sk-SK"
        "hr" -> "hr-HR"
        "sr" -> "sr-RS"
        "el" -> "el-GR"
        "he", "iw" -> "he-IL"
        "sv" -> "sv-SE"
        "da" -> "da-DK"
        "fi" -> "fi-FI"
        "no", "nb", "nn" -> "nb-NO"
        "uk" -> "uk-UA"
        "fa" -> "fa-IR"
        "bn" -> "bn-BD"
        else -> "en-US"
    }

    /**
     * The genre list for movies or series, localized to [appLang].
     *
     * TMDB answers with `name: null` for languages it has no genre table for, so
     * when nothing comes back named the English list is used instead of showing
     * a row of blank chips.
     */
    suspend fun genres(isTv: Boolean, appLang: String): List<Genre> = withContext(Dispatchers.IO) {
        val lang = tmdbLanguage(appLang)
        val cacheKey = "$isTv|$lang"
        genreCache[cacheKey]?.let { return@withContext it }

        val localized = runCatching { fetchGenres(isTv, lang) }.getOrDefault(emptyList())
        val list = if (localized.isNotEmpty()) {
            localized
        } else {
            runCatching { fetchGenres(isTv, "en-US") }.getOrDefault(emptyList())
        }
        if (list.isNotEmpty()) {
            if (genreCache.size >= MAX_CACHE) genreCache.clear()
            genreCache[cacheKey] = list
        }
        list
    }

    private suspend fun fetchGenres(isTv: Boolean, lang: String): List<Genre> {
        val kind = if (isTv) "tv" else "movie"
        val body = app.get(
            "$HOST/genre/$kind/list",
            params = mapOf("api_key" to TmdbMeta.API_KEY, "language" to lang)
        ).text
        return parseGenres(body)
    }

    /** One page of titles in [genreId], or every genre when it is null. */
    suspend fun browse(
        isTv: Boolean,
        genreId: Int?,
        sort: Sort,
        page: Int,
        appLang: String
    ): Page = withContext(Dispatchers.IO) {
        val lang = tmdbLanguage(appLang)
        val cacheKey = "$isTv|$genreId|$sort|$page|$lang"
        pageCache[cacheKey]?.let { return@withContext it }

        val kind = if (isTv) "tv" else "movie"
        val params = buildMap {
            put("api_key", TmdbMeta.API_KEY)
            put("language", lang)
            if (genreId != null) put("with_genres", genreId.toString())
            put("include_adult", "false")
            put("page", page.toString())
            when (sort) {
                Sort.Popular -> put("sort_by", "popularity.desc")
                Sort.TopRated -> {
                    put("sort_by", "vote_average.desc")
                    // Without a floor the top of the list is a handful of titles
                    // with a single 10.0 vote.
                    put("vote_count.gte", "200")
                }
                Sort.Newest -> {
                    put("sort_by", if (isTv) "first_air_date.desc" else "primary_release_date.desc")
                    put(if (isTv) "first_air_date.lte" else "primary_release_date.lte", today())
                }
            }
        }
        val body = app.get("$HOST/discover/$kind", params = params).text
        val result = parsePage(body, page)
        if (pageCache.size >= MAX_CACHE) pageCache.clear()
        pageCache[cacheKey] = result
        result
    }

    /** Reads a genre list, dropping entries TMDB left without a name. */
    internal fun parseGenres(body: String): List<Genre> {
        val arr = runCatching { JSONObject(body).optJSONArray("genres") }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optInt("id", 0)
            val name = o.text("name") ?: return@mapNotNull null
            if (id <= 0) null else Genre(id, name)
        }
    }

    /** Reads one discover page. [page] is the page that was requested. */
    internal fun parsePage(body: String, page: Int): Page {
        val root = runCatching { JSONObject(body) }.getOrNull()
            ?: return Page(emptyList(), hasNext = false)
        val arr = root.optJSONArray("results")
        val items = if (arr == null) emptyList() else (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val name = o.text("title") ?: o.text("name") ?: return@mapNotNull null
            val poster = o.text("poster_path")
            val date = o.text("release_date") ?: o.text("first_air_date")
            Item(
                name = name,
                posterUrl = poster?.let { "$POSTER_BASE$it" },
                rating = o.optDouble("vote_average", 0.0).takeIf { it > 0.0 },
                year = date?.take(4)?.toIntOrNull()
            )
        }
        val totalPages = root.optInt("total_pages", 1)
        return Page(
            items = items,
            hasNext = items.isNotEmpty() && page < minOf(totalPages, MAX_PAGE)
        )
    }

    /** A JSON null must read as missing, not as the string "null". */
    private fun JSONObject.text(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

    private fun today(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}
