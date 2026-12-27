package com.bitstream.app.engine

import android.content.Context
import com.bitstream.app.data.StremioAddon
import com.bitstream.app.data.StremioStore
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.Actor
import com.lagradost.cloudstream3.ActorData
import com.lagradost.cloudstream3.HomePageResponse
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageData
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.Score
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SearchResponseList
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.addDate
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.newEpisode
import com.lagradost.cloudstream3.newHomePageResponse
import com.lagradost.cloudstream3.newMovieLoadResponse
import com.lagradost.cloudstream3.newMovieSearchResponse
import com.lagradost.cloudstream3.newSearchResponseList
import com.lagradost.cloudstream3.newSubtitleFile
import com.lagradost.cloudstream3.newTvSeriesLoadResponse
import com.lagradost.cloudstream3.newTvSeriesSearchResponse
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.Qualities
import com.lagradost.cloudstream3.utils.newExtractorLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/** Result of adding a Stremio addon by manifest URL. */
enum class StremioInstallError {
    InvalidUrl,
    Network,
    NeedsConfiguration,
    InvalidManifest
}

sealed interface StremioInstallResult {
    data class Ok(val addon: StremioAddon) : StremioInstallResult
    data class Failure(val error: StremioInstallError) : StremioInstallResult
}

internal data class StremioLoadedAddon(
    val addon: StremioAddon,
    val manifest: StremioManifest,
    val baseUrl: String
)

internal data class StremioCatalogEntry(
    val loaded: StremioLoadedAddon,
    val catalog: StremioCatalog
)

/**
 * Registry for the installed Stremio addons and the single virtual provider
 * exposed to the rest of the app. Catalogs and meta come from whichever addon
 * offers them, while streams are aggregated across every enabled stream addon,
 * matching how Stremio itself combines meta and stream addons.
 */
private const val STREMIO_MAX_JSON_BYTES = 1024 * 1024
private const val STREMIO_REQUEST_TIMEOUT_MS = 15_000L

object StremioAddons {
    const val PROVIDER_NAME = "Stremio"

    private val lock = Any()
    @Volatile private var loaded: List<StremioLoadedAddon> = emptyList()
    private var api: StremioApi? = null
    private val previewCache = ConcurrentHashMap<String, StremioMetaPreview>()

    internal fun rememberPreview(key: String, preview: StremioMetaPreview) {
        if (previewCache.size >= 200 && !previewCache.containsKey(key)) previewCache.clear()
        previewCache[key] = preview
    }

    internal fun cachedPreview(key: String): StremioMetaPreview? = previewCache[key]

    internal fun enabledAddons(): List<StremioLoadedAddon> =
        loaded.filter { it.addon.enabled }

    /** True when at least one enabled addon advertises the stream resource. */
    fun hasEnabledStreamAddon(): Boolean =
        enabledAddons().any { it.manifest.hasResource("stream") }

    internal fun findEnabled(id: String): StremioLoadedAddon? =
        enabledAddons().firstOrNull { it.addon.id == id }

    internal fun enabledCatalogs(): List<StremioCatalogEntry> =
        enabledAddons().flatMap { addon ->
            if (!addon.manifest.hasResource("catalog")) return@flatMap emptyList()
            addon.manifest.catalogs
                .filter { isSupportedStremioType(it.type) }
                .map { StremioCatalogEntry(addon, it) }
        }

    /** Registers or removes the virtual provider after the addon list changes. */
    fun sync(context: Context) {
        val parsed = StremioStore.all(context).mapNotNull { addon ->
            val manifest = parseStremioManifest(addon.manifestJson) ?: return@mapNotNull null
            val baseUrl = stremioBaseUrl(addon.manifestUrl).takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            StremioLoadedAddon(addon, manifest, baseUrl)
        }
        val shouldRegister = parsed.any { it.addon.enabled }
        synchronized(lock) {
            loaded = parsed
            if (shouldRegister) {
                if (api == null) {
                    val created = StremioApi()
                    api = created
                    APIHolder.allProviders.add(created)
                    APIHolder.addPluginMapping(created)
                }
            } else {
                api?.let { old ->
                    runCatching { APIHolder.removePluginMapping(old) }
                    runCatching { APIHolder.allProviders.removeAll(listOf(old)) }
                }
                api = null
            }
        }
    }

