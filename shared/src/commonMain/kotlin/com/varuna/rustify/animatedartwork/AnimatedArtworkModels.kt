package com.varuna.rustify.animatedartwork

import com.varuna.rustify.bridge.FullTrack
import com.varuna.rustify.bridge.TrackRef
import com.varuna.rustify.bridge.largest
import com.varuna.rustify.bridge.maximiseThumbnail
import kotlinx.serialization.Serializable

/**
 * Source selected for the track screen cover artwork.
 *
 * Strict priority order:
 * 1. [APPLE_MUSIC_ANIMATED]
 * 2. [SPOTIFY_CANVAS]
 * 3. [STATIC_HQ]
 * 4. [ALTERNATIVE_IMAGE]
 * 5. [NONE]
 */
@Serializable
enum class ArtworkSource {
    APPLE_MUSIC_ANIMATED,
    SPOTIFY_CANVAS,
    STATIC_HQ,
    ALTERNATIVE_IMAGE,
    NONE,
}

@Serializable
enum class ArtworkMediaType {
    HLS,
    MP4,
    IMAGE,
}

@Serializable
enum class ArtworkAspect {
    SQUARE,
    TALL,
    UNKNOWN,
}

@Serializable
enum class ArtworkDeferReason {
    NONE,
    DISABLED,
    METERED_NETWORK,
    BATTERY_SAVER,
    STREAM_UNSUPPORTED,
    NO_VIDEO_SUPPORT,
    MISSING_METADATA,
}

/**
 * Canonical track identity and static fallback candidates used to resolve artwork.
 */
data class TrackArtworkQuery(
    val trackId: String,
    val title: String,
    val artists: List<String>,
    val album: String,
    val durationMs: Int,
    val primaryStaticUrl: String?,
    val alternativeStaticUrls: List<String> = emptyList(),
    val isLocal: Boolean = false,
    val isStream: Boolean = false,
) {
    companion object {
        fun fromFullTrack(track: FullTrack): TrackArtworkQuery {
            val id = track.id.orEmpty()
            val albumImages = track.album?.images.orEmpty()
            val largestAlbumUrl = albumImages.largest()?.url?.let(::maximiseThumbnail)?.takeIf { it.isNotBlank() }
            val fallbackExternal = track.externalUri
                .takeIf { it.startsWith("http") && (it.endsWith(".jpg", true) || it.endsWith(".png", true) || it.endsWith(".webp", true)) }
            val primary = largestAlbumUrl ?: fallbackExternal

            val alternatives = buildList {
                albumImages
                    .mapNotNull { it.url.takeIf(String::isNotBlank)?.let(::maximiseThumbnail) }
                    .forEach { if (it != primary && it !in this) add(it) }
                track.artists.forEach { artist ->
                    val img = artist.images?.largest()?.url?.takeIf(String::isNotBlank)
                    if (img != null && img != primary && img !in this) add(img)
                }
            }

            val albumName = track.album?.name
                ?.takeUnless { it.equals("YouTube Music", ignoreCase = true) || it.equals("Unknown Album", ignoreCase = true) }
                .orEmpty()

            return TrackArtworkQuery(
                trackId = id,
                title = track.name,
                artists = track.artists.map { it.name }.filter { it.isNotBlank() },
                album = albumName,
                durationMs = track.durationMs,
                primaryStaticUrl = primary,
                alternativeStaticUrls = alternatives,
                isLocal = TrackRef.isLocal(id),
                isStream = TrackRef.isStream(id),
            )
        }
    }
}

/**
 * Candidate animated video resolved by a single remote provider.
 */
data class AnimatedArtworkCandidate(
    val source: ArtworkSource,
    val videoUrl: String,
    val mediaType: ArtworkMediaType,
    val aspect: ArtworkAspect = ArtworkAspect.SQUARE,
    val tallVideoUrl: String? = null,
    val fallbackImageUrl: String? = null,
)

/**
 * Final artwork resolution handed to the UI layer without leaking network or caching concerns.
 */
data class ResolvedArtwork(
    val source: ArtworkSource,
    val videoUrl: String? = null,
    val mediaType: ArtworkMediaType = ArtworkMediaType.IMAGE,
    val aspect: ArtworkAspect = ArtworkAspect.SQUARE,
    val tallVideoUrl: String? = null,
    val staticCoverUrl: String? = null,
    val alternativeImageUrl: String? = null,
    val spotifyCanvasUrl: String? = null,
    val deferReason: ArtworkDeferReason = ArtworkDeferReason.NONE,
    val fromCache: Boolean = false,
) {
    val effectiveStaticUrl: String?
        get() = staticCoverUrl ?: alternativeImageUrl

    val hasAnimatedVideo: Boolean
        get() = !videoUrl.isNullOrBlank() &&
            (source == ArtworkSource.APPLE_MUSIC_ANIMATED || source == ArtworkSource.SPOTIFY_CANVAS)
}

/**
 * Runtime device constraints evaluated before making network requests or decoding video.
 */
data class DeviceArtworkConstraints(
    val isMeteredNetwork: Boolean = false,
    val isBatterySaverOn: Boolean = false,
    val supportsVideoPlayback: Boolean = true,
)
