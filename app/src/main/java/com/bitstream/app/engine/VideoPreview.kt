package com.bitstream.app.engine

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build
import com.lagradost.cloudstream3.utils.M3u8Helper
import com.lagradost.cloudstream3.utils.M3u8Helper2
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

/**
 * Frame previews for the seek bar.
 *
 * Frames come from [MediaMetadataRetriever] on the stream URL. Opening the source
 * (setDataSource) is the slow, once-per-source step, so [prepare] can warm it up
 * while the drag starts; frames are then decoded from the same retriever. Only a
 * failure to open the source disables previews for that url: a position with no
 * sync frame just yields no image and is retried at the next position.
 */
object VideoPreview {
    /** Frames are reused within this window, so a slow drag is not a decode storm. */
    private const val BUCKET_MS = 2_000L
    private const val CACHE_MAX = 20

    private val mutex = Mutex()
    private val generation = AtomicInteger(0)
    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cache = LinkedHashMap<String, Bitmap>()
    private val failed = mutableSetOf<String>()

    private var retriever: MediaMetadataRetriever? = null
    private var retrieverKey: String? = null

    private data class HlsSegment(val startMs: Long, val endMs: Long, val url: String)

    private var hlsKey: String? = null
    private var hlsSegments: List<HlsSegment> = emptyList()

    /** True once this url could not be opened; the caller can stop asking. */
    suspend fun hasFailed(url: String): Boolean = mutex.withLock { url in failed }

    /**
     * Opens the source ahead of the first frame request, so the first scrub is not
     * stuck behind setDataSource (a network call for a streaming source).
     */
    suspend fun prepare(url: String, headers: Map<String, String>) {
        if (url.isBlank()) return
        generation.incrementAndGet()
        withContext(Dispatchers.IO) {
            mutex.withLock {
                if (url in failed) return@withLock
                try {
                    if (isHls(url)) {
                        ensureHls(url, headers)
                    } else {
                        open(url, headers)
                    }
                } catch (e: Exception) {
                    AppLog.w("Preview", "cannot open source: ${e.message}")
                    failed.add(url)
                }
            }
        }
    }

    /**
     * A frame near [positionMs] for [url], or null when it cannot be decoded.
     * [heightPx] is the height to scale to; the width follows 16:9.
     */
    suspend fun frame(
        url: String,
        headers: Map<String, String>,
        positionMs: Long,
        heightPx: Int
    ): Bitmap? {
        if (url.isBlank() || heightPx <= 0) return null
        generation.incrementAndGet()
        val key = "$url|${heightPx}|${positionMs.coerceAtLeast(0L) / BUCKET_MS}"
        mutex.withLock { cache[key]?.let { return it } }

        return withContext(Dispatchers.IO) {
            mutex.withLock {
                if (url in failed) return@withLock null
                val r: MediaMetadataRetriever
                val timeUs: Long
                if (isHls(url)) {
                    val segments = try {
                        ensureHls(url, headers)
                    } catch (e: Exception) {
                        AppLog.w("Preview", "cannot open HLS source: ${e.message}")
                        failed.add(url)
                        return@withLock null
                    }
                    if (segments.isEmpty()) return@withLock null
                    val target = positionMs.coerceAtLeast(0L)
                    val segment = segments.lastOrNull { target >= it.startMs } ?: segments.first()
                    r = try {
                        open(segment.url, headers)
                    } catch (e: Exception) {
                        AppLog.w("Preview", "cannot open HLS segment: ${e.message}")
                        return@withLock null
                    }
                    timeUs = (target - segment.startMs).coerceIn(
                        0L,
                        (segment.endMs - segment.startMs - 1L).coerceAtLeast(0L)
                    ) * 1000L
                } else {
                    r = try {
                        open(url, headers)
                    } catch (e: Exception) {
                        AppLog.w("Preview", "cannot open source: ${e.message}")
                        failed.add(url)
                        return@withLock null
                    }
                    timeUs = positionMs.coerceAtLeast(0L) * 1000L
                }
                val widthPx = heightPx * 16 / 9
                val bitmap = try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        r.getScaledFrameAtTime(
                            timeUs,
                            MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                            widthPx,
                            heightPx
                        )
                    } else {
                        r.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    }
                } catch (e: Exception) {
                    // Do not disable the source: one position without a frame says
                    // nothing about the rest of the file.
                    AppLog.w("Preview", "frame at ${positionMs}ms failed: ${e.message}")
                    null
                }
                if (bitmap != null) {
                    cache[key] = bitmap
                    while (cache.size > CACHE_MAX) {
                        val oldest = cache.keys.firstOrNull() ?: break
                        cache.remove(oldest)
                    }
                }
                bitmap
            }
        }
    }

    private fun isHls(url: String): Boolean = isHlsUrl(url)

    /**
     * MediaMetadataRetriever cannot open an HLS playlist as a whole. CloudStream
     * solves this by locating the media segment that covers the requested
     * position and extracting a frame from that segment; the same trick is used
     * here for unencrypted playlists.
     */
    private suspend fun ensureHls(url: String, headers: Map<String, String>): List<HlsSegment> {
        val key = "$url|$headers"
        if (hlsKey == key) return hlsSegments
        retriever?.let { runCatching { it.release() } }
        retriever = null
        retrieverKey = null
        val hsl = M3u8Helper2.hslLazy(
            playlistStream = M3u8Helper.M3u8Stream(url, headers = headers),
            selectBest = true,
            requireAudio = false,
        )
        if (hsl.isEncrypted) {
            hlsKey = key
            hlsSegments = emptyList()
            AppLog.w("Preview", "encrypted HLS playlist; previews unavailable")
            return emptyList()
        }
        var start = 0L
        val segments = hsl.allTsLinks.mapNotNull { link ->
            val seconds = link.time ?: return@mapNotNull null
            val duration = (seconds * 1000.0).toLong().coerceAtLeast(1L)
            HlsSegment(start, (start + duration).coerceAtLeast(start + 1L), link.url).also {
                start += duration
            }
        }
        hlsKey = key
        hlsSegments = segments
        AppLog.i("Preview", "HLS source opened with ${segments.size} segments")
        return segments
    }

    /**
     * Releases the decoder when the player is disposed. The cleanup waits for
     * any in-flight frame decode on the same mutex, and is skipped if a new
     * player already started a new generation in the meantime.
     */
    fun release() {
        val token = generation.incrementAndGet()
        cleanupScope.launch {
            mutex.withLock {
                if (generation.get() != token) return@withLock
                runCatching { retriever?.release() }
                retriever = null
                retrieverKey = null
                hlsKey = null
                hlsSegments = emptyList()
                cache.clear()
                failed.clear()
            }
        }
    }

    /** Caller must hold [mutex]. */
    private fun open(url: String, headers: Map<String, String>): MediaMetadataRetriever {
        val key = "$url|$headers"
        retriever?.let { if (retrieverKey == key) return it }
        runCatching { retriever?.release() }
        retriever = null
        retrieverKey = null
        val created = MediaMetadataRetriever()
        try {
            if (headers.isEmpty()) {
                created.setDataSource(url)
            } else {
                created.setDataSource(url, headers)
            }
        } catch (t: Throwable) {
            runCatching { created.release() }
            throw t
        }
        AppLog.i("Preview", "source opened")
        retriever = created
        retrieverKey = key
        return created
    }
}