    suspend fun install(context: Context, rawUrl: String): StremioInstallResult =
        withContext(Dispatchers.IO) {
            val manifestUrl = normalizeStremioManifestUrl(rawUrl)
                ?: return@withContext StremioInstallResult.Failure(
                    StremioInstallError.InvalidUrl
                )
            val json = fetchStremioJson(manifestUrl)
                ?: return@withContext StremioInstallResult.Failure(StremioInstallError.Network)
            val raw = runCatching { JSONObject(json) }.getOrNull()
            val hints = raw?.optJSONObject("behaviorHints")
            val needsConfiguration =
                hints?.optBoolean("configurationRequired", false) == true ||
                    (hints?.optBoolean("configurable", false) == true &&
                        (raw.optJSONArray("resources")?.length() ?: 0) == 0)
            if (needsConfiguration) {
                return@withContext StremioInstallResult.Failure(
                    StremioInstallError.NeedsConfiguration
                )
            }
            val manifest = parseStremioManifest(json)
                ?: return@withContext StremioInstallResult.Failure(
                    StremioInstallError.InvalidManifest
                )
            val id = stremioAddonId(manifestUrl)
            val existing = StremioStore.all(context).firstOrNull { it.id == id }
            val addon = StremioAddon(
                id = id,
                manifestUrl = manifestUrl,
                manifestJson = json,
                name = manifest.name,
                version = manifest.version,
                enabled = existing?.enabled ?: true,
                addedAt = existing?.addedAt ?: System.currentTimeMillis()
            )
            StremioStore.save(context, addon)
            sync(context)
            invalidateCaches(context)
            StremioInstallResult.Ok(addon)
        }

    fun removeAddon(context: Context, id: String) {
        StremioStore.remove(context, id)
        sync(context)
        invalidateCaches(context)
    }

    fun setAddonEnabled(context: Context, id: String, enabled: Boolean) {
        StremioStore.setEnabled(context, id, enabled)
        sync(context)
        invalidateCaches(context)
    }

    private fun invalidateCaches(context: Context) {
        previewCache.clear()
        HomeFeedCache.clear(context)
        ProviderSearchCache.clear()
        PlaybackResolver.clear()
        ProviderPrefs.bumpVersion()
    }
}

internal suspend fun fetchStremioJson(url: String): String? = withContext(Dispatchers.IO) {
    withTimeoutOrNull(STREMIO_REQUEST_TIMEOUT_MS) {
        runCatching {
            val client = Network.clientWithTimeouts(STREMIO_REQUEST_TIMEOUT_MS)
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "Bitstream")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                SubtitleFiles.readLimited(response.body, STREMIO_MAX_JSON_BYTES)
                    ?.toString(Charsets.UTF_8)
            }
        }.getOrNull()
    }
}

private fun stremioAddonId(manifestUrl: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest(manifestUrl.toByteArray(Charsets.UTF_8))
    return digest.take(6).joinToString("") {
        (it.toInt() and 0xFF).toString(16).padStart(2, '0')
    }
}

private fun isSupportedStremioType(type: String): Boolean = when (type.lowercase(Locale.ROOT)) {
    "movie", "series", "anime" -> true
    else -> false
}

private fun mapStremioType(type: String, isSeries: Boolean): TvType =
    when (type.lowercase(Locale.ROOT)) {
        "movie" -> TvType.Movie
        "series" -> TvType.TvSeries
        "anime" -> if (isSeries) TvType.Anime else TvType.AnimeMovie
        else -> if (isSeries) TvType.TvSeries else TvType.Movie
    }

