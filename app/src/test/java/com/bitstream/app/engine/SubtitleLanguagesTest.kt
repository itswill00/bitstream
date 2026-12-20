package com.bitstream.app.engine

import org.junit.Assert.assertEquals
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
}
