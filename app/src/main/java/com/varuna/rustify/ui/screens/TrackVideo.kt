// The track screen's video surfaces, Android's side of AppServices.AnimatedCoverVideo,
// CanvasVideo and PlayerVideo: ExoPlayer with isolated caching and lifecycle-safe decoder release.
package com.varuna.rustify.ui.screens

import android.view.SurfaceView
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.varuna.rustify.animatedartwork.AnimatedArtworkVideoCache
import com.varuna.rustify.player.AudioPlayerService
import com.varuna.rustify.player.shownState

@OptIn(UnstableApi::class)
private fun buildArtworkMediaSource(
    context: android.content.Context,
    url: String,
    isHls: Boolean,
): MediaSource {
    val factory = AnimatedArtworkVideoCache.dataSourceFactory(context)
    val item = MediaItem.fromUri(url)
    return if (isHls) {
        HlsMediaSource.Factory(factory).createMediaSource(item)
    } else {
        ProgressiveMediaSource.Factory(factory).createMediaSource(item)
    }
}

/**
 * Renders an inline animated album cover (Apple Music HLS `.m3u8` or Spotify Canvas `.mp4`)
 * inside a [TextureView] so it clips cleanly to rounded corners, scrolls smoothly inside
 * `verticalScroll`, and crossfades over the static cover art without layout jumps.
 *
 * Explicitly stops decoding and releases the surface on `ON_STOP` and fully releases the
 * [ExoPlayer] instance on dispose.
 */
@OptIn(UnstableApi::class)
@Composable
fun AnimatedArtworkCoverPlayer(
    url: String,
    isHls: Boolean,
    playing: Boolean,
    onFirstFrame: () -> Unit,
    onError: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestPlaying by rememberUpdatedState(playing)
    val latestOnFirstFrame by rememberUpdatedState(onFirstFrame)
    val latestOnError by rememberUpdatedState(onError)
    var textureViewRef by remember(url) { mutableStateOf<TextureView?>(null) }

    val exoPlayer = remember(url, isHls) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
            setMediaSource(buildArtworkMediaSource(context, url, isHls))
            playWhenReady = latestPlaying
            addListener(object : Player.Listener {
                override fun onRenderedFirstFrame() {
                    latestOnFirstFrame()
                }

                override fun onPlayerError(error: PlaybackException) {
                    latestOnError()
                }
            })
            prepare()
        }
    }

    LaunchedEffect(playing) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            exoPlayer.playWhenReady = playing
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    exoPlayer.playWhenReady = false
                    exoPlayer.stop()
                    exoPlayer.clearVideoSurface()
                }
                Lifecycle.Event.ON_START -> {
                    textureViewRef?.let { exoPlayer.setVideoTextureView(it) }
                    if (exoPlayer.playbackState == Player.STATE_IDLE) {
                        exoPlayer.prepare()
                    }
                    exoPlayer.playWhenReady = latestPlaying
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.clearVideoSurface()
            exoPlayer.release()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            TextureView(ctx).also { tv ->
                textureViewRef = tv
                exoPlayer.setVideoTextureView(tv)
            }
        },
        update = { tv ->
            if (textureViewRef !== tv) {
                textureViewRef = tv
                exoPlayer.setVideoTextureView(tv)
            }
        },
    )
}

/**
 * Renders a looping, muted Canvas/editorial video in an independent ExoPlayer + SurfaceView.
 * Uses [AnimatedArtworkVideoCache] and explicitly supports HLS (`.m3u8`) as well as MP4.
 * Stops decoding on `ON_STOP` and releases the player on dispose.
 *
 * [fitWidth] = true (default): scale to the screen width preserving aspect ratio (may leave bars
 * top/bottom, but never stretches). false: fill the whole screen (can stretch).
 */
