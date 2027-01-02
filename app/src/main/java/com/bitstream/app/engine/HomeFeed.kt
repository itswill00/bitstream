package com.bitstream.app.engine

import android.content.Context
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.SearchResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

/** Cache key for the merged "all providers" feed. */
const val ALL_PROVIDERS = "__all__"

private const val MAX_MERGE_PROVIDERS = 6
private const val MAX_SECTIONS_PER_PROVIDER = 9
private const val MAX_TOTAL_SECTIONS = 30
private const val MAX_CONCURRENT_HOME_REQUESTS = 8
private val homeRequestGate = Semaphore(MAX_CONCURRENT_HOME_REQUESTS)

data class HomeSection(
    val name: String,
    val items: List<LiveResult>,
    val horizontal: Boolean = false,
    /** Provider the section came from (provider picker + load more). */
    val provider: String = "",
    /** Section name before any provider prefix, used to match pages. */
    val sourceName: String = name,
    /** Index into the provider's `mainPage` requests, for loading more pages. */
    val requestIndex: Int = -1,
    /** Last loaded page. */
    val page: Int = 1,
    /** Whether the provider reports more pages. */
    val hasNext: Boolean = false
)

/** Disk cache for the home feed so the app opens instantly. */
object HomeFeedCache {
    private const val PREFS = "bitstream_cache"
    private const val KEY_FEEDS = "home_feeds"
    const val TTL_MS = 30 * 60 * 1000L // 30 minutes

    /** Provider-specific feeds kept on disk; the merged feed is always kept. */
    private const val MAX_FEEDS = 16

    private val writeLock = Any()

    // Memoized peek so returning to Home does not re-parse the whole feed blob.
    @Volatile private var peekRaw: String? = null
    @Volatile private var peekSections: List<HomeSection>? = null

    // The last parsed feeds, kept in memory so a tab switch back to Home or
    // Search reuses the exact same section objects. Re-reading the disk blob
    // produced a new list on every visit, which re-shuffled Home's hero and
    // flashed its shimmer skeleton while the transition was still settling.
    private data class MemoryEntry(val sections: List<HomeSection>, val at: Long)
    @Volatile private var memoryFeeds: Map<String, MemoryEntry> = emptyMap()

    /** Last parsed feed for [key], if this process has already loaded it. */
    fun memory(key: String): List<HomeSection>? =
        memoryFeeds[key]?.sections?.let(::filterNsfwHomeSections)

    /** Memory hit that is still inside the cache TTL, avoiding a disk parse. */
    fun fresh(key: String, now: Long = System.currentTimeMillis()): List<HomeSection>? =
        memoryFeeds[key]?.takeIf { now - it.at < TTL_MS }?.sections
            ?.let(::filterNsfwHomeSections)

