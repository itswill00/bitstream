package com.bitstream.app.engine

import com.lagradost.cloudstream3.utils.SubtitleHelper
import java.util.Locale

/** Stable key for a provider/extension language code. Blank means unknown. */
fun sourceLanguageKey(code: String?): String =
    code?.trim()?.lowercase(Locale.ROOT).orEmpty()

/**
 * Human language name with its flag emoji, e.g. "🇮🇩 Indonesian", instead of the
 * raw provider code ("ID"). Falls back to the raw code for unknown tags.
 */
fun sourceLanguageLabel(
    code: String?,
    localizedTo: String? = null,
    unknown: String = "Unknown language"
): String {
    val key = sourceLanguageKey(code)
    if (key.isEmpty()) return unknown
    val raw = code?.trim().orEmpty()
    return SubtitleHelper.getNameNextToFlagEmoji(key, localizedTo)
        ?: SubtitleHelper.fromTagToLanguageName(key, localizedTo)
        ?: raw
}
