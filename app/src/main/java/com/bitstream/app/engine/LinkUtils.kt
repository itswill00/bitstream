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

private val MEANINGLESS_LABELS =
    setOf("und", "unknown", "default", "sub", "subs", "subtitle", "subtitles")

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
    // A plain word such as "Imported" or "Forced" says more than a number.
    val plain = track.lang.trim()
    if (plain.length in 2..24 && plain.any { it.isLetter() } &&
        plain.none { it in "./\\_:?=&" } && plain.lowercase() !in MEANINGLESS_LABELS
    ) {
        return plain
    }
    return "Subtitle ${index + 1}"
}

private val URL_IN_TEXT = Regex("""https?://[^\s"'<>]+""")

/**
 * Removes credentials, query tokens and fragments from a URL before it reaches
 * the in-app log or a shared bug report. The error overlay still shows and
 * copies the real stream URL when the user explicitly asks for it.
 */
fun redactUrlForLog(raw: String): String {
    val trimmed = raw.trim()
    val schemeEnd = trimmed.indexOf("://")
    if (schemeEnd <= 0) return trimmed.substringBefore('?').substringBefore('#')
    val afterScheme = trimmed.substring(schemeEnd + 3)
    var authorityEnd = afterScheme.length
    for (i in afterScheme.indices) {
        val c = afterScheme[i]
        if (c == '/' || c == '?' || c == '#') {
            authorityEnd = i
            break
        }
    }
    // Drop "user:password@" before the host.
    val authority = afterScheme.substring(0, authorityEnd).substringAfterLast('@')
    val path = afterScheme.substring(authorityEnd).substringBefore('?').substringBefore('#')
    return trimmed.substring(0, schemeEnd + 3) + authority + path
}

/** Redacts every http(s) URL embedded in a free-form log or error message. */
fun redactUrlsInText(text: String): String =
    URL_IN_TEXT.replace(text) { redactUrlForLog(it.value) }

/** Key used to persist watch progress for a title. */
fun watchKey(apiName: String?, title: String): String = "${apiName ?: "?"}|$title"

private fun urlPath(url: String): String =
    url.substringBefore('#').substringBefore('?').lowercase()

/** True when the URL path names an HLS playlist, including .m3u endpoints. */
fun isHlsUrl(url: String): Boolean {
    val path = urlPath(url)
    return path.endsWith(".m3u8") || path.endsWith(".m3u")
}

/** True when the URL path names a DASH manifest. */
fun isDashUrl(url: String): Boolean = urlPath(url).endsWith(".mpd")

/**
 * Playback type stored in PlayRequest/StreamVariant. Some extensions hand out
 * .m3u or .mpd endpoints without marking the extractor link type; media3 only
 * infers .m3u8 and .mpd itself, so infer them from the path here.
 */
fun playbackTypeFor(url: String, isM3u8: Boolean, isDash: Boolean): String = when {
    isDash || isDashUrl(url) -> "DASH"
    isM3u8 || isHlsUrl(url) -> "M3U8"
    else -> "VIDEO"
}

/** Repairs routes or saved entries whose type predates URL inference. */
fun normalizePlaybackType(type: String?, url: String): String? = when {
    type == "M3U8" || type == "DASH" -> type
    isDashUrl(url) -> "DASH"
    isHlsUrl(url) -> "M3U8"
    else -> type
}
