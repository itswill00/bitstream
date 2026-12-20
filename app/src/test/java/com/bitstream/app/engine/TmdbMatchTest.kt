package com.bitstream.app.engine

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TmdbMatchTest {
    private fun result(id: Int, type: String, date: String) = JSONObject()
        .put("id", id)
        .put("media_type", type)
        .put("release_date", if (type == "movie") date else "")
        .put("first_air_date", if (type == "tv") date else "")

    private fun array(vararg items: JSONObject) = JSONArray().apply {
        items.forEach { put(it) }
    }

    @Test
    fun rejectsResultsOfTheOppositeType() {
        val results = array(result(1, "movie", "2024-01-01"))

        assertNull(TmdbMeta.pickBestTmdbMatch(results, isTv = true, year = 2024))
    }

    @Test
    fun prefersRequestedTypeEvenWhenAnotherTypeMatchesTheYear() {
        val results = array(
            result(1, "tv", "2024-01-01"),
            result(2, "movie", "2020-05-01")
        )

        assertEquals(2 to false, TmdbMeta.pickBestTmdbMatch(results, isTv = false, year = 2024))
    }

    @Test
    fun picksTheClosestYearWithinTheRequestedType() {
        val results = array(
            result(1, "tv", "2019-01-01"),
            result(2, "tv", "2024-01-01"),
            result(3, "tv", "2023-01-01")
        )

        assertEquals(2 to true, TmdbMeta.pickBestTmdbMatch(results, isTv = true, year = 2024))
    }
}
