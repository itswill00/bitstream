package com.bitstream.app.engine

import android.content.Context
import com.lagradost.cloudstream3.plugins.PluginManager
import com.lagradost.cloudstream3.plugins.RepositoryManager
import com.lagradost.cloudstream3.plugins.SitePlugin
import com.lagradost.cloudstream3.ui.settings.extensions.RepositoryData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AvailableProvider(
    val name: String,
    val internalName: String,
    val language: String?,
    val tvTypes: List<String>,
    val repoName: String,
    val repoUrl: String,
    val pluginUrl: String,
    val installed: Boolean
)

/** Fetches the full provider catalog from every configured repository. */
suspend fun loadProviderCatalog(context: Context): List<AvailableProvider> =
    withContext(Dispatchers.IO) {
        val repos = (RepositoryManager.getRepositories().toList() + RepositoryManager.FALLBACK_REPOSITORIES)
            .distinctBy { it.url }

        val result = mutableListOf<AvailableProvider>()
        repos.forEach { repo ->
            runCatching { RepositoryManager.getRepoPlugins(repo) }
                .getOrDefault(emptyList())
                .forEach { (repository, plugin) ->
                    if (plugin.internalName.isBlank() || plugin.url.isBlank()) return@forEach
                    val installed = PluginManager.getPluginPath(context, plugin.internalName, repository.url).exists()
                    result.add(
                        AvailableProvider(
                            name = plugin.name.ifBlank { plugin.internalName },
                            internalName = plugin.internalName,
                            language = plugin.language,
                            tvTypes = plugin.tvTypes ?: emptyList(),
                            repoName = repository.name,
                            repoUrl = repository.url,
                            pluginUrl = plugin.url,
                            installed = installed
                        )
                    )
                }
        }
        result.distinctBy { it.internalName }.sortedBy { it.name.lowercase() }
    }

suspend fun installProvider(context: Context, available: AvailableProvider): Boolean =
    withContext(Dispatchers.IO) {
        val plugin = SitePlugin(
            url = available.pluginUrl,
            internalName = available.internalName,
            name = available.name,
            language = available.language
        )
        PluginManager.install(
            context,
            plugin,
            RepositoryData(name = available.repoName, url = available.repoUrl)
        )
    }

fun uninstallProvider(context: Context, internalName: String, repoUrl: String) {
    val file = PluginManager.getPluginPath(context, internalName, repoUrl)
    PluginManager.uninstallByPath(file.absolutePath)
}