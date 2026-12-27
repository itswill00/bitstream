package com.bitstream.app.engine

import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale

/** Parsed Stremio addon manifest, limited to the resources this app uses. */
data class StremioCatalogExtra(
    val name: String,
    val options: List<String> = emptyList(),
    val required: Boolean = false
)

data class StremioCatalog(
    val type: String,
    val id: String,
    val name: String,
    val extras: List<StremioCatalogExtra> = emptyList()
) {
    fun supports(extra: String): Boolean =
        extras.any { it.name.equals(extra, ignoreCase = true) }
}

data class StremioManifest(
    val id: String,
    val name: String,
    val description: String?,
    val version: String?,
    val resources: Set<String>,
    val types: Set<String>,
    val idPrefixes: List<String>,
    val catalogs: List<StremioCatalog>,
    val logo: String?,
    val configurable: Boolean,
    val configurationRequired: Boolean
) {
    fun hasResource(name: String): Boolean = resources.contains(name.lowercase(Locale.ROOT))

    fun supportsType(type: String): Boolean =
        types.isEmpty() || types.any { it.equals(type, ignoreCase = true) }

    fun supportsId(id: String): Boolean =
        idPrefixes.isEmpty() || idPrefixes.any { id.startsWith(it) }
}

data class StremioMetaPreview(
    val id: String,
    val type: String,
    val name: String,
    val poster: String?,
    val background: String?,
    val description: String?,
    val releaseInfo: String?,
    val imdbRating: Double?,
    val genres: List<String>,
    val logo: String?,
    val year: Int?
)

data class StremioVideo(
    val id: String,
    val title: String?,
    val season: Int?,
    val episode: Int?,
    val released: String?,
    val thumbnail: String?,
    val overview: String?
)

data class StremioMeta(
    val id: String,
    val type: String,
    val name: String,
    val poster: String?,
    val background: String?,
    val logo: String?,
    val description: String?,
    val releaseInfo: String?,
    val year: Int?,
    val imdbRating: Double?,
    val genres: List<String>,
    val runtimeMinutes: Int?,
    val cast: List<String>,
    val videos: List<StremioVideo>
)

data class StremioStreamSubtitle(
    val url: String,
    val lang: String
)

data class StremioStream(
    val name: String?,
    val title: String?,
    val description: String?,
    val url: String?,
    val ytId: String?,
    val infoHash: String?,
    val fileIdx: Int?,
    val externalUrl: String?,
    val subtitles: List<StremioStreamSubtitle>,
    val headers: Map<String, String>,
    val filename: String?,
    val videoSize: Long?
)

/** Internal synthetic URLs stored in routes and watch history. */
data class StremioDetailRef(val addonId: String, val type: String, val id: String)
data class StremioCatalogRef(val addonId: String, val type: String, val catalogId: String)
data class StremioStreamRef(val type: String, val id: String)

object StremioRefs {
    private const val DETAIL_PREFIX = "stremio://detail/"
    private const val CATALOG_PREFIX = "stremio://catalog/"
    private const val STREAM_PREFIX = "stremio://stream/"

