package com.bitstream.app.data

import android.content.Context

/**
 * Network tuning shared by every request (providers, playback, subtitles):
 * DNS over HTTPS and an optional HTTP or SOCKS proxy. Handy for bypassing ISP
 * blocks.
 */
object NetworkPrefs {
    private const val PREFS = "bitstream_network"
    private const val KEY_DNS = "doh_provider"
    private const val KEY_PROXY_ENABLED = "proxy_enabled"
    private const val KEY_PROXY_TYPE = "proxy_type"
    private const val KEY_PROXY_HOST = "proxy_host"
    private const val KEY_PROXY_PORT = "proxy_port"

    const val PROXY_HTTP = 0
    const val PROXY_SOCKS = 1

    data class ProxyConfig(val type: Int, val host: String, val port: Int) {
        val isSocks: Boolean get() = type == PROXY_SOCKS
    }

    fun dnsProvider(ctx: Context): Int = prefs(ctx).getInt(KEY_DNS, 0)

    fun setDnsProvider(ctx: Context, value: Int) {
        prefs(ctx).edit().putInt(KEY_DNS, value).apply()
    }

    fun proxyEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_PROXY_ENABLED, false)

    fun proxyType(ctx: Context): Int = prefs(ctx).getInt(KEY_PROXY_TYPE, PROXY_HTTP)

    fun proxyHost(ctx: Context): String = prefs(ctx).getString(KEY_PROXY_HOST, "").orEmpty()

    fun proxyPort(ctx: Context): Int = prefs(ctx).getInt(KEY_PROXY_PORT, 8080)

    fun setProxyEnabled(ctx: Context, enabled: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_PROXY_ENABLED, enabled).apply()
    }

    fun setProxy(ctx: Context, type: Int, host: String, port: Int) {
        prefs(ctx).edit()
            .putInt(KEY_PROXY_TYPE, type)
            .putString(KEY_PROXY_HOST, host.trim())
            .putInt(KEY_PROXY_PORT, port.coerceIn(1, 65535))
            .apply()
    }

    /** The proxy to use, or null when disabled or not configured. */
    fun proxy(ctx: Context): ProxyConfig? {
        if (!proxyEnabled(ctx)) return null
        val host = proxyHost(ctx).takeIf { it.isNotBlank() } ?: return null
        return ProxyConfig(proxyType(ctx), host, proxyPort(ctx).coerceIn(1, 65535))
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
