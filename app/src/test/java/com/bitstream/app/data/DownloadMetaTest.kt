package com.bitstream.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DownloadMetaTest {
    @Test
    fun roundTripsThroughJson() {
        val meta = DownloadMeta(
            title = "Show",
            posterUrl = "https://img/p.jpg",
            apiName = "Provider",
            type = "M3U8",
            key = "Provider|Show",
            resolveData = "ep-2",
            detailUrl = "https://site/show",
            episodes = "[]",
            episodeIndex = 1,
            season = 2,
            episode = 3,
            year = 2020,
            malId = 42,
            headers = "{\"User-Agent\":\"x\"}",
            referer = "https://site/"
        )
        val parsed = DownloadMeta.fromJson(meta.toJson())!!
        assertEquals(meta, parsed)
        val request = parsed.toPlayRequest("https://cdn/video", nsfw = true)
        assertEquals("Show", request.title)
        assertEquals("https://cdn/video", request.url)
        assertEquals("Provider|Show", request.key)
        assertEquals("ep-2", request.resolveData)
        assertEquals(3, request.episode)
        assertEquals(true, request.isNsfw)
        // A JSON null or a missing title is not metadata.
        assertNull(DownloadMeta.fromJson(null))
        assertNull(DownloadMeta.fromJson(JSONObject().put("title", JSONObject.NULL).toString()))
    }
}
