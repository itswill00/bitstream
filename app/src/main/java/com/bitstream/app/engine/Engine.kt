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

data class EngineState(
    val syncing: Boolean = false,
    val plugins: Int = 0,
    val providers: Int = 0,
    val message: String = "Belum disinkronkan"
)

/**
 * Orchestrates the extension engine: loads installed `.cs3` plugins, installs
 * the default provider set (MegaProvider from the prebuilt megarepo, then
 * StreamPlay) and reports progress.
 */
object Engine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(EngineState())
    val state: StateFlow<EngineState> = _state

    private var started = false

    /** Known-good source for StreamPlay, used as a fallback if megarepo lags. */
    private val FALLBACK_REPOS = listOf(
        RepositoryData(
            name = "Phisher Repo",
            url = "https://raw.githubusercontent.com/phisher98/cloudstream-extensions-phisher/refs/heads/builds/repo.json"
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

    private suspend fun sync(context: Context) {
        _state.value = EngineState(syncing = true, message = "Menyiapkan sumber…")
        try {
            PluginManager.loadAllInstalled(context)

            AUTO_INSTALL.forEach { name ->
                installByName(context, name)
                delay(1500)
            }

            PluginManager.loadAllInstalled(context)

            val providers = APIHolder.apis.size
            _state.value = EngineState(
                syncing = false,
                plugins = PluginManager.plugins.size,
                providers = providers,
                message = if (providers > 0) "$providers provider aktif" else "Belum ada provider"
            )
        } catch (t: Throwable) {
            _state.value = EngineState(
                syncing = false,
                plugins = PluginManager.plugins.size,
                providers = APIHolder.apis.size,
                message = "Gagal: ${t.message}"
            )
        }
    }

    private suspend fun installByName(context: Context, name: String) {
        val repos = (RepositoryManager.getRepositories().toList() + FALLBACK_REPOS)
            .distinctBy { it.url }
        for (repo in repos) {
            val plugins = runCatching { RepositoryManager.getRepoPlugins(repo) }
                .getOrDefault(emptyList())
            val target = plugins.firstOrNull {
                it.second.internalName.equals(name, ignoreCase = true)
            } ?: continue
            PluginManager.install(context, target.second, repo)
            return
        }
    }
}