private fun encPath(value: String): String =
    URLEncoder.encode(value, "UTF-8")
        .replace("+", "%20")
        // Colons are legal path characters and Stremio series ids use them
        // (tt123:1:2). Leaving them literal keeps addons that parse the raw path
        // working as well as frameworks that decode percent escapes.
        .replace("%3A", ":")

private fun buildStremioCatalogUrl(
    baseUrl: String,
    catalog: StremioCatalog,
    search: String? = null,
    skip: Int? = null
): String {
    val extras = mutableListOf<String>()
    catalog.extras
        .filter {
            it.required && it.name != "search" && it.name != "skip" && it.options.isNotEmpty()
        }
        .forEach { extra ->
            extras += "${extra.name}=${encPath(extra.options.first())}"
        }
    if (search != null) extras += "search=${encPath(search)}"
    if (skip != null && skip > 0 && catalog.supports("skip")) extras += "skip=$skip"
    val path = "$baseUrl/catalog/${encPath(catalog.type)}/${encPath(catalog.id)}"
    return if (extras.isEmpty()) "$path.json" else "$path/${extras.joinToString("&")}.json"
}

private fun buildStremioMetaUrl(baseUrl: String, type: String, id: String): String =
    "$baseUrl/meta/${encPath(type)}/${encPath(id)}.json"

private fun buildStremioStreamUrl(baseUrl: String, type: String, id: String): String =
    "$baseUrl/stream/${encPath(type)}/${encPath(id)}.json"

private fun StremioMetaPreview.toSearchResponse(
    api: MainAPI,
    loaded: StremioLoadedAddon
): SearchResponse? {
    val mediaType = mapStremioType(type, isSeries = type.equals("series", true) || type.equals("anime", true))
    val detailUrl = StremioRefs.detail(loaded.addon.id, type, id)
    StremioAddons.rememberPreview(detailUrl, this)
    val image = resolveStremioUrl(loaded.baseUrl, poster)
    val rating = imdbRating?.let { Score.from10(it) }
    val title = name
    val releaseYear = year
    return if (mediaType == TvType.TvSeries || mediaType == TvType.Anime) {
        api.newTvSeriesSearchResponse(
            name = title,
            url = detailUrl,
            type = mediaType,
            fix = false
        ) {
            posterUrl = image
            this.year = releaseYear
            this.score = rating
        }
    } else {
        api.newMovieSearchResponse(
            name = title,
            url = detailUrl,
            type = mediaType,
            fix = false
        ) {
            posterUrl = image
            this.year = releaseYear
            this.score = rating
        }
    }
}

private class StremioApi : MainAPI() {
    private val catalogOffsets = ConcurrentHashMap<String, Int>()

    init {
        name = StremioAddons.PROVIDER_NAME
        mainUrl = "stremio://"
    }

    override val hasMainPage: Boolean = true
    override val loadLinksTimeoutMs: Long? = 25_000L
    override val getMainPageTimeoutMs: Long? = 15_000L
    override val searchTimeoutMs: Long? = 15_000L
    override val loadTimeoutMs: Long? = 15_000L
    override val supportedTypes: Set<TvType> =
        setOf(TvType.Movie, TvType.TvSeries, TvType.Anime, TvType.AnimeMovie)

    override val mainPage: List<MainPageData>
        get() = StremioAddons.enabledCatalogs()
            .take(9)
            .map { entry ->
                MainPageData(
                    name = "${entry.loaded.manifest.name} · ${entry.catalog.name}",
                    data = StremioRefs.catalog(
                        entry.loaded.addon.id,
                        entry.catalog.type,
                        entry.catalog.id
                    ),
                    horizontalImages = false
                )
            }

