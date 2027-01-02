package com.bitstream.app.ui.screens.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioTrackOptionsTest {
    private fun candidate(
        handle: String,
        trackIndex: Int,
        label: String? = null,
        lang: String? = null,
        selected: Boolean = false
    ) = AudioTrackCandidate(
        handle = handle,
        trackIndex = trackIndex,
        key = audioTrackKey(null, lang, label),
        label = label,
        lang = lang,
        selected = selected
    )

    @Test
    fun keepsAudioTracksWithTheSameLabelAndLanguage() {
        val options = buildAudioTrackOptions(
            listOf(
                candidate("g", 0, label = "English", lang = "und"),
                candidate("g", 1, label = "English", lang = "und", selected = true)
            )
        ) { "Audio $it" }

        assertEquals(2, options.size)
        assertEquals(listOf("English (1)", "English (2)"), options.map { it.label })
        assertEquals(listOf(0, 1), options.map { it.trackIndex })
        assertEquals(listOf(false, true), options.map { it.selected })
    }

    @Test
    fun keepsTracksThatShareAKeyAndExposesTheirExactIndex() {
        val options = buildAudioTrackOptions(
            listOf(
                candidate("g", 0, lang = "und", selected = true),
                candidate("g", 1, lang = "und")
            )
        ) { "Audio $it" }

        assertEquals(2, options.size)
        assertEquals(options[0].key, options[1].key)
        assertEquals(listOf("und (1)", "und (2)"), options.map { it.label })
        assertTrue(options[0].selected)
        assertEquals(0, options[0].trackIndex)
        assertEquals(1, options[1].trackIndex)
    }

    @Test
    fun numbersUnlabelledTracksInsteadOfDroppingThem() {
        val options = buildAudioTrackOptions(
            listOf(candidate("g", 0), candidate("g", 1))
        ) { "Audio $it" }

        assertEquals(listOf("Audio 1", "Audio 2"), options.map { it.label })
    }

    @Test
    fun audioTrackKeyKeepsNumericPrefixesThatArePartOfTheId() {
        val first = audioTrackKey("1:audio", null, null)
        val second = audioTrackKey("2:audio", null, null)

        assertNotEquals(first, second)
        assertEquals("1:audio", first)
        assertEquals("en|English", audioTrackKey(null, "en", "English"))
    }

    @Test
    fun savedChoiceFindsTheRightTrackWhenKeysRepeat() {
        val options = buildAudioTrackOptions(
            listOf(
                candidate("g", 0, label = null, lang = "und"),
                candidate("g", 1, label = null, lang = "und")
            )
        ) { "Audio $it" }
        val second = options[1]
        assertEquals(second, pickSavedAudioTrack(options, second.key, second.label, second.lang))
        assertEquals(options[0], pickSavedAudioTrack(options, options[0].key, options[0].label, null))
    }

    @Test
    fun preferredLanguagePicksMatchingTrack() {
        val options = buildAudioTrackOptions(
            listOf(
                candidate("g", 0, label = "English", lang = "en"),
                candidate("g", 1, label = "Hindi", lang = "hi")
            )
        ) { "Audio $it" }
        assertEquals(options[1], pickPreferredAudioTrack(options, "hi"))
        assertEquals(options[1], pickPreferredAudioTrack(options, "HI-in"))
        assertEquals(options[0], pickPreferredAudioTrack(options, "en"))
        assertEquals(null, pickPreferredAudioTrack(options, "ja"))
        assertEquals(null, pickPreferredAudioTrack(options, null))
    }

    @Test
    fun preferredLanguageFallsBackToLabel() {
        val options = buildAudioTrackOptions(
            listOf(
                candidate("g", 0, label = "Hindi", lang = null),
                candidate("g", 1, label = "English", lang = null)
            )
        ) { "Audio $it" }
        assertEquals(options[0], pickPreferredAudioTrack(options, "hi"))
    }

    @Test
    fun preferredBaseLanguageMatchesRegionalTracks() {
        val options = buildAudioTrackOptions(
            listOf(
                candidate("g", 0, label = "English", lang = "en"),
                candidate("g", 1, label = "国语", lang = "zh-TW"),
                candidate("g", 2, label = "Português", lang = "pt-BR")
            )
        ) { "Audio $it" }
        assertEquals(options[1], pickPreferredAudioTrack(options, "zh"))
        assertEquals(options[2], pickPreferredAudioTrack(options, "pt"))
        assertEquals(options[2], pickPreferredAudioTrack(options, "pt-br"))
    }

    @Test
    fun savedChoiceFallsBackToLanguage() {
        val options = buildAudioTrackOptions(
            listOf(
                candidate("g", 0, label = "Hindi", lang = "hi"),
                candidate("g", 1, label = "English", lang = "en")
            )
        ) { "Audio $it" }
        val picked = pickSavedAudioTrack(options, key = null, label = "Gone", lang = "en")
        assertEquals(options[1], picked)
    }
}
