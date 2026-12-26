package com.bitstream.app.engine

import android.content.Context
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.plugins.PluginManager
import com.lagradost.cloudstream3.plugins.RepositoryManager
import com.lagradost.cloudstream3.ui.settings.extensions.RepositoryData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class EngineState(
    val syncing: Boolean = false,
    val plugins: Int = 0,
    val providers: Int = 0,
    val message: String = "Not synced yet"
)

/**
 * Orchestrates the extension engine.
 *
 * Caching strategy:
 *  - Bundled/installed plugins are loaded from disk on every launch (fast, local),
 *    so providers are available immediately.
 *  - The network sync (repository update) runs at most once per [SYNC_INTERVAL_MS],
 *    or when the user explicitly taps "Resync".
 */
object Engine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(EngineState())
    val state: StateFlow<EngineState> = _state

    private var started = false

    private const val PREFS = "bitstream_engine"
    private const val KEY_LAST_SYNC = "last_sync_ms"
    private const val KEY_DEFAULTS_VERSION = "defaults_version"
    private const val DEFAULTS_VERSION = 3
    private const val SYNC_INTERVAL_MS = 24 * 60 * 60 * 1000L // 24 hours

    private data class Bundled(val internalName: String, val asset: String, val repoUrl: String)

    private val BUNDLED = listOf(
        Bundled(
            internalName = "MegaProvider",
            asset = "MegaProvider.cs3",
            repoUrl = RepositoryManager.PREBUILT_REPOSITORIES.first().url
        )
    )

    /**
 * Auto-installed from the planted megarepo so the user only has to pick which
 * providers to use (toggle on/off). The rest are available in the catalog.
 */
    private val DEFAULT_PROVIDERS = listOf(
        "MegaProvider",
        // Multi / movies & series
        "StreamPlay",
        "SuperStream",
        "Cinefreak",
        "Goojara",
        "HDhub4u",
        "MoviesDrive",
        "VegaMovies",
        "MovieBoxProvider",
        "UHDmoviesProvider",
        "YTS",
        // Indonesia / Asian
        "IdlixProvider",
        "LayarKacaProvider",
        "Pencurimovie",
        "Pmsm",
        "KisskhProvider",
        // Anime
        "Anichi",
        "AnimePahe",
        "HiAnime",
        "Kickassanime"
    )

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun start(context: Context) {
        RepositoryManager.init(context)
        if (started) return
        started = true
        scope.launch {
            // Delete the update APK that installed the running version (and stale
            // downloads), so app storage does not keep every update package.
            Updater.cleanupDownloaded(context.applicationContext)
            // A failed subtitle download used to be saved as a file anyway, and
            // the player then disabled that track on every playback.
            SubtitleFiles.sanitizeCache(context.applicationContext)
            sync(context.applicationContext, force = false)
        }
    }

    /** Force a repository update (also clears the cached home feed). */
    fun resync(context: Context) {
        HomeFeedCache.clear(context)
        ProviderCatalogCache.clear()
        PlaybackResolver.clear()
        ProviderSearchCache.clear()
        scope.launch { sync(context.applicationContext, force = true) }
    }

    /**
     * Force a repository update and suspend until it finishes. Used by buttons
     * that show a spinner, so the UI can report the real result instead of
     * racing the fire-and-forget [resync].
     */
    /** Returns false when the repositories could not be fetched. */
    suspend fun resyncAndWait(context: Context): Boolean {
        HomeFeedCache.clear(context)
        ProviderCatalogCache.clear()
        PlaybackResolver.clear()
        ProviderSearchCache.clear()
        return sync(context.applicationContext, force = true)
    }

    /** Append a line to the in-app engine log (also used by the player). */
    fun note(text: String) = log(text)

    private fun log(text: String) {
        // Keep diagnostics in the shared ring buffer. Pushing every log line
        // through EngineState used to invalidate every screen collecting the
        // engine state, which caused startup and search-time recompositions.
        AppLog.i("Engine", text)
    }

    private val syncMutex = Mutex()
    private suspend fun sync(context: Context, force: Boolean): Boolean {
        return syncMutex.withLock {
        _state.value = _state.value.copy(syncing = true, message = "Loading plugins…")
        try {
            // Register the virtual Stremio provider from the stored addons before
            // counting providers, so it behaves like any other source.
            runCatching { StremioAddons.sync(context) }
                .onFailure { log("Stremio: ${it.message}") }
            // Fast, local path: bundled + installed plugins.
            installBundled(context)
            val failedExtensions = PluginManager.loadAllInstalled(context)
            if (failedExtensions.isNotEmpty()) {
                // Surface the reason for each failure in the in-app log; otherwise
                // a failed extension is only visible in logcat and the last failure
                // overwrites the reasons for the earlier ones.
                log("Failed extensions: ${failedExtensions.joinToString()}")
                val reasons = PluginManager.lastErrors
                if (reasons.isNotEmpty()) {
                    reasons.forEach { (name, err) ->
                        log("$name: ${err.lineSequence().take(4).joinToString(" | ")}")
                    }
                } else {
                    PluginManager.lastError?.let { err ->
                        log(err.lineSequence().take(5).joinToString("\n"))
                    }
                }
            }
            // Extensions subscribe to this hook once their load() ran, but the
            // host never fired it, so their post-load setup was skipped.
            runCatching {
                withContext(Dispatchers.Main) {
                    com.lagradost.cloudstream3.MainActivity.afterPluginsLoadedEvent(true)
                }
            }
            val localProviders = APIHolder.apis.size
            log("Local load: ${PluginManager.plugins.size} plugins, $localProviders providers")
            _state.value = _state.value.copy(
                syncing = false,
                plugins = PluginManager.plugins.size,
                providers = localProviders,
                message = if (localProviders > 0) "$localProviders providers active" else "No providers"
            )

            // Network path is throttled.
            val last = prefs(context).getLong(KEY_LAST_SYNC, 0L)
            val storedDefaults = prefs(context).getInt(KEY_DEFAULTS_VERSION, 0)
            val due = force ||
                storedDefaults != DEFAULTS_VERSION ||
                System.currentTimeMillis() - last > SYNC_INTERVAL_MS
            if (!due) {
                log("Network sync skipped (cached)")
                return@withLock true
            }

            _state.value = _state.value.copy(syncing = true, message = "Updating sources…")
            val fetched = installDefaults(context)
            val failedAfter = PluginManager.loadAllInstalled(context)
            if (failedAfter.isNotEmpty()) {
                log("Failed after sync: ${failedAfter.joinToString()}")
                PluginManager.lastErrors.forEach { (name, err) ->
                    log("$name: ${err.lineSequence().take(4).joinToString(" | ")}")
                }
            }
            if (fetched) {
                prefs(context).edit()
                    .putLong(KEY_LAST_SYNC, System.currentTimeMillis())
                    .putInt(KEY_DEFAULTS_VERSION, DEFAULTS_VERSION)
                    .apply()
            } else {
                // An offline first run must retry on the next launch rather than
                // sleep for 24 hours before trying to install the defaults again.
                log("Repository sync returned no plugins; will retry")
            }

            val providers = APIHolder.apis.size
            log("Providers registered: $providers")
            _state.value = _state.value.copy(
                syncing = false,
                plugins = PluginManager.plugins.size,
                providers = providers,
                message = if (providers > 0) "$providers providers active" else "No providers"
            )
            fetched
        } catch (t: Throwable) {
            log("ERROR: ${t.message}")
            _state.value = _state.value.copy(
                syncing = false,
                plugins = PluginManager.plugins.size,
                providers = APIHolder.apis.size,
                message = "Failed: ${t.message}"
            )
            false
        }
        }
    }

    private suspend fun installBundled(context: Context) = withContext(Dispatchers.IO) {
        val removed = PluginRemovalPrefs.removed(context)
        BUNDLED.forEach { bundled ->
            if (bundled.internalName in removed) {
                log("Bundled ${bundled.internalName}: skipped (uninstalled)")
                return@forEach
            }
            try {
                val target = PluginManager.getPluginPath(context, bundled.internalName, bundled.repoUrl)
                // Refresh the bundled copy whenever the asset changes, so an app
                // update can ship a newer bootstrap extension without requiring a
                // fresh install. Write through a temp file so a partial copy can
                // never leave a corrupt .cs3 behind.
                val assetBytes = context.assets.open("plugins/${bundled.asset}")
                    .use { it.readBytes() }
                val currentBytes = if (target.exists()) {
                    runCatching { target.readBytes() }.getOrNull()
                } else {
                    null
                }
                if (currentBytes == null || !currentBytes.contentEquals(assetBytes)) {
                    target.parentFile?.mkdirs()
                    val tmp = java.io.File(target.parentFile, target.name + ".tmp")
                    tmp.outputStream().use { it.write(assetBytes) }
                    if (target.exists()) runCatching { target.delete() }
                    if (!tmp.renameTo(target)) {
                        tmp.copyTo(target, overwrite = true)
                        tmp.delete()
                    }
                }
                val ok = PluginManager.loadPlugin(context, target, bundled.internalName, null)
                if (ok) {
                    log("Bundled ${bundled.internalName}: loaded")
                } else {
                    log("Bundled ${bundled.internalName}: FAILED")
                    PluginManager.lastError?.let { err ->
                        log(err.lineSequence().take(16).joinToString("\n"))
                    }
                }
            } catch (t: Throwable) {
                log("Bundled ${bundled.internalName} error: ${t.message}")
            }
        }
    }

    /**
     * Fetches every configured repo once, then installs the default provider set.
     * Returns false only when no repository could be read or none returned any
     * plugins, so a single permanently-missing/uninstalled default provider does
     * not force a full network resync on every app launch.
     */
    private suspend fun installDefaults(context: Context): Boolean {
        val repos = RepositoryManager.getRepositories().toList().distinctBy { it.url }

        var repoReadOk = false
        val allPlugins = repos.flatMap { repo ->
            val result = catchingCancellation { RepositoryManager.getRepoPlugins(repo) }
            if (result.isSuccess) repoReadOk = true
            result.onFailure { error ->
                log("Repository ${repo.name}: ${error.message}")
            }
            result.getOrDefault(emptyList())
        }.distinctBy { it.second.internalName.lowercase() }
        if (!repoReadOk || allPlugins.isEmpty()) return false

        val byName = allPlugins.groupBy { it.second.internalName.lowercase() }
        var installFailed = false
        var anyInstalled = false

        DEFAULT_PROVIDERS.forEach { name ->
            if (PluginRemovalPrefs.isRemoved(context, name)) {
                log("Install $name: skipped (uninstalled)")
                return@forEach
            }
            val entry = byName[name.lowercase()]?.firstOrNull { it.second.url.isNotBlank() }
            if (entry == null) {
                log("Install $name: not found")
                installFailed = true
                return@forEach
            }
            val installed = PluginManager.installedVersion(
                context,
                entry.second.internalName,
                entry.first.url
            )
            // Existing default extensions used to be loaded from the old file
            // forever. Force a download only when the repository advertises a
            // newer version, so normal startup stays offline and instant.
            val force = installed != null && entry.second.version > installed
            val ok = PluginManager.install(context, entry.second, entry.first, force = force)
            log("Install $name: ${if (ok) "ok" else "failed"}")
            if (ok) anyInstalled = true else installFailed = true
            delay(250)
        }
        if (installFailed) {
            log("Some default providers failed; keeping the current set")
        }
        // Stamp the 24h sync only when at least one default is usable (or none
        // are expected because the user uninstalled them all). A reachable repo
        // JSON with every plugin download blocked must retry next launch.
        return anyInstalled || !installFailed
    }
}
