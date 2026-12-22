package com.bitstream.app.engine

import android.content.Context
import com.bitstream.app.data.NetworkPrefs
import com.lagradost.cloudstream3.UnsafeSSL
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.insecureApp
import okhttp3.OkHttpClient
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Applies the user's DNS over HTTPS and proxy settings to the shared OkHttp
 * clients. Everything network-facing uses those clients (providers through
 * NiceHttp, playback through the data source factory, subtitles, images), so a
 * change here covers the whole app.
 *
 * The clients are rebuilt from the originals captured on the first call, so
 * repeated applications do not stack settings.
 */
object Network {
    private var original: OkHttpClient? = null
    private var originalInsecure: OkHttpClient? = null
    private val derived = ConcurrentHashMap<String, OkHttpClient>()

    /** Cached client with custom timeouts; cleared when network settings change. */
    fun clientWithTimeouts(callTimeoutMs: Long, readTimeoutMs: Long = callTimeoutMs): OkHttpClient {
        val key = "$callTimeoutMs:$readTimeoutMs"
        return derived.getOrPut(key) {
            app.baseClient.newBuilder()
                .callTimeout(callTimeoutMs, TimeUnit.MILLISECONDS)
                .readTimeout(readTimeoutMs, TimeUnit.MILLISECONDS)
                .build()
        }
    }

    @OptIn(UnsafeSSL::class)
    fun apply(context: Context) {
        runCatching {
            val base = original ?: app.baseClient.also { original = it }
            val baseInsecure = originalInsecure ?: insecureApp.baseClient.also { originalInsecure = it }

            val doh = NetworkPrefs.dnsProvider(context)
            val proxyConfig = NetworkPrefs.proxy(context)
            val javaProxy = proxyConfig?.let {
                Proxy(
                    if (it.isSocks) Proxy.Type.SOCKS else Proxy.Type.HTTP,
                    InetSocketAddress.createUnresolved(it.host, it.port)
                )
            }

            fun OkHttpClient.Builder.configured(): OkHttpClient {
                // Apply the proxy before installing DoH: addGenericDoh builds its
                // own resolver client from this builder, and the old order left
                // that resolver bypassing the configured proxy.
                if (javaProxy != null) proxy(javaProxy)
                addDohProvider(doh)
                return build()
            }

            app.baseClient = base.newBuilder().configured()
            insecureApp.baseClient = baseInsecure.newBuilder().configured()
            derived.clear()
            AppLog.i(
                "Network",
                "Applied dns=$doh proxy=${if (proxyConfig != null) "on" else "off"}"
            )
        }.onFailure {
            AppLog.w("Network", "Could not apply network settings: ${it.message}")
        }
    }
}
