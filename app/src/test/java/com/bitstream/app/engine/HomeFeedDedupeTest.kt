package com.bitstream.app.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeFeedDedupeTest {
    private fun item(name: String, url: String = "https://example.test/$name") = LiveResult(
        name = name,
        url = url,
        apiName = "Provider",
        posterUrl = null,
        type = "movie"
    )

    private fun section(name: String, items: List<LiveResult>) =
        HomeSection(name = name, items = items, provider = "Provider")

    @Test
    fun dropsASectionThatRepeatsAnEarlierList() {
        val trending = section("Trending", listOf(item("A"), item("B")))
        val popular = section("Popular Movies", listOf(item("B"), item("A")))

        val result = dedupeHomeSections(listOf(trending, popular))

        assertEquals(listOf("Trending"), result.map { it.name })
        assertEquals(listOf("A", "B"), result.single().items.map { it.name })
    }

    @Test
    fun trimsOverlappingItemsAndKeepsTheNewOnes() {
        val trending = section("Trending", listOf(item("A"), item("B")))
        val popular = section("Popular Movies", listOf(item("B"), item("C")))

        val result = dedupeHomeSections(listOf(trending, popular))

        assertEquals(listOf("Trending", "Popular Movies"), result.map { it.name })
        assertEquals(listOf("A", "B"), result[0].items.map { it.name })
        assertEquals(listOf("C"), result[1].items.map { it.name })
    }

    @Test
    fun removesDuplicateItemsInsideOneSection() {
        val result = dedupeHomeSections(
            listOf(section("Trending", listOf(item("A"), item("A"), item("B"))))
        )

        assertEquals(listOf("A", "B"), result.single().items.map { it.name })
    }
}