    private fun enc(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun dec(value: String): String? =
        runCatching { URLDecoder.decode(value, "UTF-8") }.getOrNull()

    fun detail(addonId: String, type: String, id: String): String =
        DETAIL_PREFIX + enc(addonId) + "/" + enc(type) + "/" + enc(id)

    fun catalog(addonId: String, type: String, catalogId: String): String =
        CATALOG_PREFIX + enc(addonId) + "/" + enc(type) + "/" + enc(catalogId)

    fun stream(type: String, id: String): String =
        STREAM_PREFIX + enc(type) + "/" + enc(id)

    fun parseDetail(url: String): StremioDetailRef? {
        if (!url.startsWith(DETAIL_PREFIX)) return null
        val parts = url.removePrefix(DETAIL_PREFIX).split('/')
        if (parts.size != 3) return null
        val addonId = dec(parts[0])?.takeIf { it.isNotBlank() } ?: return null
        val type = dec(parts[1])?.takeIf { it.isNotBlank() } ?: return null
        val id = dec(parts[2])?.takeIf { it.isNotBlank() } ?: return null
        return StremioDetailRef(addonId, type, id)
    }

    fun parseCatalog(url: String): StremioCatalogRef? {
        if (!url.startsWith(CATALOG_PREFIX)) return null
        val parts = url.removePrefix(CATALOG_PREFIX).split('/')
        if (parts.size != 3) return null
        val addonId = dec(parts[0])?.takeIf { it.isNotBlank() } ?: return null
        val type = dec(parts[1])?.takeIf { it.isNotBlank() } ?: return null
        val catalogId = dec(parts[2])?.takeIf { it.isNotBlank() } ?: return null
        return StremioCatalogRef(addonId, type, catalogId)
    }

    fun parseStream(url: String): StremioStreamRef? {
        if (!url.startsWith(STREAM_PREFIX)) return null
        val parts = url.removePrefix(STREAM_PREFIX).split('/')
        if (parts.size != 2) return null
        val type = dec(parts[0])?.takeIf { it.isNotBlank() } ?: return null
        val id = dec(parts[1])?.takeIf { it.isNotBlank() } ?: return null
        return StremioStreamRef(type, id)
    }
}

/** Turns a pasted addon URL or manifest URL into the manifest endpoint. */
fun normalizeStremioManifestUrl(raw: String): String? {
    // Addon sites often hand out stremio:// links, which mean the same as https.
    val trimmed = raw.trim().replaceFirst(Regex("^stremio://", RegexOption.IGNORE_CASE), "https://")
    if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return null
    val clean = trimmed.substringBefore('#')
    val query = clean.substringAfter('?', "").let { if (it.isEmpty()) "" else "?$it" }
    val base = clean.substringBefore('?').trimEnd('/')
    if (base.isEmpty()) return null
    val manifest = if (base.endsWith("/manifest.json")) base else "$base/manifest.json"
    return manifest + query
}

/** Base URL used for /catalog, /meta and /stream endpoints. */
fun stremioBaseUrl(manifestUrl: String): String =
    manifestUrl.substringBefore('?').substringBefore('#')
        .removeSuffix("/manifest.json")
        .trimEnd('/')

fun resolveStremioUrl(baseUrl: String, raw: String?): String? {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty()) return null
    if (value.startsWith("http://") || value.startsWith("https://")) return value
    if (value.startsWith("//")) return "https:$value"
    if (value.startsWith("/")) return baseUrl.trimEnd('/') + value
    return "$baseUrl/${value.trimStart('/')}"
}

private fun JSONArray?.stringList(): List<String> {
    if (this == null) return emptyList()
    val out = ArrayList<String>(length())
    for (i in 0 until length()) {
        val value = optString(i).trim()
        if (value.isNotEmpty()) out.add(value)
    }
    return out
}

private fun JSONObject.optRating(key: String): Double? {
    val value = opt(key) ?: return null
    val parsed = when (value) {
        is Number -> value.toDouble()
        is String -> value.trim().toDoubleOrNull()
        else -> null
    }
    return parsed?.takeIf { it.isFinite() && it >= 0.1 }
}

private val YEAR_REGEX = Regex("""\b(19\d{2}|20\d{2})\b""")
private val HOURS_REGEX = Regex("""(\d+)\s*h""")
private val MINUTES_REGEX = Regex("""(\d+)\s*min""")
private val DIGITS_REGEX = Regex("""\d+""")
private val FOUR_K_REGEX = Regex("""\b(4k|uhd|2160p)\b""")
private val QUALITY_HEIGHT_REGEX = Regex("""\b(1440|1080|720|480|360|240)p\b""")

private fun parseYear(releaseInfo: String?): Int? =
    YEAR_REGEX.find(releaseInfo.orEmpty())
        ?.groupValues?.get(1)?.toIntOrNull()

private fun parseRuntimeMinutes(raw: String?): Int? {
    val text = raw?.trim()?.lowercase(Locale.ROOT) ?: return null
    if (text.isEmpty()) return null
    val hours = HOURS_REGEX.find(text)?.groupValues?.get(1)?.toIntOrNull()
    val minutes = MINUTES_REGEX.find(text)?.groupValues?.get(1)?.toIntOrNull()
    if (hours != null || minutes != null) return (hours ?: 0) * 60 + (minutes ?: 0)
    return DIGITS_REGEX.find(text)?.value?.toIntOrNull()
}

