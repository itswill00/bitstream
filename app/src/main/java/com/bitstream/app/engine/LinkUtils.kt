package com.bitstream.app.engine

import com.lagradost.cloudstream3.SubtitleFile

private const val FIELD = "\u0002"
private const val LINE = "\n"

fun encodeHeaders(headers: Map<String, String>): String? =
    if (headers.isEmpty()) null
    else headers.entries.joinToString(LINE) { "${it.key}:${it.value}" }

fun decodeHeaders(encoded: String?): Map<String, String> =
    encoded?.lines()?.mapNotNull {
        val i = it.indexOf(':')
        if (i <= 0) null else it.substring(0, i) to it.substring(i + 1)
    }?.toMap() ?: emptyMap()

fun encodeSubtitles(list: List<SubtitleFile>): String? =
    if (list.isEmpty()) null
    else list.joinToString(LINE) { "${it.url}$FIELD${it.lang}" }

fun decodeSubtitles(encoded: String?): List<Pair<String, String>> =
    encoded?.lines()?.mapNotNull {
        val p = it.split(FIELD)
        if (p.size == 2) p[0] to p[1] else null
    } ?: emptyList()

/** Key used to persist watch progress for a title. */
fun watchKey(apiName: String?, title: String): String = "${apiName ?: "?"}|$title"