package com.bitstream.app.engine

import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.utils.SubtitleHelper

private const val FIELD = "\u0002"
private const val LINE = "\n"

fun encodeHeaders(headers: Map<String, String>): String? =
    if (headers.isEmpty()) null
    else headers.entries.joinToString(LINE) { "${it.key}:${it.value}" }

fun decodeHeaders(encoded: String?): Map<String, String> =
    encoded?.lines()?.mapNotNull {
        val i = it.indexOf(':')
        if (i <= 0) null else it.substring(0, i) to it.substring(i + 1)
    }?.toMap() ?: emptyMap()

/** A subtitle track carried between the detail page and the player. */
data class SubtitleTrack(
    val url: String,
    val lang: String,
    val langTag: String?
)

fun encodeSubtitles(list: List<SubtitleFile>): String? =
    if (list.isEmpty()) null
    else list.joinToString(LINE) { "${it.url}$FIELD${it.lang}$FIELD${it.langTag.orEmpty()}" }

fun decodeSubtitles(encoded: String?): List<SubtitleTrack> =
    encoded?.lines()?.mapNotNull { line ->
        val parts = line.split(FIELD)
        when (parts.size) {
            3 -> SubtitleTrack(parts[0], parts[1], parts[2].ifBlank { null })
            2 -> SubtitleTrack(parts[0], parts[1], null) // legacy format
            else -> null
        }
    } ?: emptyList()

private val LANGUAGE_HINTS = listOf(
    "english" to "English", "indonesia" to "Indonesian", "malay" to "Malay",
    "spanish" to "Spanish", "french" to "French", "german" to "German",
    "arabic" to "Arabic", "portuguese" to "Portuguese", "italian" to "Italian",
    "hindi" to "Hindi", "japanese" to "Japanese", "korean" to "Korean",
    "chinese" to "Chinese", "russian" to "Russian", "turkish" to "Turkish",
    "tamil" to "Tamil", "telugu" to "Telugu", "thai" to "Thai",
    "vietnamese" to "Vietnamese", "dutch" to "Dutch", "polish" to "Polish",
    "_en" to "English", "_id" to "Indonesian", "_in" to "Indonesian",
    "_es" to "Spanish", "_fr" to "French", "_de" to "German", "_ar" to "Arabic",
    "_pt" to "Portuguese", "_it" to "Italian", "_hi" to "Hindi",
    "_ja" to "Japanese", "_ko" to "Korean", "_zh" to "Chinese", "_ru" to "Russian"
)

/**
 * Human-friendly subtitle label.
 *
 * Providers often put a filename or domain in `lang` (e.g. `moviesdrive.mov`),
 * so we resolve a real language name from the language tag/name first, then
 * from language hints in the URL or the raw string, and only fall back to a
 * numbered "Subtitle N" when nothing usable is found.
 */
fun subtitleDisplayLabel(track: SubtitleTrack, index: Int): String {
    val tag = track.langTag?.takeIf { it.isNotBlank() }
        ?: SubtitleHelper.fromLanguageToTagIETF(track.lang)
    if (tag != null) {
        SubtitleHelper.fromTagToLanguageName(tag)?.takeIf { it.isNotBlank() }?.let { return it }
    }
    if (track.lang.isNotBlank() && SubtitleHelper.fromLanguageToTagIETF(track.lang) != null) {
        return track.lang
    }
    val haystacks = listOf(
        track.url.substringAfterLast('/').substringBefore('?').lowercase(),
        track.lang.lowercase()
    )
    haystacks.forEach { hay ->
        LANGUAGE_HINTS.firstOrNull { hay.contains(it.first) }?.let { return it.second }
    }
    return "Subtitle ${index + 1}"
}

/** Key used to persist watch progress for a title. */
fun watchKey(apiName: String?, title: String): String = "${apiName ?: "?"}|$title"
