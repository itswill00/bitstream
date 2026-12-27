package com.bitstream.app.data

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import org.json.JSONArray
import org.json.JSONObject

data class WatchEntry(
    val key: String,
    val title: String,
    val url: String,
    val referer: String?,
    val headers: String?,
    val posterUrl: String?,
    val apiName: String?,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
    val source: String? = null,
    val type: String? = null,
    val subtitles: String? = null,
    val resolveData: String? = null,
    val detailUrl: String? = null,
    val episodes: String? = null,
    val episodeIndex: Int = 0,
    val season: Int? = null,
    val episode: Int? = null,
    val year: Int? = null,
    val malId: Int? = null,
    val isNsfw: Boolean = false
) {
    val progress: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    /** Nearly at the end: treat as finished so it leaves "continue watching". */
    val isFinished: Boolean
        get() = durationMs > 0 && progress >= WATCHED_FRACTION

    val remainingMs: Long
        get() = (durationMs - positionMs).coerceAtLeast(0L)

    /** True when the player can still list/switch sources for this entry. */
    val canReResolve: Boolean
        get() = !resolveData.isNullOrBlank() || !detailUrl.isNullOrBlank()

    companion object {
        /**
         * Progress at or past which a title or episode counts as watched. CloudStream
         * uses 90 percent, which is why a movie left playing into its credits leaves
         * Continue watching instead of hanging on at "95 percent".
         */
        const val WATCHED_FRACTION = 0.90f

        /** Position from which a title is offered for resume (list visibility). */
        const val RESUME_VISIBLE_MS = 10_000L

        /** Position from which playback resumes on its own, without asking. */
        const val RESUME_AUTO_MS = 5_000L
    }

    fun toPlayRequest(): PlayRequest = PlayRequest(
        title = title,
        url = url,
        referer = referer,
        headers = headers,
        subtitles = subtitles,
        key = key,
        posterUrl = posterUrl,
        apiName = apiName,
        source = source,
        type = type,
        resolveData = resolveData,
        detailUrl = detailUrl,
        episodes = episodes,
        episodeIndex = episodeIndex,
        // Keep the exact season/episode so a resumed title still auto-matches
        // subtitles by position instead of falling back to the title text.
        season = season,
        episode = episode,
        // Year is what makes the subtitle search exact, so it survives a resume.
        year = year,
        malId = malId,
        isNsfw = isNsfw
    )
}

/**
 * Whether this saved entry belongs to the given episode. Resolve data is the
 * stable identity; season/episode is only used for older entries that predate
 * it, so two dubs with the same numbering are never confused.
 */
fun WatchEntry.matchesEpisode(data: String?, season: Int?, episode: Int?): Boolean {
    if (!resolveData.isNullOrBlank()) {
        return !data.isNullOrBlank() && resolveData == data
    }
    if (this.season != null && this.episode != null && season != null && episode != null) {
        return this.season == season && this.episode == episode
    }
    return false
}

/** Local "continue watching" store, backed by SharedPreferences (JSON). */
object WatchStore {
    private const val PREFS = "bitstream_watch"
    private const val KEY = "entries"
    private const val MAX = 20
    private const val KEY_PLAYED = "last_played"
    private const val MAX_PLAYED = 500

    /** Below this, a title is considered "not really started". */
    private const val MIN_PROGRESS_MS = WatchEntry.RESUME_VISIBLE_MS

    private val revisionState = mutableIntStateOf(0)
    private val lock = Any()

