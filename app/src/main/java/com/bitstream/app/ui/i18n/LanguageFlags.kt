package com.bitstream.app.ui.i18n

import com.lagradost.cloudstream3.utils.SubtitleHelper

/**
 * Flag emoji for a subtitle / audio language value.
 *
 * Providers hand us anything: an IETF tag ("pt-BR"), an ISO 639-1 code ("en"),
 * an ISO 639-2/3 code ("ind"), an OpenSubtitles code, or a full language name
 * (sometimes even a filename). The value is normalised through the CloudStream
 * language tables before asking for the flag, so far more languages resolve than
 * with a hand-written map, and the flags stay consistent with CloudStream.
 *
 * Returns null when nothing can be resolved; callers then fall back to a code.
 */
fun flagForLanguage(lang: String?): String? {
    val value = lang?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    // Two-letter codes, region tags (pt-BR, zh-hant-TW) and country codes
    // resolve directly against the language table.
    SubtitleHelper.getFlagFromIso(value)?.let { return it }
    // ISO 639-2/3 or OpenSubtitles code -> IETF tag -> flag.
    SubtitleHelper.fromCodeToLangTagIETF(value)?.let { tag ->
        SubtitleHelper.getFlagFromIso(tag)?.let { return it }
    }
    // Full language name (or a messy filename) -> IETF tag -> flag.
    SubtitleHelper.fromLanguageToTagIETF(value, halfMatch = true)?.let { tag ->
        SubtitleHelper.getFlagFromIso(tag)?.let { return it }
    }
    return null
}

/**
 * Short code shown when there is no flag: resolved from a language name or code
 * so a value like "Indonesia" becomes "ID" instead of "IN".
 */
fun languageCodeLabel(lang: String?): String {
    val value = lang?.trim()?.takeIf { it.isNotEmpty() } ?: return ""
    return SubtitleHelper.fromLanguageToTagIETF(value)
        ?.take(2)
        ?.uppercase()
        ?: SubtitleHelper.fromCodeToLangTagIETF(value)?.take(2)?.uppercase()
        ?: value.take(2).uppercase()
}
