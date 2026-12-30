package com.varuna.rustify.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.varuna.rustify.animatedartwork.AnimatedArtworkCache
import com.varuna.rustify.animatedartwork.AnimatedArtworkResolver
import com.varuna.rustify.animatedartwork.AppleMusicArtworkProvider
import com.varuna.rustify.animatedartwork.SpotifyCanvasFetcher
import com.varuna.rustify.animatedartwork.SpotifyCanvasOutcome
import com.varuna.rustify.bridge.SpotifyRepository
import com.varuna.rustify.platform.Log
import com.varuna.rustify.ui.AppPlatform
import com.varuna.rustify.ui.AppServices
import com.varuna.rustify.util.ErrorKind
import com.varuna.rustify.util.classifyError
import kotlinx.coroutines.CancellationException

/**
 * Shared runtime wiring for the isolated animated artwork module inside `:sharedUi`.
 * Holds a single process-wide metadata cache backed by `rustify_settings`.
 */
object AnimatedArtworkRuntime {
    const val PREFS_NAME = "rustify_settings"

    private var cachedStore: AnimatedArtworkCache? = null

    fun cache(platform: AppPlatform): AnimatedArtworkCache {
        return cachedStore ?: AnimatedArtworkCache(store = platform.prefs(PREFS_NAME)).also {
            cachedStore = it
        }
    }

    fun cachedCount(platform: AppPlatform): Int = cache(platform).entryCount()

    suspend fun clearCache(platform: AppPlatform, services: AppServices) {
        cache(platform).clear()
        services.clearAnimatedArtworkCache()
    }
}

@Composable
internal fun rememberAnimatedArtworkResolver(
    platform: AppPlatform,
    spotifyRepo: SpotifyRepository,
): AnimatedArtworkResolver {
    return remember(platform, spotifyRepo) {
        val appleProvider = AppleMusicArtworkProvider()
        val spotifyFetcher = SpotifyCanvasFetcher { trackId ->
            try {
                val url = spotifyRepo.getTrackCanvas(trackId)
                if (!url.isNullOrBlank()) SpotifyCanvasOutcome.Found(url) else SpotifyCanvasOutcome.None
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val kind = classifyError(e)
                if (kind == ErrorKind.AUTH) {
                    SpotifyCanvasOutcome.Unauthenticated
                } else {
                    Log.w("AnimatedArtwork", "Spotify Canvas lookup failed for $trackId", e)
                    SpotifyCanvasOutcome.NetworkError
                }
            }
        }
        AnimatedArtworkResolver(
            appleProvider = appleProvider,
            spotifyFetcher = spotifyFetcher,
            cache = AnimatedArtworkRuntime.cache(platform),
        )
    }
}