    override suspend fun getMainPage(
        page: Int,
        request: MainPageRequest
    ): HomePageResponse? {
        val ref = StremioRefs.parseCatalog(request.data) ?: return null
        val loaded = StremioAddons.findEnabled(ref.addonId) ?: return null
        if (!loaded.manifest.hasResource("catalog") ||
            !loaded.manifest.supportsType(ref.type)
        ) return null
        val catalog = loaded.manifest.catalogs.firstOrNull {
            it.type.equals(ref.type, ignoreCase = true) && it.id == ref.catalogId
        } ?: return null
        val key = "${loaded.addon.id}|${catalog.type}|${catalog.id}"
        val skip = if (page <= 1) {
            catalogOffsets[key] = 0
            0
        } else {
            if (!catalog.supports("skip")) return null
            catalogOffsets[key] ?: ((page - 1) * 100)
        }
        if (skip > 10_000) return null
        val json = fetchStremioJson(
            buildStremioCatalogUrl(
                loaded.baseUrl,
                catalog,
                search = null,
                skip = if (page > 1) skip else null
            )
        ) ?: return null
        val metas = parseStremioCatalog(json, catalog.type)
        val items = metas.mapNotNull { it.toSearchResponse(this, loaded) }
        if (metas.isNotEmpty()) {
            catalogOffsets[key] = skip + metas.size
        } else {
            catalogOffsets.remove(key)
        }
        val hasNext = catalog.supports("skip") &&
            metas.isNotEmpty() &&
            skip + metas.size < 10_000
        return newHomePageResponse(request, items, hasNext)
    }

    override suspend fun search(query: String, page: Int): SearchResponseList? {
        val q = query.trim()
        if (q.isEmpty()) return newSearchResponseList(emptyList(), false)
        val targets = StremioAddons.enabledCatalogs()
            .filter { it.catalog.supports("search") }
            .distinctBy { "${it.loaded.addon.id}|${it.catalog.type}" }
            .take(8)
        if (targets.isEmpty()) return newSearchResponseList(emptyList(), false)
        val batches = coroutineScope {
            targets.map { target ->
                async {
                    target to runCatching {
                        fetchStremioJson(
                            buildStremioCatalogUrl(
                                target.loaded.baseUrl,
                                target.catalog,
                                search = q
                            )
                        )
                    }
                }
            }.awaitAll()
        }
        // Every request failed: report a failure so the search is not cached
        // as "no results" and an offline screen can say so.
        if (batches.all { it.second.isFailure }) {
            throw java.io.IOException("Stremio search failed")
        }
        val out = ArrayList<SearchResponse>()
        batches.forEach { (target, json) ->
            if (out.size >= 80) return@forEach
            val metas = json.getOrNull()?.let {
                parseStremioCatalog(it, target.catalog.type)
            }.orEmpty()
            for (meta in metas) {
                out += meta.toSearchResponse(this, target.loaded) ?: continue
                if (out.size >= 80) break
            }
        }
        return newSearchResponseList(
            out.distinctBy { "${it.type?.name}|${it.url}" }.take(80),
            false
        )
    }

    override suspend fun search(query: String): List<SearchResponse>? =
        search(query, 1)?.items

