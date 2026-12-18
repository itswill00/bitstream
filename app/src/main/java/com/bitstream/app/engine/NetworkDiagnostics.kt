package com.bitstream.app.engine

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.Build
import android.os.Process
import com.bitstream.app.data.NetworkPrefs
import com.lagradost.cloudstream3.app
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Locale

/** How the active network reaches the internet, in UI-neutral terms. */
enum class ConnectionTransport { WIFI, CELLULAR, ETHERNET, VPN, OTHER, NONE }

/** A snapshot of the active network, read straight from the system services. */
data class ConnectionInfo(
    val online: Boolean,
    val validated: Boolean,
    val transport: ConnectionTransport,
    val metered: Boolean,
    val linkDownKbps: Int,
    val linkUpKbps: Int,
    val localIp: String?,
    val dnsServers: List<String>,
)

/** One timed probe from a diagnosis run. [detail] is a short machine summary. */
data class TimedCheck(
    val name: String,
    val target: String,
    val ok: Boolean,
    val elapsedMs: Long,
    val detail: String,
)

/** The full result of one diagnosis run; every probe tolerates its own failure. */
data class Diagnosis(
    val checkedAtMs: Long,
    val connection: ConnectionInfo,
    val dnsChecks: List<TimedCheck>,
    val dohCheck: TimedCheck?,
    val endpointChecks: List<TimedCheck>,
    val downloadMbps: Double?,
    val downloadBytes: Long,
    val downloadMs: Long,
    val proxyCheck: TimedCheck?,
)

/** Per-UID traffic counters; a negative field means the device does not report it. */
data class TrafficSnapshot(val rxBytes: Long, val txBytes: Long)

/**
 * Live connection info, on-demand diagnosis and traffic counters for the
 * Network settings page.
 *
 * Probes go through the app's shared OkHttp client, so a result reflects the
 * path requests really take (including the user's DoH and proxy choices), not
 * a laboratory path. Every probe is independent: one failure never aborts the
 * run, it is reported in its own row.
 */
object NetworkDiagnostics {

    private val DNS_HOSTS = listOf("github.com", "image.tmdb.org", "dns.google")

    private val HTTPS_ENDPOINTS = listOf(
        "GitHub" to "https://github.com/",
        "TMDB images" to "https://image.tmdb.org/",
        "Cloudflare" to "https://www.cloudflare.com/favicon.ico"
    )

    private const val DOWNLOAD_URL = "https://speed.cloudflare.com/__down?bytes=1500000"
    private const val DOWNLOAD_TARGET_BYTES = 1_500_000L

    /** The active network as the system sees it right now. Cheap; safe to poll. */
    fun connectionInfo(context: Context): ConnectionInfo {
        val cm = context.getSystemService(ConnectivityManager::class.java)
            ?: return ConnectionInfo(false, false, ConnectionTransport.NONE, false, 0, 0, null, emptyList())
        val network = runCatching { cm.activeNetwork }.getOrNull()
            ?: return ConnectionInfo(false, false, ConnectionTransport.NONE, false, 0, 0, null, emptyList())
        val caps = runCatching { cm.getNetworkCapabilities(network) }.getOrNull()
        val linkProps = runCatching { cm.getLinkProperties(network) }.getOrNull()

        val transport = when {
            caps == null -> ConnectionTransport.OTHER
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> ConnectionTransport.VPN
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ConnectionTransport.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ConnectionTransport.CELLULAR
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> ConnectionTransport.ETHERNET
            else -> ConnectionTransport.OTHER
        }
        val validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val metered = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) != true

