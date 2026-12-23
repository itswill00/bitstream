package com.bitstream.app.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class ProviderCategoriesTest {
    @Test
    fun classifiesSinglePurposeProviders() {
        assertEquals("indonesian", ProviderCategories.categoryFor(listOf("Movie"), "id"))
        assertEquals("anime", ProviderCategories.categoryFor(listOf("Anime", "Movie"), "ja"))
        assertEquals("asian", ProviderCategories.categoryFor(listOf("AsianDrama", "TvSeries"), null))
        assertEquals("movies", ProviderCategories.categoryFor(listOf("Movie", "TvSeries"), "en"))
        assertEquals("other", ProviderCategories.categoryFor(emptyList(), null))
    }

    @Test
    fun wideProvidersGoToMultiInsteadOfSmallerBuckets() {
        assertEquals(
            "multi",
            ProviderCategories.categoryFor(listOf("Movie", "TvSeries", "Anime", "AsianDrama"), "en")
        )
        assertEquals(
            "multi",
            ProviderCategories.categoryFor(listOf("Movie", "TvSeries", "Cartoon", "Documentary"), null)
        )
    }

    @Test
    fun describeKeepsAtMostThreeLabels() {
        assertEquals(
            listOf("anime", "asian", "movies"),
            ProviderCategories.describe(listOf("Anime", "AsianDrama", "Movie", "TvSeries", "Cartoon"))
        )
        assertEquals(emptyList<String>(), ProviderCategories.describe(emptyList()))
    }
}
