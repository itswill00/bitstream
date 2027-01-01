package com.bitstream.app.engine

import android.content.Context
import com.lagradost.cloudstream3.plugins.PluginManager
import com.lagradost.cloudstream3.plugins.RepositoryManager
import com.lagradost.cloudstream3.plugins.SitePlugin
import com.lagradost.cloudstream3.ui.settings.extensions.RepositoryData
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.async
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class AvailableProvider(
    val name: String,
    val internalName: String,
    val language: String?,
    val tvTypes: List<String>,
    val repoName: String,
    val repoUrl: String,
    val pluginUrl: String,
    val installed: Boolean,
    /** Version advertised by the repository. */
    val version: Int = 0,
    /** Version of the installed copy, or null when it is not installed. */
    val installedVersion: Int? = null,
    /** Repository-provided icon for the extension, when it has one. */
    val iconUrl: String? = null
) {
    /** True when the repository has a newer build than the one on disk. */
    val updateAvailable: Boolean
        get() = installed && installedVersion != null && version > installedVersion
}

/**
 * Marks one catalog row installed or uninstalled without refetching the whole
 * catalog. The Sources screen uses this after an explicit install or uninstall
 * so the list stays still instead of reloading under the user's finger.
 */
fun List<AvailableProvider>.withInstalledVersion(
    internalName: String,
    installedVersion: Int?
): List<AvailableProvider> = map { provider ->
    if (provider.internalName == internalName) {
        provider.copy(
            installed = installedVersion != null,
            installedVersion = installedVersion
        )
    } else {
        provider
    }
}

/**
 * In-memory catalog cache. Opening Sources > Extensions used to refetch every
 * repository and plugin list every time, which is why the page showed its
 * loading state so often. The installed flags are refreshed from disk on each
 * read, so installs and updates are still immediate.
 */
object ProviderCatalogCache {
    private const val TTL_MS = 30 * 60 * 1000L
    private val mutex = Mutex()
    @Volatile private var entry: Pair<List<AvailableProvider>, Long>? = null

    /** Cached rows for an instant first paint; may be stale. */
    fun peek(): List<AvailableProvider>? = entry?.first

    fun clear() {
        entry = null
    }

    /** Updates the installed marks of the cached rows without fetching anything. */
    suspend fun refreshCached(context: Context) {
        val cached = entry ?: return
        entry = withCurrentInstalls(context, cached.first) to cached.second
    }

    /** [rows] with their installed marks read from disk again. */
    suspend fun withCurrentInstalls(
        context: Context,
        rows: List<AvailableProvider>
    ): List<AvailableProvider> = withContext(Dispatchers.IO) { refreshInstalled(context, rows) }

    suspend fun load(context: Context, force: Boolean = false): List<AvailableProvider> {
        val now = System.currentTimeMillis()
        if (!force) {
            entry?.takeIf { now - it.second < TTL_MS }?.let { cached ->
                val refreshed = withContext(Dispatchers.IO) {
                    refreshInstalled(context, cached.first)
                }
                // Keep peek() in sync with installs so reopening or bumping the
                // version does not briefly show the old installed flags.
                entry = refreshed to cached.second
                return refreshed
            }
        }
        return mutex.withLock {
            val current = entry
            val currentNow = System.currentTimeMillis()
            if (!force && current != null && currentNow - current.second < TTL_MS) {
                val refreshed = withContext(Dispatchers.IO) {
                    refreshInstalled(context, current.first)
                }
                entry = refreshed to current.second
                return@withLock refreshed
            }
            val fetched = withContext(Dispatchers.IO) { fetchProviderCatalog(context) }
            val rows = fetched.rows.ifEmpty { current?.first.orEmpty() }
            val refreshed = withContext(Dispatchers.IO) { refreshInstalled(context, rows) }
            // A partial catalog (one repo failed) is still useful for this load,
            // but must not be cached for 30 minutes as if it were complete.
            when {
                fetched.complete && fetched.rows.isNotEmpty() -> entry = refreshed to currentNow
                current != null -> entry = refreshed to current.second
            }
            refreshed
        }
    }

    private fun refreshInstalled(
        context: Context,
        providers: List<AvailableProvider>
    ): List<AvailableProvider> = providers.map { provider ->
        val installed = PluginManager.getPluginPath(
            context,
            provider.internalName,
            provider.repoUrl
        ).exists()
        provider.copy(
            installed = installed,
            installedVersion = PluginManager.installedVersion(
                context,
                provider.internalName,
                provider.repoUrl
            )
        )
    }
}

