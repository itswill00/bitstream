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
import kotlinx.coroutines.withContext

data class EngineState(
    val syncing: Boolean = false,
    val plugins: Int = 0,
    val providers: Int = 0,
    val message: String = "Not synced yet",
    val logs: List<String> = emptyList()
)

/**
 * Orchestrates the extension engine:
 *  1. installs bundled plugins from assets (deterministic, offline),
 *  2. loads every installed `.cs3`,
 *  3. best-effort syncs the megarepo / provider repos for updates.
 */
object Engine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(EngineState())
    val state: StateFlow<EngineState> = _state

    private var started = false

    private val FALLBACK_REPOS = listOf(
        RepositoryData(
            name = "Phisher Repo",
            url = "https://raw.githubusercontent.com/phisher98/cloudstream-extensions-phisher/refs/heads/builds/repo.json"
        )
    )

    private data class Bundled(val internalName: String, val asset: String, val repoUrl: String)

    private val BUNDLED = listOf(
        Bundled(
            internalName = "MegaProvider",
            asset = "MegaProvider.cs3",
            repoUrl = RepositoryManager.PREBUILT_REPOSITORIES.first().url
        ),
        Bundled(
            internalName = "StreamPlay",
            asset = "StreamPlay.cs3",
            repoUrl = FALLBACK_REPOS.first().url
        )
    )

    private val AUTO_INSTALL = listOf("MegaProvider", "StreamPlay")

    fun start(context: Context) {
        RepositoryManager.init(context)
        if (started) return
        started = true
        scope.launch { sync(context.applicationContext) }
    }

    fun resync(context: Context) {
        scope.launch { sync(context.applicationContext) }
    }

    private fun log(text: String) {
        _state.value = _state.value.copy(
            logs = (_state.value.logs + text).takeLast(40)
        )
    }

    private suspend fun sync(context: Context) {
        _state.value = EngineState(syncing = true, message = "Preparing sources…")
        try {
            installBundled(context)
            PluginManager.loadAllInstalled(context)
            log("Installed plugins loaded: ${PluginManager.plugins.size}")

            // Best-effort network sync for updates / extra providers.
            AUTO_INSTALL.forEach { name ->
                val ok = installByName(context, name)
                log("Sync $name: ${if (ok) "ok" else "skipped"}")
                delay(800)
            }

            PluginManager.loadAllInstalled(context)

            val providers = APIHolder.apis.size
            log("Providers registered: $providers")
            _state.value = _state.value.copy(
                syncing = false,
                plugins = PluginManager.plugins.size,
                providers = providers,
                message = if (providers > 0) "$providers providers active" else "No providers loaded"
            )
        } catch (t: Throwable) {
            log("ERROR: ${t.message}")
            _state.value = _state.value.copy(
                syncing = false,
                plugins = PluginManager.plugins.size,
                providers = APIHolder.apis.size,
                message = "Failed: ${t.message}"
            )
        }
    }

    private suspend fun installBundled(context: Context) = withContext(Dispatchers.IO) {
        BUNDLED.forEach { bundled ->
            try {
                val target = PluginManager.getPluginPath(context, bundled.internalName, bundled.repoUrl)
                if (!target.exists()) {
                    target.parentFile?.mkdirs()
                    context.assets.open("plugins/${bundled.asset}").use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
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

    private suspend fun installByName(context: Context, name: String): Boolean {
        val repos = (RepositoryManager.getRepositories().toList() + FALLBACK_REPOS)
            .distinctBy { it.url }
        for (repo in repos) {
            val plugins = runCatching { RepositoryManager.getRepoPlugins(repo) }
                .getOrDefault(emptyList())
            val target = plugins.firstOrNull {
                it.second.internalName.equals(name, ignoreCase = true)
            } ?: continue
            return PluginManager.install(context, target.second, repo)
        }
        return false
    }
}