    override suspend fun load(url: String): LoadResponse? {
        val ref = StremioRefs.parseDetail(url) ?: return null
        val preferred = StremioAddons.findEnabled(ref.addonId)
        val metaAddons = buildList {
            if (preferred != null &&
                preferred.manifest.hasResource("meta") &&
                preferred.manifest.supportsType(ref.type)
            ) {
                add(preferred)
            }
            StremioAddons.enabledAddons()
                .filter {
                    it.addon.id != preferred?.addon?.id &&
                        it.manifest.hasResource("meta") &&
                        it.manifest.supportsType(ref.type)
                }
                .forEach { add(it) }
        }
        var resolved: Pair<StremioLoadedAddon, StremioMeta>? = null
        for (loaded in metaAddons) {
            val json = fetchStremioJson(
                buildStremioMetaUrl(loaded.baseUrl, ref.type, ref.id)
            ) ?: continue
            val meta = runCatching { parseStremioMeta(json, ref.type) }.getOrNull()
                ?: continue
            resolved = loaded to meta
            break
        }
        val fallbackHost = preferred ?: StremioAddons.enabledAddons().firstOrNull()
        if (resolved != null) {
            val built = runCatching {
                resolved.second.let { meta ->
                    buildStremioLoadResponse(resolved.first, meta, ref.type)
                }
            }.getOrNull()
            if (built != null) return built
        }
        if (fallbackHost == null) return null
        val fallbackMeta = runCatching { StremioTmdb.fetch(ref.type, ref.id) }.getOrNull()
            ?: StremioAddons.cachedPreview(url)?.let { preview ->
                StremioMeta(
                    id = ref.id,
                    type = preview.type.ifBlank { ref.type },
                    name = preview.name,
                    poster = preview.poster,
                    background = preview.background,
                    logo = preview.logo,
                    description = preview.description,
                    releaseInfo = preview.releaseInfo,
                    year = preview.year,
                    imdbRating = preview.imdbRating,
                    genres = preview.genres,
                    runtimeMinutes = null,
                    cast = emptyList(),
                    videos = emptyList()
                )
            }
            ?: return null
        return runCatching {
            buildStremioLoadResponse(fallbackHost, fallbackMeta, ref.type)
        }.getOrNull()
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (com.lagradost.cloudstream3.SubtitleFile) -> Unit,
        callback: (com.lagradost.cloudstream3.utils.ExtractorLink) -> Unit
    ): Boolean {
        val ref = StremioRefs.parseStream(data) ?: return false
        val streamAddons = StremioAddons.enabledAddons()
            .filter { it.manifest.hasResource("stream") }
        val targets = streamAddons
            .filter {
                it.manifest.supportsType(ref.type) &&
                    it.manifest.supportsId(ref.id)
            }
            .take(16)
        if (targets.isEmpty()) {
            if (streamAddons.isEmpty()) {
                AppLog.i(
                    "Stremio",
                    "No enabled addon provides stream for ${ref.type}/${ref.id}"
                )
            } else {
                AppLog.w(
                    "Stremio",
                    "Stream addons skipped for ${ref.type}/${ref.id}: " +
                        streamAddons.joinToString { loaded ->
                            "${loaded.addon.name} types=${loaded.manifest.types} " +
                                "prefixes=${loaded.manifest.idPrefixes}"
                        }
                )
            }
            return false
        }
        val found = AtomicBoolean(false)
        val skipped = AtomicInteger(0)
        coroutineScope {
            targets.map { loaded ->
                async {
                    val json = runCatching {
                        fetchStremioJson(
                            buildStremioStreamUrl(loaded.baseUrl, ref.type, ref.id)
                        )
                    }.getOrNull()
                    if (json == null) {
                        AppLog.w("Stremio", "Stream request failed for ${loaded.addon.name}")
                        return@async
                    }
                    val streams = parseStremioStreams(json)
                    if (streams.isEmpty()) {
                        AppLog.i(
                            "Stremio",
                            "No streams returned by ${loaded.addon.name} for ${ref.type}/${ref.id}"
                        )
                    }
                    for (stream in streams) {
                        val url = stream.url
                        if (url == null) {
                            skipped.incrementAndGet()
                            continue
                        }
                        val headers = stream.headers
                        val referer = headers.entries
                            .firstOrNull { it.key.equals("Referer", ignoreCase = true) }
                            ?.value.orEmpty()
                        val title = stream.title
                            ?: stream.description
                            ?: stream.filename
                            ?: stream.name
                            ?: loaded.manifest.name
                        val filename = stream.filename
                        val label = if (!filename.isNullOrBlank() &&
                            !title.contains(filename, ignoreCase = true)
                        ) {
                            "$title · $filename"
                        } else {
                            title
                        }
                        val source = stream.name?.takeIf { it.isNotBlank() }
                            ?: loaded.manifest.name
                        val quality = stremioQualityHeight(
                            listOf(label, stream.name.orEmpty(), filename.orEmpty())
                                .joinToString(" ")
                        )
                        val linkType = when {
                            isDashUrl(url) -> ExtractorLinkType.DASH
                            isHlsUrl(url) -> ExtractorLinkType.M3U8
                            else -> ExtractorLinkType.VIDEO
                        }
                        val link = newExtractorLink(
                            source = source,
                            name = label,
                            url = url,
                            type = linkType
                        ) {
                            this.referer = referer
                            this.quality = if (quality > 0) {
                                quality
                            } else {
                                Qualities.Unknown.value
                            }
                            this.headers = headers
                        }
                        found.set(true)
                        callback(link)
                        stream.subtitles.forEach { subtitle ->
                            subtitleCallback(
                                newSubtitleFile(
                                    lang = subtitle.lang,
                                    url = subtitle.url
                                )
                            )
                        }
                    }
                }
            }.awaitAll()
        }
        if (!found.get() && skipped.get() > 0) {
            AppLog.i(
                "Stremio",
                "Skipped ${skipped.get()} torrent/external stream(s) for ${ref.type}/${ref.id}"
            )
        }
        return found.get()
    }

