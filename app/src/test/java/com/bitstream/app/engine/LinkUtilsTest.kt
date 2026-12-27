package com.bitstream.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkUtilsTest {
    @Test
    fun recognizesM3uAndM3u8Paths() {
        assertTrue(isHlsUrl("https://cdn.example/master.m3u8?token=abc"))
        assertTrue(isHlsUrl("https://cdn.example/live/channel.m3u"))
        assertFalse(isHlsUrl("https://cdn.example/movie.mp4?m3u=1"))
    }

    @Test
    fun infersPlaybackTypeWhenExtensionLeavesItAsVideo() {
        assertEquals(
            "M3U8",
            playbackTypeFor("https://cdn.example/live/channel.m3u", isM3u8 = false, isDash = false)
        )
        assertEquals(
            "M3U8",
            playbackTypeFor("https://cdn.example/master.m3u8", isM3u8 = false, isDash = false)
        )
        assertEquals(
            "DASH",
            playbackTypeFor("https://cdn.example/manifest.mpd", isM3u8 = false, isDash = false)
        )
        assertEquals(
            "VIDEO",
            playbackTypeFor("https://cdn.example/movie.mp4", isM3u8 = false, isDash = false)
        )
    }

    @Test
    fun redactsUrlSecretsBeforeLogging() {
        assertEquals(
            "https://cdn.example/live/master.m3u8",
            redactUrlForLog("https://cdn.example/live/master.m3u8?token=secret#frag")
        )
        assertEquals(
            "https://cdn.example/movie.mp4",
            redactUrlForLog("https://user:pass@cdn.example/movie.mp4?key=abc")
        )
        assertEquals(
            "failed https://cdn.example/x.m3u8",
            redactUrlsInText("failed https://cdn.example/x.m3u8?token=abc")
        )
    }

    @Test
    fun normalizesOldSavedTypes() {
        assertEquals(
            "M3U8",
            normalizePlaybackType("VIDEO", "https://cdn.example/live/channel.m3u")
        )
        assertEquals(
            "DASH",
            normalizePlaybackType(null, "https://cdn.example/manifest.mpd")
        )
        assertEquals("VIDEO", normalizePlaybackType("VIDEO", "https://cdn.example/movie.mp4"))
    }

    @Test
    fun plainLabelsBeatNumbers() {
        val imported = SubtitleTrack("content://x/imported_1.srt", "Imported", null)
        assertEquals("Imported", subtitleDisplayLabel(imported, 0))
        val file = SubtitleTrack("https://x/a.srt", "moviesdrive.mov", null)
        assertEquals("Subtitle 2", subtitleDisplayLabel(file, 1))
        val unknown = SubtitleTrack("https://x/b.srt", "und", null)
        assertEquals("Subtitle 3", subtitleDisplayLabel(unknown, 2))
    }
}
