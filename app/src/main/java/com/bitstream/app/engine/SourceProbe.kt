package com.bitstream.app.engine

import android.os.SystemClock
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.utils.ExtractorLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/** What a short probe of a source link found: reachable, and roughly how fast. */
data class SourceHealth(
    val playable: Boolean,
    val latencyMs: Long,
    val bytesPerSec: Long?,
    /** Highest resolution read from a manifest, when the link is HLS/DASH. */
    val resolution: String? = null
)

/**
 * Checks whether a source is reachable and roughly how fast it responds, for the
 * source picker. One small ranged request per link (a manifest is read whole)
 * through the app's own HTTP client, so the probe follows the same DNS and proxy
 * settings as playback. Results are cached for the session and only a few run at
 * a time, so opening a long source list does not fire a request per row at once.
 */
object SourceProbe {
    /** Direct media is sampled, not downloaded: enough to time it, small to be cheap. */
    private const val VIDEO_SAMPLE_BYTES = 96 * 1024
    private const val MANIFEST_MAX_BYTES = 512 * 1024
    private const val TIMEOUT_MS = 6_000L
    private const val NEGATIVE_TTL_MS = 60_000L
    private const val MAX_CACHE = 200

    private data class Entry(val health: SourceHealth, val at: Long)

    private val cache = ConcurrentHashMap<String, Entry>()
    private val gate = Semaphore(4)

    private fun lookup(url: String): SourceHealth? {
        val entry = cache[url] ?: return null
        if (!entry.health.playable &&
            SystemClock.elapsedRealtime() - entry.at > NEGATIVE_TTL_MS
        ) {
            cache.remove(url, entry)
            return null
        }
        return entry.health
    }

    fun cached(url: String): SourceHealth? = lookup(url)

    suspend fun probe(link: ExtractorLink): SourceHealth {
        lookup(link.url)?.let { return it }
        return gate.withPermit {
            // Another row may have filled it while we waited for a slot.
            lookup(link.url)?.let { return@withPermit it }
            val health = withContext(Dispatchers.IO) {
                catchingCancellation { fetch(link) }.getOrElse { error ->
                    AppLog.w("SourceProbe", "probe failed: ${error.message}")
                    SourceHealth(playable = false, latencyMs = 0L, bytesPerSec = null)
                }
            }
            if (cache.size >= MAX_CACHE && !cache.containsKey(link.url)) cache.clear()
            // Failures are cached briefly so a transient error does not make the
            // source look permanently dead while the user is still on the list.
            cache[link.url] = Entry(health, SystemClock.elapsedRealtime())
            health
        }
    }

    private fun fetch(link: ExtractorLink): SourceHealth {
        val client = app.baseClient.newBuilder()
            .callTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .build()
        val isHls = link.isM3u8 || isHlsUrl(link.url)
        val isManifest = isHls || link.isDash || isDashUrl(link.url)
        val request = Request.Builder().url(link.url).get().apply {
            link.getAllHeaders().forEach { (key, value) -> runCatching { header(key, value) } }
            if (!isManifest) header("Range", "bytes=0-${VIDEO_SAMPLE_BYTES - 1}")
        }.build()

        val start = SystemClock.elapsedRealtime()
        client.newCall(request).execute().use { response ->
            val latency = SystemClock.elapsedRealtime() - start
            if (!response.isSuccessful) {
                return SourceHealth(playable = false, latencyMs = latency, bytesPerSec = null)
            }
            val body = response.body
            val limit = if (isManifest) MANIFEST_MAX_BYTES else VIDEO_SAMPLE_BYTES
            val buffer = ByteArray(16 * 1024)
            var total = 0L
            val text = if (isManifest) StringBuilder() else null
            body.byteStream().use { stream ->
                while (total < limit) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    total += read
                    text?.append(String(buffer, 0, read))
                }
            }
            val elapsed = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
            return SourceHealth(
                playable = total > 0,
                latencyMs = latency,
                bytesPerSec = if (total > 0) total * 1000L / elapsed else null,
                resolution = text?.toString()?.let { manifestResolution(it, isHls) }
            )
        }
    }
}
