package com.varuna.rustify.animatedartwork

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import java.io.File

/**
 * Isolated disk cache dedicated to animated artwork (Apple Music HLS / Spotify Canvas MP4).
 * Completely separate from [com.varuna.rustify.player.AudioPlayerService.getCache] (`audio_cache`)
 * so evicting or clearing artwork videos can never affect audio playback.
 */
@OptIn(UnstableApi::class)
object AnimatedArtworkVideoCache {
    private const val DIR_NAME = "animated_artwork_cache"
    private const val MAX_BYTES = 64L * 1024 * 1024 // 64 MB LRU cap

    @Volatile
    private var instance: SimpleCache? = null

    fun cacheDir(context: Context): File = File(context.cacheDir, DIR_NAME)

    fun get(context: Context): SimpleCache {
        return instance ?: synchronized(this) {
            instance ?: run {
                val dir = cacheDir(context)
                if (!dir.exists()) dir.mkdirs()
                val evictor = LeastRecentlyUsedCacheEvictor(MAX_BYTES)
                val dbProvider = StandaloneDatabaseProvider(context.applicationContext)
                SimpleCache(dir, evictor, dbProvider).also { instance = it }
            }
        }
    }

    fun dataSourceFactory(context: Context): DataSource.Factory {
        val upstream = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android) AppleWebKit/537.36")
            .setConnectTimeoutMs(8_000)
            .setReadTimeoutMs(10_000)
            .setAllowCrossProtocolRedirects(true)

        return CacheDataSource.Factory()
            .setCache(get(context))
            .setUpstreamDataSourceFactory(upstream)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    fun sizeBytes(context: Context): Long = runCatching {
        val dir = cacheDir(context)
        if (!dir.exists()) 0L
        else dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)

    fun clear(context: Context) {
        runCatching {
            val cache = get(context)
            cache.keys.toList().forEach { key ->
                runCatching { cache.removeResource(key) }
            }
        }
    }
}
