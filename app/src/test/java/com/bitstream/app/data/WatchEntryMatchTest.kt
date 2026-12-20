package com.bitstream.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchEntryMatchTest {
    private fun entry(
        resolveData: String? = "episode-data",
        season: Int? = 1,
        episode: Int? = 2
    ) = WatchEntry(
        key = "provider|show",
        title = "Show",
        url = "https://example.test/stream",
        referer = null,
        headers = null,
        posterUrl = null,
        apiName = "provider",
        positionMs = 60_000L,
        durationMs = 600_000L,
        updatedAt = 1L,
        resolveData = resolveData,
        season = season,
        episode = episode
    )

    @Test
    fun resolveDataIdentifiesTheEpisode() {
        assertTrue(entry().matchesEpisode("episode-data", 1, 2))
        assertFalse(entry().matchesEpisode("other-dub", 1, 2))
    }

    @Test
    fun seasonAndEpisodeMatchOlderEntriesWithoutResolveData() {
        assertTrue(entry(resolveData = null).matchesEpisode("any", 1, 2))
        assertFalse(entry(resolveData = null).matchesEpisode("any", 1, 3))
    }

    @Test
    fun missingMetadataDoesNotMatchByNumberAlone() {
        assertFalse(entry(resolveData = null, season = null, episode = null).matchesEpisode("any", 1, 2))
    }
}
