package com.bitstream.app.engine

import com.bitstream.app.data.DownloadMeta
import com.bitstream.app.data.InterfacePrefs
import android.content.Context
import android.net.Uri
import androidx.media3.common.MimeTypes
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.exoplayer.offline.DefaultDownloaderFactory
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import com.lagradost.cloudstream3.USER_AGENT
import com.lagradost.cloudstream3.app
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors
import kotlin.concurrent.thread

/**
 * Offline playback store built on media3's download machinery.
 *
 * One [SimpleCache] is shared by the downloader and the player, so content saved
 * through [enqueue] is served from disk the next time the same URL is played,
 * with no network round trip. Downloads survive app restarts (WorkManager style
 * resume through media3's [DownloadManager]).
 */
object OfflineStore {
    const val DOWNLOAD_NOTIFICATION_ID = 0x1E9E

    /**
     * Application stop reason for a download paused from the Downloads tab.
     * media3 only defines [Download.STOP_REASON_NONE]; the rest are the app's.
     */
    private const val STOP_REASON_PAUSED = 1
    private const val PREFS = "bitstream_offline_headers"
    private const val KEY_HEADERS = "by_url"
    private const val KEY_NSFW_IDS = "nsfw_ids"
    private const val KEY_PLAY_META = "play_meta"

    @Volatile private var cacheInstance: SimpleCache? = null
    @Volatile private var managerInstance: DownloadManager? = null
    @Volatile private var databaseInstance: StandaloneDatabaseProvider? = null

    private val lock = Any()

    private val retryExecutor by lazy { Executors.newSingleThreadExecutor() }

    /** Cache directory lives in app storage so it is not pruned by "clear cache". */
    fun cacheDir(context: Context): File =
        File(context.filesDir, "offline").apply { mkdirs() }

    /**
     * One database helper for both the cache and the download index. Two helpers
     * on the same exoplayer database can race on schema setup when a download and
     * a playback start together.
     */
    private fun database(context: Context): StandaloneDatabaseProvider {
        databaseInstance?.let { return it }
        synchronized(lock) {
            databaseInstance?.let { return it }
            return StandaloneDatabaseProvider(context.applicationContext)
                .also { databaseInstance = it }
        }
    }

    fun cache(context: Context): SimpleCache {
        cacheInstance?.let { return it }
        synchronized(lock) {
            cacheInstance?.let { return it }
            val appContext = context.applicationContext
            val instance = SimpleCache(
                cacheDir(appContext),
                NoOpCacheEvictor(),
                database(appContext)
            )
            cacheInstance = instance
            return instance
        }
    }

    private fun headerPrefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun readHeaderMap(context: Context): MutableMap<String, JSONObject> {
        val raw = headerPrefs(context).getString(KEY_HEADERS, null) ?: return mutableMapOf()
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return mutableMapOf()
        return root.keys().asSequence().mapNotNull { key ->
            root.optJSONObject(key)?.let { key to it }
        }.toMap().toMutableMap()
    }

    private fun rememberHeaders(context: Context, url: String, headers: Map<String, String>) {
        if (headers.isEmpty()) return
        val map = readHeaderMap(context)
        map[url] = JSONObject().apply { headers.forEach { (k, v) -> put(k, v) } }
        if (map.size > 64) {
            val trimmed = map.entries.toList().takeLast(64).associate { it.key to it.value }
            map.clear()
            map.putAll(trimmed)
        }
        val root = JSONObject()
        map.forEach { (k, v) -> root.put(k, v) }
        headerPrefs(context).edit().putString(KEY_HEADERS, root.toString()).apply()
    }

    private fun headersFor(context: Context, url: String): Map<String, String> {
        val obj = readHeaderMap(context)[url] ?: return emptyMap()
        return buildMap {
            obj.keys().forEach { key ->
                val value = obj.optString(key)
                if (key.isNotBlank() && value.isNotBlank()) put(key, value)
            }
        }
    }

    /**
     * Data source that adds the stream's Referer/Cookie/User-Agent when media3
     * re-opens a queued download. The downloader only knows the URL, so the
     * headers are persisted by [enqueue] and looked up per request.
     */
    private class HeaderAwareDataSource(private val context: Context) : DataSource {
        private val listeners = mutableListOf<TransferListener>()
        private var current: DataSource? = null

        override fun addTransferListener(transferListener: TransferListener) {
            listeners += transferListener
        }

