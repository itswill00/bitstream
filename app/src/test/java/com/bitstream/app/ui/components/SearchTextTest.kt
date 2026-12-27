package com.bitstream.app.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTextTest {
    @Test
    fun wordBreaksAndAccentsDoNotMatter() {
        val title = foldForSearch("Spider-Man: Amélie")
        assertTrue(title.matchesFolded(foldForSearch("spiderman")))
        assertTrue(title.matchesFolded(foldForSearch("spider man")))
        assertTrue(title.matchesFolded(foldForSearch("amelie")))
        assertFalse(title.matchesFolded(foldForSearch("batman")))
    }
}
