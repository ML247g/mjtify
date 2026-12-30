package com.varuna.rustify.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import coil3.compose.LocalPlatformContext
import com.varuna.rustify.animatedartwork.AnimatedArtworkSettings
import com.varuna.rustify.animatedartwork.ArtworkMediaType
import com.varuna.rustify.animatedartwork.ArtworkSource
import com.varuna.rustify.animatedartwork.ResolvedArtwork
import com.varuna.rustify.animatedartwork.TrackArtworkQuery
import com.varuna.rustify.animatedartwork.shouldAutoPlayAnimatedArtwork
import com.varuna.rustify.bridge.FullTrack
import com.varuna.rustify.bridge.LyricsResult
import com.varuna.rustify.bridge.NativeEngine
import com.varuna.rustify.bridge.SpotifyImage
import com.varuna.rustify.bridge.SpotifyRepository
import com.varuna.rustify.bridge.TrackRef
import com.varuna.rustify.bridge.effectiveCoverUrl
import com.varuna.rustify.platform.IO
import com.varuna.rustify.player.PlayerController
import com.varuna.rustify.player.shownState
import com.varuna.rustify.player.structuralState
import com.varuna.rustify.ui.LocalAppServices
import com.varuna.rustify.ui.CoverPalette
import com.varuna.rustify.ui.coverPaletteOf
import com.varuna.rustify.ui.shiftCoverHue
import com.varuna.rustify.ui.components.TrackOptionsMenuBottomSheet
import com.varuna.rustify.ui.resources.*
import com.varuna.rustify.ui.theme.LocalBackdropHazeState
import com.varuna.rustify.ui.theme.LocalLiquidHazeState
import com.varuna.rustify.ui.theme.design.ContrastUtils
import com.varuna.rustify.ui.theme.design.LocalDesignTokens
import com.varuna.rustify.ui.theme.design.MjtGlassIconButton
import com.varuna.rustify.ui.theme.design.MjtSurface
import com.varuna.rustify.ui.theme.design.SurfaceTier
import com.varuna.rustify.ui.theme.design.ThemeMode
import com.varuna.rustify.ui.theme.design.mjtSurface
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.varuna.rustify.ui.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import org.jetbrains.compose.resources.stringResource

