package com.bitstream.app.engine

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
    private val cache = LinkedHashMap<String, Bitmap>()
    private val failed = mutableSetOf<String>()

    private var retriever: MediaMetadataRetriever? = null
    private var retrieverKey: String? = null

    /** True once this url could not be opened; the caller can stop asking. */
    suspend fun hasFailed(url: String): Boolean = mutex.withLock { url in failed }

    /**
     * Opens the source ahead of the first frame request, so the first scrub is not
     * stuck behind setDataSource (a network call for a streaming source).
     */
    suspend fun prepare(url: String, headers: Map<String, String>) {
        if (url.isBlank()) return
        withContext(Dispatchers.IO) {
            mutex.withLock {
                if (url in failed) return@withLock
                try {
                    open(url, headers)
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
        val key = "$url|${positionMs.coerceAtLeast(0L) / BUCKET_MS}"
        mutex.withLock { cache[key]?.let { return it } }

        return withContext(Dispatchers.IO) {
            mutex.withLock {
                if (url in failed) return@withLock null
                val r = try {
                    open(url, headers)
                } catch (e: Exception) {
                    AppLog.w("Preview", "cannot open source: ${e.message}")
                    failed.add(url)
                    return@withLock null
                }
                val timeUs = positionMs.coerceAtLeast(0L) * 1000L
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

    /** Releases the decoder; call when the player is disposed. */
    fun release() {
        runCatching { retriever?.release() }
        retriever = null
        retrieverKey = null
        cache.clear()
        failed.clear()
    }

    /** Caller must hold [mutex]. */
    private fun open(url: String, headers: Map<String, String>): MediaMetadataRetriever {
        val key = "$url|$headers"
        retriever?.let { if (retrieverKey == key) return it }
        runCatching { retriever?.release() }
        retriever = null
        retrieverKey = null
        val created = MediaMetadataRetriever()
        if (headers.isEmpty()) {
            created.setDataSource(url)
        } else {
            created.setDataSource(url, headers)
        }
        AppLog.i("Preview", "source opened")
        retriever = created
        retrieverKey = key
        return created
    }
}