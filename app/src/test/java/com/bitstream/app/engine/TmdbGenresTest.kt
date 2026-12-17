package com.bitstream.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The JSON reading rules of the genre browser.
 *
 * Only the pure parsing helpers are covered: `genres` and `browse` go through
 * the app's HTTP stack, which a plain JVM unit test does not have. What is
 * pinned here is how TMDB's payload is turned into rows, especially the fields
 * that come back as JSON null for some languages and titles.
 */
class TmdbGenresTest {

    @Test
    fun `a genre list keeps the ids and names it was given`() {
        val body = """
            {"genres":[
                {"id":28,"name":"Action"},
                {"id":12,"name":"Adventure"}
            ]}
        """.trimIndent()
        val genres = TmdbGenres.parseGenres(body)
        assertEquals(listOf(28, 12), genres.map { it.id })
        assertEquals(listOf("Action", "Adventure"), genres.map { it.name })
    }

    @Test
    fun `entries without a name or id are dropped`() {
        // TMDB answers with a null name for languages that have no genre table.
        val body = """
            {"genres":[
                {"id":28,"name":null},
                {"id":0,"name":"Nameless"},
                {"id":35,"name":"Comedy"}
            ]}
        """.trimIndent()
        val genres = TmdbGenres.parseGenres(body)
        assertEquals(listOf(35), genres.map { it.id })
    }

    @Test
    fun `a malformed genre reply reads as empty, not a crash`() {
        assertTrue(TmdbGenres.parseGenres("").isEmpty())
        assertTrue(TmdbGenres.parseGenres("not json").isEmpty())
        assertTrue(TmdbGenres.parseGenres("{}").isEmpty())
    }

    @Test
    fun `a movie page reads the title, year, poster and rating`() {
        val body = """
            {"page":1,"total_pages":3,"results":[
                {"title":"Arrival","release_date":"2016-11-10",
                 "poster_path":"/abc.jpg","vote_average":7.6}
            ]}
        """.trimIndent()
        val page = TmdbGenres.parsePage(body, page = 1)
        val item = page.items.single()
        assertEquals("Arrival", item.name)
        assertEquals(2016, item.year)
        assertEquals("https://image.tmdb.org/t/p/w342/abc.jpg", item.posterUrl)
        assertEquals(7.6, item.rating!!, 0.001)
        assertTrue(page.hasNext)
    }

    @Test
    fun `a series page falls back to the name and first air date`() {
        val body = """
            {"page":1,"total_pages":1,"results":[
                {"name":"Dark","first_air_date":"2017-12-01","vote_average":0.0}
            ]}
        """.trimIndent()
        val item = TmdbGenres.parsePage(body, page = 1).items.single()
        assertEquals("Dark", item.name)
        assertEquals(2017, item.year)
        // A missing poster and a zero rating read as absent, not as an empty
        // string or a real 0.0 score.
        assertNull(item.posterUrl)
        assertNull(item.rating)
    }

    @Test
    fun `a last page does not ask for another one`() {
        val body = """{"page":3,"total_pages":3,"results":[{"title":"A"}]}"""
        assertFalse(TmdbGenres.parsePage(body, page = 3).hasNext)
    }

    @Test
    fun `paging stops at the tmdb page cap`() {
        val body = """{"page":500,"total_pages":900,"results":[{"title":"A"}]}"""
        assertFalse(TmdbGenres.parsePage(body, page = TmdbGenres.MAX_PAGE).hasNext)
    }

    @Test
    fun `an empty or malformed page has nothing more to load`() {
        assertFalse(TmdbGenres.parsePage("{}", page = 1).hasNext)
        assertFalse(TmdbGenres.parsePage("not json", page = 1).hasNext)
        val empty = """{"page":1,"total_pages":5,"results":[]}"""
        assertFalse(TmdbGenres.parsePage(empty, page = 1).hasNext)
    }

    @Test
    fun `the app language maps to the tag tmdb expects`() {
        assertEquals("id-ID", TmdbGenres.tmdbLanguage("in"))
        assertEquals("id-ID", TmdbGenres.tmdbLanguage("ID"))
        assertEquals("pt-BR", TmdbGenres.tmdbLanguage("pt"))
        assertEquals("en-US", TmdbGenres.tmdbLanguage("xx"))
    }

    @Test
    fun `featured genres put the popular ones first, not tmdb's order`() {
        val list = listOf(
            TmdbGenres.Genre(18, "Drama"),
            TmdbGenres.Genre(35, "Comedy"),
            TmdbGenres.Genre(28, "Action"),
            TmdbGenres.Genre(27, "Horror"),
            TmdbGenres.Genre(99, "Other")
        )
        val picked = TmdbGenres.featured(list, isTv = false, limit = 3)
        assertEquals(listOf("Action", "Comedy", "Drama"), picked.map { it.name })
    }

    @Test
    fun `featured genres fall back to whatever the list has`() {
        val list = listOf(
            TmdbGenres.Genre(900, "One"),
            TmdbGenres.Genre(901, "Two"),
            TmdbGenres.Genre(902, "Three")
        )
        assertEquals(listOf("One", "Two"), TmdbGenres.featured(list, isTv = false, limit = 2).map { it.name })
        assertTrue(TmdbGenres.featured(emptyList(), isTv = false, limit = 4).isEmpty())
        assertTrue(TmdbGenres.featured(list, isTv = false, limit = 0).isEmpty())
    }

    @Test
    fun `series featured genres use the series ids`() {
        val list = listOf(
            TmdbGenres.Genre(35, "Comedy"),
            TmdbGenres.Genre(10759, "Action & Adventure"),
            TmdbGenres.Genre(80, "Crime"),
            TmdbGenres.Genre(9648, "Mystery")
        )
        val picked = TmdbGenres.featured(list, isTv = true, limit = 3)
        assertEquals(listOf("Action & Adventure", "Comedy", "Mystery"), picked.map { it.name })
    }
}
