package com.bitstream.app.engine

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request

/**
 * Request headers some sources need for their artwork, such as a referer.
 * Remembered per image address, so every screen that shows it sends them.
 */
internal object PosterHeaders {
    private const val MAX = 2_000
    private val entries =
        object : LinkedHashMap<String, Map<String, String>>(64, 0.75f, true) {
            override fun removeEldestEntry(
                eldest: MutableMap.MutableEntry<String, Map<String, String>>?
            ) = size > MAX
        }

    fun remember(url: String?, headers: Map<String, String>?) {
        if (url.isNullOrBlank() || headers.isNullOrEmpty()) return
        val key = url.toHttpUrlOrNull()?.toString() ?: return
        synchronized(entries) { entries[key] = headers }
    }

    /** [request] with the headers of its address, without replacing any it already has. */
    fun apply(request: Request): Request {
        val headers = synchronized(entries) { entries[request.url.toString()] } ?: return request
        val builder = request.newBuilder()
        headers.forEach { (name, value) ->
            // A source can send a malformed header; the image still gets a try.
            if (request.header(name) == null) runCatching { builder.header(name, value) }
        }
        return builder.build()
    }
}
