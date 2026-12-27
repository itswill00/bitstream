package com.bitstream.app

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.bitstream.app.data.SettingsPrefs
import com.bitstream.app.data.TmdbPrefs
import com.bitstream.app.engine.AppLog
import com.bitstream.app.engine.CrashLog
import com.bitstream.app.engine.Engine
import com.bitstream.app.engine.EpisodeCheckScheduler
import com.bitstream.app.engine.Network
import com.bitstream.app.engine.PosterHeaders
import com.bitstream.app.security.TamperGuard
import com.lagradost.cloudstream3.CloudStreamApp
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.LoadResponse
import okhttp3.Call
import okio.Path.Companion.toPath

class BitstreamApp : Application(), SingletonImageLoader.Factory {

    /**
     * Posters dominate the image load, so the cache is sized explicitly rather
     * than left to Coil's default (a small percent of free space, which shrinks
     * on a full phone). 20% of memory and a 100 MB disk cache in the app cache.
     *
     * The directory carries the version code: a build can change how images are
     * decoded, so each build starts from a clean cache instead of serving bytes
     * written by an older decoder.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                // Posters must follow the user's DoH/proxy settings too, so read
                // the shared client lazily instead of Coil's default client, and
                // send the headers a source asks for with its artwork.
                add(
                    OkHttpNetworkFetcherFactory(callFactory = {
                        Call.Factory { request -> app.baseClient.newCall(PosterHeaders.apply(request)) }
                    })
                )
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(
                        context.cacheDir
                            .resolve("image_cache_${BuildConfig.VERSION_CODE}")
                            .absolutePath
                            .toPath()
                    )
                    .maxSizeBytes(100L * 1024 * 1024)
                    .build()
            }
            .build()

    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
        AppLog.i("App", "Bitstream ${BuildConfig.VERSION_NAME} started")
        CloudStreamApp.init(this)
        TmdbPrefs.initialize(this)
        // Extensions read enableAdult from the shared provider settings, so the
        // stored NSFW switch has to be applied before providers are queried.
        com.bitstream.app.data.InterfacePrefs.syncNsfw(this)
        // Extensions hand the MyAnimeList id to the host through the load response,
        // keyed by malIdPrefix. CloudStream points it at the MAL service's prefix,
        // and AniSkip needs it to find anime skip times; left empty, every anime
        // response would key the id under an empty string.
        LoadResponse.malIdPrefix = "mal"
        Network.apply(this)
        EpisodeCheckScheduler.schedule(this)
        TamperGuard.start(this)
        Engine.start(this)
        pruneOldImageCaches()
    }

    /** Removes image caches left behind by earlier builds, off the main thread. */
    private fun pruneOldImageCaches() {
        val keep = "image_cache_${BuildConfig.VERSION_CODE}"
        val stale = cacheDir.listFiles { file ->
            (file.name == "image_cache" || file.name.startsWith("image_cache_")) &&
                file.name != keep
        } ?: return
        if (stale.isEmpty()) return
        Thread {
            stale.forEach { runCatching { it.deleteRecursively() } }
        }.apply { isDaemon = true }.start()
    }
}
