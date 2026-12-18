package com.bitstream.app.engine

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.dnsoverhttps.DnsOverHttps
import java.net.InetAddress

/**
 * DNS over HTTPS, applied to the shared OkHttp client so requests skip the system
 * resolver and cannot be blocked or spoofed by the ISP.
 *
 * Provider list and bootstrap addresses mirrored from CloudStream
 * (`network/DohProviders.kt`).
 */
/** The DoH endpoint URL for a provider index, or null when DoH is off. */
internal fun dohEndpoint(provider: Int): String? = when (provider) {
    1 -> "https://dns.google/dns-query"
    2 -> "https://cloudflare-dns.com/dns-query"
    3 -> "https://dns.adguard.com/dns-query"
    4 -> "https://resolver2.dns.watch/dns-query"
    5 -> "https://dns.quad9.net/dns-query"
    6 -> "https://doh.dns.sb/dns-query"
    7 -> "https://private.canadianshield.cira.ca/dns-query"
    else -> null
}

fun OkHttpClient.Builder.addDohProvider(provider: Int): OkHttpClient.Builder = when (provider) {
    1 -> addGenericDoh("https://dns.google/dns-query", listOf("8.8.4.4", "8.8.8.8"))
    2 -> addGenericDoh("https://cloudflare-dns.com/dns-query", listOf("1.1.1.1", "1.0.0.1"))
    3 -> addGenericDoh("https://dns.adguard.com/dns-query", listOf("94.140.14.140", "94.140.14.141"))
    4 -> addGenericDoh("https://resolver2.dns.watch/dns-query", listOf("84.200.69.80", "84.200.70.40"))
    5 -> addGenericDoh("https://dns.quad9.net/dns-query", listOf("9.9.9.9", "149.112.112.112"))
    6 -> addGenericDoh("https://doh.dns.sb/dns-query", listOf("185.222.222.222", "45.11.45.11"))
    7 -> addGenericDoh(
        "https://private.canadianshield.cira.ca/dns-query",
        listOf("149.112.121.10", "149.112.122.10")
    )
    else -> this
}

private fun OkHttpClient.Builder.addGenericDoh(url: String, ips: List<String>): OkHttpClient.Builder =
    dns(
        DnsOverHttps.Builder()
            .client(build())
            .url(url.toHttpUrl())
            .bootstrapDnsHosts(ips.map { InetAddress.getByName(it) })
            .build()
    )
