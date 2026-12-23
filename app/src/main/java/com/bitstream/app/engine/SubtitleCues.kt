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
import java.util.concurrent.ConcurrentHashMap

/** One subtitle line with its timing, used by the sync screen. */
data class SubtitleCue(
    val startMs: Long,
    val durationMs: Long,
    val text: String
) {
    val endMs: Long get() = startMs + durationMs
}

/**
 * The line to show for [positionMs], with the per-title [offsetMs] added. The
 * offset is what the sync screen edits: a positive delay adds to the position,
 * so the line appears earlier. Cues without a duration stay up until the next
 * one, which is how side-loaded SRT files usually end.
 *
 * Kept as a plain function so the timing rule can be tested without the player.
 */
fun subtitleLineAt(cues: List<SubtitleCue>, positionMs: Long, offsetMs: Long): SubtitleCue? {
    val at = positionMs + offsetMs
    // Only the last cue that started can be on screen. An earlier open-ended cue
    // must not resurface after a later timed cue has already ended.
    val index = cues.indexOfLast { it.startMs <= at }
    if (index < 0) return null
    val cue = cues[index]
    return if (cue.durationMs <= 0L || at < cue.endMs) cue else null
}

/**
 * Reads a side-loaded subtitle and returns its cues (best effort). Used to show
 * the subtitle list in the sync screen, like CloudStream's offset dialog.
 */
object SubtitleCues {
    private const val MAX_CACHE = 4

    /** Re-selecting or re-opening sync for the same file should not re-download it. */
    private val cache = ConcurrentHashMap<String, List<SubtitleCue>>()

    fun clearCache() {
        cache.clear()
    }

    suspend fun load(
        context: Context,
        url: String,
        headers: Map<String, String> = emptyMap()
    ): List<SubtitleCue> = withContext(Dispatchers.IO) {
        cache[url]?.let { return@withContext it }
        val cues = catchingCancellation {
            val text = read(context, url, headers) ?: return@catchingCancellation emptyList()
            parse(text)
        }.getOrDefault(emptyList())
        if (cues.isNotEmpty()) {
            if (cache.size >= MAX_CACHE && !cache.containsKey(url)) cache.clear()
            cache[url] = cues
        }
        cues
    }

    private suspend fun read(context: Context, url: String, headers: Map<String, String>): String? =
        catchingCancellation {
            when {
                url.startsWith("content://") -> {
                    context.contentResolver.openInputStream(Uri.parse(url))?.use {
                        SubtitleFiles.readLimited(it)?.toString(Charsets.UTF_8)
                    }
                }
                url.startsWith("file://") -> {
                    val path = Uri.parse(url).path ?: return@catchingCancellation null
                    java.io.File(path).inputStream().use {
                        SubtitleFiles.readLimited(it)?.toString(Charsets.UTF_8)
                    }
                }
                else -> {
                    val body = app.get(url, headers = headers).okhttpResponse.body
                    SubtitleFiles.readLimited(body)?.toString(Charsets.UTF_8)
                }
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
