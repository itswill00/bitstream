package com.lagradost.cloudstream3.plugins

import android.content.Context
import android.util.Log
import com.bitstream.app.engine.catchingCancellation
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.plugins.RepositoryManager.ONLINE_PLUGINS_FOLDER
import com.lagradost.cloudstream3.plugins.RepositoryManager.sanitize
import dalvik.system.PathClassLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipFile

/**
 * Minimal but functional plugin loader, compatible with CloudStream `.cs3`
 * extensions (dex + manifest.json). Loaded plugins register their providers
 * into [com.lagradost.cloudstream3.APIHolder].
 */
object PluginManager {
    private const val TAG = "BitstreamPlugins"
    private const val META_PREFS = "bitstream_plugin_meta"
    private const val KEY_META = "installed"

    /** Last load failure (step + full stack trace), surfaced by the engine log. */
    @Volatile
    var lastError: String? = null

    /** Per-plugin failure reasons from the most recent [loadAllInstalled] pass. */
    @Volatile
    var lastErrors: Map<String, String> = emptyMap()
        private set

    val plugins: MutableMap<String, BasePlugin> = LinkedHashMap()

    private val pluginData: MutableMap<String, PluginData> = LinkedHashMap()
    private val metaLock = Any()
    private val loadMutex = Mutex()

