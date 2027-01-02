package com.lagradost.cloudstream3.plugins

import android.content.Context
import com.bitstream.app.engine.catchingCancellation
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
    private const val KEY_REMOVED = "removed_repositories"

    private val GH_REGEX =
        Regex("^https?://raw\\.githubusercontent\\.com/([^/]+)/([^/]+)/(.+)$")

    private val SCHEME_REGEX = Regex("^[A-Za-z][A-Za-z0-9+.-]*://")

    private val storeLock = Any()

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

    fun init(ctx: Context) {
        context = ctx.applicationContext
    }

    /**
     * Adds https:// when a pasted host has no scheme, upgrades plain http to
     * https, and trims stray whitespace. Extension code and repository manifests
     * must never be transported in cleartext.
     */
    internal fun normalizeRepoInput(input: String): String {
        // cloudstreamrepo:// links from repository sites are https underneath.
        val clean = input.trim().trimStart('\uFEFF')
            .replaceFirst(Regex("^cloudstreamrepo://", RegexOption.IGNORE_CASE), "https://")
        if (clean.isEmpty()) return clean
        val upgraded = if (clean.startsWith("http://", ignoreCase = true)) {
            "https://" + clean.substring(7)
        } else {
            clean
        }
        // Short form for GitHub repositories: "owner/repo" or "gh:owner/repo".
        // A host-like first segment (example.com/repo.json) is left as a URL.
        val short = SHORT_REPO_REGEX.matchEntire(upgraded.trimEnd('/'))
        if (short != null) {
            val (owner, repo) = short.destructured
            return "https://github.com/$owner/$repo"
        }
        return if (SCHEME_REGEX.containsMatchIn(upgraded)) upgraded else "https://$upgraded"
    }

    private val SHORT_REPO_REGEX =
        Regex("^(?:(?:gh|github):)?([A-Za-z0-9_-]+)/([A-Za-z0-9_-]+)$", RegexOption.IGNORE_CASE)

    /**
     * Rewrites raw GitHub URLs through jsDelivr (works where raw is blocked).
     *
     * Raw URLs can name a branch either directly (`.../main/repo.json`) or with
     * an explicit ref (`.../refs/heads/builds/plugins.json`). The old parser took
     * `refs` as the branch, so every plugin list from a builds branch became a
     * broken jsDelivr URL and the repository looked empty after it was added.
     */
    fun convertRawGitUrl(url: String): String {
        val match = GH_REGEX.find(normalizeRepoInput(url)) ?: return url
        val (user, repo, rest) = match.destructured
        val branch: String
        val path: String
        when {
            rest.startsWith("refs/heads/") -> {
                val after = rest.removePrefix("refs/heads/")
                val slash = after.indexOf('/')
                if (slash <= 0) return url
                branch = after.substring(0, slash)
                path = after.substring(slash + 1)
            }
            rest.startsWith("refs/tags/") -> {
                val after = rest.removePrefix("refs/tags/")
                val slash = after.indexOf('/')
                if (slash <= 0) return url
                branch = after.substring(0, slash)
                path = after.substring(slash + 1)
            }
            else -> {
                val slash = rest.indexOf('/')
                if (slash <= 0) return url
                branch = rest.substring(0, slash)
                path = rest.substring(slash + 1)
            }
        }
        if (branch.isBlank() || path.isBlank()) return url
        return "https://cdn.jsdelivr.net/gh/$user/$repo@$branch/$path"
    }

    /** Fetch JSON text, preferring jsDelivr for raw GitHub URLs, with raw fallback. */
    suspend fun getText(rawUrl: String): String? {
        val url = normalizeRepoInput(rawUrl)
        if (url.isBlank()) return null
        val candidates = buildList {
            // A github.com blob/raw link is resolved to its raw file first.
            if (url.contains("github.com") && !url.contains("raw.githubusercontent.com")) {
                addAll(repoUrlCandidates(url))
            } else {
                add(url)
            }
        }.flatMap { candidate ->
            val primary = if (candidate.contains("raw.githubusercontent.com")) {
                convertRawGitUrl(candidate)
            } else {
                candidate
            }
            if (primary == candidate) listOf(candidate) else listOf(primary, candidate)
        }.distinct()
        for (candidate in candidates) {
            fetchText(candidate)?.let { return it }
        }
        return null
    }

    /**
     * A non-2xx response still has a body (a jsDelivr 404 is an HTML page), so the
     * body must not be treated as the manifest. A CDN can also answer 200 with an
     * HTML error page, so HTML is rejected as well. Returning null here is what
     * lets [getText] fall back to the raw URL when the mirror does not have the file.
     */
    private suspend fun fetchText(url: String): String? = catchingCancellation {
        if (!url.startsWith("https://", ignoreCase = true)) return@catchingCancellation null
        val response = app.get(url)
        if (response.code !in 200..299) return@catchingCancellation null
        val body = com.bitstream.app.engine.SubtitleFiles.readLimited(
            response.okhttpResponse.body,
            2 * 1024 * 1024
        )?.toString(Charsets.UTF_8)?.trim()?.trimStart('\uFEFF') ?: return@catchingCancellation null
        if (body.isEmpty() || body.startsWith("<")) null else body
    }.getOrNull()

    /**
     * Candidate raw `repo.json` URLs for pasted input (plain URL, GitHub repo link,
     * or GitHub blob/tree link). A bare repo link is ambiguous: `repo.json` can live
     * on `master`, `main` or `builds` (CloudStream's own repo uses `master`), so we
     * try the common branches in order.
     */
    private fun repoUrlCandidates(input: String): List<String> {
        val url = normalizeRepoInput(input)
        if (url.isBlank()) return emptyList()
        val clean = url.substringBefore('#').substringBefore('?').trimEnd('/')

        Regex("^https?://(?:www\\.)?github\\.com/([^/]+)/([^/]+)/(?:blob|raw)/(.+)$")
            .find(clean)?.let {
                val (u, r, rest) = it.destructured
                return listOf("https://raw.githubusercontent.com/$u/$r/$rest")
            }
        if (clean.contains("raw.githubusercontent.com") || !clean.contains("github.com")) {
            return listOf(url)
        }
        Regex("^https?://(?:www\\.)?github\\.com/([^/]+)/([^/]+)/tree/([^/]+)(?:/(.*))?$")
            .find(clean)?.let {
                val (u, r, b, sub) = it.destructured
                val path = sub.trim('/').takeIf { it.isNotEmpty() }
                    ?.let { "$it/repo.json" } ?: "repo.json"
                return listOf("https://raw.githubusercontent.com/$u/$r/$b/$path")
            }
        Regex("^https?://(?:www\\.)?github\\.com/([^/]+)/([^/]+?)(?:\\.git)?$")
            .find(clean)?.let {
                val (u, r) = it.destructured
                return listOf(
                    "https://raw.githubusercontent.com/$u/$r/master/repo.json",
                    "https://raw.githubusercontent.com/$u/$r/main/repo.json",
                    "https://raw.githubusercontent.com/$u/$r/builds/repo.json"
                )
            }
        return listOf(url)
    }

    /** First candidate for pasted input (backwards-compatible helper). */
    fun normalizeRepoUrl(input: String): String =
        repoUrlCandidates(input).firstOrNull() ?: input.trim()

    /**
     * Resolves pasted input to a working `(url, repository)` pair, trying each
     * candidate (and finally the repo's default branch) until one parses.
     */
    suspend fun resolveRepository(input: String): Pair<String, Repository>? {
        for (candidate in repoUrlCandidates(input)) {
            parseRepository(candidate)?.let { return candidate to it }
        }
        // Last resort for a bare repo link: ask GitHub for its default branch.
        val url = normalizeRepoInput(input).substringBefore('#').substringBefore('?').trimEnd('/')
        Regex("^https?://(?:www\\.)?github\\.com/([^/]+)/([^/]+?)(?:\\.git)?$").find(url)?.let { m ->
            val (u, r) = m.destructured
            val branch = catchingCancellation {
                val body = app.get("https://api.github.com/repos/$u/$r").text
                Regex("\"default_branch\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.get(1)
            }.getOrNull()
            if (!branch.isNullOrBlank()) {
                val candidate = "https://raw.githubusercontent.com/$u/$r/$branch/repo.json"
                parseRepository(candidate)?.let { return candidate to it }
            }
        }
        return null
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
    fun getRepositories(): Array<RepositoryData> = synchronized(storeLock) {
        (readStored() + PREBUILT_REPOSITORIES).distinctBy { it.url }.toTypedArray()
    }

    /** Only the repositories the user added, so the UI can offer to remove them. */
    fun userRepositories(): List<RepositoryData> = synchronized(storeLock) { readStored() }

    fun removeRepository(url: String) {
        val removed = synchronized(storeLock) {
            val current = readStored()
            val next = current.filterNot { it.url == url }
            if (next.size != current.size) writeStored(next)
            next.size != current.size
        }
        if (removed) {
            // The bundled megarepo adds every verified repository that is missing,
            // so remember the removal or it would come back on the next launch.
            prefs().edit().putStringSet(KEY_REMOVED, removedUrls() + url).apply()
            // Plugins from a removed repository must not stay loaded: they would
            // keep registering providers even though their source is gone from UI.
            context?.let { PluginManager.uninstallRepository(it, url) }
        }
    }

    private fun removedUrls(): Set<String> =
        prefs().getStringSet(KEY_REMOVED, emptySet()).orEmpty()

    /** An add chosen by the user, which also lifts an earlier removal. */
    suspend fun addRepositoryByUser(data: RepositoryData) {
        prefs().edit().putStringSet(KEY_REMOVED, removedUrls() - data.url).apply()
        addRepository(data)
    }

    /** Also used by extensions, which must not restore what the user removed. */
    suspend fun addRepository(data: RepositoryData) {
        if (data.url.isBlank() || data.url in removedUrls()) return
        synchronized(storeLock) {
            val current = readStored().toMutableList()
            val index = current.indexOfFirst { it.url == data.url }
            if (index == -1) current.add(data) else current[index] = data
            writeStored(current)
        }
    }

    suspend fun parseRepository(url: String): Repository? {
        val text = getText(url) ?: return null
        val repo = runCatching { json.decodeFromString<Repository>(text) }.getOrNull()
            ?: return null
        // Every Repository field has a default, so `{}` or a GitHub error object
        // (`{"message":"Not Found"}`) would otherwise parse as a valid empty repo.
        if (repo.name.isBlank() && repo.pluginLists.isEmpty()) return null
        return repo
    }

    /** Resolve all plugins advertised by a repository. */
    suspend fun getRepoPlugins(data: RepositoryData): List<Pair<RepositoryData, SitePlugin>> {
        val repo = parseRepository(data.url)
            ?: throw IllegalStateException("Could not read repository ${data.url}")
        if (repo.pluginLists.isEmpty()) return emptyList()
        val out = mutableListOf<Pair<RepositoryData, SitePlugin>>()
        var anyRead = false
        var lastError: Throwable? = null
        repo.pluginLists.forEach { listUrl ->
            val text = getText(listUrl)
            if (text == null) {
                lastError = IllegalStateException("Could not read plugin list $listUrl")
                return@forEach
            }
            val parsed = runCatching { json.decodeFromString<List<SitePlugin>>(text) }
            parsed.getOrNull()?.let { plugins ->
                anyRead = true
                plugins.forEach { out.add(data to it) }
            } ?: run { lastError = parsed.exceptionOrNull() }
        }
        if (!anyRead) throw lastError ?: IllegalStateException("No plugin list could be read")
        return out
    }

    fun sanitize(input: String): String =
        input.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)
}