        var downKbps = 0
        var upKbps = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && caps != null) {
            runCatching {
                downKbps = caps.linkDownstreamBandwidthKbps
                upKbps = caps.linkUpstreamBandwidthKbps
            }
        }

        val localIp = linkProps?.linkAddresses?.firstOrNull { it.address?.hostAddress != null }
            ?.address?.hostAddress
        val dnsServers = linkProps?.dnsServers?.mapNotNull { it.hostAddress }.orEmpty()

        return ConnectionInfo(
            online = true,
            validated = validated,
            transport = transport,
            metered = metered,
            linkDownKbps = downKbps,
            linkUpKbps = upKbps,
            localIp = localIp,
            dnsServers = dnsServers
        )
    }

    /** This app's own traffic counters since boot; negative when unsupported. */
    fun trafficSnapshot(): TrafficSnapshot = TrafficSnapshot(
        rxBytes = runCatching { TrafficStats.getUidRxBytes(Process.myUid()) }.getOrDefault(-1L),
        txBytes = runCatching { TrafficStats.getUidTxBytes(Process.myUid()) }.getOrDefault(-1L)
    )

    /** Runs every probe in sequence on the IO dispatcher. */
    suspend fun diagnose(context: Context): Diagnosis = withContext(Dispatchers.IO) {
        val client = runCatching { app.baseClient }.getOrNull() ?: OkHttpClient()

        val dnsChecks = DNS_HOSTS.map { host -> dnsCheck(host, client) }
        val dohCheck = dohEndpointCheck(context, NetworkPrefs.dnsProvider(context), client)
        val endpointChecks = HTTPS_ENDPOINTS.map { (name, url) -> httpsCheck(name, url, client) }

        var downloadMbps: Double? = null
        var downloadBytes = 0L
        var downloadMs = 0L
        runCatching {
            val (mbps, bytes, ms) = downloadCheck(client)
            downloadMbps = mbps
            downloadBytes = bytes
            downloadMs = ms
        }

        val proxyCheck = proxyCheck(context)

        Diagnosis(
            checkedAtMs = System.currentTimeMillis(),
            connection = connectionInfo(context),
            dnsChecks = dnsChecks,
            dohCheck = dohCheck,
            endpointChecks = endpointChecks,
            downloadMbps = downloadMbps,
            downloadBytes = downloadBytes,
            downloadMs = downloadMs,
            proxyCheck = proxyCheck
        )
    }

    private fun dnsCheck(host: String, client: OkHttpClient): TimedCheck {
        val start = System.nanoTime()
        return try {
            // Resolve through the app's configured DNS (including DoH) rather than
            // the system resolver, so the probe reflects the real request path.
            val addresses = client.dns.lookup(host)
            val first = addresses.firstOrNull()?.hostAddress.orEmpty()
            TimedCheck(
                name = "DNS",
                target = host,
                ok = addresses.isNotEmpty(),
                elapsedMs = elapsedMsSince(start),
                detail = first
            )
        } catch (t: Throwable) {
            TimedCheck("DNS", host, false, elapsedMsSince(start), t.javaClass.simpleName)
        }
    }

    private fun dohEndpointCheck(context: Context, provider: Int, client: OkHttpClient): TimedCheck? {
        val endpoint = dohEndpoint(provider) ?: return null
        val host = runCatching { java.net.URI(endpoint).host }.getOrNull().orEmpty()
        return httpsCheck("DoH", endpoint, client).copy(target = host.ifBlank { endpoint })
    }

    private fun httpsCheck(name: String, url: String, client: OkHttpClient): TimedCheck {
        val start = System.nanoTime()
        return try {
            val request = Request.Builder()
                .url(url)
                .header("Range", "bytes=0-0")
                .build()
            client.newCall(request).execute().use { response ->
                // 2xx-4xx proves reachability (a 404 from an image root is fine);
                // 5xx and transport errors are the failures worth reporting.
                val ok = response.code in 200..499
                TimedCheck(
                    name = name,
                    target = runCatching { java.net.URI(url).host }.getOrNull().orEmpty(),
                    ok = ok,
                    elapsedMs = elapsedMsSince(start),
                    detail = "HTTP ${response.code}"
                )
            }
        } catch (t: Throwable) {
            TimedCheck(
                name = name,
                target = runCatching { java.net.URI(url).host }.getOrNull().orEmpty(),
                ok = false,
                elapsedMs = elapsedMsSince(start),
                detail = t.javaClass.simpleName
            )
        }
    }

    private fun downloadCheck(client: OkHttpClient): Triple<Double?, Long, Long> {
        val start = System.nanoTime()
        val request = Request.Builder().url(DOWNLOAD_URL).build()
        client.newCall(request).execute().use { response ->
            val body = response.body
            var bytes = 0L
            body.byteStream().use { input ->
                val buffer = ByteArray(32 * 1024)
                while (bytes < DOWNLOAD_TARGET_BYTES) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    bytes += read
                }
            }
            val ms = elapsedMsSince(start)
            val mbps = if (bytes > 100_000 && ms > 0) {
                NetworkFormat.mbps(bytes, ms)
            } else {
                null
            }
            return Triple(mbps, bytes, ms)
        }
    }

    private fun proxyCheck(context: Context): TimedCheck? {
        val proxy = NetworkPrefs.proxy(context) ?: return null
        val start = System.nanoTime()
        val target = "${proxy.host}:${proxy.port}"
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(proxy.host, proxy.port), 3_000)
            }
            TimedCheck("Proxy", target, true, elapsedMsSince(start), "open")
        } catch (t: Throwable) {
            TimedCheck("Proxy", target, false, elapsedMsSince(start), t.javaClass.simpleName)
        }
    }

    private fun elapsedMsSince(startNanos: Long): Long =
        (System.nanoTime() - startNanos) / 1_000_000L
}

/** Pure formatting/speed maths for the network page, unit-tested without Android. */
internal object NetworkFormat {

    /** Megabits per second for [bytes] transferred in [elapsedMs]. */
    fun mbps(bytes: Long, elapsedMs: Long): Double =
        if (elapsedMs <= 0) 0.0 else bytes * 8.0 / 1_000_000.0 / (elapsedMs / 1000.0)

    /** Bytes per second from a counter delta over an elapsed window. */
    fun bytesPerSecond(deltaBytes: Long, elapsedMs: Long): Long =
        if (elapsedMs <= 0 || deltaBytes < 0) 0 else deltaBytes * 1000 / elapsedMs

    fun speed(bytesPerSecond: Long): String = when {
        bytesPerSecond < 1_024 -> "$bytesPerSecond B/s"
        bytesPerSecond < 1_024 * 1_024 ->
            String.format(Locale.US, "%.1f KB/s", bytesPerSecond / 1024.0)
        else -> String.format(Locale.US, "%.2f MB/s", bytesPerSecond / (1024.0 * 1024.0))
    }

    fun traffic(bytes: Long): String = when {
        bytes < 0 -> "-"
        bytes < 1_024 -> "$bytes B"
        bytes < 1_024 * 1_024 ->
            String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        bytes < 1_024L * 1_024 * 1_024 ->
            String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        else -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }

    fun megabits(value: Double): String = String.format(Locale.US, "%.1f Mbps", value)

    fun linkKbps(kbps: Int): String = when {
        kbps <= 0 -> "-"
        kbps < 1_000 -> "$kbps Kbps"
        else -> String.format(Locale.US, "%.1f Mbps", kbps / 1000.0)
    }
}
