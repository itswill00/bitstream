package com.bitstream.app.ui.screens.player

import com.bitstream.app.engine.SubtitleLanguages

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

/**
 * Finds the first track matching the preferred audio language, comparing both
 * the track's language tag and its visible label so tracks that only expose a
 * language name still match.
 */
internal fun <T> pickPreferredAudioTrack(
    options: List<AudioTrackOption<T>>,
    preferredLang: String?
): AudioTrackOption<T>? {
    val wanted = SubtitleLanguages.normalize(preferredLang) ?: return null
    // Compare base codes: normalize keeps regional tags like zh-cn and pt-br
    // whole, while the picker offers the 2-letter code, so zh must still match
    // zh-TW and pt must match pt-BR.
    val wantedBase = wanted.take(2)
    options.firstOrNull { option ->
        option.lang?.let { SubtitleLanguages.normalize(it)?.take(2) } == wantedBase
    }?.let { return it }
    // Fall back to the label, matching against the English name plus the name in
    // the app language and in the language itself, since labels are not always
    // in English.
    val names = mutableSetOf<String>()
    listOf(
        SubtitleLanguages.englishName(preferredLang),
        SubtitleLanguages.displayName(preferredLang),
        preferredLang?.let { SubtitleLanguages.nativeName(it) }
    ).forEach { name ->
        name?.lowercase()?.let { names += it }
    }
    if (names.isEmpty()) return null
    return options.firstOrNull { option ->
        names.any { name -> option.label.lowercase().contains(name) }
    }
}

/**
 * Finds the remembered track among [options]. A key is only trusted when it
 * identifies one track: streams with several unlabelled tracks can share a key,
 * and then the visible label (which the picker numbers) tells them apart.
 */
internal fun <T> pickSavedAudioTrack(
    options: List<AudioTrackOption<T>>,
    key: String?,
    label: String?,
    lang: String?
): AudioTrackOption<T>? {
    if (key == null && label == null && lang == null) return null
    fun byLabel() = label?.trim()?.takeIf { it.isNotEmpty() }?.let { wanted ->
        options.firstOrNull { it.label.trim().equals(wanted, ignoreCase = true) }
    }
    fun byLang() = lang?.takeIf { it.isNotBlank() }?.let { wanted ->
        options.firstOrNull { it.lang?.equals(wanted, ignoreCase = true) == true }
    }
    val sameKey = if (key != null) options.filter { it.key == key } else emptyList()
    return when {
        sameKey.size == 1 -> sameKey[0]
        sameKey.size > 1 -> sameKey.firstOrNull {
            label != null && it.label.trim().equals(label.trim(), ignoreCase = true)
        } ?: byLabel() ?: sameKey.firstOrNull {
            lang != null && it.lang?.equals(lang, ignoreCase = true) == true
        } ?: sameKey[0]
        else -> byLabel() ?: byLang()
    }
}
