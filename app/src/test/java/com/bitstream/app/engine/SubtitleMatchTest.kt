package com.bitstream.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SubtitleMatchTest {

    private fun hit(name: String, release: String?) = SubtitleHit(
        providerId = "test",
        providerName = "Test",
        token = name,
        language = "en",
        name = name,
        release = release
    )

    @Test
    fun extractsReleaseNameFromUrl() {
        val url = "https://cdn.example/show/Show.S01E01.1080p.WEB-DL.x264-GROUP.mkv?token=1"
        assertEquals("Show.S01E01.1080p.WEB-DL.x264-GROUP", releaseHintFromUrl(url))
    }

    @Test
    fun ignoresGenericManifestNames() {
        assertNull(releaseHintFromUrl("https://cdn.example/hls/master.m3u8"))
        assertNull(releaseHintFromUrl("https://cdn.example/video/index.m3u8"))
        assertNull(releaseHintFromUrl("https://cdn.example/a.mp4"))
    }

    @Test
    fun scoresSharedReleaseTokens() {
        val hint = "Show.S01E01.1080p.WEB-DL.x264-GROUP"
        val exact = hit("Show S01E01", "Show.S01E01.1080p.WEB-DL.x264-GROUP")
        val other = hit("Show S01E01", "Show.S01E01.720p.HDTV")
        assertEquals(7, releaseMatchScore(hint, exact))
        assertEquals(2, releaseMatchScore(hint, other))
        assertEquals(0, releaseMatchScore(null, exact))
    }
}
