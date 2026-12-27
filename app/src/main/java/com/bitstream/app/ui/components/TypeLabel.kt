package com.bitstream.app.ui.components

import androidx.compose.runtime.Composable
import com.bitstream.app.ui.i18n.LocalStrings

/**
 * Providers describe a title with a CloudStream `TvType` name such as "TvSeries"
 * or "AnimeMovie". Those are internal identifiers, so they are mapped to the
 * short label the app shows instead of being printed raw. Types the app has no
 * bucket for (Music, Podcast, ...) fall back to the identifier with its camel
 * humps spaced out, which still reads better than the enum name.
 */
@Composable
fun typeLabel(type: String?): String? {
    val s = LocalStrings.current
    val value = type?.takeIf { it.isNotBlank() } ?: return null
    return when (value) {
        "Anime", "AnimeMovie", "OVA", "ONA" -> s.extra.typeAnime
        "TvSeries", "AsianDrama", "Cartoon", "Documentary" -> s.extra.typeSeries
        "Live" -> s.extra4.sourceTypeLive
        // "Others" says nothing useful, so no label is shown for it.
        "Others" -> null
        "Movie", "Torrent", "Video" -> s.extra.typeMovie
        else -> if (com.bitstream.app.engine.isNsfwType(value)) {
            s.extra4.nsfwLabel
        } else {
            SPACED_CAMEL.replace(value, "$1 $2")
        }
    }
}

private val SPACED_CAMEL = Regex("([a-z])([A-Z])")