        override fun open(dataSpec: DataSpec): Long {
            val headers = headersFor(context, dataSpec.uri.toString())
            val userAgent = headers.entries
                .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }?.value
                ?: USER_AGENT
            val props = headers.filterKeys { !it.equals("User-Agent", ignoreCase = true) }
            val upstream = OkHttpDataSource.Factory(app.baseClient)
                .setUserAgent(userAgent)
                .apply { if (props.isNotEmpty()) setDefaultRequestProperties(props) }
            val delegate = DefaultDataSource.Factory(context, upstream).createDataSource()
            listeners.forEach { delegate.addTransferListener(it) }
            current = delegate
            return delegate.open(dataSpec)
        }

        override fun getUri(): Uri? = current?.uri

        override fun getResponseHeaders(): Map<String, List<String>> =
            current?.responseHeaders ?: emptyMap()

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
            current?.read(buffer, offset, length) ?: -1

        override fun close() {
            try {
                current?.close()
            } finally {
                current = null
            }
        }
    }

    /**
     * Data source factory that reads and writes through [cache], using the
     * per-request headers recorded by [enqueue] for the upstream connection.
     */
    fun cacheDataSourceFactory(context: Context): CacheDataSource.Factory {
        val appContext = context.applicationContext
        return CacheDataSource.Factory()
            .setCache(cache(appContext))
            .setUpstreamDataSourceFactory(object : DataSource.Factory {
                override fun createDataSource(): DataSource = HeaderAwareDataSource(appContext)
            })
    }

    /**
     * A read-through cache factory for the player: cached bytes come from disk,
     * everything else goes to the network and is not written back. The downloader
     * is the only writer, so plain streaming never fills the offline store.
     */
    fun readThroughFactory(
        context: Context,
        upstream: androidx.media3.datasource.DataSource.Factory
    ): CacheDataSource.Factory =
        CacheDataSource.Factory()
            .setCache(cache(context))
            .setCacheWriteDataSinkFactory(null)
            .setUpstreamDataSourceFactory(upstream)

    /**
     * The download manager. Created lazily so the app can start without touching
     * the offline store; media3 persists its index in the same database.
     */
    fun manager(context: Context): DownloadManager {
        managerInstance?.let { return it }
        synchronized(lock) {
            managerInstance?.let { return it }
            val appContext = context.applicationContext
            val instance = DownloadManager(
                appContext,
                database(appContext),
                cache(appContext),
                // Rebuild the factory for each download so a DNS/proxy change
                // made after the manager was created still takes effect.
                object : DataSource.Factory {
                    override fun createDataSource(): DataSource =
                        cacheDataSourceFactory(appContext).createDataSource()
                },
                Executors.newSingleThreadExecutor()
            )
            managerInstance = instance
            return instance
        }
    }

    /** Cache key used for a media URL (also the download request id). */
    fun cacheKey(url: String): String = url

    /** True when media3 reports the URL as fully downloaded. */
    fun isDownloaded(context: Context, url: String): Boolean {
        return runCatching {
            val download = manager(context).getDownloadIndex().getDownload(cacheKey(url))
            download != null && download.state == Download.STATE_COMPLETED
        }.getOrDefault(false)
    }

    /**
     * Registers a listener that reports (state, percent) whenever the download
     * for [url] changes. The returned listener must be passed to [unobserve]
     * when the caller no longer wants updates.
     */
    fun observe(
        context: Context,
        url: String,
        onChange: (state: Int, percent: Int) -> Unit
    ): DownloadManager.Listener {
        val manager = manager(context)
        val listener = object : DownloadManager.Listener {
            override fun onDownloadChanged(
                downloadManager: DownloadManager,
                download: Download,
                exception: Exception?
            ) {
                if (download.request.id == cacheKey(url)) {
                    onChange(download.state, download.percentDownloaded.toInt().coerceIn(0, 100))
                }
            }

            override fun onDownloadRemoved(downloadManager: DownloadManager, download: Download) {
                if (download.request.id == cacheKey(url)) {
                    onChange(Download.STATE_STOPPED, 0)
                }
            }
        }
        manager.addListener(listener)
        return listener
    }

    fun unobserve(context: Context, listener: DownloadManager.Listener) {
        runCatching { manager(context).removeListener(listener) }
    }

    /** Enqueues (or resumes) a download for the URL. [title] rides in the request
     *  payload so the Downloads tab can show what the row is about; [headers]
     *  are kept beside the request so header-gated streams download too. */
    fun enqueue(
        context: Context,
        url: String,
        mimeType: String?,
        title: String? = null,
        headers: Map<String, String> = emptyMap(),
        nsfw: Boolean = false,
        meta: String? = null
    ) {
        rememberHeaders(context, url, headers)
        rememberMeta(context, url, meta)
        setNsfw(context, cacheKey(url), nsfw)
        val request = DownloadRequest.Builder(cacheKey(url), Uri.parse(url))
            .apply {
                mimeType?.takeIf { it.isNotBlank() }?.let { setMimeType(it) }
                title?.takeIf { it.isNotBlank() }?.let { setData(it.toByteArray(Charsets.UTF_8)) }
            }
            .build()
        // DownloadService handles the add itself (its onStartCommand calls
        // addDownload), so registering here as well replaced the entry a second
        // time and could reset a download that had already started. If the
        // foreground service cannot start, register the request directly so it is
        // not lost; the service picks it up on the next run.
        runCatching {
            DownloadService.sendAddDownload(
                context, OfflineDownloadService::class.java, request, true
            )
        }.onFailure {
            runCatching { manager(context).addDownload(request) }
        }
    }

    fun remove(context: Context, url: String) {
        // The service removes through the manager; calling the manager here too
        // logged "Failed to remove nonexistent download" on the second pass. Only
        // fall back to the direct call when the service cannot be started.
        val started = runCatching {
            DownloadService.sendRemoveDownload(
                context, OfflineDownloadService::class.java, cacheKey(url), false
            )
        }.isSuccess
        if (!started) runCatching { manager(context).removeDownload(cacheKey(url)) }
        forgetMeta(context, url)
    }

    private fun rememberMeta(context: Context, url: String, meta: String?) {
        if (meta.isNullOrBlank()) return
        val root = runCatching {
            JSONObject(headerPrefs(context).getString(KEY_PLAY_META, null) ?: "{}")
        }.getOrDefault(JSONObject())
        root.put(url, meta)
        if (root.length() > 64) {
            val kept = root.keys().asSequence().toList().takeLast(64)
            val trimmed = JSONObject()
            kept.forEach { key -> runCatching { trimmed.put(key, root.get(key)) } }
            headerPrefs(context).edit().putString(KEY_PLAY_META, trimmed.toString()).apply()
            return
        }
        headerPrefs(context).edit().putString(KEY_PLAY_META, root.toString()).apply()
    }

    private fun forgetMeta(context: Context, url: String) {
        val root = runCatching {
            JSONObject(headerPrefs(context).getString(KEY_PLAY_META, null) ?: "{}")
        }.getOrDefault(JSONObject())
        if (!root.has(url)) return
        root.remove(url)
        headerPrefs(context).edit().putString(KEY_PLAY_META, root.toString()).apply()
    }

    private fun metaFor(context: Context, url: String): DownloadMeta? = runCatching {
        val root = JSONObject(headerPrefs(context).getString(KEY_PLAY_META, null) ?: "{}")
        DownloadMeta.fromJson(root.optString(url))
    }.getOrNull()

    /** The name a notification may show; NSFW downloads stay generic. */
    fun notificationTitle(context: Context, download: Download): String? =
        download.request.data.toString(Charsets.UTF_8)
            .takeIf { it.isNotBlank() && download.request.id !in nsfwIds(context) }

    private fun nsfwIds(context: Context): Set<String> =
        headerPrefs(context).getStringSet(KEY_NSFW_IDS, emptySet()).orEmpty()

    private fun setNsfw(context: Context, id: String, nsfw: Boolean) {
        val ids = nsfwIds(context)
        if ((id in ids) == nsfw) return
        headerPrefs(context).edit()
            .putStringSet(KEY_NSFW_IDS, if (nsfw) ids + id else ids - id)
            .apply()
    }

    /**
     * Starts the download service. The manager is created paused, so downloads
     * cut off by a restart or an app update stay queued until the service runs.
     */
    fun ensureRunning(context: Context) {
        runCatching { DownloadService.start(context, OfflineDownloadService::class.java) }
    }

    /** Starts the service when an earlier run left downloads unfinished. */
    fun resumeInterrupted(context: Context) {
        val app = context.applicationContext
        thread(isDaemon = true) {
            runCatching {
                val unfinished = manager(app).getDownloadIndex().getDownloads(
                    Download.STATE_QUEUED,
                    Download.STATE_DOWNLOADING,
                    Download.STATE_RESTARTING
                ).use { it.count > 0 }
                if (unfinished) ensureRunning(app)
            }
        }
    }

    /** Pauses an in-flight download (DOWNLOADING / QUEUED). */
    fun pause(context: Context, url: String) {
        runCatching { manager(context).setStopReason(cacheKey(url), STOP_REASON_PAUSED) }
    }

    /** Resumes a download paused by [pause]. */
    fun resume(context: Context, url: String) {
        runCatching { manager(context).setStopReason(cacheKey(url), Download.STOP_REASON_NONE) }
        ensureRunning(context)
    }

    /**
     * Restarts a failed transfer, whose partial data is unusable, by re-adding
     * its original request. The database work runs on a private thread so the
     * caller stays off the main thread.
     */
    fun retry(context: Context, url: String) {
        runCatching {
            retryExecutor.execute {
                runCatching {
                    val mgr = manager(context)
                    val request = mgr.downloadIndex.getDownload(cacheKey(url))?.request
                        ?: return@runCatching
                    runCatching { mgr.removeDownload(cacheKey(url)) }
                    mgr.addDownload(request)
                    ensureRunning(context)
                }
            }
        }
    }

    /** A finished or in-flight download row for the Downloads tab. */
    data class DownloadRow(
        val url: String,
        val title: String,
        val state: Int,
        val percent: Int,
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val startTimeMs: Long,
        /** "M3U8", "DASH" or null, for playing the finished file. */
        val type: String?,
        /** Playing it must not put it in history while NSFW is off. */
        val nsfw: Boolean = false,
        /** The title it was downloaded from, to play it like the original. */
        val meta: DownloadMeta? = null
    )

    /** Running downloads with live progress; call on the main thread. */
    fun currentDownloads(context: Context): List<Download> =
        runCatching { manager(context).currentDownloads.toList() }.getOrDefault(emptyList())

    /** Every download, newest first. [includeHidden] keeps adult ones for totals. */
    fun listDownloads(
        context: Context,
        live: List<Download> = emptyList(),
        includeHidden: Boolean = false
    ): List<DownloadRow> = runCatching {
        val index = manager(context).getDownloadIndex()
        val liveById = live.associateBy { it.request.id }
        val adult = nsfwIds(context)
        val hidden =
            if (includeHidden || InterfacePrefs.nsfwEnabled(context)) emptySet() else adult
        val out = mutableListOf<DownloadRow>()
        index.getDownloads().use { cursor ->
            while (cursor.moveToNext()) {
                val stored = cursor.download
                if (stored.state == Download.STATE_REMOVING || stored.request.id in hidden) continue
                // The index is only written every few seconds; the running task
                // has the current byte count.
                val d = liveById[stored.request.id]?.takeIf { it.state == stored.state } ?: stored
                val title = d.request.data.toString(Charsets.UTF_8).takeIf { it.isNotBlank() }
                    ?: d.request.uri.lastPathSegment ?: d.request.id
                out.add(
                    DownloadRow(
                        url = d.request.id,
                        title = title,
                        state = d.state,
                        percent = (d.percentDownloaded.coerceIn(0f, 100f)).toInt(),
                        bytesDownloaded = d.bytesDownloaded.coerceAtLeast(0L),
                        totalBytes = d.contentLength.coerceAtLeast(0L),
                        startTimeMs = d.startTimeMs,
                        type = when (d.request.mimeType) {
                            MimeTypes.APPLICATION_M3U8 -> "M3U8"
                            MimeTypes.APPLICATION_MPD -> "DASH"
                            else -> null
                        },
                        nsfw = d.request.id in adult,
                        meta = metaFor(context, d.request.id)
                    )
                )
            }
        }
        // By start time, so pausing or finishing a row does not move it under
        // the user's finger.
        out.sortedByDescending { it.startTimeMs }
    }.getOrDefault(emptyList())

    /** media3 MIME type for a provider link type ("M3U8" / "DASH" / other). */
    fun mimeForType(type: String?): String? = when (type) {
        "M3U8" -> MimeTypes.APPLICATION_M3U8
        "DASH" -> MimeTypes.APPLICATION_MPD
        else -> null
    }
}
