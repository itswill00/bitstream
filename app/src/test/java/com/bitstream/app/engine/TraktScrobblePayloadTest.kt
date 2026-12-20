package com.bitstream.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TraktScrobblePayloadTest {
    @Test
    fun tvWithoutSeasonOrEpisodeIsNotSentAsAMovie() {
        assertNull(Trakt.scrobblePayload(42, isTv = true, season = null, episode = 3, progress = 50f))
        assertNull(Trakt.scrobblePayload(42, isTv = true, season = 1, episode = null, progress = 50f))
    }

    @Test
    fun tvWithEpisodeIdentitySendsShowAndEpisode() {
        val payload = Trakt.scrobblePayload(42, isTv = true, season = 2, episode = 5, progress = 120f)
        assertNotNull(payload)
        assertEquals(42, payload!!.getJSONObject("show").getJSONObject("ids").getInt("tmdb"))
        assertEquals(2, payload.getJSONObject("episode").getInt("season"))
        assertEquals(5, payload.getJSONObject("episode").getInt("number"))
        assertEquals(100.0, payload.getDouble("progress"), 0.001)
        assertTrue(!payload.has("movie"))
    }

    @Test
    fun movieSendsMovie() {
        val payload = Trakt.scrobblePayload(7, isTv = false, season = null, episode = null, progress = 12f)
        assertNotNull(payload)
        assertEquals(7, payload!!.getJSONObject("movie").getJSONObject("ids").getInt("tmdb"))
        assertEquals(12.0, payload.getDouble("progress"), 0.001)
    }
}