    private suspend fun buildStremioLoadResponse(
        loaded: StremioLoadedAddon,
        meta: StremioMeta,
        requestedType: String
    ): LoadResponse? {
        val mediaType = meta.type.ifBlank { requestedType }.lowercase(Locale.ROOT)
        val isSeries = mediaType == "series" || mediaType == "anime" || meta.videos.isNotEmpty()
        val detailUrl = StremioRefs.detail(loaded.addon.id, mediaType, meta.id)
        val poster = resolveStremioUrl(loaded.baseUrl, meta.poster)
        val background = resolveStremioUrl(loaded.baseUrl, meta.background)
        val logo = resolveStremioUrl(loaded.baseUrl, meta.logo)
        val rating = meta.imdbRating?.let { Score.from10(it) }
        val tags = meta.genres.takeIf { it.isNotEmpty() }
        val actors = meta.cast.map { ActorData(Actor(it)) }.takeIf { it.isNotEmpty() }
        return if (isSeries) {
            val episodes = meta.videos.map { video ->
                val season = video.season
                val episode = video.episode
                val title = video.title ?: buildString {
                    if (season != null && episode != null) append("S$season E$episode")
                }.ifBlank { video.id }
                newEpisode(
                    url = StremioRefs.stream(mediaType, video.id),
                    initializer = {
                        name = title
                        this.season = season
                        this.episode = episode
                        posterUrl = resolveStremioUrl(loaded.baseUrl, video.thumbnail)
                        description = video.overview
                        video.released?.let { addDate(it) }
                    },
                    fix = false
                )
            }
            newTvSeriesLoadResponse(
                name = meta.name,
                url = detailUrl,
                type = mapStremioType(mediaType, isSeries = true),
                episodes = episodes
            ) {
                posterUrl = poster
                backgroundPosterUrl = background
                logoUrl = logo
                plot = meta.description
                year = meta.year
                score = rating
                this.tags = tags
                duration = meta.runtimeMinutes
                this.actors = actors
            }
        } else {
            newMovieLoadResponse(
                name = meta.name,
                url = detailUrl,
                type = mapStremioType(mediaType, isSeries = false),
                dataUrl = StremioRefs.stream(mediaType, meta.id)
            ) {
                posterUrl = poster
                backgroundPosterUrl = background
                logoUrl = logo
                plot = meta.description
                year = meta.year
                score = rating
                this.tags = tags
                duration = meta.runtimeMinutes
                this.actors = actors
            }
        }
    }
}

private fun String?.ifBlank(fallback: () -> String): String =
    if (this.isNullOrBlank()) fallback() else this
