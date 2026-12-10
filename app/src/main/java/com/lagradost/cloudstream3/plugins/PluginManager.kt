package com.lagradost.cloudstream3.plugins

import android.content.Context
import android.util.Log
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.mapper
import com.lagradost.cloudstream3.plugins.RepositoryManager.ONLINE_PLUGINS_FOLDER
import com.lagradost.cloudstream3.plugins.RepositoryManager.sanitize
import dalvik.system.PathClassLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Minimal but functional plugin loader, compatible with CloudStream `.cs3`
 * extensions (dex + manifest.json). Loaded plugins register their providers
 * into [com.lagradost.cloudstream3.APIHolder].
 */
object PluginManager {
    private const val TAG = "BitstreamPlugins"

    /** Last load failure (full stack trace), surfaced by the in-app engine log. */
    @Volatile
    var lastError: String? = null

    val plugins: MutableMap<String, BasePlugin> = LinkedHashMap()

    private val pluginData: MutableMap<String, PluginData> = LinkedHashMap()

    /** Compatibility: extensions query the list of installed online plugins. */
    fun getPluginsOnline(): Array<PluginData> =
        synchronized(pluginData) { pluginData.values.toTypedArray() }

    fun getPluginsLocal(): Array<PluginData> = emptyArray()

    fun getPluginPath(context: Context, internalName: String, repositoryUrl: String): File {
        val folder = sanitize(repositoryUrl) + "." + repositoryUrl.hashCode()
        val file = sanitize(internalName) + "." + internalName.hashCode() + ".cs3"
        return File(File(context.filesDir, ONLINE_PLUGINS_FOLDER), "$folder/$file")
    }

    suspend fun install(
        context: Context,
        plugin: SitePlugin,
        repository: com.lagradost.cloudstream3.ui.settings.extensions.RepositoryData
    ): Boolean {
        if (plugin.url.isBlank()) return false
        val target = getPluginPath(context, plugin.internalName, repository.url)

        if (!target.exists()) {
            val ok = download(context, plugin.url, target)
            if (!ok) return false
        }
        return loadPlugin(context, target, plugin.internalName, plugin.url)
    }

    private suspend fun download(context: Context, url: String, target: File): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                target.parentFile?.mkdirs()
                val body = app.get(url).okhttpResponse.body
                    ?: throw IllegalStateException("Empty body for $url")
                body.byteStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                true
            }.getOrElse {
                Log.e(TAG, "Download failed: $url", it)
                false
            }
        }

    suspend fun loadPlugin(
        context: Context,
        file: File,
        internalName: String,
        url: String?
    ): Boolean = withContext(Dispatchers.IO) {
        val path = file.absolutePath
        if (plugins.containsKey(path)) return@withContext true
        if (!file.exists()) return@withContext false

        try {
            val loader = PathClassLoader(path, context.classLoader)
            val manifestText = loader.getResourceAsStream("manifest.json")
                ?.bufferedReader()?.use { it.readText() } ?: return@withContext false
            val manifest = mapper.readValue(manifestText, BasePlugin.Manifest::class.java)
            val className = manifest.pluginClassName ?: return@withContext false

            val pluginClass = loader.loadClass(className)
            val instance = pluginClass.getDeclaredConstructor().newInstance() as BasePlugin
            instance.filename = path

            synchronized(plugins) { plugins[path] = instance }
            synchronized(pluginData) {
                pluginData[path] = PluginData(
                    internalName = internalName,
                    url = url,
                    isOnline = true,
                    filePath = path,
                    version = manifest.version ?: 0
                )
            }

            if (instance is Plugin) instance.load(context) else instance.load()
            Log.i(TAG, "Loaded plugin '$internalName' from $path")
            lastError = null
            true
        } catch (t: Throwable) {
            lastError = t.stackTraceToString()
            Log.e(TAG, "Failed to load plugin '$internalName' ($path)", t)
            false
        }
    }

    suspend fun loadAllInstalled(context: Context) {
        val root = File(context.filesDir, ONLINE_PLUGINS_FOLDER)
        if (!root.exists()) return
        root.walkTopDown()
            .filter { it.isFile && it.extension.equals("cs3", ignoreCase = true) }
            .forEach { file ->
                if (!plugins.containsKey(file.absolutePath)) {
                    loadPlugin(context, file, file.nameWithoutExtension, null)
                }
            }
    }

    fun unloadPlugin(absolutePath: String) {
        synchronized(pluginData) { pluginData.remove(absolutePath) }
        val plugin = plugins.remove(absolutePath) ?: return
        runCatching { plugin.beforeUnload() }
    }
}