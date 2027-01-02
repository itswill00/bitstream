package com.bitstream.app.engine

import android.os.SystemClock
import com.lagradost.cloudstream3.utils.ExtractorLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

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
    private const val TIMEOUT_MS = 8_000L
    private const val NEGATIVE_TTL_MS = 60_000L
    private const val POSITIVE_TTL_MS = 5 * 60_000L
    private const val MAX_CACHE = 200

    private data class Entry(val health: SourceHealth, val at: Long)

    private val cache = ConcurrentHashMap<String, Entry>()
    private val gate = Semaphore(4)

    private fun lookup(url: String): SourceHealth? {
        val entry = cache[url] ?: return null
        val age = SystemClock.elapsedRealtime() - entry.at
        val ttl = if (entry.health.playable) POSITIVE_TTL_MS else NEGATIVE_TTL_MS
        if (age > ttl) {
            cache.remove(url, entry)
            return null
        }
        return entry.health
    }

    fun cached(url: String): SourceHealth? = lookup(url)

    /** Drops every cached result, so a manual source reload probes fresh. */
    fun clear() {
        cache.clear()
    }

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

    private data class ProbeResult(val health: SourceHealth, val status: Int)

    private fun fetch(link: ExtractorLink): SourceHealth {
        val isManifest = link.isM3u8 || isHlsUrl(link.url) || link.isDash || isDashUrl(link.url)
        val first = attempt(link, isManifest, useRange = !isManifest)
        if (first.health.playable) return first.health
        // Some hosts reject ranged requests even though the file plays fine.
        if (!isManifest && first.status in RANGE_REJECTED) {
            val plain = attempt(link, isManifest, useRange = false)
            if (plain.health.playable) return plain.health
        }
        // Retry transient failures (timeouts, dropped connections, 5xx/429)
        // once so a slow host is not reported offline on a single blip.
        if (first.status == 0 || first.status == 429 || first.status >= 500) {
            val retry = attempt(link, isManifest, useRange = !isManifest)
            if (retry.health.playable) return retry.health
        }
        return first.health
    }

    private fun attempt(link: ExtractorLink, isManifest: Boolean, useRange: Boolean): ProbeResult {
        val client = Network.clientWithTimeouts(TIMEOUT_MS)
        val request = Request.Builder().url(link.url).get().apply {
            link.getAllHeaders().forEach { (key, value) -> runCatching { header(key, value) } }
            if (useRange) header("Range", "bytes=0-${VIDEO_SAMPLE_BYTES - 1}")
        }.build()

        val start = SystemClock.elapsedRealtime()
        return try {
            client.newCall(request).execute().use { response ->
                val latency = SystemClock.elapsedRealtime() - start
                if (!response.isSuccessful) {
                    return ProbeResult(
                        SourceHealth(playable = false, latencyMs = latency, bytesPerSec = null),
                        response.code
                    )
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
                // Measure speed only for direct media, and exclude response latency
                // from the transfer time: a fast host with high ping is still fast.
                val transferMs = (elapsed - latency).coerceAtLeast(1L)
                ProbeResult(
                    SourceHealth(
                        playable = total > 0,
                        latencyMs = latency,
                        bytesPerSec = if (!isManifest && total > 0) {
                            total * 1000L / transferMs
                        } else {
                            null
                        },
                        resolution = text?.toString()?.let { manifestResolution(it, isM3u8 = link.isM3u8 || isHlsUrl(link.url)) }
                    ),
                    200
                )
            }
        } catch (error: IOException) {
            AppLog.w("SourceProbe", "probe failed: ${error.message}")
            ProbeResult(SourceHealth(playable = false, latencyMs = 0L, bytesPerSec = null), 0)
        }
    }

    private val RANGE_REJECTED = setOf(400, 403, 405, 406, 416)
}
