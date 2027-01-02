package com.bitstream.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleLanguagesTest {
    @Test
    fun subdlExceptionsSurviveNormalization() {
        assertEquals("EN_DE", SubtitleLanguages.subdlCode("en-de"))
        assertEquals("EN_DE", SubtitleLanguages.subdlCode("EN_DE"))
        assertEquals("BG_EN", SubtitleLanguages.subdlCode("en-bg"))
        assertEquals("BR_PT", SubtitleLanguages.subdlCode("pt-BR"))
    }

    @Test
    fun plainLanguagesUseUppercaseBaseCode() {
        assertEquals("EN", SubtitleLanguages.subdlCode("en"))
        assertEquals("ID", SubtitleLanguages.subdlCode("id-ID"))
    }

    @Test
    fun `media3 macrolanguage tags normalise to their language`() {
        assertEquals("id", SubtitleLanguages.normalize("ms-ind"))
        assertEquals("id", SubtitleLanguages.normalize("in"))
        assertEquals("hr", SubtitleLanguages.normalize("hbs-hrv"))
        assertEquals("sr", SubtitleLanguages.normalize("hbs-srp"))
        assertEquals("no", SubtitleLanguages.normalize("no-nob"))
    }

    @Test
    fun `selectable languages include hindi and are sorted by native name`() {
        val codes = SubtitleLanguages.selectableCodes
        assertTrue(codes.contains("hi"))
        assertTrue(codes.contains("id"))
        assertTrue(codes.size > 40)
        assertEquals(codes.sortedBy { SubtitleLanguages.nativeName(it).lowercase() }, codes)
    }
}
