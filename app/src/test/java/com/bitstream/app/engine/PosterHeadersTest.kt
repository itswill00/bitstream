package com.bitstream.app.engine

import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PosterHeadersTest {
    private fun request(url: String, referer: String? = null) =
        Request.Builder().url(url).apply { referer?.let { header("Referer", it) } }.build()

    @Test
    fun rememberedHeadersFollowTheAddress() {
        PosterHeaders.remember("https://example.com/a poster.jpg", mapOf("Referer" to "https://site/"))
        val sent = PosterHeaders.apply(request("https://example.com/a%20poster.jpg"))
        assertEquals("https://site/", sent.header("Referer"))
        assertNull(PosterHeaders.apply(request("https://example.com/other.jpg")).header("Referer"))
    }

    @Test
    fun existingAndBrokenHeadersAreLeftAlone() {
        PosterHeaders.remember(
            "https://example.com/b.jpg",
            mapOf("Referer" to "https://site/", "Bad Name" to "x\n")
        )
        val sent = PosterHeaders.apply(request("https://example.com/b.jpg", referer = "https://own/"))
        assertEquals("https://own/", sent.header("Referer"))
        assertNull(sent.header("Bad Name"))
    }
}
