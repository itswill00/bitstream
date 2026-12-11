package com.bitstream.app.engine

import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.utils.ExtractorLink
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap

/**
 * Resolves playback links **incrementally** and shares one resolution session
 * per `provider + data` URL.
 *
 * Why: providers usually resolve a list of embed hosts sequentially, so waiting
 * for the whole list is what makes "finding a link" feel slow. Here every link
 * is pushed into a [SharedFlow] as soon as its extractor finishes, so the UI can
 * show / auto-play the first working link while the rest keep loading.
 *
 * The flow keeps a replay buffer, which also lets us **prefetch** a resolution
 * when a detail page is opened: by the time the user taps Watch, the first links
 * are already available and playback starts instantly.
 */
object PlaybackResolver {
    private const val TTL_MS = 10 * 60 * 1000L
    private const val RESOLVE_TIMEOUT_MS = 60_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sessions = ConcurrentHashMap<String, Session>()

    class Session internal constructor(
        val links: List<ExtractorLink>,
        val subs: List<SubtitleFile>,
        val flow: SharedFlow<PlaybackEvent>,
        internal val job: Job,
        internal val at: Long
    )

    private fun key(apiName: String, data: String) = "$apiName\u0000$data"

    /** Opens (or reuses) a resolution session. Never blocks; collection is by the caller. */
    fun session(apiName: String, data: String): Session {
        val key = key(apiName, data)
        val now = System.currentTimeMillis()

        sessions[key]?.let { existing ->
            val fresh = now - existing.at < TTL_MS
            val running = !existing.job.isCompleted
            // Reuse a live session, or a finished one that actually found links.
            // A finished empty attempt is retried instead of cached.
            if (fresh && (running || existing.links.isNotEmpty())) return existing
            sessions.remove(key)
        }

        val cached = LinkCache.get(apiName, data)
        val flow = MutableSharedFlow<PlaybackEvent>(
            replay = 128,
            extraBufferCapacity = 64
        )

        if (cached != null) {
            cached.links.forEach { flow.tryEmit(PlaybackEvent.Link(it)) }
            cached.subs.forEach { flow.tryEmit(PlaybackEvent.Subtitle(it)) }
            flow.tryEmit(PlaybackEvent.Done)
            val session = Session(cached.links, cached.subs, flow, Job().apply { complete() }, now)
            sessions[key] = session
            return session
        }

        val links = mutableListOf<ExtractorLink>()
        val subs = mutableListOf<SubtitleFile>()

        val job = scope.launch {
            try {
                val api = APIHolder.getApiFromNameNull(apiName)
                    ?: return@launch
                withTimeoutOrNull(RESOLVE_TIMEOUT_MS) {
                    api.loadLinks(
                        data,
                        false,
                        // Dedupe like CloudStream: one entry per unique subtitle/link.
                        { subtitle ->
                            if (subs.none { it.url == subtitle.url }) {
                                subs.add(subtitle)
                                flow.tryEmit(PlaybackEvent.Subtitle(subtitle))
                            }
                        },
                        { link ->
                            if (links.none { it.url == link.url }) {
                                links.add(link)
                                flow.tryEmit(PlaybackEvent.Link(link))
                            }
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // Ignored: an empty result surfaces as "no playable link" in the UI.
            } finally {
                if (links.isNotEmpty()) LinkCache.put(apiName, data, links, subs)
                flow.tryEmit(PlaybackEvent.Done)
            }
        }

        val session = Session(links, subs, flow, job, now)
        sessions[key] = session
        return session
    }

    /** Starts resolving in the background without a collector (warm start). */
    fun prefetch(apiName: String, data: String) {
        if (data.isBlank()) return
        session(apiName, data)
    }

    /** Snapshot of the links resolved so far for a session (deduped by URL). */
    fun currentLinks(apiName: String, data: String): List<ExtractorLink> =
        session(apiName, data).links.distinctBy { it.url }

    /** Suspends until the first playable link is available (or resolution ends). */
    suspend fun firstLink(
        apiName: String,
        data: String,
        timeoutMs: Long = 30_000L
    ): ExtractorLink? = withTimeoutOrNull(timeoutMs) {
        var found: ExtractorLink? = null
        session(apiName, data).flow
            .takeWhile { found == null && it !is PlaybackEvent.Done }
            .collect { event ->
                if (event is PlaybackEvent.Link) found = event.link
            }
        found
    }

    /** Discards the cached session and starts resolving again from scratch. */
    fun reload(apiName: String, data: String): Session {
        sessions.remove(key(apiName, data))?.job?.cancel()
        LinkCache.invalidate(apiName, data)
        return session(apiName, data)
    }

    fun clear() {
        sessions.clear()
        LinkCache.clear()
    }
}
