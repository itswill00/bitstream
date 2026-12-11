package com.bitstream.app.data

/** Everything needed to start playback (and to persist for resume). */
data class PlayRequest(
    val title: String,
    val url: String,
    val referer: String? = null,
    val headers: String? = null,
    val subtitles: String? = null,
    val key: String? = null,
    val posterUrl: String? = null,
    val apiName: String? = null,
    val source: String? = null,
    val type: String? = null,
    /** The provider's resolve-data URL, so the player can reload/switch sources. */
    val resolveData: String? = null,
    /** The provider's detail-page URL, so continue watching can re-resolve. */
    val detailUrl: String? = null
)