package com.bitstream.app.ui.screens.player

/** An audio track handed to the picker builder, with its exact selection handle. */
internal data class AudioTrackCandidate<T>(
    val handle: T,
    val trackIndex: Int,
    val key: String,
    val label: String?,
    val lang: String?,
    val selected: Boolean
)

/**
 * One selectable audio track, tied to the exact group and index that produced
 * it. Selecting through the key alone picked the first track sharing a key,
 * which made duplicate-id or duplicate-language streams impossible to switch.
 */
internal data class AudioTrackOption<T>(
    val handle: T,
    val trackIndex: Int,
    val key: String,
    val label: String,
    val lang: String?,
    val selected: Boolean
)

/**
 * Stable identity for saved audio choices. Unlike subtitles, audio track ids
 * are not index-prefixed by media3, so a leading "1:" is part of the id.
 */
internal fun audioTrackKey(id: String?, language: String?, label: String?): String =
    id?.takeIf { it.isNotBlank() }
        ?: "${language.orEmpty()}|${label.orEmpty()}"

/**
 * Build the audio picker entries without collapsing distinct tracks. Streams
 * commonly carry several tracks with the same label or language (for example
 * two "und" tracks, or stereo and 5.1 mixes both labelled "English"); deduping
 * by label hid them and could even hide the active track, leaving the picker
 * with no checkmark or making it disappear when only one row survived.
 * Duplicate visible labels get a numeric suffix so every row stays distinct.
 */
internal fun <T> buildAudioTrackOptions(
    candidates: List<AudioTrackCandidate<T>>,
    fallbackLabel: (Int) -> String
): List<AudioTrackOption<T>> {
    val raw = candidates.mapIndexed { index, candidate ->
        val label = candidate.label?.takeIf { it.isNotBlank() }
            ?: candidate.lang?.takeIf { it.isNotBlank() }
            ?: fallbackLabel(index + 1)
        AudioTrackOption(
            handle = candidate.handle,
            trackIndex = candidate.trackIndex,
            key = candidate.key,
            label = label,
            lang = candidate.lang,
            selected = candidate.selected
        )
    }
    val counts = raw.groupingBy { it.label.trim().lowercase() }.eachCount()
    if (counts.values.none { it > 1 }) return raw
    val seen = mutableMapOf<String, Int>()
    return raw.map { option ->
        val normalized = option.label.trim().lowercase()
        if ((counts[normalized] ?: 0) <= 1) {
            option
        } else {
            val duplicateNumber = (seen[normalized] ?: 0) + 1
            seen[normalized] = duplicateNumber
            option.copy(label = "${option.label} ($duplicateNumber)")
        }
    }
}
