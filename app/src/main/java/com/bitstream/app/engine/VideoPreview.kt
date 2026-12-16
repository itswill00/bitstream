package com.bitstream.app.engine

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Frame previews for the seek bar.
 *
 * Frames are decoded with [MediaMetadataRetriever] straight from the stream URL,
 * which covers progressive files and single-file streams. A segmented live stream
 * cannot be seeked this way, so a failed url is remembered and the preview is
 * skipped for the rest of the session instead of being retried on every scrub.
 *
 * One retriever is reused per source (opening one per frame would download the
 * source again), and decoded frames are cached in a small window so a slow drag
 * does not decode a frame per pixel.
 */
object VideoPreview {
    /** Frames are reused within this window, so a slow drag is not a decode storm. */
    private const val BUCKET_MS = 2_000L
    private const val CACHE_MAX = 20

    private val mutex = Mutex()
    private val cache = LinkedHashMap<String, Bitmap>()
    private val failed = mutableSetOf<String>()

    private var retriever: MediaMetadataRetriever? = null
    private var retrieverKey: String? = null

    /** True once this url failed to decode; the caller should stop asking. */
    suspend fun hasFailed(url: String): Boolean = mutex.withLock { url in failed }

    /**
     * A frame near [positionMs] for [url], or null when it cannot be decoded.
     * [heightPx] is the height to scale to; the width follows 16:9.
     */
    suspend fun frame(
        context: Context,
        url: String,
        headers: Map<String, String>,
        positionMs: Long,
        heightPx: Int
    ): Bitmap? {
        if (url.isBlank() || heightPx <= 0) return null
        val key = "$url|${positionMs.coerceAtLeast(0L) / BUCKET_MS}"
        mutex.withLock {
            cache[key]?.let { return it }
            if (url in failed) return null
        }

        val bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val r = mutex.withLock { retrieverFor(url, headers) }
                val timeUs = positionMs.coerceAtLeast(0L) * 1000L
                val widthPx = heightPx * 16 / 9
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
            }.getOrNull()
        }

        if (bitmap == null) {
            mutex.withLock { failed.add(url) }
            return null
        }
        mutex.withLock {
            cache[key] = bitmap
            while (cache.size > CACHE_MAX) {
                val oldest = cache.keys.firstOrNull() ?: break
                cache.remove(oldest)
            }
        }
        return bitmap
    }

    /** Releases the decoder; call when the player is disposed. */
    fun release() {
        runCatching { retriever?.release() }
        retriever = null
        retrieverKey = null
        cache.clear()
        failed.clear()
    }

    private fun retrieverFor(url: String, headers: Map<String, String>): MediaMetadataRetriever {
        val key = "$url|$headers"
        val existing = retriever
        if (existing != null && retrieverKey == key) return existing
        runCatching { existing?.release() }
        val created = MediaMetadataRetriever()
        if (headers.isEmpty()) {
            created.setDataSource(url)
        } else {
            created.setDataSource(url, headers)
        }
        retriever = created
        retrieverKey = key
        return created
    }
}