/** Returns the cached catalog, or fetches it when the cache is empty or forced. */
suspend fun loadProviderCatalog(
    context: Context,
    force: Boolean = false
): List<AvailableProvider> {
    val rows = ProviderCatalogCache.load(context, force)
    val allowNsfw = nsfwContentAllowed()
    return rows.filter { allowNsfw || !isNsfwTypeList(it.tvTypes) }
}

private data class CatalogFetch(val rows: List<AvailableProvider>, val complete: Boolean)

/** Fetches the full provider catalog from every configured repository. */
private suspend fun fetchProviderCatalog(context: Context): CatalogFetch =
    withContext(Dispatchers.IO) {
        val repos = RepositoryManager.getRepositories().toList().distinctBy { it.url }

        // Repositories are independent network calls. Fetching them a few at a
        // time cuts the time to fill the extension catalog without flooding
        // every host at once.
        val gate = Semaphore(6)
        val fetchedAll = coroutineScope {
            repos.map { repo ->
                async {
                    gate.withPermit {
                        catchingCancellation { RepositoryManager.getRepoPlugins(repo) }
                    }
                }
            }.awaitAll()
        }
        val result = mutableListOf<AvailableProvider>()
        var succeeded = false
        var failedRepos = 0
        var failure: Throwable? = null
        repos.forEachIndexed { index, _ ->
            val fetched = fetchedAll[index]
            if (fetched.isSuccess) succeeded = true else {
                failure = fetched.exceptionOrNull()
                failedRepos++
            }
            fetched.getOrDefault(emptyList())
                .forEach { (repository, plugin) ->
                    if (plugin.internalName.isBlank() || plugin.url.isBlank()) return@forEach
                    val types = plugin.tvTypes ?: emptyList()
                    val installed = PluginManager.getPluginPath(context, plugin.internalName, repository.url).exists()
                    result.add(
                        AvailableProvider(
                            name = plugin.name.ifBlank { plugin.internalName },
                            internalName = plugin.internalName,
                            language = plugin.language,
                            tvTypes = types,
                            repoName = repository.name,
                            repoUrl = repository.url,
                            pluginUrl = plugin.url,
                            installed = installed,
                            version = plugin.version,
                            installedVersion = PluginManager.installedVersion(
                                context,
                                plugin.internalName,
                                repository.url
                            ),
                            iconUrl = plugin.iconUrl
                        )
                    )
                }
        }
        if (!succeeded && repos.isNotEmpty()) {
            // The UI distinguishes a failed fetch from an empty catalog so it can
            // offer Retry instead of telling the user to add a repository.
            throw failure ?: IllegalStateException("Could not read any repository")
        }
        val canonicalRepo = RepositoryManager.PREBUILT_REPOSITORIES.firstOrNull()?.url
        val bestByName = result.groupBy { it.internalName }.mapValues { (_, rows) ->
            rows.maxWithOrNull(
                compareBy<AvailableProvider> { it.version }
                    .thenBy { it.installed }
                    .thenBy { it.installedVersion ?: -1 }
                    .thenBy { if (it.repoUrl == canonicalRepo) 1 else 0 }
            ) ?: rows.first()
        }
        CatalogFetch(
            rows = bestByName.values.sortedBy { it.name.lowercase() },
            complete = failedRepos == 0
        )
    }

suspend fun installProvider(context: Context, available: AvailableProvider): Boolean {
    val ok = withContext(Dispatchers.IO) {
        val plugin = SitePlugin(
            url = available.pluginUrl,
            internalName = available.internalName,
            name = available.name,
            language = available.language
        )
        val installed = PluginManager.install(
            context,
            plugin,
            RepositoryData(name = available.repoName, url = available.repoUrl),
            // Updating re-downloads the file on top of the installed copy.
            force = available.installed
        )
        // Installing from Available is an explicit choice, so stop treating the
        // plugin as removed and let the default set keep and update it again.
        if (installed) PluginRemovalPrefs.setRemoved(context, available.internalName, false)
        installed
    }
    // Home, Search and Sources cache their provider lists keyed on this revision.
    if (ok) {
        ProviderPrefs.bumpVersion()
        HomeFeedCache.clear(context)
    }
    return ok
}