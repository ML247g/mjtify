// sharedUi/src/commonMain/kotlin/com/varuna/rustify/bridge/VideoResolve.kt
package com.varuna.rustify.bridge

import com.varuna.rustify.platform.Log
import kotlinx.serialization.Serializable

/** What `resolveInnertubeVideo` answers (`youtube::innertube::InnertubeVideo`). */
@Serializable
private data class ResolvedVideo(
    val url: String = "",
    val audioUrl: String? = null,
    val hls: Boolean = false,
    val isArtTrack: Boolean = false,
    val width: Int? = null,
    val height: Int? = null,
    val videoId: String? = null,
    val client: String = "",
)

/**
 * Resolves a stream from `core_engine` with no yt-dlp. Rejects audio-only YouTube Music Art Tracks
 * (`isArtTrack == true`) so callers never show a static square album cover as a music video.
 */
suspend fun resolveVideoFromCore(youtubeId: String): Pair<String, String?>? {
    val answer = NativeEngine.resolveInnertubeVideo(youtubeId)
    val parsed = runCatching { RustifyJson.decodeFromString(ResolvedVideo.serializer(), answer) }.getOrNull()
    if (parsed == null || parsed.url.isEmpty()) {
        Log.w("VideoResolve", "no video for $youtubeId: ${answer.take(200)}")
        return null
    }
    if (parsed.isArtTrack) {
        Log.i("VideoResolve", "skipping art track $youtubeId (dims=${parsed.width}x${parsed.height})")
        return null
    }
    Log.i("VideoResolve", "resolved direct video id=$youtubeId hls=${parsed.hls} adaptive=${parsed.audioUrl != null} dims=${parsed.width}x${parsed.height} client=${parsed.client}")
    return parsed.url to parsed.audioUrl
}

/**
 * Resolves a genuine non-ATV music video for a track (probing [youtubeId] first, then searching
 * YouTube Videos for the official music video when [youtubeId] is an Art Track or unplayable).
 */
suspend fun resolveMusicVideoFromCore(
    youtubeId: String,
    title: String,
    artist: String,
    durationMs: Long,
): ResolvedMusicVideo? {
    val resolved = CoreRequests.resolveMusicVideo(
        videoId = youtubeId,
        title = title,
        artist = artist,
        durationMs = durationMs,
    )
    if (resolved == null) {
        Log.i("VideoResolve", "no real music video found for '$title' - '$artist' (audioId=$youtubeId)")
    } else {
        Log.i(
            "VideoResolve",
            "music video ready videoId=${resolved.videoId ?: youtubeId} hls=${resolved.hls} " +
                "adaptive=${resolved.audioUrl != null} dims=${resolved.width}x${resolved.height} client=${resolved.client}",
        )
    }
    return resolved
}
