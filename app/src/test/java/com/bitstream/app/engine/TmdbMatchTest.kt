package com.bitstream.app.engine

import com.lagradost.cloudstream3.Actor
import com.lagradost.cloudstream3.ActorData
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

    @Test
    fun emptyProviderCastUsesTmdbCastWithPhotos() {
        val tmdb = listOf(ActorData(Actor("Jane Doe", "https://img/jane.jpg"), roleString = "Lead"))
        assertEquals(tmdb, TmdbMeta.mergeCast(emptyList(), tmdb))
    }

    @Test
    fun fillsMissingProviderPhotosByNameIgnoringPunctuation() {
        val provider = listOf(ActorData(Actor("Robert Downey Jr.", null), roleString = "Tony Stark"))
        val tmdb = listOf(
            ActorData(Actor("Robert Downey Jr", "https://img/rdj.jpg"), roleString = "Tony Stark")
        )
        val merged = TmdbMeta.mergeCast(provider, tmdb)
        assertEquals(1, merged.size)
        assertEquals("https://img/rdj.jpg", merged.first().actor.image)
        assertEquals("Tony Stark", merged.first().roleString)
    }

    @Test
    fun keepsProviderPhotoWhenItAlreadyExists() {
        val provider = listOf(ActorData(Actor("Jane Doe", "https://provider/jane.jpg")))
        val tmdb = listOf(ActorData(Actor("Jane Doe", "https://tmdb/jane.jpg")))
        val merged = TmdbMeta.mergeCast(provider, tmdb)
        assertEquals("https://provider/jane.jpg", merged.first().actor.image)
    }

    @Test
    fun fallsBackToTmdbCastWhenNoProviderPhotoCanBeFilled() {
        val provider = listOf(ActorData(Actor("Unknown Local Name", null)))
        val tmdb = listOf(ActorData(Actor("Jane Doe", "https://tmdb/jane.jpg")))
        assertEquals(tmdb, TmdbMeta.mergeCast(provider, tmdb))
    }
}
