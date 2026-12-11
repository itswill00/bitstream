package com.bitstream.app.engine

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.Consumer
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.text.CuesWithTiming
import androidx.media3.extractor.text.SubtitleParser
import androidx.media3.extractor.text.ssa.SsaParser
import androidx.media3.extractor.text.subrip.SubripParser
import androidx.media3.extractor.text.ttml.TtmlParser
import androidx.media3.extractor.text.webvtt.WebvttParser
import com.lagradost.cloudstream3.app
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One subtitle line with its timing, used by the sync screen. */
data class SubtitleCue(
    val startMs: Long,
    val durationMs: Long,
    val text: String
) {
    val endMs: Long get() = startMs + durationMs
}

/**
 * Reads a side-loaded subtitle and returns its cues (best effort). Used to show
 * the subtitle list in the sync screen, like CloudStream's offset dialog.
 */
object SubtitleCues {

    suspend fun load(
        context: Context,
        url: String,
        headers: Map<String, String> = emptyMap()
    ): List<SubtitleCue> = withContext(Dispatchers.IO) {
        runCatching {
            val text = read(context, url, headers) ?: return@runCatching emptyList()
            parse(text)
        }.getOrDefault(emptyList())
    }

    private suspend fun read(context: Context, url: String, headers: Map<String, String>): String? =
        runCatching {
            if (url.startsWith("content://")) {
                context.contentResolver.openInputStream(Uri.parse(url))?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                }
            } else {
                app.get(url, headers = headers).text
            }
        }.getOrNull()

    private fun parserFor(text: String): SubtitleParser? {
        val trimmed = text.trimStart('\uFEFF', '\u200B', ' ', '\n', '\r', '\t')
        return when {
            trimmed.take(16).contains("WEBVTT", ignoreCase = true) -> WebvttParser()
            trimmed.startsWith("<?xml", ignoreCase = true) || trimmed.startsWith("<tt", true) ->
                TtmlParser()
            trimmed.startsWith("[Script Info]", true) ||
                trimmed.startsWith("Title:", true) ||
                trimmed.startsWith("[V4", true) -> SsaParser()
            else -> SubripParser()
        }
    }

    @OptIn(UnstableApi::class)
    fun parse(text: String): List<SubtitleCue> {
        // HLS subtitle playlists (already cues) cannot be re-parsed as a file.
        if (text.contains("#EXTM3U")) return emptyList()
        val parser = parserFor(text) ?: return emptyList()
        val bytes = text.toByteArray(Charsets.UTF_8)
        val out = mutableListOf<SubtitleCue>()
        runCatching {
            parser.parse(
                bytes,
                0,
                bytes.size,
                SubtitleParser.OutputOptions.allCues(),
                Consumer { cuesWithTiming: CuesWithTiming ->
                    val line = cuesWithTiming.cues
                        .joinToString("\n") { it.text?.toString().orEmpty() }
                        .trim()
                    if (line.isNotEmpty()) {
                        out.add(
                            SubtitleCue(
                                startMs = cuesWithTiming.startTimeUs / 1000,
                                durationMs = (cuesWithTiming.durationUs / 1000).coerceAtLeast(0),
                                text = line
                            )
                        )
                    }
                }
            )
        }
        return out.sortedBy { it.startMs }
    }
}
