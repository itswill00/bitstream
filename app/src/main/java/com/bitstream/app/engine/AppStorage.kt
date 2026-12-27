package com.bitstream.app.engine

import android.content.Context
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Sizes shown by the storage panel, measured off the main thread. */
data class StorageSnapshot(
    val cacheBytes: Long,
    val imageCacheBytes: Long,
    val subtitleCacheBytes: Long,
    val downloadCount: Int,
    val downloadBytes: Long,
    val freeBytes: Long
) {
    val otherCacheBytes: Long
        get() = (cacheBytes - imageCacheBytes - subtitleCacheBytes).coerceAtLeast(0L)
}

/**
 * Shared cache clearing and size accounting.
 *
 * Cache lives under `cacheDir` (posters, temporary subtitles and resolver data);
 * offline downloads live under `filesDir/offline` and are deliberately separate
 * so clearing the cache never touches saved media.
 */
object AppCaches {
    suspend fun clear(context: Context) {
        withContext(Dispatchers.IO) {
            HomeFeedCache.clear(context)
            PlaybackResolver.clear()
            ProviderCatalogCache.clear()
            ProviderSearchCache.clear()
            runCatching { TmdbMeta.clearCache() }
            runCatching { TmdbGenres.clearCache() }
            runCatching { SkipStamps.clearCache() }
            runCatching { SubtitleCues.clearCache() }
            runCatching { PosterPalette.clearCache() }
            runCatching {
                val loader = coil3.SingletonImageLoader.get(context)
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
            }
            runCatching {
                SubtitleFiles.dir(context).listFiles()?.forEach { it.delete() }
            }
        }
    }

    suspend fun snapshot(context: Context): StorageSnapshot = withContext(Dispatchers.IO) {
        // Files on disk count toward storage even when adult titles are hidden.
        val downloads = OfflineStore.listDownloads(context, includeHidden = true)
        val downloadBytes = downloads.sumOf { row ->
            if (row.totalBytes > 0) row.totalBytes else row.bytesDownloaded
        }
        val freeBytes = runCatching {
            StatFs(context.filesDir.path).availableBytes
        }.getOrDefault(0L)
        val imageCacheBytes = context.cacheDir.listFiles { file ->
            file.name == "image_cache" || file.name.startsWith("image_cache_")
        }?.sumOf { dirSize(it) } ?: 0L
        val subtitleCacheBytes = dirSize(SubtitleFiles.dir(context))
        StorageSnapshot(
            cacheBytes = dirSize(context.cacheDir),
            imageCacheBytes = imageCacheBytes,
            subtitleCacheBytes = subtitleCacheBytes,
            downloadCount = downloads.size,
            downloadBytes = downloadBytes,
            freeBytes = freeBytes
        )
    }

    private fun dirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        return runCatching {
            dir.walkTopDown().filter { it.isFile }.map { it.length() }.sum()
        }.getOrDefault(0L)
    }
}