    private fun remember(key: String, sections: List<HomeSection>, at: Long) {
        var next = memoryFeeds + (key to MemoryEntry(sections, at))
        if (next.size > MAX_FEEDS + 1) {
            val oldest = next.filterKeys { it != ALL_PROVIDERS }
                .minByOrNull { it.value.at }
                ?.key
            if (oldest != null) next = next - oldest
        }
        memoryFeeds = next
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun readFeeds(ctx: Context): JSONObject? =
        prefs(ctx).getString(KEY_FEEDS, null)?.let { runCatching { JSONObject(it) }.getOrNull() }

    private fun parseSections(arr: JSONArray?): List<HomeSection> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val itemsArr = o.optJSONArray("items") ?: JSONArray()
            val items = (0 until itemsArr.length()).mapNotNull { j ->
                val io = itemsArr.optJSONObject(j) ?: return@mapNotNull null
                LiveResult(
                    name = io.optString("name"),
                    url = io.optString("url"),
                    apiName = io.optString("apiName"),
                    posterUrl = io.optString("posterUrl").ifBlank { null },
                    type = io.optString("type").ifBlank { null },
                    rating = io.optDouble("rating", -1.0).takeIf { it >= 0.1 }
                )
            }
            if (items.isEmpty()) null else HomeSection(
                name = o.optString("name"),
                items = items,
                horizontal = o.optBoolean("horizontal", false),
                provider = o.optString("provider"),
                sourceName = o.optString("sourceName").ifBlank { o.optString("name") },
                requestIndex = o.optInt("requestIndex", -1),
                page = o.optInt("page", 1),
                hasNext = o.optBoolean("hasNext", false)
            )
        }
    }

    private fun sectionToJson(sec: HomeSection): JSONObject {
        val items = JSONArray()
        sec.items.forEach { item ->
            items.put(
                JSONObject().apply {
                    put("name", item.name)
                    put("url", item.url)
                    put("apiName", item.apiName)
                    put("posterUrl", item.posterUrl ?: "")
                    put("type", item.type ?: "")
                    if (item.rating != null) put("rating", item.rating)
                }
            )
        }
        return JSONObject().apply {
            put("name", sec.name)
            put("horizontal", sec.horizontal)
            put("provider", sec.provider)
            put("sourceName", sec.sourceName)
            put("requestIndex", sec.requestIndex)
            put("page", sec.page)
            put("hasNext", sec.hasNext)
            put("items", items)
        }
    }

    /** Any cached feed, for an instant first paint before the network responds. */
    fun peek(ctx: Context): List<HomeSection>? = synchronized(writeLock) {
        val raw = prefs(ctx).getString(KEY_FEEDS, null) ?: return@synchronized null
        if (raw == peekRaw) return@synchronized peekSections
        val feeds = runCatching { JSONObject(raw) }.getOrNull() ?: return@synchronized null
        val obj = feeds.optJSONObject(ALL_PROVIDERS) ?: return@synchronized null
        val sections = parseSections(obj.optJSONArray("sections")).ifEmpty { null }
        peekRaw = raw
        peekSections = sections
        if (sections != null) remember(ALL_PROVIDERS, sections, obj.optLong("at", 0L))
        sections?.let(::filterNsfwHomeSections)
    }

    fun get(ctx: Context, key: String): Pair<List<HomeSection>, Long>? = synchronized(writeLock) {
        val feeds = readFeeds(ctx) ?: return@synchronized null
        val obj = feeds.optJSONObject(key) ?: return@synchronized null
        val sections = parseSections(obj.optJSONArray("sections"))
        if (sections.isEmpty()) return@synchronized null
        val at = obj.optLong("at", 0L)
        remember(key, sections, at)
        filterNsfwHomeSections(sections) to at
    }

    fun put(ctx: Context, key: String, sections: List<HomeSection>) {
        runCatching {
            // Every feed lives in one JSON blob, so two providers caching at the
            // same time used to overwrite each other's read-modify-write.
            synchronized(writeLock) {
                val feeds = readFeeds(ctx) ?: JSONObject()
                val arr = JSONArray()
                sections.forEach { arr.put(sectionToJson(it)) }
                feeds.put(
                    key,
                    JSONObject().apply {
                        put("at", System.currentTimeMillis())
                        put("sections", arr)
                    }
                )
                if (feeds.length() > MAX_FEEDS) {
                    // Switching between many providers used to leave one full
                    // feed behind per provider, in one ever-growing blob.
                    val oldest = feeds.keys().asSequence()
                        .filter { it != ALL_PROVIDERS }
                        .minByOrNull { feeds.optJSONObject(it)?.optLong("at", 0L) ?: 0L }
                    if (oldest != null) feeds.remove(oldest)
                }
                prefs(ctx).edit().putString(KEY_FEEDS, feeds.toString()).apply()
                remember(key, sections, System.currentTimeMillis())
            }
        }
    }

    fun clear(ctx: Context) {
        synchronized(writeLock) {
            prefs(ctx).edit().remove(KEY_FEEDS).apply()
            peekRaw = null
            peekSections = null
            memoryFeeds = emptyMap()
        }
    }
}

/**
 * Applies the NSFW policy on every read path, including cached feeds and pages
 * loaded after page one. [HomeFeedCache] can contain a feed written while the
 * switch was on; filtering here keeps a policy change or restored backup from
 * flashing adult rows before the next refresh.
 */
