package com.bitstream.app.engine

import android.graphics.BitmapFactory
import androidx.palette.graphics.Palette
import com.lagradost.cloudstream3.app
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Picks a colour out of a poster so the detail page can take on the artwork's own
 * hue, the way a music player tints itself from album art. Best effort: any
 * failure returns null and the caller keeps its static accent.
 */
object PosterPalette {
    private const val MAX_CACHE = 120
    private const val SAMPLE_PX = 256

    private val cache = ConcurrentHashMap<String, Int>()

    suspend fun accent(url: String?): Int? {
        if (url.isNullOrBlank() || !url.startsWith("http")) return null
        cache[url]?.let { return it }
        return withContext(Dispatchers.IO) {
            val color = runCatching {
                // Bound both the request and the body: bytes() buffered an
                // unbounded poster and ignored the coroutine timeout.
                val client = app.baseClient.newBuilder()
                    .callTimeout(6, TimeUnit.SECONDS)
                    .readTimeout(6, TimeUnit.SECONDS)
                    .build()
                val request = okhttp3.Request.Builder().url(url).build()
                val bytes = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    SubtitleFiles.readLimited(response.body, 4 * 1024 * 1024)
                } ?: return@runCatching null

                // Decode a small copy: a full poster is wasted work for a palette.
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                val smallest = minOf(bounds.outWidth, bounds.outHeight)
                val sample = if (smallest > SAMPLE_PX) smallest / SAMPLE_PX else 1
                val bitmap = BitmapFactory.decodeByteArray(
                    bytes,
                    0,
                    bytes.size,
                    BitmapFactory.Options().apply { inSampleSize = max(1, sample) }
                ) ?: return@runCatching null

                val palette = try {
                    Palette.from(bitmap).generate()
                } finally {
                    bitmap.recycle()
                }
                palette.getVibrantColor(0).takeIf { it != 0 }
                    ?: palette.getDominantColor(0).takeIf { it != 0 }
            }.getOrNull()

            if (color != null) {
                if (cache.size >= MAX_CACHE && !cache.containsKey(url)) cache.clear()
                cache[url] = color
            }
            color
        }
    }
}
