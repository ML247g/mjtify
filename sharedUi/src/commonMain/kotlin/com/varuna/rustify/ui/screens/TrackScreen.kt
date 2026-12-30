package com.varuna.rustify.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.varuna.rustify.ui.colourOf
import com.varuna.rustify.ui.components.TrackOptionsMenuBottomSheet
import com.varuna.rustify.ui.resources.*
import com.varuna.rustify.ui.theme.design.ContrastUtils
import com.varuna.rustify.ui.theme.design.LocalDesignTokens
import com.varuna.rustify.ui.theme.design.MjtSurface
import com.varuna.rustify.ui.theme.design.SurfaceTier
import com.varuna.rustify.ui.theme.design.ThemeMode
import com.varuna.rustify.ui.theme.design.mjtSurface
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
    var extractedCoverColor by remember(imgUrl) { mutableStateOf<Color?>(null) }
    LaunchedEffect(imgUrl) {
        extractedCoverColor = try {
            imgUrl?.let { colourOf(it, platformContext) }?.let { Color(0xFF000000 or it.toLong()) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
    val rawAdaptiveAccent by animateColorAsState(
        targetValue = extractedCoverColor ?: colors.primary,
        animationSpec = tween(420),
        label = "track_adaptive_accent",
    )
    val adaptiveAccent = remember(rawAdaptiveAccent, colors.background) {
        ContrastUtils.ensureContrast(rawAdaptiveAccent, colors.background)
    }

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
    val prefs = platform.prefs("RustifyPrefs")
    val maxQuality = remember { prefs.getBoolean("high_quality_video", true) }
    var videoLookup by remember(trackId) { mutableIntStateOf(0) }

    LaunchedEffect(mediaTab, trackId, maxQuality) {
        if (mediaTab == 2 && videoUrl == null && !TrackRef.isLocal(trackId) && !TrackRef.isStream(trackId)) {
            videoLookup = 1
            val ytId = TrackRef.youtubeVideoIdOf(trackId)
                ?: runCatching {
                    kotlinx.coroutines.withContext(Dispatchers.IO) {
                        Regex("[A-Za-z0-9_-]{11}")
                            .find(NativeEngine.resolveYouTubeId(trackId, ""))?.value
                    }
                }.getOrNull()
            if (!ytId.isNullOrBlank()) {
                videoUrl = runCatching { services.resolveVideo(ytId, maxQuality) }.getOrNull()
            }
            videoLookup = if (videoUrl == null) 2 else 0
        }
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
                    val isVideoOrCanvas = showCanvas || showVideo
                    val displayImgUrl = imgUrl ?: resolvedArtwork?.alternativeImageUrl
                    val inlineAnimated = resolvedArtwork?.takeIf {
                        mediaTab == 0 &&
                            !LyricsOpen.full &&
                            !inlinePlaybackFailed &&
                            services.can(com.varuna.rustify.ui.AppServices.Feature.VIDEO) &&
                            shouldAutoPlayAnimatedArtwork(artworkConfig, it)
                    }
                    var uiVisible by remember { mutableStateOf(true) }
                    com.varuna.rustify.ui.FrameLike(displayImgUrl, isVideoOrCanvas)

                    Box(modifier = Modifier.fillMaxSize()) {
                        // ── Background layer (NEVER apply Haze/blur over SurfaceView video/canvas) ──
                        if (showVideo) {
                            services.PlayerVideo(videoUrl!!)
                        } else if (showCanvas) {
                            val canvasFitWidth = remember {
                                platform.prefs("rustify_settings").getBoolean("canvas_fit_width", true)
                            }
                            services.CanvasVideo(url = canvasUrl!!, fitWidth = canvasFitWidth)
                        } else {
                            // Adaptive cover-tinted backdrop tailored to each of the 3 visual systems.
                            val bgBase = colors.background
                            val topTintAlpha = when (tokens.mode) {
                                ThemeMode.LIQUID_GLASS -> if (colors.isDark) 0.42f else 0.24f
                                ThemeMode.MATERIAL_GLASS -> if (colors.isDark) 0.30f else 0.18f
                                ThemeMode.MATERIAL_YOU -> if (colors.isDark) 0.22f else 0.14f
                            }
                            Box(Modifier.fillMaxSize().background(bgBase))
                            if (!imgUrl.isNullOrEmpty() && tokens.mode != ThemeMode.MATERIAL_YOU) {
                                com.varuna.rustify.ui.SoftCover(
                                    imgUrl,
                                    alpha = when (tokens.mode) {
                                        ThemeMode.LIQUID_GLASS -> if (colors.isDark) 0.56f else 0.22f
                                        ThemeMode.MATERIAL_GLASS -> if (colors.isDark) 0.32f else 0.14f
                                        ThemeMode.MATERIAL_YOU -> 0f
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                rawAdaptiveAccent.copy(alpha = topTintAlpha),
                                                bgBase.copy(alpha = if (tokens.mode == ThemeMode.LIQUID_GLASS) 0.55f else 0.72f),
                                                bgBase.copy(alpha = 0.96f),
                                            ),
                                        )
                                    )
                            )
                        }

                        if (mediaTab == 2 && videoUrl == null && videoLookup != 0) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                if (videoLookup == 1) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        color = adaptiveAccent,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Text(
                                        text = stringResource(Res.string.track_video_unavailable),
                                        color = colors.textSecondary,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }

                        if (isVideoOrCanvas && !uiVisible) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(
                                        indication = null,
                                        interactionSource = remember { MutableInteractionSource() },
                                    ) { uiVisible = true }
                            )
                        }

                        // ── Foreground UI Layer ──
                        AnimatedVisibility(
                            visible = uiVisible,
                            enter = fadeIn(animationSpec = tween(240)),
                            exit = fadeOut(animationSpec = tween(220)),
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (isVideoOrCanvas) {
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
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .statusBarsPadding()
                                            .navigationBarsPadding()
                                            .displayCutoutPadding()
                                            .padding(top = 56.dp, start = 24.dp, end = 24.dp, bottom = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (!isVideoOrCanvas) {
                                            TrackCoverSimple(
                                                imgUrl = displayImgUrl,
                                                contentDescription = track.name,
                                                size = coverSize,
                                                playing = isPlaying || isBuffering,
                                                accentColor = rawAdaptiveAccent,
                                                animatedUrl = inlineAnimated?.videoUrl,
                                                animatedIsHls = inlineAnimated?.mediaType == ArtworkMediaType.HLS,
                                                onAnimatedError = { inlinePlaybackFailed = true },
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(coverSize)
                                                    .clickable(
                                                        indication = null,
                                                        interactionSource = remember { MutableInteractionSource() },
                                                    ) { uiVisible = false }
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(24.dp))
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .verticalScroll(rememberScrollState()),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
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
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .statusBarsPadding()
                                            .navigationBarsPadding()
                                            .padding(top = 108.dp, start = 20.dp, end = 20.dp, bottom = 20.dp)
                                            .verticalScroll(rememberScrollState()),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        if (!isVideoOrCanvas) {
                                            TrackCoverSimple(
                                                imgUrl = displayImgUrl,
                                                contentDescription = track.name,
                                                size = coverSize,
                                                playing = isPlaying || isBuffering,
                                                accentColor = rawAdaptiveAccent,
                                                animatedUrl = inlineAnimated?.videoUrl,
                                                animatedIsHls = inlineAnimated?.mediaType == ArtworkMediaType.HLS,
                                                onAnimatedError = { inlinePlaybackFailed = true },
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(coverSize)
                                                    .clickable(
                                                        indication = null,
                                                        interactionSource = remember { MutableInteractionSource() },
                                                    ) { uiVisible = false }
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(22.dp))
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
                                        )
                                    }
                                }

                                // ── Top Bar (all actions >= 48.dp) ──
                                val mediaTabs = buildList {
                                    add(0 to stringResource(Res.string.track_tab_image))
                                    val video = services.can(com.varuna.rustify.ui.AppServices.Feature.VIDEO)
                                    if (video && !canvasUrl.isNullOrEmpty()) add(1 to stringResource(Res.string.track_tab_canvas))
                                    if (video && !TrackRef.isLocal(trackId) && !TrackRef.isStream(trackId)) add(2 to stringResource(Res.string.track_tab_video))
                                }
                                val tabSelector: @Composable () -> Unit = {
                                    if (mediaTabs.size > 1) {
                                        MjtSurface(
                                            shape = CircleShape,
                                            tier = SurfaceTier.CHIP,
                                            tint = adaptiveAccent,
                                            modifier = Modifier.padding(top = if (isLandscape) 0.dp else 4.dp),
                                        ) {
                                            Row(modifier = Modifier.padding(3.dp)) {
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
                                                            .padding(horizontal = 14.dp, vertical = 7.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(top = if (isLandscape) 6.dp else 8.dp, start = 10.dp, end = 10.dp)
                                        .align(Alignment.TopCenter),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        IconButton(
                                            onClick = onBackClick,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .mjtSurface(shape = CircleShape, tier = SurfaceTier.CHIP, tokens = tokens),
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = stringResource(Res.string.settings_back),
                                                tint = colors.textPrimary,
                                            )
                                        }
                                        if (isLandscape) {
                                            Spacer(Modifier.weight(1f))
                                            tabSelector()
                                            Spacer(Modifier.weight(1f))
                                        } else {
                                            Spacer(Modifier.weight(1f))
                                        }
                                        AbRepeatButton(audioPlayerService)
                                        SpeedButton(audioPlayerService)
                                        SleepTimerButton(audioPlayerService)
                                        IconButton(
                                            onClick = { showOptionsMenu = true },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .mjtSurface(shape = CircleShape, tier = SurfaceTier.CHIP, tokens = tokens),
                                        ) {
                                            Icon(
                                                Icons.Default.MoreVert,
                                                contentDescription = stringResource(Res.string.cd_more_options),
                                                tint = colors.textPrimary,
                                            )
                                        }
                                    }
                                    if (!isLandscape) tabSelector()
                                }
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