    private fun readMeta(context: Context): MutableMap<String, JSONObject> {
        val raw = context.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_META, null) ?: return mutableMapOf()
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return mutableMapOf()
        return root.keys().asSequence().mapNotNull { key ->
            root.optJSONObject(key)?.let { key to it }
        }.toMap().toMutableMap()
    }

    private fun writeMeta(context: Context, map: Map<String, JSONObject>) {
        val root = JSONObject()
        map.forEach { (key, value) -> root.put(key, value) }
        context.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_META, root.toString()).apply()
    }

    private fun saveMeta(context: Context, path: String, internalName: String, url: String?, version: Int) {
        synchronized(metaLock) {
            val map = readMeta(context)
            map[path] = JSONObject()
                .put("internalName", internalName)
                .put("url", url ?: "")
                .put("version", version)
            writeMeta(context, map)
        }
    }

    private fun metaFor(context: Context, path: String): JSONObject? =
        synchronized(metaLock) { readMeta(context)[path] }

    private fun removeMeta(context: Context, path: String) {
        synchronized(metaLock) {
            val map = readMeta(context)
            if (map.remove(path) != null) writeMeta(context, map)
        }
    }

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
        repository: com.lagradost.cloudstream3.ui.settings.extensions.RepositoryData,
        force: Boolean = false
    ): Boolean {
        if (plugin.url.isBlank()) return false
        val target = getPluginPath(context, plugin.internalName, repository.url)

        if (force && target.exists()) {
            // Download first, then swap. Deleting the installed file before the
            // download meant a network failure lost a working plugin.
            val tmp = File(target.parentFile, target.name + ".tmp")
            runCatching { tmp.delete() }
            if (!download(plugin.url, tmp)) {
                runCatching { tmp.delete() }
                return false
            }
            val backup = File(target.parentFile, target.name + ".bak")
            runCatching { backup.delete() }
            // Drop the loaded copy before replacing the file, so the classloader
            // does not keep a mapped, now-stale dex.
            unloadPlugin(target.absolutePath)
            val hadOld = target.renameTo(backup)
            if (hadOld) runCatching { target.delete() }
            val moved = tmp.renameTo(target) || runCatching {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
                true
            }.getOrDefault(false)
            if (!moved) {
                runCatching { tmp.delete() }
                if (hadOld) {
                    runCatching { target.delete() }
                    backup.renameTo(target)
                    loadPlugin(context, target, plugin.internalName, plugin.url)
                }
                return false
            }
            val ok = loadPlugin(context, target, plugin.internalName, plugin.url)
            if (!ok && hadOld) {
                // The new file failed to load: restore the previous build so an
                // update cannot turn a working extension into a broken one.
                unloadPlugin(target.absolutePath)
                runCatching { unregisterPluginProviders(target.absolutePath) }
                runCatching { target.delete() }
                if (backup.renameTo(target)) {
                    loadPlugin(context, target, plugin.internalName, plugin.url)
                }
            } else {
                runCatching { backup.delete() }
            }
            return ok
        }
        if (!target.exists()) {
            val ok = download(plugin.url, target)
            if (!ok) return false
            if (loadPlugin(context, target, plugin.internalName, plugin.url)) return true
            // A file that cannot load showed as installed under Available, with
            // nothing under Installed to remove or retry it.
            unregisterPluginProviders(target.absolutePath)
            runCatching { target.delete() }
            return false
        }
        if (loadPlugin(context, target, plugin.internalName, plugin.url)) return true
        // A file left by an interrupted/HTML download can never load. Replace it
        // once from the repository instead of failing every future install.
        return install(context, plugin, repository, force = true)
    }

    /** Manifest internal name recorded for a loaded plugin path, if any. */
    fun internalNameFor(absolutePath: String): String? =
        synchronized(pluginData) { pluginData[absolutePath]?.internalName }

    /** Version from an installed plugin's manifest, or null when there is no file. */
    fun installedVersion(context: Context, internalName: String, repositoryUrl: String): Int? {
        val file = getPluginPath(context, internalName, repositoryUrl)
        if (!file.exists()) return null
        synchronized(pluginData) {
            pluginData[file.absolutePath]?.let { return it.version }
        }
        return runCatching {
            ZipFile(file).use { zip ->
                val entry = zip.getEntry("manifest.json")
                    ?: zip.entries().asSequence().firstOrNull { it.name.endsWith("manifest.json") }
                    ?: return@use null
                zip.getInputStream(entry).bufferedReader().use {
                    JSONObject(it.readText()).optInt("version", 0)
                }
            }
        }.getOrNull()
    }

    private suspend fun download(url: String, target: File): Boolean =
        withContext(Dispatchers.IO) {
            val tmp = File(target.parentFile, target.name + ".tmp")
            catchingCancellation {
                target.parentFile?.mkdirs()
                runCatching { tmp.delete() }
                val bytes = fetchBytes(url)
                    ?: throw IllegalStateException("Empty body for $url")
                tmp.outputStream().use { it.write(bytes) }
                if (target.exists()) runCatching { target.delete() }
                val moved = tmp.renameTo(target) || runCatching {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                    true
                }.getOrDefault(false)
                if (!moved) throw IllegalStateException("Could not replace $target")
                true
            }.getOrElse {
                runCatching { tmp.delete() }
                lastError = "download failed: ${it.stackTraceToString()}"
                Log.e(TAG, "Download failed: $url", it)
                false
            }
        }

    private const val MAX_PLUGIN_BYTES = 64 * 1024 * 1024

    /** Downloads bytes, preferring jsDelivr for raw GitHub URLs with a raw fallback. */
    private suspend fun fetchBytes(rawUrl: String): ByteArray? {
        val url = RepositoryManager.normalizeRepoInput(rawUrl)
        val primary = if (url.contains("raw.githubusercontent.com")) {
            RepositoryManager.convertRawGitUrl(url)
        } else {
            url
        }
        suspend fun fetch(target: String): ByteArray? = catchingCancellation {
            if (!target.startsWith("https://", ignoreCase = true)) {
                return@catchingCancellation null
            }
            val response = app.get(target)
            if (response.code !in 200..299) return@catchingCancellation null
            val body = response.okhttpResponse.body
            if (body.contentLength() > MAX_PLUGIN_BYTES) return@catchingCancellation null
            val bytes = com.bitstream.app.engine.SubtitleFiles.readLimited(
                body,
                MAX_PLUGIN_BYTES
            ) ?: return@catchingCancellation null
            if (bytes.isEmpty()) return@catchingCancellation null
            // A .cs3 is a zip archive. A 200 HTML error page must never be saved as
            // a plugin file, or it can never be loaded again.
            if (bytes[0] == '<'.code.toByte()) return@catchingCancellation null
            bytes
        }.getOrNull()
        return fetch(primary) ?: if (primary != url) fetch(url) else null
    }

    private fun readManifest(file: File): String? {
        return runCatching {
            ZipFile(file).use { zip ->
                val entry = zip.getEntry("manifest.json")
                    ?: zip.entries().asSequence().firstOrNull { it.name.endsWith("manifest.json") }
                    ?: return@use null
                zip.getInputStream(entry).bufferedReader().use { it.readText() }
            }
        }.getOrNull()
    }

    suspend fun loadPlugin(
        context: Context,
        file: File,
        internalName: String,
        url: String?
    ): Boolean = withContext(Dispatchers.IO) {
      loadMutex.withLock {
        val path = file.absolutePath
        if (synchronized(plugins) { plugins.containsKey(path) }) return@withContext true
        if (!file.exists()) {
            lastError = "file not found: $path"
            return@withContext false
        }

        var step = "start"
        var instance: BasePlugin? = null
        try {
            step = "read-manifest"
            val manifestText = readManifest(file)
            if (manifestText.isNullOrBlank()) {
                lastError = "manifest.json missing/unreadable in $path"
                return@withContext false
            }

            step = "parse-manifest"
            val json = JSONObject(manifestText)
            val className = json.optString("pluginClassName", "")
            if (className.isBlank()) {
                lastError = "no pluginClassName in manifest: $manifestText"
                return@withContext false
            }
            val version = json.optInt("version", 0)

            step = "set-readonly"
            // Android 14+ refuses to load dex from writable files.
            runCatching { file.setReadOnly() }

            step = "classloader"
            val loader = PathClassLoader(path, context.classLoader)

            step = "load-class ($className)"
            val pluginClass = loader.loadClass(className)

            step = "instantiate ($className)"
            instance = pluginClass.getDeclaredConstructor().newInstance() as BasePlugin
            instance.filename = path

            synchronized(plugins) { plugins[path] = instance }
            synchronized(pluginData) {
                pluginData[path] = PluginData(
                    internalName = internalName,
                    url = url,
                    isOnline = true,
                    filePath = path,
                    version = version
                )
            }

            step = "plugin-load ($className)"
            if (instance is Plugin) instance.load(context) else instance.load()

            saveMeta(context, path, internalName, url, version)
            Log.i(TAG, "Loaded plugin '$internalName' from $path")
            lastError = null
            true
        } catch (t: Throwable) {
            // A plugin that threw after registering providers used to leave those
            // providers behind, because unloadPlugin only unregisters when the map
            // still has the plugin. Clean by path unconditionally.
            runCatching { instance?.beforeUnload() }
            synchronized(plugins) { plugins.remove(path) }
            synchronized(pluginData) { pluginData.remove(path) }
            removeMeta(context, path)
            runCatching { unregisterPluginProviders(path) }
            lastError = "step=$step\n" + t.stackTraceToString()
            Log.e(TAG, "Failed to load plugin '$internalName' ($path)", t)
            false
        }
      }
    }

    suspend fun loadAllInstalled(context: Context): List<String> {
        val root = File(context.filesDir, ONLINE_PLUGINS_FOLDER)
        if (!root.exists()) {
            lastErrors = emptyMap()
            return emptyList()
        }
        val failed = mutableListOf<String>()
        val errors = mutableMapOf<String, String>()
        root.walkTopDown()
            .filter { it.isFile && it.extension.equals("cs3", ignoreCase = true) }
            .forEach { file ->
                val already = synchronized(plugins) { plugins.containsKey(file.absolutePath) }
                if (!already) {
                    val meta = metaFor(context, file.absolutePath)
                    val name = meta?.optString("internalName")?.takeIf { it.isNotBlank() }
                        ?: internalNameOf(file)
                    val url = meta?.optString("url")?.takeIf { it.isNotBlank() }
                    if (!loadPlugin(context, file, name, url)) {
                        failed.add(name)
                        lastError?.let { errors[name] = it }
                    }
                }
            }
        lastErrors = errors.toMap()
        return failed
    }

    /**
     * Recovers a plugin's internal name for a file installed by an earlier
     * session. The manifest carries it; the file name only holds a sanitized
     * copy plus a hash suffix, which must never be used as the key or removal
     * prefs and the default-provider checks would disagree.
     */
    private fun internalNameOf(file: File): String {
        val fromManifest = runCatching {
            readManifest(file)?.let { JSONObject(it) }?.let { json ->
                json.optString("internalName").ifBlank { json.optString("name") }
            }?.takeIf { it.isNotBlank() }
        }.getOrNull()
        return fromManifest ?: file.nameWithoutExtension.substringBeforeLast('.')
    }

    /** Unloads a plugin, deletes its file and clears its saved metadata. */
    fun uninstallByPath(context: Context, absolutePath: String) {
        unloadPlugin(absolutePath)
        runCatching { File(absolutePath).delete() }
        removeMeta(context, absolutePath)
    }

    /** Best available internal name for an installed path, including unloaded files. */
    fun installedInternalName(context: Context, absolutePath: String): String? =
        internalNameFor(absolutePath)
            ?: metaFor(context, absolutePath)?.optString("internalName")?.takeIf { it.isNotBlank() }
            ?: File(absolutePath).takeIf { it.exists() }?.let { internalNameOf(it) }

    fun unloadPlugin(absolutePath: String) {
        synchronized(pluginData) { pluginData.remove(absolutePath) }
        val plugin = synchronized(plugins) { plugins.remove(absolutePath) }
        if (plugin != null) runCatching { plugin.beforeUnload() }
        // Always clean registrations by path, even if the plugin map had already
        // dropped the entry (for example after a failed load).
        runCatching { unregisterPluginProviders(plugin?.filename ?: absolutePath) }
    }

    /** Unloads and removes every plugin installed from [repositoryUrl]. */
    fun uninstallRepository(context: Context, repositoryUrl: String) {
        val folderName = sanitize(repositoryUrl) + "." + repositoryUrl.hashCode()
        val folder = File(File(context.filesDir, ONLINE_PLUGINS_FOLDER), folderName)
        val paths = buildSet {
            if (folder.exists()) {
                folder.walkTopDown()
                    .filter { it.isFile && it.extension.equals("cs3", ignoreCase = true) }
                    .forEach { add(it.absolutePath) }
            }
            synchronized(pluginData) {
                pluginData.values
                    .filter { File(it.filePath).parentFile == folder }
                    .forEach { add(it.filePath) }
            }
            synchronized(plugins) {
                plugins.keys.filter { File(it).parentFile == folder }.forEach { add(it) }
            }
        }
        paths.forEach { path ->
            unloadPlugin(path)
            removeMeta(context, path)
        }
        runCatching { folder.deleteRecursively() }
    }

    /** Removes every provider/extractor registered by a plugin (by file path). */
    private fun unregisterPluginProviders(filename: String?) {
        if (filename == null) return
        runCatching {
            val holder = com.lagradost.cloudstream3.APIHolder
            // removePluginMapping rebuilds the cached name-to-index map. Filtering
            // `apis` directly used to leave it stale, so a later getApiFromNameNull
            // resolved the shifted index to the wrong provider.
            holder.apis.filter { it.sourcePlugin == filename }.forEach {
                holder.removePluginMapping(it)
            }
            val toRemove = holder.allProviders.filter { it.sourcePlugin == filename }
            holder.allProviders.removeAll(toRemove)
        }
        runCatching {
            val extractors = com.lagradost.cloudstream3.utils.extractorApis
            extractors.removeAll { it.sourcePlugin == filename }
        }
    }
}