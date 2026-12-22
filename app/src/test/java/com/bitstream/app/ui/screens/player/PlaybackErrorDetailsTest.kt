package com.bitstream.app.ui.screens.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackErrorDetailsTest {
    @Test
    fun includesDeviceErrorAndRedactedStream() {
        val details = formatPlaybackErrorDetails(
            device = "App: Bitstream 1.0\nAndroid: 15",
            codeName = "ERROR_CODE_IO_BAD_HTTP_STATUS",
            code = 2004,
            message = "Server returned 403 for https://cdn.example/video.mp4?token=secret",
            cause = "HttpDataSourceException: failed at https://cdn.example/video.mp4?sig=secret",
            url = "https://user:pass@cdn.example/video.mp4?token=secret#frag",
            logTail = "12:00:00.000 E Player: failed https://cdn.example/x.mp4?token=secret",
        )

        assertTrue(details.contains("App: Bitstream 1.0"))
        assertTrue(details.contains("Error: ERROR_CODE_IO_BAD_HTTP_STATUS (2004)"))
        assertTrue(details.contains("Stream: https://cdn.example/video.mp4"))
        assertTrue(details.contains("--- recent log ---"))
        assertFalse(details.contains("secret"))
        assertFalse(details.contains("user:pass"))
        assertFalse(details.contains("token="))
    }
}