    /** Read this in Compose to recompose when progress changes. */
    val revision: Int get() = revisionState.intValue

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun all(ctx: Context): List<WatchEntry> {
        val raw = prefs(ctx).getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.toEntry() }
        }.getOrDefault(emptyList())
    }

    /** Entries worth showing in Continue watching: started, unfinished, one per title. */
    fun continueWatching(ctx: Context): List<WatchEntry> =
        all(ctx)
            .filter {
                it.positionMs >= MIN_PROGRESS_MS && !it.isFinished &&
                    com.bitstream.app.engine.nsfwContentVisible(it.apiName, it.type, it.isNsfw)
            }
            .distinctBy { titleKey(it.title) }

    private fun titleKey(title: String) = title.trim().lowercase()

    /**
     * Removes every saved entry for this title, so another source's older copy does
     * not take its place in Continue watching. Returns them for Undo.
     */
    fun removeTitle(ctx: Context, title: String): List<WatchEntry> = runCatching {
        synchronized(lock) {
            val key = titleKey(title)
            val (removed, kept) = all(ctx).partition { titleKey(it.title) == key }
            if (removed.isNotEmpty()) persist(ctx, kept)
            removed
        }
    }.getOrDefault(emptyList())

    fun get(ctx: Context, key: String): WatchEntry? = all(ctx).firstOrNull { it.key == key }

    fun save(ctx: Context, entry: WatchEntry) {
        runCatching {
            synchronized(lock) {
                val current = all(ctx)
                val existing = current.firstOrNull { it.key == entry.key }
                // A delayed periodic snapshot must not overwrite a newer final save.
                if (existing != null && existing.updatedAt > entry.updatedAt) return
                markPlayedLocked(ctx, entry.key, entry.updatedAt)
                // Finished titles should not linger in Continue watching.
                if (entry.isFinished) {
                    removeLocked(ctx, entry.key)
                    return
                }
                val trimmed = (current.filterNot { it.key == entry.key } + entry)
                    .sortedByDescending { it.updatedAt }
                    .take(MAX)
                persist(ctx, trimmed)
            }
        }
    }

    fun remove(ctx: Context, key: String) {
        runCatching { synchronized(lock) { removeLocked(ctx, key) } }
    }

    private fun removeLocked(ctx: Context, key: String) {
        val current = all(ctx)
        if (current.none { it.key == key }) return
        persist(ctx, current.filterNot { it.key == key })
    }

    /** When each title was last played, kept after it leaves Continue watching. */
    fun lastPlayed(ctx: Context): Map<String, Long> = runCatching {
        val obj = JSONObject(prefs(ctx).getString(KEY_PLAYED, null) ?: return emptyMap())
        obj.keys().asSequence().associateWith { obj.optLong(it) }
    }.getOrDefault(emptyMap())

    private fun markPlayedLocked(ctx: Context, key: String, at: Long) {
        val played = lastPlayed(ctx).toMutableMap()
        played[key] = at
        val kept = JSONObject()
        played.entries.sortedByDescending { it.value }.take(MAX_PLAYED)
            .forEach { kept.put(it.key, it.value) }
        prefs(ctx).edit().putString(KEY_PLAYED, kept.toString()).apply()
    }

    fun clear(ctx: Context) {
        synchronized(lock) {
            prefs(ctx).edit().remove(KEY).remove(KEY_PLAYED).apply()
            revisionState.intValue++
        }
    }

    private fun persist(ctx: Context, list: List<WatchEntry>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs(ctx).edit().putString(KEY, arr.toString()).apply()
        revisionState.intValue++
    }

    private fun WatchEntry.toJson(): JSONObject = JSONObject().apply {
        put("key", key)
        put("title", title)
        put("url", url)
        put("referer", referer ?: "")
        put("headers", headers ?: "")
        put("posterUrl", posterUrl ?: "")
        put("apiName", apiName ?: "")
        put("positionMs", positionMs)
        put("durationMs", durationMs)
        put("updatedAt", updatedAt)
        put("source", source ?: "")
        put("type", type ?: "")
        put("subtitles", subtitles ?: "")
        put("resolveData", resolveData ?: "")
        put("detailUrl", detailUrl ?: "")
        put("episodes", episodes ?: "")
        put("episodeIndex", episodeIndex)
        put("season", season ?: -1)
        put("episode", episode ?: -1)
        put("year", year ?: -1)
        put("malId", malId ?: -1)
        put("isNsfw", isNsfw)
    }

    private fun JSONObject.toEntry(): WatchEntry = WatchEntry(
        key = optString("key"),
        title = optString("title"),
        url = optString("url"),
        referer = optString("referer").ifBlank { null },
        headers = optString("headers").ifBlank { null },
        posterUrl = optString("posterUrl").ifBlank { null },
        apiName = optString("apiName").ifBlank { null },
        positionMs = optLong("positionMs"),
        durationMs = optLong("durationMs"),
        updatedAt = optLong("updatedAt"),
        source = optString("source").ifBlank { null },
        type = optString("type").ifBlank { null },
        subtitles = optString("subtitles").ifBlank { null },
        resolveData = optString("resolveData").ifBlank { null },
        detailUrl = optString("detailUrl").ifBlank { null },
        episodes = optString("episodes").ifBlank { null },
        episodeIndex = optInt("episodeIndex"),
        season = optInt("season", -1).takeIf { it > 0 },
        episode = optInt("episode", -1).takeIf { it > 0 },
        year = optInt("year", -1).takeIf { it > 0 },
        malId = optInt("malId", -1).takeIf { it > 0 },
        isNsfw = optBoolean("isNsfw", false)
    )
}