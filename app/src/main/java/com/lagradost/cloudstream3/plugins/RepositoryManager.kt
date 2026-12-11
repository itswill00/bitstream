package com.lagradost.cloudstream3.plugins

import android.content.Context
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.ui.settings.extensions.RepositoryData
import kotlinx.serialization.json.Json

/**
 * Repository registry. Provides the same surface CloudStream extensions expect:
 * [getRepositories], [addRepository] and [parseRepository].
 */
object RepositoryManager {
    const val ONLINE_PLUGINS_FOLDER = "Extensions"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private const val PREFS = "bitstream_repo_store"
    private const val KEY_REPOS = "repositories"

    private val GH_REGEX =
        Regex("^https://raw\\.githubusercontent\\.com/([^/]+)/([^/]+)/([^/]+)/(.*)$")

    private var context: Context? = null

    /** The repository that ships with the app. */
    val PREBUILT_REPOSITORIES: List<RepositoryData> = listOf(
        RepositoryData(
            iconUrl = null,
            name = "Mega repository",
            url = "https://raw.githubusercontent.com/self-similarity/MegaRepo/builds/repo.json",
            description = "Adds all community repositories automatically."
        )
    )

    /** Always-available source, used as a fallback for the provider catalog. */
    val FALLBACK_REPOSITORIES: List<RepositoryData> = listOf(
        RepositoryData(
            iconUrl = null,
            name = "Phisher Repo",
            url = "https://raw.githubusercontent.com/phisher98/cloudstream-extensions-phisher/refs/heads/builds/repo.json"
        )
    )

    fun init(ctx: Context) {
        context = ctx.applicationContext
    }

    /** Rewrites raw GitHub URLs through jsDelivr (works where raw is blocked). */
    fun convertRawGitUrl(url: String): String {        val match = GH_REGEX.find(url) ?: return url
        val (user, repo, branch, path) = match.destructured
        return "https://cdn.jsdelivr.net/gh/$user/$repo@$branch/$path"
    }

    /** Fetch text, preferring jsDelivr for raw GitHub URLs, with a raw fallback. */
    suspend fun getText(url: String): String? {
        val isRaw = url.contains("raw.githubusercontent.com")
        val primary = if (isRaw) convertRawGitUrl(url) else url
        runCatching { app.get(primary).text }.getOrNull()?.let { return it }
        if (primary != url) {
            runCatching { app.get(url).text }.getOrNull()?.let { return it }
        }
        return null
    }

    /**
     * Normalizes pasted repository input to a raw `repo.json` URL, accepting a
     * plain URL, a GitHub repo link, or a GitHub blob/tree link.
     */
    fun normalizeRepoUrl(input: String): String {
        val url = input.trim()
        if (url.isBlank()) return url
        Regex("^https?://github\\.com/([^/]+)/([^/]+)/blob/([^/]+)/(.+)$").find(url)?.let {
            val (u, r, b, p) = it.destructured
            return "https://raw.githubusercontent.com/$u/$r/$b/$p"
        }
        Regex("^https?://github\\.com/([^/]+)/([^/]+)/tree/([^/]+)/?.*$").find(url)?.let {
            val (u, r, b) = it.destructured
            return "https://raw.githubusercontent.com/$u/$r/$b/repo.json"
        }
        Regex("^https?://github\\.com/([^/]+)/([^/?#]+)/?$").find(url)?.let {
            val (u, r) = it.destructured
            return "https://raw.githubusercontent.com/$u/$r/builds/repo.json"
        }
        return url
    }

    private fun prefs() = context!!.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun readStored(): List<RepositoryData> {
        val raw = prefs().getString(KEY_REPOS, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<RepositoryData>>(raw)
        }.getOrDefault(emptyList())
    }

    private fun writeStored(list: List<RepositoryData>) {
        prefs().edit().putString(KEY_REPOS, json.encodeToString(list)).apply()
    }

    /** Stored + prebuilt repositories, de-duplicated by URL. */
    fun getRepositories(): Array<RepositoryData> {
        return (readStored() + PREBUILT_REPOSITORIES).distinctBy { it.url }.toTypedArray()
    }

    suspend fun addRepository(data: RepositoryData) {
        if (data.url.isBlank()) return
        val current = readStored().toMutableList()
        val index = current.indexOfFirst { it.url == data.url }
        if (index == -1) current.add(data) else current[index] = data
        writeStored(current)
    }

    suspend fun parseRepository(url: String): Repository? {
        val text = getText(url) ?: return null
        return runCatching { json.decodeFromString<Repository>(text) }.getOrNull()
    }

    /** Resolve all plugins advertised by a repository. */
    suspend fun getRepoPlugins(data: RepositoryData): List<Pair<RepositoryData, SitePlugin>> {
        val repo = parseRepository(data.url) ?: return emptyList()
        return repo.pluginLists.flatMap { listUrl ->
            val text = getText(listUrl) ?: return@flatMap emptyList()
            runCatching {
                json.decodeFromString<List<SitePlugin>>(text)
            }.getOrDefault(emptyList()).map { plugin -> data to plugin }
        }
    }

    fun sanitize(input: String): String =
        input.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)
}