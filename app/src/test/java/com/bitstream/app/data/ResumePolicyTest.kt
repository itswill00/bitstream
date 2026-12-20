package com.bitstream.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ResumePolicyTest {
    private fun watch(positionMs: Long, durationMs: Long = 600_000L) = WatchEntry(
        key = "provider|show",
        title = "Show",
        url = "https://example.test/stream",
        referer = null,
        headers = null,
        posterUrl = null,
        apiName = "provider",
        positionMs = positionMs,
        durationMs = durationMs,
        updatedAt = 1L
    )

    @Test
    fun matchingWatchEntryWinsOverPerEpisodeProgress() {
        assertEquals(
            120_000L,
            ResumePolicy.positionMs(
                watchEntry = watch(120_000L),
                matchesWatchEntry = true,
                episodeProgress = EpisodeProgress(60_000L, 600_000L)
            )
        )
    }

    @Test
    fun otherEpisodeFallsBackToItsOwnProgress() {
        assertEquals(
            60_000L,
            ResumePolicy.positionMs(
                watchEntry = watch(120_000L),
                matchesWatchEntry = false,
                episodeProgress = EpisodeProgress(60_000L, 600_000L)
            )
        )
    }

    @Test
    fun finishedProgressDoesNotResume() {
        assertNull(
            ResumePolicy.positionMs(
                watchEntry = watch(590_000L),
                matchesWatchEntry = true,
                episodeProgress = EpisodeProgress(590_000L, 600_000L)
            )
        )
        assertNull(
            ResumePolicy.positionMs(
                watchEntry = null,
                matchesWatchEntry = false,
                episodeProgress = EpisodeProgress(1L, 1L)
            )
        )
    }

    @Test
    fun tinyPositionsStartFromTheBeginning() {
        assertNull(
            ResumePolicy.positionMs(
                watchEntry = watch(2_000L),
                matchesWatchEntry = true,
                episodeProgress = EpisodeProgress(3_000L, 600_000L)
            )
        )
    }
}