@OptIn(UnstableApi::class)
@Composable
fun CanvasVideoPlayer(url: String, fitWidth: Boolean = true) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var ratio by remember(url) { mutableStateOf<Float?>(null) }
    var surfaceViewRef by remember(url) { mutableStateOf<SurfaceView?>(null) }
    val isHls = remember(url) { url.substringBefore('?').substringBefore('#').endsWith(".m3u8", ignoreCase = true) }

    val exoPlayer = remember(url, isHls) {
        ExoPlayer.Builder(context).build().apply {
            setMediaSource(buildArtworkMediaSource(context, url, isHls))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            playWhenReady = true
            addListener(object : Player.Listener {
                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    if (videoSize.width > 0 && videoSize.height > 0) {
                        ratio = videoSize.width.toFloat() / videoSize.height.toFloat()
                    }
                }
            })
            prepare()
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    exoPlayer.playWhenReady = false
                    exoPlayer.stop()
                    exoPlayer.clearVideoSurface()
                }
                Lifecycle.Event.ON_START -> {
                    surfaceViewRef?.let { exoPlayer.setVideoSurfaceView(it) }
                    if (exoPlayer.playbackState == Player.STATE_IDLE) {
                        exoPlayer.prepare()
                    }
                    exoPlayer.playWhenReady = true
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.clearVideoSurface()
            exoPlayer.release()
        }
    }

    val surface: @Composable (Modifier) -> Unit = { mod ->
        AndroidView(
            modifier = mod,
            factory = { ctx ->
                SurfaceView(ctx).also { sv ->
                    surfaceViewRef = sv
                    exoPlayer.setVideoSurfaceView(sv)
                }
            },
        )
    }

    if (fitWidth) {
        // Fit to width, keep aspect ratio; centre vertically. Default 9:16 until the real size lands.
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            surface(Modifier.fillMaxWidth().aspectRatio(ratio ?: (9f / 16f)))
        }
    } else {
        surface(Modifier.fillMaxSize())
    }
}

/**
 * Plays the matched YouTube music video centered inside the track screen's media area using a
 * [TextureView] so it clips cleanly to rounded corners and never punches a hole through overlays.
 * Shows a subtle loading indicator until ExoPlayer fires `onRenderedFirstFrame`.
 */
@Composable
fun YouTubeVideoPlayer(videoUrlPair: Pair<String, String?>, audioPlayerService: AudioPlayerService) {
    val shown by audioPlayerService.shownState()
    val videoRatio = shown.videoSizeRatio?.takeIf { it in 0.35f..3.5f } ?: (16f / 9f)
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var firstFrameRendered by remember(videoUrlPair) { mutableStateOf(false) }

    DisposableEffect(videoUrlPair) {
        val player = AudioPlayerService.exoPlayerInstance
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                android.util.Log.i("VideoPlayback", "first frame rendered ratio=$videoRatio")
                firstFrameRendered = true
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE) {
                    firstFrameRendered = false
                }
            }
        }
        player?.addListener(listener)
        audioPlayerService.switchToVideoStream(videoUrlPair.first, videoUrlPair.second)
        onDispose {
            player?.removeListener(listener)
            audioPlayerService.switchToAudioStream()
            val live = AudioPlayerService.exoPlayerInstance
            textureViewRef?.let { live?.clearVideoTextureView(it) }
            live?.clearVideoSurface()
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(videoRatio)
                .clip(RoundedCornerShape(18.dp))
                .graphicsLayer { alpha = if (firstFrameRendered) 1f else 0f },
            factory = { ctx ->
                TextureView(ctx).also { tv ->
                    textureViewRef = tv
                    AudioPlayerService.exoPlayerInstance?.setVideoTextureView(tv)
                }
            },
            update = { tv ->
                if (textureViewRef !== tv) {
                    textureViewRef = tv
                }
                AudioPlayerService.exoPlayerInstance?.setVideoTextureView(tv)
            },
        )
        if (!firstFrameRendered) {
            CircularProgressIndicator(
                color = com.varuna.rustify.ui.theme.design.LocalDesignTokens.current.colors.primary,
                strokeWidth = 2.5.dp,
            )
        }
    }
}
