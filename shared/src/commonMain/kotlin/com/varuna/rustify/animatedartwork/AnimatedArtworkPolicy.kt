package com.varuna.rustify.animatedartwork

import com.varuna.rustify.bridge.TrackRef

/**
 * Pure policy evaluation keeping network/decoding guards isolated from UI and themes.
 */
fun evaluateAnimatedArtworkPolicy(
    config: AnimatedArtworkConfig,
    constraints: DeviceArtworkConstraints,
    query: TrackArtworkQuery,
): ArtworkDeferReason = when {
    !constraints.supportsVideoPlayback -> ArtworkDeferReason.NO_VIDEO_SUPPORT
    query.isStream -> ArtworkDeferReason.STREAM_UNSUPPORTED
    !config.appleMusicEnabled && !config.spotifyCanvasEnabled -> ArtworkDeferReason.DISABLED
    config.restrictOnMeteredData && constraints.isMeteredNetwork -> ArtworkDeferReason.METERED_NETWORK
    config.respectBatterySaver && constraints.isBatterySaverOn -> ArtworkDeferReason.BATTERY_SAVER
    query.title.isBlank() && query.artists.isEmpty() && TrackRef.parse(query.trackId)?.spotifyId == null ->
        ArtworkDeferReason.MISSING_METADATA
    else -> ArtworkDeferReason.NONE
}

fun shouldAutoPlayAnimatedArtwork(
    config: AnimatedArtworkConfig,
    resolved: ResolvedArtwork,
): Boolean = config.autoMode && resolved.hasAnimatedVideo && resolved.deferReason == ArtworkDeferReason.NONE

fun enabledAnimatedSources(config: AnimatedArtworkConfig): List<ArtworkSource> = buildList {
    if (config.appleMusicEnabled) add(ArtworkSource.APPLE_MUSIC_ANIMATED)
    if (config.spotifyCanvasEnabled) add(ArtworkSource.SPOTIFY_CANVAS)
}