fun parseStremioManifest(json: String): StremioManifest? {
    val obj = runCatching { JSONObject(json) }.getOrNull() ?: return null
    val id = obj.optString("id").trim()
    val name = obj.optString("name").trim()
    if (id.isBlank() || name.isBlank()) return null
    val resources = buildSet {
        val arr = obj.optJSONArray("resources") ?: return@buildSet
        for (i in 0 until arr.length()) {
            val item = arr.opt(i)
            val raw = when (item) {
                is String -> item
                is JSONObject -> item.optString("name")
                else -> ""
            }
            val normalized = raw.trim().lowercase(Locale.ROOT)
            if (normalized.isNotEmpty()) add(normalized)
        }
    }
    if (resources.isEmpty()) return null
    val types = obj.optJSONArray("types").stringList()
        .map { it.lowercase(Locale.ROOT) }
        .toSet()
    val idPrefixes = obj.optJSONArray("idPrefixes").stringList()
    val catalogs = buildList {
        val arr = obj.optJSONArray("catalogs") ?: return@buildList
        for (i in 0 until arr.length()) {
            val cat = arr.optJSONObject(i) ?: continue
            val type = cat.optString("type").trim().lowercase(Locale.ROOT)
            val catalogId = cat.optString("id").trim()
            if (type.isBlank() || catalogId.isBlank()) continue
            val extras = buildList {
                val extraArr = cat.optJSONArray("extra") ?: return@buildList
                for (j in 0 until extraArr.length()) {
                    val e = extraArr.optJSONObject(j) ?: continue
                    val extraName = e.optString("name").trim().lowercase(Locale.ROOT)
                    if (extraName.isBlank()) continue
                    val required = e.optBoolean("isRequired", false) ||
                        e.optString("isRequired").equals("true", ignoreCase = true)
                    add(
                        StremioCatalogExtra(
                            name = extraName,
                            options = e.optJSONArray("options").stringList(),
                            required = required
                        )
                    )
                }
            }
            add(
                StremioCatalog(
                    type = type,
                    id = catalogId,
                    name = cat.optString("name").trim().ifBlank { catalogId },
                    extras = extras
                )
            )
        }
    }
    val hints = obj.optJSONObject("behaviorHints")
    return StremioManifest(
        id = id,
        name = name,
        description = obj.optString("description").trim().takeIf { it.isNotBlank() },
        version = obj.optString("version").trim().takeIf { it.isNotBlank() },
        resources = resources,
        types = types,
        idPrefixes = idPrefixes,
        catalogs = catalogs,
        logo = obj.optString("logo").trim().takeIf { it.isNotBlank() },
        configurable = hints?.optBoolean("configurable", false) == true,
        configurationRequired = hints?.optBoolean("configurationRequired", false) == true
    )
}

fun parseStremioCatalog(
    json: String,
    fallbackType: String? = null
): List<StremioMetaPreview> {
    val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
    val arr = root.optJSONArray("metas") ?: return emptyList()
    val defaultType = fallbackType?.trim()?.lowercase(Locale.ROOT)
        ?.takeIf { it.isNotBlank() } ?: "movie"
    val out = ArrayList<StremioMetaPreview>(arr.length())
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val id = obj.optString("id").trim()
        val name = obj.optString("name").trim()
        if (id.isBlank() || name.isBlank()) continue
        val releaseInfo = obj.optString("releaseInfo").trim().takeIf { it.isNotBlank() }
        out.add(
            StremioMetaPreview(
                id = id,
                type = obj.optString("type").trim().lowercase(Locale.ROOT)
                    .ifBlank { defaultType },
                name = name,
                poster = obj.optString("poster").trim().takeIf { it.isNotBlank() },
                background = obj.optString("background").trim().takeIf { it.isNotBlank() },
                description = obj.optString("description").trim().takeIf { it.isNotBlank() },
                releaseInfo = releaseInfo,
                imdbRating = obj.optRating("imdbRating"),
                genres = obj.optJSONArray("genres").stringList(),
                logo = obj.optString("logo").trim().takeIf { it.isNotBlank() },
                year = parseYear(releaseInfo)
            )
        )
    }
    return out
}

fun parseStremioMeta(
    json: String,
    fallbackType: String? = null
): StremioMeta? {
    val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
    val meta = root.optJSONObject("meta")
        ?: root.takeIf { it.has("name") && (it.has("id") || it.has("imdb_id")) }
        ?: return null
    val id = meta.optString("id").trim()
        .ifBlank { meta.optString("imdb_id").trim() }
    val name = meta.optString("name").trim().ifBlank { id }
    if (id.isBlank() || name.isBlank()) return null
    val defaultType = fallbackType?.trim()?.lowercase(Locale.ROOT)
        ?.takeIf { it.isNotBlank() } ?: "movie"
    val releaseInfo = meta.optString("releaseInfo").trim().takeIf { it.isNotBlank() }
    val cast = buildList {
        val arr = meta.optJSONArray("cast") ?: return@buildList
        for (i in 0 until arr.length()) {
            val value = arr.opt(i)
            val nameValue = when (value) {
                is String -> value
                is JSONObject -> value.optString("name")
                else -> ""
            }.trim()
            if (nameValue.isNotEmpty()) add(nameValue)
        }
    }
    val videos = buildList {
        val arr = meta.optJSONArray("videos") ?: return@buildList
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val season = obj.optInt("season", -1).takeIf { it >= 0 }
            val episode = obj.optInt("episode", -1).takeIf { it >= 0 }
            val videoId = obj.optString("id").trim().ifBlank {
                if (season != null && episode != null) "$id:$season:$episode" else ""
            }
            if (videoId.isBlank()) continue
            add(
                StremioVideo(
                    id = videoId,
                    title = obj.optString("title").trim().takeIf { it.isNotBlank() },
                    season = season,
                    episode = episode,
                    released = obj.optString("released").trim().takeIf { it.isNotBlank() },
                    thumbnail = obj.optString("thumbnail").trim().takeIf { it.isNotBlank() },
                    overview = obj.optString("overview").trim().takeIf { it.isNotBlank() }
                )
            )
        }
    }
    return StremioMeta(
        id = id,
        type = meta.optString("type").trim().lowercase(Locale.ROOT)
            .ifBlank { defaultType },
        name = name,
        poster = meta.optString("poster").trim().takeIf { it.isNotBlank() },
        background = meta.optString("background").trim().takeIf { it.isNotBlank() },
        logo = meta.optString("logo").trim().takeIf { it.isNotBlank() },
        description = meta.optString("description").trim().takeIf { it.isNotBlank() },
        releaseInfo = releaseInfo,
        year = parseYear(releaseInfo),
        imdbRating = meta.optRating("imdbRating"),
        genres = meta.optJSONArray("genres").stringList(),
        runtimeMinutes = parseRuntimeMinutes(meta.optString("runtime")),
        cast = cast,
        videos = videos
    )
}

