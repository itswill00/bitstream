package com.bitstream.app.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class SubSourceTest {
    @Test
    fun `season and episode are parsed case insensitively`() {
        assertEquals(2 to 5, SubSource.parseSeasonEpisode("Show.S02E05.1080p"))
        assertEquals(1 to 3, SubSource.parseSeasonEpisode("Show.s01e03"))
        assertEquals(4 to 12, SubSource.parseSeasonEpisode("Show 4x12 WEB"))
        assertEquals(null to 7, SubSource.parseSeasonEpisode("Show E07"))
        assertEquals(null to null, SubSource.parseSeasonEpisode("Show 2024"))
    }
}
