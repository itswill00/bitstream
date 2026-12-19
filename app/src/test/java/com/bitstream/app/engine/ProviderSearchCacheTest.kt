package com.bitstream.app.engine

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProviderSearchCacheTest {

    @After
    fun tearDown() {
        ProviderSearchCache.clear()
    }

    private fun result(name: String) = LiveResult(
        name = name,
        url = "https://example/$name",
        apiName = "test",
        posterUrl = null,
        type = "movie"
    )

    @Test
    fun returnsCachedResultsUntilExpiry() {
        ProviderSearchCache.put("key", listOf(result("a")), now = 1_000L)
        assertEquals(listOf(result("a")), ProviderSearchCache.get("key", now = 2_000L))
        assertNull(ProviderSearchCache.get("key", now = 1_000L + 6 * 60_000L))
    }

    @Test
    fun cacheKeyNormalisesQueryAndTracksFlags() {
        val base = providerSearchCacheKey("api", "  Show  ", false, "en")
        assertEquals(base, providerSearchCacheKey("api", "show", false, "en"))
        assertNotEquals(base, providerSearchCacheKey("api", "show", true, "en"))
        assertNotEquals(base, providerSearchCacheKey("api", "show", false, "id"))
    }
}