private fun readHeaders(obj: JSONObject?, target: MutableMap<String, String>) {
    if (obj == null || target.size >= 32) return
    val keys = obj.keys()
    while (keys.hasNext() && target.size < 32) {
        val key = keys.next().trim()
        val value = obj.optString(key).trim()
        if (key.isBlank() || value.isBlank()) continue
        if (key.any { it == '\n' || it == '\r' } || value.any { it == '\n' || it == '\r' }) continue
        if (target.keys.none { it.equals(key, ignoreCase = true) }) target[key] = value
    }
}

private fun absoluteHttpUrl(raw: String?): String? {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty()) return null
    if (value.startsWith("http://") || value.startsWith("https://")) return value
    if (value.startsWith("//")) return "https:$value"
    return null
}

fun parseStremioStreams(json: String): List<StremioStream> {
    val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
    val arr = root.optJSONArray("streams") ?: return emptyList()
    val out = ArrayList<StremioStream>(arr.length())
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val url = absoluteHttpUrl(obj.optString("url"))
        val infoHash = obj.optString("infoHash").trim().takeIf { it.isNotBlank() }
        val ytId = obj.optString("ytId").trim().takeIf { it.isNotBlank() }
        val externalUrl = absoluteHttpUrl(obj.optString("externalUrl"))
        if (url == null && infoHash == null && ytId == null && externalUrl == null) continue
        val hints = obj.optJSONObject("behaviorHints")
        val headers = LinkedHashMap<String, String>()
        readHeaders(obj.optJSONObject("headers"), headers)
        readHeaders(hints?.optJSONObject("headers"), headers)
        readHeaders(
            hints?.optJSONObject("proxyHeaders")?.optJSONObject("request"),
            headers
        )
        readHeaders(
            obj.optJSONObject("proxyHeaders")?.optJSONObject("request"),
            headers
        )
        val subtitles = buildList {
            val subs = obj.optJSONArray("subtitles") ?: return@buildList
            for (j in 0 until subs.length()) {
                val sub = subs.optJSONObject(j) ?: continue
                val subUrl = absoluteHttpUrl(sub.optString("url")) ?: continue
                val lang = sub.optString("lang").trim().ifBlank { "und" }
                add(StremioStreamSubtitle(subUrl, lang))
            }
        }
        val videoSize = when (val size = hints?.opt("videoSize")) {
            is Number -> size.toLong()
            is String -> size.trim().toLongOrNull()
            else -> null
        }
        out.add(
            StremioStream(
                name = obj.optString("name").trim().takeIf { it.isNotBlank() },
                title = obj.optString("title").trim().takeIf { it.isNotBlank() },
                description = obj.optString("description").trim().takeIf { it.isNotBlank() },
                url = url,
                ytId = ytId,
                infoHash = infoHash,
                fileIdx = obj.optInt("fileIdx", -1).takeIf { it >= 0 },
                externalUrl = externalUrl,
                subtitles = subtitles,
                headers = headers,
                filename = hints?.optString("filename")?.trim()?.takeIf { it.isNotBlank() },
                videoSize = videoSize
            )
        )
    }
    return out
}

/** Picks a video height from a stream label, used for source sorting. */
fun stremioQualityHeight(label: String): Int {
    val text = label.lowercase(Locale.ROOT)
    if (FOUR_K_REGEX.containsMatchIn(text)) return 2160
    return QUALITY_HEIGHT_REGEX.find(text)
        ?.groupValues?.get(1)?.toIntOrNull() ?: 0
}