internal fun filterNsfwHomeSections(sections: List<HomeSection>): List<HomeSection> {
    if (nsfwContentAllowed()) return sections
    return sections.mapNotNull { section ->
        if (isNsfwApiName(section.provider)) return@mapNotNull null
        val items = section.items.filterNot {
            isNsfwContent(it.apiName.ifBlank { section.provider }, it.type)
        }
        if (items.isEmpty()) null else section.copy(items = items)
    }
}

private fun cleanHomeSections(sections: List<HomeSection>): List<HomeSection> =
    filterNsfwHomeSections(dedupeHomeSections(sections))

/** Enabled providers that expose a home page, alphabetically. */
fun homeProviders(): List<String> =
    APIHolder.apis.toList()
        .filter { it.mainPage.isNotEmpty() && ProviderPrefs.isEnabled(it.name) }
        .filter { nsfwContentAllowed() || !it.isNsfwProvider() }
        .map { it.name }
        .distinct()
        .sorted()

private fun homeApis(): List<MainAPI> =
    APIHolder.apis.toList()
        .filter { it.mainPage.isNotEmpty() && ProviderPrefs.isEnabled(it.name) }
        .filter { nsfwContentAllowed() || !it.isNsfwProvider() }
        .distinctBy { it.name }

private fun toLive(r: SearchResponse): LiveResult? {
    if (r.name.isBlank() || r.url.isBlank()) return null
    PosterHeaders.remember(r.posterUrl, r.posterHeaders)
    return LiveResult(
        name = r.name,
        url = r.url,
        apiName = r.apiName,
        posterUrl = r.posterUrl,
        type = r.type?.name,
        rating = r.rating10()
    )
}

/**
 * Loads the home feed for a provider, or the merged feed of several providers
 * when [provider] is null. Uses a disk cache so opening the app is instant.
 */
suspend fun loadHomeFeed(
    context: Context,
    provider: String? = null,
    force: Boolean = false
): List<HomeSection> = withContext(Dispatchers.IO) {
    val key = provider ?: ALL_PROVIDERS
    val now = System.currentTimeMillis()
    if (!force) {
        HomeFeedCache.fresh(key, now)?.let {
            return@withContext cleanHomeSections(it)
        }
    }
    val cached = HomeFeedCache.get(context, key)
    if (!force && cached != null && now - cached.second < HomeFeedCache.TTL_MS) {
        return@withContext cleanHomeSections(cached.first)
    }
    val fresh = catchingCancellation { fetchHomeFeed(provider) }.getOrDefault(emptyList())
    val chosen = fresh.ifEmpty { cached?.first ?: emptyList() }
    val clean = cleanHomeSections(chosen)
    if (fresh.isNotEmpty()) HomeFeedCache.put(context, key, clean)
    clean
}

private suspend fun fetchHomeFeed(provider: String?): List<HomeSection> = coroutineScope {
    val apis = homeApis()
    // Pick a different subset of providers on each refresh instead of always the
    // same alphabetically first four, so the home page changes between opens.
    val targets = if (provider == null) apis.shuffled().take(MAX_MERGE_PROVIDERS)
    else apis.filter { it.name == provider }
    if (targets.isEmpty()) return@coroutineScope emptyList()

    val results = targets.map { api ->
        async {
            api.name to catchingCancellation { loadProviderSections(api) }
                .getOrDefault(emptyList())
        }
    }.awaitAll().filter { it.second.isNotEmpty() }

    when {
        results.isEmpty() -> emptyList()
        provider != null -> results.first().second
        results.size == 1 -> results.first().second
        else -> {
            // Interleave the providers round-robin (row 1 from each provider, then
            // row 2, ...) so the top of Home is not dominated by a single source.
            val prefixed = results.map { (name, sections) ->
                sections.map { it.copy(name = "$name · ${it.name}") }
            }
            interleaveSections(prefixed).take(MAX_TOTAL_SECTIONS)
        }
    }
}

/** Round-robins the per-provider section lists into one mixed list. */
private fun interleaveSections(perProvider: List<List<HomeSection>>): List<HomeSection> {
    if (perProvider.isEmpty()) return emptyList()
    val out = mutableListOf<HomeSection>()
    var index = 0
    while (true) {
        var added = false
        perProvider.forEach { sections ->
            sections.getOrNull(index)?.let { out.add(it); added = true }
        }
        if (!added) break
        index++
    }
    return out
}

