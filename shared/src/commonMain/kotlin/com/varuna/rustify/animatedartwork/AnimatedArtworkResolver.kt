package com.varuna.rustify.animatedartwork

import com.varuna.rustify.bridge.TrackRef
import com.varuna.rustify.platform.currentTimeMillis

sealed class SpotifyCanvasOutcome {
    data class Found(val url: String) : SpotifyCanvasOutcome()
    data object None : SpotifyCanvasOutcome()
    data object Unauthenticated : SpotifyCanvasOutcome()
    data object NetworkError : SpotifyCanvasOutcome()
}

fun interface SpotifyCanvasFetcher {
    suspend fun fetch(trackId: String): SpotifyCanvasOutcome
}

/**
 * Isolated orchestrator enforcing strict artwork priority without coupling network/video logic
 * to Compose screens or visual themes:
 * 1. Apple Music Animated Artwork (public/keyless)
 * 2. Spotify Canvas (secondary, requires active Spotify session)
 * 3. Static HQ album cover
 * 4. Alternative image (secondary album/artist image or iTunes HQ cover)
 */
class AnimatedArtworkResolver(
    private val appleProvider: AppleMusicArtworkProvider,
    private val spotifyFetcher: SpotifyCanvasFetcher,
    private val cache: AnimatedArtworkCache,
    private val clockMs: () -> Long = ::currentTimeMillis,
) {
    suspend fun resolve(
        query: TrackArtworkQuery,
        config: AnimatedArtworkConfig,
        constraints: DeviceArtworkConstraints,
    ): ResolvedArtwork {
        val staticPrimary = query.primaryStaticUrl?.takeIf { it.isNotBlank() }
        val staticAlt = query.alternativeStaticUrls.firstOrNull { it.isNotBlank() }

        val deferReason = evaluateAnimatedArtworkPolicy(config, constraints, query)
        if (deferReason != ArtworkDeferReason.NONE) {
            return staticFallback(
                staticPrimary = staticPrimary,
                staticAlt = staticAlt,
                deferReason = deferReason,
            )
        }

        val canQuerySpotify = TrackRef.parse(query.trackId)?.spotifyId != null
        val key = AnimatedArtworkCache.cacheKey(query)
        val cached = cache.get(key)

        if (cached != null) {
            val cachedAnimatedAllowed = when (cached.source) {
                ArtworkSource.APPLE_MUSIC_ANIMATED -> config.appleMusicEnabled && !cached.videoUrl.isNullOrBlank()
                ArtworkSource.SPOTIFY_CANVAS -> config.spotifyCanvasEnabled && !cached.videoUrl.isNullOrBlank()
                else -> false
            }
            if (cachedAnimatedAllowed) {
                // Honour strict priority: if cached result is Spotify Canvas, only reuse it if
                // Apple Music is disabled or was already confirmed absent for this track.
                val appleSatisfied = cached.source == ArtworkSource.APPLE_MUSIC_ANIMATED ||
                    !config.appleMusicEnabled ||
                    cached.checkedApple
                if (appleSatisfied) {
                    return ResolvedArtwork(
                        source = cached.source,
                        videoUrl = cached.videoUrl,
                        mediaType = cached.mediaType,
                        aspect = cached.aspect,
                        tallVideoUrl = cached.tallVideoUrl,
                        staticCoverUrl = staticPrimary,
                        alternativeImageUrl = staticAlt ?: cached.alternativeImageUrl,
                        spotifyCanvasUrl = cached.spotifyCanvasUrl,
                        deferReason = ArtworkDeferReason.NONE,
                        fromCache = true,
                    )
                }
            } else if (cached.videoUrl.isNullOrBlank()) {
                val appleSatisfied = !config.appleMusicEnabled || cached.checkedApple
                val spotifySatisfied = !config.spotifyCanvasEnabled || !canQuerySpotify || cached.checkedSpotify
                if (appleSatisfied && spotifySatisfied) {
                    return staticFallback(
                        staticPrimary = staticPrimary,
                        staticAlt = staticAlt ?: cached.alternativeImageUrl,
                        deferReason = ArtworkDeferReason.NONE,
                        fromCache = true,
                    )
                }
            }
        }

        var checkedApple = false
        var checkedSpotify = false
        var transientFailure = false
        var appleAltStatic: String? = cached?.alternativeImageUrl

        // Priority 1: Apple Music Animated Artwork
        if (config.appleMusicEnabled) {
            val appleResult = appleProvider.lookup(query)
            if (appleResult.alternativeStaticUrl != null) {
                appleAltStatic = appleResult.alternativeStaticUrl
            }
            if (appleResult.animated != null) {
                val cand = appleResult.animated
                cache.put(
                    key,
                    CachedArtworkEntry(
                        source = ArtworkSource.APPLE_MUSIC_ANIMATED,
                        videoUrl = cand.videoUrl,
                        mediaType = cand.mediaType,
                        aspect = cand.aspect,
                        tallVideoUrl = cand.tallVideoUrl,
                        alternativeImageUrl = appleAltStatic,
                        spotifyCanvasUrl = cached?.spotifyCanvasUrl,
                        cachedAtMs = clockMs(),
                        checkedApple = true,
                        checkedSpotify = cached?.checkedSpotify ?: false,
                    ),
                )
                return ResolvedArtwork(
                    source = ArtworkSource.APPLE_MUSIC_ANIMATED,
                    videoUrl = cand.videoUrl,
                    mediaType = cand.mediaType,
                    aspect = cand.aspect,
                    tallVideoUrl = cand.tallVideoUrl,
                    staticCoverUrl = staticPrimary,
                    alternativeImageUrl = staticAlt ?: appleAltStatic,
                    spotifyCanvasUrl = cached?.spotifyCanvasUrl,
                    deferReason = ArtworkDeferReason.NONE,
                    fromCache = false,
                )
            }
            if (appleResult.networkError) {
                transientFailure = true
            } else {
                checkedApple = true
            }
        }

        // Priority 2: Spotify Canvas (secondary, authenticated)
        if (config.spotifyCanvasEnabled && canQuerySpotify) {
            when (val canvas = spotifyFetcher.fetch(query.trackId)) {
                is SpotifyCanvasOutcome.Found -> {
                    val url = canvas.url.trim()
                    if (url.isNotEmpty()) {
                        cache.put(
                            key,
                            CachedArtworkEntry(
                                source = ArtworkSource.SPOTIFY_CANVAS,
                                videoUrl = url,
                                mediaType = ArtworkMediaType.MP4,
                                aspect = ArtworkAspect.TALL,
                                tallVideoUrl = url,
                                alternativeImageUrl = appleAltStatic,
                                spotifyCanvasUrl = url,
                                cachedAtMs = clockMs(),
                                checkedApple = checkedApple || (cached?.checkedApple == true),
                                checkedSpotify = true,
                            ),
                        )
                        return ResolvedArtwork(
                            source = ArtworkSource.SPOTIFY_CANVAS,
                            videoUrl = url,
                            mediaType = ArtworkMediaType.MP4,
                            aspect = ArtworkAspect.TALL,
                            tallVideoUrl = url,
                            staticCoverUrl = staticPrimary,
                            alternativeImageUrl = staticAlt ?: appleAltStatic,
                            spotifyCanvasUrl = url,
                            deferReason = ArtworkDeferReason.NONE,
                            fromCache = false,
                        )
                    }
                    checkedSpotify = true
                }
                SpotifyCanvasOutcome.None -> {
                    checkedSpotify = true
                }
                SpotifyCanvasOutcome.Unauthenticated,
                SpotifyCanvasOutcome.NetworkError,
                -> {
                    transientFailure = true
                }
            }
        }

        // Priorities 3 & 4: Static HQ cover -> Alternative image -> None
        val fallback = staticFallback(
            staticPrimary = staticPrimary,
            staticAlt = staticAlt ?: appleAltStatic,
            deferReason = ArtworkDeferReason.NONE,
            fromCache = false,
        )

        // Only cache negative misses when every attempted source answered cleanly (never cache offline/auth errors).
        if (!transientFailure && (checkedApple || checkedSpotify)) {
            cache.put(
                key,
                CachedArtworkEntry(
                    source = fallback.source,
                    videoUrl = null,
                    mediaType = ArtworkMediaType.IMAGE,
                    aspect = ArtworkAspect.SQUARE,
                    alternativeImageUrl = appleAltStatic,
                    cachedAtMs = clockMs(),
                    checkedApple = checkedApple || (cached?.checkedApple == true),
                    checkedSpotify = checkedSpotify || (cached?.checkedSpotify == true),
                ),
            )
        }

        return fallback
    }

    /**
     * When the primary animated stream (Apple Music HLS/MP4) fails to decode or render on-device,
     * attempt Spotify Canvas before degrading cleanly to static HQ / alternative artwork.
     */
    suspend fun resolveSecondaryAfterPlaybackError(
        failed: ResolvedArtwork,
        query: TrackArtworkQuery,
        config: AnimatedArtworkConfig,
        constraints: DeviceArtworkConstraints,
    ): ResolvedArtwork {
        val staticPrimary = query.primaryStaticUrl?.takeIf { it.isNotBlank() }
        val staticAlt = query.alternativeStaticUrls.firstOrNull { it.isNotBlank() } ?: failed.alternativeImageUrl
        val canTrySpotify = failed.source == ArtworkSource.APPLE_MUSIC_ANIMATED &&
            config.spotifyCanvasEnabled &&
            TrackRef.parse(query.trackId)?.spotifyId != null &&
            evaluateAnimatedArtworkPolicy(config.copy(appleMusicEnabled = false), constraints, query) == ArtworkDeferReason.NONE

        if (canTrySpotify) {
            val existingCanvas = failed.spotifyCanvasUrl?.takeIf { it.isNotBlank() }
            if (existingCanvas != null) {
                return ResolvedArtwork(
                    source = ArtworkSource.SPOTIFY_CANVAS,
                    videoUrl = existingCanvas,
                    mediaType = ArtworkMediaType.MP4,
                    aspect = ArtworkAspect.TALL,
                    tallVideoUrl = existingCanvas,
                    staticCoverUrl = staticPrimary,
                    alternativeImageUrl = staticAlt,
                    spotifyCanvasUrl = existingCanvas,
                )
            }
            val canvas = spotifyFetcher.fetch(query.trackId)
            if (canvas is SpotifyCanvasOutcome.Found && canvas.url.isNotBlank()) {
                return ResolvedArtwork(
                    source = ArtworkSource.SPOTIFY_CANVAS,
                    videoUrl = canvas.url.trim(),
                    mediaType = ArtworkMediaType.MP4,
                    aspect = ArtworkAspect.TALL,
                    tallVideoUrl = canvas.url.trim(),
                    staticCoverUrl = staticPrimary,
                    alternativeImageUrl = staticAlt,
                    spotifyCanvasUrl = canvas.url.trim(),
                )
            }
        }

        return staticFallback(
            staticPrimary = staticPrimary,
            staticAlt = staticAlt,
            deferReason = ArtworkDeferReason.NONE,
        )
    }

    private fun staticFallback(
        staticPrimary: String?,
        staticAlt: String?,
        deferReason: ArtworkDeferReason,
        fromCache: Boolean = false,
    ): ResolvedArtwork = when {
        staticPrimary != null -> ResolvedArtwork(
            source = ArtworkSource.STATIC_HQ,
            mediaType = ArtworkMediaType.IMAGE,
            aspect = ArtworkAspect.SQUARE,
            staticCoverUrl = staticPrimary,
            alternativeImageUrl = staticAlt,
            deferReason = deferReason,
            fromCache = fromCache,
        )
        staticAlt != null -> ResolvedArtwork(
            source = ArtworkSource.ALTERNATIVE_IMAGE,
            mediaType = ArtworkMediaType.IMAGE,
            aspect = ArtworkAspect.SQUARE,
            staticCoverUrl = null,
            alternativeImageUrl = staticAlt,
            deferReason = deferReason,
            fromCache = fromCache,
        )
        else -> ResolvedArtwork(
            source = ArtworkSource.NONE,
            mediaType = ArtworkMediaType.IMAGE,
            aspect = ArtworkAspect.UNKNOWN,
            deferReason = deferReason,
            fromCache = fromCache,
        )
    }
}