data class YouTubeTrack(
    val id: String,
    val title: String,
    val author: String,
    val durationSec: Int,
    val thumbnailUrl: String,
) {
    companion object {
        fun fromJson(json: JsonObject): YouTubeTrack = YouTubeTrack(
            id = json["id"].optString(),
            title = json["title"].optString(),
            author = json["author"].optString(),
            durationSec = json["duration_sec"].optInt(),
            thumbnailUrl = json["thumbnail_url"].optString(),
        )

        /** What the core's `searchYouTube` answers; the tracks before the first that is not an object. */
        fun listFromJsonArray(jsonStr: String): List<YouTubeTrack> {
            val list = mutableListOf<YouTubeTrack>()
            try {
                val array = Json.parseToJsonElement(jsonStr) as JsonArray
                for (element in array) {
                    list.add(fromJson(element as JsonObject))
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            return list
        }

        private fun JsonElement?.optString(): String = when (this) {
            null, JsonNull -> ""
            is JsonPrimitive -> content
            else -> toString()
        }

        private fun JsonElement?.optInt(): Int =
            (this as? JsonPrimitive)?.let { it.intOrNull ?: it.doubleOrNull?.toInt() } ?: 0
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun TrackScreen(
    trackId: String,
    spotifyRepo: SpotifyRepository,
    audioPlayerService: PlayerController,
    onBackClick: () -> Unit,
    onAlbumClick: (String, String, List<SpotifyImage>) -> Unit,
    onArtistClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onGoToRadio: ((String, String) -> Unit)? = null,
    ytmRepo: com.varuna.rustify.bridge.YtMusicRepository? = null,
    openQueueOnOpen: Boolean = false,
    onSearch: (String) -> Unit = {},
) {
    var trackDetails by remember { mutableStateOf<FullTrack?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showMappingDialog by remember { mutableStateOf(false) }
    var showQueueBottomSheet by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (openQueueOnOpen) showQueueBottomSheet = true }

    // Clock-isolated player state: positionMs & bufferPercent are read ONLY inside lambdas below,
    // eliminating the 2 Hz full-screen recomposition detected in the Phase 1 audit.
    val rawPlayerState = audioPlayerService.shownState()
    val playerState by audioPlayerService.structuralState()
    val coroutineScope = rememberCoroutineScope()
    val platform = com.varuna.rustify.ui.LocalAppPlatform.current
    val services = LocalAppServices.current
    val tokens = LocalDesignTokens.current
    val colors = tokens.colors

    val isCurrentTrack = playerState.currentTrack?.id == trackId
    val trackToShow = if (isCurrentTrack) playerState.currentTrack else trackDetails

    val isPlaying = playerState.isPlaying
    val isBuffering = playerState.isBuffering
    val isError = isCurrentTrack && playerState.isError
    val totalDuration = if (isCurrentTrack) playerState.durationMs else (trackToShow?.durationMs?.toLong() ?: 0L)

    val currentQueue = playerState.queue
    val currentTrackIdx = currentQueue.indexOfFirst { it.id == (trackToShow?.id ?: trackId) }
    // "Previous" is never disabled on track 0: the core engine rewinds to 0 ms.
    val hasPrevious = currentTrackIdx >= 0
    val hasNext = currentTrackIdx != -1 && currentTrackIdx < currentQueue.size - 1

    val sessionExpiredMsg = stringResource(Res.string.error_session_expired)

    LaunchedEffect(trackId) {
        if (!isCurrentTrack) {
            isLoading = true
            errorMessage = null
            try {
                trackDetails = spotifyRepo.getTrack(trackId)
            } catch (e: Exception) {
                errorMessage = when (com.varuna.rustify.util.classifyError(e)) {
                    com.varuna.rustify.util.ErrorKind.AUTH -> sessionExpiredMsg
                    else -> e.message ?: "Failed to load track"
                }
            } finally {
                isLoading = false
            }
        } else {
            isLoading = false
        }
    }

    val preloadedLyrics by audioPlayerService.preloadedLyrics.collectAsState()
    var lyricsResult by remember(trackToShow?.id) { mutableStateOf<LyricsResult?>(null) }
    var lyricsLoading by remember(trackToShow?.id) { mutableStateOf(false) }

    LaunchedEffect(trackToShow?.id) {
        val track = trackToShow ?: return@LaunchedEffect
        val id = track.id ?: return@LaunchedEffect
        val cached = preloadedLyrics
        if (cached != null && audioPlayerService.preloadedLyricsTrackId == track.id) {
            lyricsResult = cached
            lyricsLoading = false
            return@LaunchedEffect
        }
        lyricsLoading = true
        lyricsResult = null
        val artist = track.artists.firstOrNull()?.name ?: ""
        val durationSec = track.durationMs / 1000
        try {
            lyricsResult = services.lyrics.getLyrics(
                trackId = id,
                artist = artist,
                title = track.name,
                durationSec = durationSec,
            )
        } catch (_: Exception) {}
        lyricsLoading = false
    }

    LaunchedEffect(preloadedLyrics) {
        val track = trackToShow ?: return@LaunchedEffect
        val id = track.id ?: return@LaunchedEffect
        if (preloadedLyrics != null && audioPlayerService.preloadedLyricsTrackId == id) {
            lyricsResult = preloadedLyrics
            lyricsLoading = false
        }
    }

    val imgUrl = trackToShow?.effectiveCoverUrl()
    val platformContext = LocalPlatformContext.current
    var extractedPalette by remember(imgUrl) { mutableStateOf<CoverPalette?>(null) }
    LaunchedEffect(imgUrl, colors.isDark) {
        extractedPalette = try {
            imgUrl?.let { coverPaletteOf(it, platformContext, colors.isDark) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
    val rawAdaptiveAccent by animateColorAsState(
        targetValue = extractedPalette?.accent ?: colors.primary,
        animationSpec = tween(420),
        label = "track_adaptive_accent",
    )
    val adaptiveAccent = remember(rawAdaptiveAccent, colors.background) {
        ContrastUtils.ensureContrast(rawAdaptiveAccent, colors.background)
    }
    val backdropPrimary by animateColorAsState(
        targetValue = extractedPalette?.backdropPrimary ?: colors.primary,
        animationSpec = tween(420),
        label = "track_backdrop_primary",
    )
    val backdropSecondary by animateColorAsState(
        targetValue = extractedPalette?.backdropSecondary ?: shiftCoverHue(colors.primary, 34f),
        animationSpec = tween(420),
        label = "track_backdrop_secondary",
    )
    val backdropTertiary by animateColorAsState(
        targetValue = extractedPalette?.backdropTertiary ?: shiftCoverHue(colors.primary, -42f),
        animationSpec = tween(420),
        label = "track_backdrop_tertiary",
    )

    val artworkPrefs = remember(platform) { platform.prefs(AnimatedArtworkRuntime.PREFS_NAME) }
    val artworkConfig by AnimatedArtworkSettings.state.collectAsState()
    LaunchedEffect(artworkPrefs) {
        AnimatedArtworkSettings.load(artworkPrefs)
    }
    val initialConstraints = remember(services) { services.artworkConstraints() }
    val constraintsFlow = remember(services) { services.artworkConstraintsFlow() }
    val deviceConstraints by (constraintsFlow?.collectAsState(initial = initialConstraints)
        ?: remember(initialConstraints) { mutableStateOf(initialConstraints) })
    val artworkResolver = rememberAnimatedArtworkResolver(platform, spotifyRepo)
    var resolvedArtwork by remember(trackToShow?.id) { mutableStateOf<ResolvedArtwork?>(null) }
    var inlinePlaybackFailed by remember(trackToShow?.id) { mutableStateOf(false) }

    var canvasUrl by remember(trackId) { mutableStateOf<String?>(null) }
    var mediaTab by rememberSaveable { mutableIntStateOf(0) } // 0=image, 1=canvas, 2=video
    var videoUrl by remember(trackId) { mutableStateOf<Pair<String, String?>?>(null) }
    var videoAspectRatio by remember(trackId) { mutableStateOf(16f / 9f) }
    val prefs = platform.prefs("RustifyPrefs")
    val maxQuality = remember { prefs.getBoolean("high_quality_video", true) }
    var resolvedYtId by remember(trackId) { mutableStateOf<String?>(null) }
    var chordsExpanded by remember(trackId) { mutableStateOf(false) }

    val lyricsStripEnabled by PlayerLyricsStripSettings.enabled.collectAsState()
    LaunchedEffect(platform) {
        PlayerLyricsStripSettings.load(platform.prefs())
    }
    val lyricsOffsetVersion by com.varuna.rustify.bridge.LyricsOffsetStore.version.collectAsState()
    val lyricOffsetMs = remember(trackToShow?.id, lyricsOffsetVersion) {
        com.varuna.rustify.bridge.LyricsOffsetStore.get(platform.filesDir, trackToShow?.id ?: "")
    }

    // Quietly probe for a REAL (non-Art-Track) music video via Rust InnerTube + official video search.
    // The Video tab stays completely hidden unless a genuine playable video URL is confirmed.
    val canHaveVideo = services.can(com.varuna.rustify.ui.AppServices.Feature.VIDEO) &&
        !TrackRef.isLocal(trackId) && !TrackRef.isStream(trackId)
    LaunchedEffect(trackId, trackToShow?.name, canHaveVideo) {
        val currentTrack = trackToShow ?: return@LaunchedEffect
        if (!canHaveVideo) {
            videoUrl = null
            resolvedYtId = null
            if (mediaTab == 2) mediaTab = 0
            return@LaunchedEffect
        }
        val audioYtId = TrackRef.youtubeVideoIdOf(trackId)
            ?: runCatching {
                kotlinx.coroutines.withContext(Dispatchers.IO) {
                    Regex("[A-Za-z0-9_-]{11}")
                        .find(NativeEngine.resolveYouTubeId(trackId, ""))?.value
                }
            }.getOrNull().orEmpty()
        val artistName = currentTrack.artists.joinToString(" ") { it.name }
        val resolved = runCatching {
            com.varuna.rustify.bridge.resolveMusicVideoFromCore(
                youtubeId = audioYtId,
                title = currentTrack.name,
                artist = artistName,
                durationMs = currentTrack.durationMs.toLong(),
            )
        }.getOrNull()
        if (resolved != null) {
            resolvedYtId = resolved.videoId ?: audioYtId.ifBlank { null }
            val w = resolved.width
            val h = resolved.height
            if (w != null && h != null && w > 0 && h > 0) {
                videoAspectRatio = (w.toFloat() / h.toFloat()).coerceIn(0.5f, 2.5f)
            }
            videoUrl = resolved.url to resolved.audioUrl
        } else {
            resolvedYtId = null
            videoUrl = null
            if (mediaTab == 2) mediaTab = 0
        }
    }

    // Upgrade to high quality lazily only when the user actually switches to Video mode and non-HLS.
    LaunchedEffect(mediaTab, resolvedYtId, maxQuality) {
        val ytId = resolvedYtId
        if (mediaTab == 2 && maxQuality && !ytId.isNullOrBlank() && videoUrl?.second == null) {
            val hq = runCatching { services.resolveVideo(ytId, maxQuality = true) }.getOrNull()
            if (hq != null) videoUrl = hq
        }
    }

    LaunchedEffect(mediaTab) {
        if (mediaTab == 2) LyricsOpen.shown = false
    }
    LaunchedEffect(LyricsOpen.shown) {
        if (LyricsOpen.shown && mediaTab == 2) mediaTab = 0
    }
    com.varuna.rustify.ui.PlatformBackHandler(enabled = LyricsOpen.shown) {
        LyricsOpen.close()
    }

    LaunchedEffect(trackToShow?.id, artworkConfig, deviceConstraints) {
        val track = trackToShow ?: return@LaunchedEffect
        val query = TrackArtworkQuery.fromFullTrack(track)
        inlinePlaybackFailed = false
        val resolved = try {
            artworkResolver.resolve(query, artworkConfig, deviceConstraints)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            com.varuna.rustify.platform.Log.w("TrackScreen", "animated artwork lookup failed for ${track.id}", e)
            null
        }
        resolvedArtwork = resolved
        canvasUrl = resolved?.spotifyCanvasUrl ?: resolved?.tallVideoUrl?.takeIf {
            resolved.source == ArtworkSource.APPLE_MUSIC_ANIMATED
        }
    }

    // If the primary animated artwork fails to decode/render on-device, try secondary fallback once.
    LaunchedEffect(inlinePlaybackFailed) {
        val failed = resolvedArtwork ?: return@LaunchedEffect
        val track = trackToShow ?: return@LaunchedEffect
        if (!inlinePlaybackFailed) return@LaunchedEffect
        val query = TrackArtworkQuery.fromFullTrack(track)
        val fallback = artworkResolver.resolveSecondaryAfterPlaybackError(
            failed = failed,
            query = query,
            config = artworkConfig,
            constraints = deviceConstraints,
        )
        if (fallback.source != failed.source || fallback.videoUrl != failed.videoUrl) {
            resolvedArtwork = fallback
            if (fallback.source == ArtworkSource.SPOTIFY_CANVAS && fallback.videoUrl != null) {
                inlinePlaybackFailed = false
            }
        }
    }

    val screenWidthDp = com.varuna.rustify.ui.windowWidthDp()
    val screenHeightDp = com.varuna.rustify.ui.windowHeightDp()
    val isLandscape = com.varuna.rustify.ui.isLandscape()
    val coverSize = when {
        isLandscape -> minOf(screenHeightDp - 132, (screenWidthDp * 0.42f).toInt()).coerceAtLeast(180).dp
        screenWidthDp >= 600 -> minOf(screenWidthDp - 96, (screenHeightDp * 0.40f).toInt()).dp
        else -> minOf(screenWidthDp - 48, 320).coerceAtLeast(240).dp
    }

    val positionProvider = remember(isCurrentTrack, rawPlayerState) {
        { if (isCurrentTrack) rawPlayerState.value.positionMs else 0L }
    }
    val bufferProvider = remember(isCurrentTrack, rawPlayerState) {
        { if (isCurrentTrack) rawPlayerState.value.bufferPercent else 0 }
    }

    Scaffold(
        containerColor = colors.background,
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            if (isLoading || errorMessage != null) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().size(48.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(Res.string.settings_back),
                        tint = colors.textPrimary,
                    )
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.primary)
                }
            } else if (errorMessage != null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    isLoading = true
                                    errorMessage = null
                                    try {
                                        trackDetails = spotifyRepo.getTrack(trackId)
                                    } catch (e: Exception) {
                                        errorMessage = e.message ?: "Failed to load track"
                                    } finally {
                                        isLoading = false
                                    }
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text(stringResource(Res.string.general_retry)) }
                    }
                }
            } else {
                trackToShow?.let { track ->
                    val showCanvas = mediaTab == 1 && !canvasUrl.isNullOrEmpty()
                    val showVideo = mediaTab == 2 && videoUrl != null
                    val lyricsActive = LyricsOpen.shown && !showVideo
                    val displayImgUrl = imgUrl ?: resolvedArtwork?.alternativeImageUrl
                    val inlineAnimated = resolvedArtwork?.takeIf {
                        mediaTab == 0 &&
                            !LyricsOpen.full &&
                            !lyricsActive &&
                            !inlinePlaybackFailed &&
                            services.can(com.varuna.rustify.ui.AppServices.Feature.VIDEO) &&
                            shouldAutoPlayAnimatedArtwork(artworkConfig, it)
                    }
                    var uiVisible by remember { mutableStateOf(true) }
                    com.varuna.rustify.ui.FrameLike(displayImgUrl, showCanvas)
                    val onPlayPauseAction = {
                        val id = track.id
                        when {
                            isCurrentTrack -> audioPlayerService.togglePlayPause()
                            id != null && playerState.queue.any { it.id == id } -> audioPlayerService.playSpecificTrackInQueue(id)
                            else -> audioPlayerService.loadAndPlay(track)
                        }
                    }

                    // Shared media showcase slot: Cover Art / Animated Artwork or centered aspect-locked Video.
                    // Full-screen Apple Music-style lyrics are presented via AppleMusicLyricsOverlay instead
                    // of squeezing lyrics inside the artwork box.
                    val mediaShowcase: @Composable (androidx.compose.ui.unit.Dp) -> Unit = { targetSize ->
                        val videoShape = RoundedCornerShape(18.dp)
                        when {
                            showVideo -> Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(videoAspectRatio, matchHeightConstraintsFirst = false)
                                    .heightIn(max = targetSize)
                                    .clip(videoShape)
                                    .background(Color.Black.copy(alpha = 0.85f))
                                    .border(1.dp, colors.cardBorder, videoShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                services.PlayerVideo(videoUrl!!)
                            }
                            showCanvas -> Box(
                                modifier = Modifier
                                    .size(targetSize)
                                    .clickable(
                                        indication = null,
                                        interactionSource = remember { MutableInteractionSource() },
                                    ) { uiVisible = false },
                            )
                            else -> TrackCoverSimple(
                                imgUrl = displayImgUrl,
                                contentDescription = track.name,
                                size = targetSize,
                                playing = isPlaying || isBuffering,
                                accentColor = rawAdaptiveAccent,
                                animatedUrl = inlineAnimated?.videoUrl,
                                animatedIsHls = inlineAnimated?.mediaType == ArtworkMediaType.HLS,
                                onAnimatedError = { inlinePlaybackFailed = true },
                            )
                        }
                    }

                    // Video tab is strictly hidden for audio-only tracks (shown ONLY when a real video is resolved).
                    val mediaTabs = buildList {
                        add(0 to stringResource(Res.string.track_tab_image))
                        val videoFeature = services.can(com.varuna.rustify.ui.AppServices.Feature.VIDEO)
                        if (videoFeature && !canvasUrl.isNullOrEmpty()) add(1 to stringResource(Res.string.track_tab_canvas))
                        if (videoFeature && videoUrl != null) add(2 to stringResource(Res.string.track_tab_video))
                    }
                    val tabSelector: @Composable () -> Unit = {
                        if (mediaTabs.size > 1) {
                            MjtSurface(
                                shape = CircleShape,
                                tier = SurfaceTier.CHIP,
                                tint = adaptiveAccent,
                            ) {
                                Row(modifier = Modifier.padding(2.dp)) {
                                    mediaTabs.forEach { (mode, label) ->
                                        val selected = mediaTab == mode
                                        val onSelected = remember(adaptiveAccent) { ContrastUtils.bestOnColor(adaptiveAccent) }
                                        Text(
                                            text = label,
                                            color = if (selected) onSelected else colors.textPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (selected) adaptiveAccent else Color.Transparent)
                                                .clickable { mediaTab = mode }
                                                .padding(horizontal = 14.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        val trackHaze = rememberHazeState()
                        val trackHazeActive = tokens.surfaces.useBlur && !showVideo

                        // ── Edge-to-Edge background layer (captured as Haze source for live glass blur/refraction) ──
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (trackHazeActive) Modifier.hazeSource(trackHaze) else Modifier),
                        ) {
                            if (showCanvas) {
                                val canvasFitWidth = remember {
                                    platform.prefs("rustify_settings").getBoolean("canvas_fit_width", true)
                                }
                                services.CanvasVideo(url = canvasUrl!!, fitWidth = canvasFitWidth)
                            } else {
                                val bgBase = colors.background
                                Box(Modifier.fillMaxSize().background(bgBase))
                                if (!imgUrl.isNullOrEmpty() && tokens.mode != ThemeMode.MATERIAL_YOU) {
                                    com.varuna.rustify.ui.SoftCover(
                                        imgUrl,
                                        alpha = when (tokens.mode) {
                                            ThemeMode.LIQUID_GLASS -> if (colors.isDark) 0.34f else 0.16f
                                            ThemeMode.MATERIAL_GLASS -> if (colors.isDark) 0.22f else 0.10f
                                            ThemeMode.MATERIAL_YOU -> 0f
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                TrackDynamicBackdrop(
                                    primaryBlob = backdropPrimary,
                                    secondaryBlob = backdropSecondary,
                                    tertiaryBlob = backdropTertiary,
                                    isPlaying = isPlaying && isCurrentTrack,
                                    lyricsActive = lyricsActive,
                                    isDark = colors.isDark,
                                    isOledBlack = tokens.isOledBlack,
                                    themeMode = tokens.mode,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        if (showCanvas && !uiVisible) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(
                                        indication = null,
                                        interactionSource = remember { MutableInteractionSource() },
                                    ) { uiVisible = true }
                            )
                        }

                        CompositionLocalProvider(
                            LocalLiquidHazeState provides if (trackHazeActive) trackHaze else null,
                            LocalBackdropHazeState provides if (trackHazeActive) trackHaze else null,
                        ) {
                        // ── Main Player Foreground Layer ──
                        AnimatedVisibility(
                            visible = uiVisible && !LyricsOpen.shown,
                            enter = fadeIn(animationSpec = tween(220)),
                            exit = fadeOut(animationSpec = tween(180)),
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (showCanvas) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color(0xFF0A0A0A).copy(alpha = 0.85f),
                                                        Color.Transparent,
                                                        Color.Transparent,
                                                        Color(0xFF0A0A0A).copy(alpha = 0.92f),
                                                    ),
                                                )
                                            )
                                    )
                                }

                                if (isLandscape) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .statusBarsPadding()
                                            .navigationBarsPadding()
                                            .displayCutoutPadding()
                                            .padding(horizontal = 24.dp, vertical = 6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            MjtGlassIconButton(
                                                onClick = onBackClick,
                                                visualSize = 40.dp,
                                                modifier = Modifier.size(width = 40.dp, height = 48.dp),
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.ArrowBack,
                                                    contentDescription = stringResource(Res.string.settings_back),
                                                    tint = colors.textPrimary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            Spacer(Modifier.weight(1f))
                                            tabSelector()
                                            Spacer(Modifier.weight(1f))
                                            AbRepeatButton(audioPlayerService)
                                            SpeedButton(audioPlayerService)
                                            SleepTimerButton(audioPlayerService)
                                            MjtGlassIconButton(
                                                onClick = { showOptionsMenu = true },
                                                visualSize = 40.dp,
                                                modifier = Modifier.size(width = 40.dp, height = 48.dp),
                                            ) {
                                                Icon(
                                                    Icons.Default.MoreVert,
                                                    contentDescription = stringResource(Res.string.cd_more_options),
                                                    tint = colors.textPrimary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            BoxWithConstraints(
                                                modifier = Modifier.weight(0.46f).fillMaxSize().padding(end = 16.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                mediaShowcase(minOf(maxWidth, maxHeight).coerceIn(140.dp, 300.dp))
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .weight(0.54f)
                                                    .verticalScroll(rememberScrollState()),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                if (lyricsStripEnabled && !showVideo && !lyricsResult?.synced.isNullOrEmpty()) {
                                                    LiveLyricStrip(
                                                        trackId = track.id,
                                                        lyricsResult = lyricsResult,
                                                        offsetMs = lyricOffsetMs,
                                                        positionMs = positionProvider,
                                                        accentColor = adaptiveAccent,
                                                        onClick = { LyricsOpen.shown = true },
                                                        modifier = Modifier.padding(bottom = 8.dp),
                                                    )
                                                }
                                                TrackScreenControls(
                                                    track = track,
                                                    lyricsResult = lyricsResult,
                                                    onLyricsChanged = { lyricsResult = it },
                                                    lyricsLoading = lyricsLoading,
                                                    isBuffering = isBuffering,
                                                    isPlaying = isPlaying,
                                                    bufferPercent = bufferProvider,
                                                    hasPrevious = hasPrevious,
                                                    hasNext = hasNext,
                                                    isCurrentTrack = isCurrentTrack,
                                                    positionMs = positionProvider,
                                                    totalDuration = totalDuration,
                                                    playerState = playerState,
                                                    audioPlayerService = audioPlayerService,
                                                    spotifyRepo = spotifyRepo,
                                                    onShowMappingDialog = { showMappingDialog = true },
                                                    onShowQueue = { showQueueBottomSheet = true },
                                                    onAlbumClick = onAlbumClick,
                                                    onArtistClick = onArtistClick,
                                                    coroutineScope = coroutineScope,
                                                    ytmRepo = ytmRepo,
                                                    isError = isError,
                                                    onSearch = onSearch,
                                                    coverAccent = adaptiveAccent,
                                                    onChordsExpandedChange = { chordsExpanded = it },
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    // Portrait: fits completely on ONE screen without scroll in normal state.
                                    // Scroll activates ONLY when chords are expanded, an error banner shows, or on very small screens.
                                    val needsScroll = chordsExpanded || isError || screenHeightDp < 600
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .statusBarsPadding()
                                            .navigationBarsPadding()
                                            .padding(horizontal = 20.dp, vertical = 4.dp)
                                            .then(if (needsScroll) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        // 1. Top Bar (directly in flow — zero wasted top inset gap).
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            MjtGlassIconButton(
                                                onClick = onBackClick,
                                                visualSize = 40.dp,
                                                modifier = Modifier.size(width = 40.dp, height = 48.dp),
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.ArrowBack,
                                                    contentDescription = stringResource(Res.string.settings_back),
                                                    tint = colors.textPrimary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            Spacer(Modifier.weight(1f))
                                            AbRepeatButton(audioPlayerService)
                                            SpeedButton(audioPlayerService)
                                            SleepTimerButton(audioPlayerService)
                                            MjtGlassIconButton(
                                                onClick = { showOptionsMenu = true },
                                                visualSize = 40.dp,
                                                modifier = Modifier.size(width = 40.dp, height = 48.dp),
                                            ) {
                                                Icon(
                                                    Icons.Default.MoreVert,
                                                    contentDescription = stringResource(Res.string.cd_more_options),
                                                    tint = colors.textPrimary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }

                                        // 2. Optional Image / Video / Canvas selector (hidden when audio-only).
                                        if (mediaTabs.size > 1) {
                                            Spacer(Modifier.height(12.dp))
                                            tabSelector()
                                        }

                                        // 3. Optional compact 1-line synced lyric strip (tap opens full-screen Apple Music lyrics).
                                        if (lyricsStripEnabled && !showVideo && !lyricsResult?.synced.isNullOrEmpty()) {
                                            Spacer(Modifier.height(10.dp))
                                            LiveLyricStrip(
                                                trackId = track.id,
                                                lyricsResult = lyricsResult,
                                                offsetMs = lyricOffsetMs,
                                                positionMs = positionProvider,
                                                accentColor = adaptiveAccent,
                                                onClick = { LyricsOpen.shown = true },
                                            )
                                        }

                                        // 4. Adaptive Cover Art / Centered Video showcase slot.
                                        if (needsScroll) {
                                            Spacer(Modifier.height(6.dp))
                                            mediaShowcase(minOf(screenWidthDp - 64, 240).coerceAtLeast(160).dp)
                                            Spacer(Modifier.height(6.dp))
                                        } else {
                                            BoxWithConstraints(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                mediaShowcase(minOf(maxWidth, maxHeight).coerceIn(140.dp, 320.dp))
                                            }
                                        }

                                        // 5. Controls & bottom contextual bar (always completely visible).
                                        TrackScreenControls(
                                            track = track,
                                            lyricsResult = lyricsResult,
                                            onLyricsChanged = { lyricsResult = it },
                                            lyricsLoading = lyricsLoading,
                                            isBuffering = isBuffering,
                                            isPlaying = isPlaying,
                                            bufferPercent = bufferProvider,
                                            hasPrevious = hasPrevious,
                                            hasNext = hasNext,
                                            isCurrentTrack = isCurrentTrack,
                                            positionMs = positionProvider,
                                            totalDuration = totalDuration,
                                            playerState = playerState,
                                            audioPlayerService = audioPlayerService,
                                            spotifyRepo = spotifyRepo,
                                            onShowMappingDialog = { showMappingDialog = true },
                                            onShowQueue = { showQueueBottomSheet = true },
                                            onAlbumClick = onAlbumClick,
                                            onArtistClick = onArtistClick,
                                            coroutineScope = coroutineScope,
                                            ytmRepo = ytmRepo,
                                            isError = isError,
                                            onSearch = onSearch,
                                            coverAccent = adaptiveAccent,
                                            onChordsExpandedChange = { chordsExpanded = it },
                                        )
                                        Spacer(Modifier.height(6.dp))
                                    }
                                }
                            }
                        }

                        // ── Full-screen Apple Music-style Lyrics Overlay directly over TrackDynamicBackdrop ──
                        AnimatedVisibility(
                            visible = LyricsOpen.shown,
                            enter = fadeIn(tween(240)) + slideInVertically(tween(280)) { it / 12 },
                            exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { it / 12 },
                        ) {
                            AppleMusicLyricsOverlay(
                                track = track,
                                lyricsResult = lyricsResult,
                                lyricsLoading = lyricsLoading,
                                isPlaying = isPlaying,
                                isCurrentTrack = isCurrentTrack,
                                hasPrevious = hasPrevious,
                                hasNext = hasNext,
                                positionMs = positionProvider,
                                accentColor = adaptiveAccent,
                                audioPlayerService = audioPlayerService,
                                onPlayPause = onPlayPauseAction,
                                onLyricsChanged = { lyricsResult = it },
                                onDismiss = { LyricsOpen.close() },
                            )
                        }
                        }
                    }
                }
            }
        }
    }

    if (showMappingDialog) {
        trackToShow?.let { track ->
            val alternativeChangedMsg = stringResource(Res.string.track_alternative_changed)
            YouTubeMappingDialog(
                track = track,
                audioPlayerService = audioPlayerService,
                onDismiss = { showMappingDialog = false },
                onMappingSelected = { ytId ->
                    showMappingDialog = false
                    track.id?.let { tid ->
                        audioPlayerService.chooseRecording(tid, ytId)
                        platform.toast(alternativeChangedMsg)
                        val inQueue = playerState.queue.any { it.id == tid }
                        if (isCurrentTrack) {
                            audioPlayerService.retryCurrentTrack(ytId, fallbackTrackId = tid)
                        } else if (inQueue) {
                            audioPlayerService.playSpecificTrackInQueue(tid, ytId)
                        } else {
                            audioPlayerService.loadAndPlay(track)
                            audioPlayerService.retryCurrentTrack(ytId)
                        }
                    }
                },
            )
        }
    }

    if (showQueueBottomSheet) {
        QueueBottomSheet(
            playerState = playerState,
            audioPlayerService = audioPlayerService,
            onDismiss = { showQueueBottomSheet = false },
        )
    }

    if (showOptionsMenu && trackToShow != null) {
        TrackOptionsMenuBottomSheet(
            track = trackToShow,
            canSavePictures = true,
            canvasUrl = resolvedArtwork?.spotifyCanvasUrl,
            spotifyRepo = spotifyRepo,
            onDismiss = { showOptionsMenu = false },
            onAddToQueue = {
                audioPlayerService.enqueue(trackToShow)
                showOptionsMenu = false
            },
            onGoToQueue = {
                showOptionsMenu = false
                showQueueBottomSheet = true
            },
            onGoToAlbum = { id, name, images ->
                showOptionsMenu = false
                onAlbumClick(id, name, images)
            },
            onGoToArtist = { id ->
                showOptionsMenu = false
                onArtistClick(id)
            },
            onGoToRadio = onGoToRadio?.let { cb ->
                {
                    showOptionsMenu = false
                    cb(trackToShow.id ?: "", trackToShow.name)
                }
            },
        )
    }
}

/**
 * SimpMusic-inspired dynamic cover-color backdrop using pure Kotlin radial mesh blobs.
 * Gently drifts while playing, deepens when synced lyrics are open, respects OLED black
 * and applies a contrast scrim guaranteeing WCAG >= 4.5:1 legibility in light and dark modes.
 */
@Composable
private fun TrackDynamicBackdrop(
    primaryBlob: Color,
    secondaryBlob: Color,
    tertiaryBlob: Color,
    isPlaying: Boolean,
    lyricsActive: Boolean,
    isDark: Boolean,
    isOledBlack: Boolean,
    themeMode: ThemeMode,
    modifier: Modifier = Modifier,
) {
    val colors = LocalDesignTokens.current.colors

    val transition = rememberInfiniteTransition(label = "track_dynamic_backdrop")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (lyricsActive) 11_000 else 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "backdrop_drift",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5_200, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "backdrop_pulse",
    )
    val effectiveDrift = if (isPlaying) drift else 0.4f
    val effectivePulse = if (isPlaying) pulse else 1.0f

    val intensity = when {
        isOledBlack -> if (lyricsActive) 0.28f else 0.18f
        themeMode == ThemeMode.LIQUID_GLASS -> if (isDark) (if (lyricsActive) 0.56f else 0.44f) else (if (lyricsActive) 0.28f else 0.22f)
        themeMode == ThemeMode.MATERIAL_GLASS -> if (isDark) (if (lyricsActive) 0.42f else 0.32f) else (if (lyricsActive) 0.22f else 0.16f)
        else -> if (isDark) (if (lyricsActive) 0.32f else 0.22f) else (if (lyricsActive) 0.18f else 0.12f)
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val baseRadius = maxOf(w, h) * 0.65f * effectivePulse

        val c1 = Offset(
            x = w * (0.28f + 0.18f * cos(effectiveDrift)),
            y = h * (0.24f + 0.12f * sin(effectiveDrift)),
        )
        val c2 = Offset(
            x = w * (0.76f + 0.16f * sin(effectiveDrift * 0.85f + 1.1f)),
            y = h * (0.44f + 0.14f * cos(effectiveDrift * 0.9f)),
        )
        val c3 = Offset(
            x = w * (0.48f + 0.20f * cos(effectiveDrift * 0.7f + 2.4f)),
            y = h * (0.76f + 0.10f * sin(effectiveDrift * 0.8f + 0.8f)),
        )

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(primaryBlob.copy(alpha = intensity), Color.Transparent),
                center = c1,
                radius = baseRadius,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(secondaryBlob.copy(alpha = intensity * 0.78f), Color.Transparent),
                center = c2,
                radius = baseRadius * 0.88f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(tertiaryBlob.copy(alpha = intensity * 0.62f), Color.Transparent),
                center = c3,
                radius = baseRadius * 0.82f,
            ),
        )

        // Contrast scrim ensuring crisp WCAG >= 4.5:1 foreground legibility across light & dark.
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    colors.background.copy(alpha = if (isDark) (if (lyricsActive) 0.34f else 0.24f) else 0.42f),
                    colors.background.copy(alpha = if (isDark) (if (lyricsActive) 0.56f else 0.46f) else 0.62f),
                    colors.background.copy(alpha = if (isOledBlack) 0.96f else if (isDark) 0.88f else 0.90f),
                ),
            ),
        )
    }
}