private suspend fun loadProviderSections(api: MainAPI): List<HomeSection> = coroutineScope {
    val requests = api.mainPage
    val responses = requests.mapIndexed { index, mp ->
        async {
            index to homeRequestGate.withPermit {
                withTimeoutOrNull(15_000) {
                    catchingCancellation {
                        api.getMainPage(1, MainPageRequest(mp.name, mp.data, mp.horizontalImages))
                    }.getOrNull()
                }
            }
        }
    }.awaitAll()

    dedupeHomeSections(
        responses.flatMap { (index, response) ->
            val hasNext = response?.hasNext == true
            response?.items?.mapNotNull { pageList ->
                val items = pageList.list.mapNotNull { toLive(it) }
                    .distinctBy { "${it.apiName}|${it.url}" }
                if (items.isEmpty()) null else HomeSection(
                    name = pageList.name,
                    items = items,
                    horizontal = pageList.isHorizontalImages,
                    provider = api.name,
                    sourceName = pageList.name,
                    requestIndex = index,
                    page = 1,
                    hasNext = hasNext
                )
            } ?: emptyList()
        }
    ).take(MAX_SECTIONS_PER_PROVIDER)
}

/**
 * Drops sections that repeat content the feed has already shown.
 *
 * Some providers expose the same endpoint under several main-page names
 * ("Trending" and "Popular Movies" are a common pair), which used to render two
 * identical rows. A section whose whole item set was already seen is removed;
 * a partially overlapping section keeps only its unseen titles, and duplicate
 * items inside one section collapse to the first occurrence.
 */
internal fun dedupeHomeSections(sections: List<HomeSection>): List<HomeSection> {
    val seenItems = HashSet<String>()
    val seenSignatures = HashSet<String>()
    val out = ArrayList<HomeSection>(sections.size)
    sections.forEach { section ->
        val items = section.items.filter { item ->
            seenItems.add(item.apiName + "|" + item.url)
        }
        if (items.isEmpty()) return@forEach
        val signature = items.map { it.apiName + "|" + it.url }.sorted().joinToString("\u0000")
        if (!seenSignatures.add(signature)) return@forEach
        out += section.copy(items = items)
    }
    return out
}

/** One page of a home section, and whether its artwork is wide (16:9). */
data class SectionPage(
    val items: List<LiveResult>,
    val hasNext: Boolean,
    val horizontal: Boolean = false
)

/** Loads [page] of a section (page 2, 3, ...). */
suspend fun loadSectionPage(
    provider: String,
    requestIndex: Int,
    sourceName: String,
    page: Int
): SectionPage = withContext(Dispatchers.IO) {
    val none = SectionPage(emptyList(), hasNext = false)
    if (!ProviderPrefs.isEnabled(provider)) return@withContext none
    if (!nsfwContentAllowed() && isNsfwApiName(provider)) return@withContext none
    awaitProvider(provider)
    val api = APIHolder.getApiFromNameNull(provider) ?: return@withContext none
    val request = api.mainPage.getOrNull(requestIndex) ?: return@withContext none
    val response = catchingCancellation {
        withTimeoutOrNull(20_000) {
            api.getMainPage(page, MainPageRequest(request.name, request.data, request.horizontalImages))
        }
    }.getOrNull() ?: throw IllegalStateException("Category page failed to load")

    // Match the section that was paged. Falling back to the first section used to
    // append a completely different row ("Action" load-more pulling "Trending").
    // A single-section response is still accepted: some providers ignore the name.
    val list = response.items.firstOrNull { it.name == sourceName }
        ?: response.items.singleOrNull()
    val items = list?.list?.mapNotNull { toLive(it) }
        ?.filter { nsfwContentAllowed() || !isNsfwContent(it.apiName.ifBlank { provider }, it.type) }
        ?: emptyList()
    SectionPage(items, response.hasNext, list?.isHorizontalImages == true)
}
