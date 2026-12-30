package com.varuna.rustify.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.Subject
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.varuna.rustify.bridge.FullTrack
import com.varuna.rustify.bridge.LyricsResult
import com.varuna.rustify.bridge.SpotifyImage
import com.varuna.rustify.bridge.SpotifyRepository
import com.varuna.rustify.bridge.TrackRef
import com.varuna.rustify.player.AudioPlayerState
import com.varuna.rustify.player.PlayerController
import com.varuna.rustify.player.rememberSongInsight
import com.varuna.rustify.ui.LocalAppServices
import com.varuna.rustify.ui.components.SpotifyLikeButton
import com.varuna.rustify.ui.playPauseLabel
import com.varuna.rustify.ui.resources.*
import com.varuna.rustify.ui.theme.design.ContrastUtils
import com.varuna.rustify.ui.theme.design.LocalDesignTokens
import com.varuna.rustify.ui.theme.design.MjtSurface
import com.varuna.rustify.ui.theme.design.SurfaceTier
import com.varuna.rustify.ui.theme.design.ThemeMode
import com.varuna.rustify.ui.theme.design.mjtSurface
import com.varuna.rustify.util.bouncingMarquee
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.stringResource

/**
 * Whether the lyrics are open, and over the whole screen. Persists across tracks while the player
 * stays open.
 */
object LyricsOpen {
    var shown by mutableStateOf(false)
    var full by mutableStateOf(false)

    fun close() {
        shown = false
        full = false
    }
}

@Composable
fun TrackScreenControls(
    track: FullTrack,
    lyricsResult: LyricsResult?,
    lyricsLoading: Boolean,
    isBuffering: Boolean,
    isPlaying: Boolean,
    bufferPercent: () -> Int,
    hasPrevious: Boolean,
    hasNext: Boolean,
    isCurrentTrack: Boolean,
    positionMs: () -> Long,
    totalDuration: Long,
    playerState: AudioPlayerState,
    audioPlayerService: PlayerController,
    spotifyRepo: SpotifyRepository,
    onShowMappingDialog: () -> Unit,
    onShowQueue: () -> Unit,
    onAlbumClick: (String, String, List<SpotifyImage>) -> Unit,
    onArtistClick: (String) -> Unit,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    ytmRepo: com.varuna.rustify.bridge.YtMusicRepository? = null,
    onLyricsChanged: (LyricsResult?) -> Unit = {},
    isError: Boolean = isCurrentTrack && playerState.isError,
    onSearch: (String) -> Unit = {},
    coverAccent: Color = LocalDesignTokens.current.colors.primary,
) {
    val tokens = LocalDesignTokens.current
    val colors = tokens.colors
    val effectiveAccent = remember(coverAccent, colors.background) {
        ContrastUtils.ensureContrast(coverAccent, colors.background)
    }

    val onPlayPause = {
        val id = track.id
        when {
            isCurrentTrack -> audioPlayerService.togglePlayPause()
            id != null && playerState.queue.any { it.id == id } -> audioPlayerService.playSpecificTrackInQueue(id)
            else -> audioPlayerService.loadAndPlay(track)
        }
    }
    val showLyrics = LyricsOpen.shown

    Column(modifier = Modifier.fillMaxWidth()) {
        if (isBuffering) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .height(2.dp)
                    .clip(CircleShape),
                color = effectiveAccent,
                trackColor = Color.Transparent,
            )
        } else {
            Spacer(modifier = Modifier.height(12.dp))
        }

        // ── Title, Artist, Album & Like ──
        val isYtm = TrackRef.isYtm(track.id)
        val onAir = if (isCurrentTrack && TrackRef.isRadio(track.id)) com.varuna.rustify.bridge.Feeds.onAir else ""
        val artistLeads = !isYtm && !TrackRef.isStream(track.id) && track.artists.isNotEmpty()

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = track.name,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth().bouncingMarquee(),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            when {
                                onAir.isNotEmpty() -> Modifier.clickable(
                                    onClickLabel = stringResource(Res.string.feed_on_air),
                                    onClick = { onSearch(onAir) },
                                )
                                artistLeads -> Modifier.clickable(
                                    role = Role.Button,
                                    onClick = { onArtistClick(track.artists.first().id) },
                                )
                                else -> Modifier
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = onAir.ifEmpty { track.artists.joinToString(", ") { it.name } },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = if (artistLeads || onAir.isNotEmpty()) effectiveAccent else colors.textSecondary,
                        maxLines = 1,
                        modifier = Modifier.weight(1f, fill = false).bouncingMarquee(),
                    )
                    if (artistLeads || onAir.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = effectiveAccent.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (isYtm) {
                val vid = TrackRef.youtubeVideoIdOf(track.id) ?: ""
                val platform = com.varuna.rustify.ui.LocalAppPlatform.current
                val effectiveYtmRepo = ytmRepo ?: remember(platform) {
                    com.varuna.rustify.bridge.YtMusicRepository(platform.filesDir)
                }
                var ytmFav by remember(vid) { mutableStateOf(effectiveYtmRepo.isFavorite(vid)) }
                SpotifyLikeButton(
                    isLiked = ytmFav,
                    touchSize = 48.dp,
                    onClick = {
                        effectiveYtmRepo.toggleFavorite(
                            com.varuna.rustify.bridge.YtmTrack(
                                videoId = vid,
                                title = track.name,
                                artists = track.artists.map { com.varuna.rustify.bridge.YtmArtistRef(it.id, it.name) },
                                albumId = null,
                                durationSec = track.durationMs / 1000,
                                thumbnailUrl = track.album?.images?.firstOrNull()?.url ?: "",
                            )
                        )
                        ytmFav = !ytmFav
                    },
                )
            } else {
                val hearts = com.varuna.rustify.ui.components.rememberHearts()
                if (hearts.canSave(track)) {
                    SpotifyLikeButton(
                        isLiked = hearts.isSaved(track),
                        touchSize = 48.dp,
                        onClick = { hearts.toggle(track) },
                    )
                }
            }
        }

        // Album access pill (skip for YTM synthetic albums)
        val album = track.album
        if (!isYtm && album != null && album.name.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .mjtSurface(shape = CircleShape, tier = SurfaceTier.CHIP, tint = effectiveAccent, tokens = tokens)
                    .clickable(role = Role.Button) {
                        onAlbumClick(album.id, album.name, album.images)
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Album,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = album.name,
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ── Chapters + Seek bar (reads positionMs lambda internally) ──
        ChapterBar(track, audioPlayerService, positionMs) { if (isCurrentTrack) audioPlayerService.seekTo(it) }
        TrackSeekBar(
            positionMs = positionMs,
            durationMs = totalDuration,
            insight = rememberSongInsight(track.id),
            accentColor = effectiveAccent,
            onVisualizer = { Overlays.visualizer = true },
            onGoesWith = { Overlays.goesWith = track },
            onPractise = { Overlays.practise = true },
        ) {
            if (isCurrentTrack) audioPlayerService.seekTo(it)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── Primary Transport Controls (5 balanced buttons, every touch target >= 48.dp) ──
        val playSize = if (com.varuna.rustify.ui.windowWidthDp() < 360) 64.dp else 72.dp
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .fillMaxWidth()
                .mjtSurface(
                    shape = tokens.shapes.dock,
                    tier = SurfaceTier.DOCK,
                    tint = effectiveAccent,
                    tokens = tokens,
                )
                .padding(horizontal = 8.dp, vertical = 12.dp),
        ) {
            // 1. Independent Shuffle toggle
            ModeToggleButton(
                active = playerState.isShuffle,
                accentColor = effectiveAccent,
                contentDescription = stringResource(Res.string.notif_mode_shuffle),
                onClick = { audioPlayerService.toggleShuffle() },
            ) { tint ->
                Icon(Icons.Default.Shuffle, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
            }

            // 2. Previous
            IconButton(
                onClick = { audioPlayerService.skipToPrevious() },
                enabled = hasPrevious,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = stringResource(Res.string.widget_previous),
                    tint = if (hasPrevious) colors.textPrimary else colors.textMuted.copy(alpha = 0.45f),
                    modifier = Modifier.size(34.dp),
                )
            }

            // 3. Play / Pause Hero Button
            PlayPauseHeroButton(
                size = playSize,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                bufferPercent = bufferPercent,
                accentColor = effectiveAccent,
                onClick = onPlayPause,
            )

            // 4. Next
            IconButton(
                onClick = { audioPlayerService.skipToNext() },
                enabled = hasNext,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = stringResource(Res.string.widget_next),
                    tint = if (hasNext) colors.textPrimary else colors.textMuted.copy(alpha = 0.45f),
                    modifier = Modifier.size(34.dp),
                )
            }

            // 5. Independent Repeat-one toggle
            ModeToggleButton(
                active = playerState.isRepeat,
                accentColor = effectiveAccent,
                contentDescription = stringResource(Res.string.notif_mode_repeat),
                onClick = { audioPlayerService.toggleRepeat() },
            ) { tint ->
                Icon(
                    imageVector = if (playerState.isRepeat) Icons.Default.RepeatOne else Icons.Default.Repeat,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        // ── Accessible Volume Slider (hidden on platforms that do not expose volume) ──
        TrackVolumeBar(accentColor = effectiveAccent)

        // ── Contextual Action Row (source mapping, DJ mood, Queue, Lyrics — all >= 48.dp) ──
        Spacer(modifier = Modifier.height(10.dp))
        val isLocal = TrackRef.isLocal(track.id) || TrackRef.isStream(track.id)
        val djServices = LocalAppServices.current
        val djActive = djServices.djActive()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .mjtSurface(shape = CircleShape, tier = SurfaceTier.CHIP, tint = effectiveAccent, tokens = tokens)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isLocal) {
                IconButton(onClick = onShowMappingDialog, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CallSplit,
                        contentDescription = stringResource(Res.string.track_menu_view_youtube),
                        tint = if (isCurrentTrack && playerState.isLocalSource) effectiveAccent else colors.textSecondary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            if (djActive) {
                IconButton(onClick = { djServices.djNext() }, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Default.Radio,
                        contentDescription = stringResource(Res.string.home_dj),
                        tint = effectiveAccent,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            IconButton(onClick = onShowQueue, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                    contentDescription = stringResource(Res.string.cd_view_queue),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(26.dp),
                )
            }
            IconButton(onClick = { LyricsOpen.shown = !showLyrics }, modifier = Modifier.size(48.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Subject,
                        contentDescription = stringResource(Res.string.cd_lyrics),
                        tint = if (showLyrics) effectiveAccent else colors.textSecondary,
                        modifier = Modifier.size(24.dp),
                    )
                    if (showLyrics) {
                        Spacer(Modifier.height(2.dp))
                        Box(Modifier.size(4.dp).clip(CircleShape).background(effectiveAccent))
                    }
                }
            }
        }

        // ── Error banner below controls ──
        if (isError) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(tokens.shapes.md)
                    .background(colors.error)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = playerState.errorMessage.ifBlank { stringResource(Res.string.track_menu_url_not_found) },
                    color = colors.onError,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    onClick = {
                        val showId = track.id
                        val inQueue = playerState.queue.any { it.id == showId }
                        if (inQueue && showId != null) {
                            audioPlayerService.playSpecificTrackInQueue(showId)
                        } else {
                            audioPlayerService.retryCurrentTrack(fallbackTrackId = track.id)
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(Res.string.general_retry), color = colors.onError, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }

        // ── Isolated Lyrics Panel (reads positionMs only while open) ──
        if (showLyrics) {
            LyricsPanelHost(
                track = track,
                lyricsResult = lyricsResult,
                lyricsLoading = lyricsLoading,
                isPlaying = isPlaying,
                isCurrentTrack = isCurrentTrack,
                positionMs = positionMs,
                accentColor = effectiveAccent,
                audioPlayerService = audioPlayerService,
                onPlayPause = onPlayPause,
                onLyricsChanged = onLyricsChanged,
            )
        }
    }
}

@Composable
private fun ModeToggleButton(
    active: Boolean,
    accentColor: Color,
    contentDescription: String,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
) {
    val colors = LocalDesignTokens.current.colors
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            icon(if (active) accentColor else colors.textSecondary)
            Spacer(Modifier.height(3.dp))
            Box(
                Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(if (active) accentColor else Color.Transparent),
            )
        }
    }
}

/**
 * Rebuilt protagonist Play/Pause button adapting to all three visual systems with tactile press
 * spring feedback, animated icon morph and isolated buffering progress arc.
 */
@Composable
private fun PlayPauseHeroButton(
    size: Dp,
    isPlaying: Boolean,
    isBuffering: Boolean,
    bufferPercent: () -> Int,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val tokens = LocalDesignTokens.current
    val colors = tokens.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "hero_play_scale",
    )

    val onAccent = remember(accentColor) { ContrastUtils.bestOnColor(accentColor) }
    val shape = when (tokens.mode) {
        ThemeMode.MATERIAL_YOU -> RoundedCornerShape(percent = 36)
        ThemeMode.LIQUID_GLASS -> CircleShape
        ThemeMode.MATERIAL_GLASS -> RoundedCornerShape(percent = 42)
    }
    val containerColor = when {
        isBuffering -> accentColor.copy(alpha = 0.42f)
        tokens.mode == ThemeMode.LIQUID_GLASS -> accentColor.copy(alpha = 0.92f)
        else -> accentColor
    }
    val border = when (tokens.mode) {
        ThemeMode.MATERIAL_YOU -> null
        ThemeMode.LIQUID_GLASS -> BorderStroke(1.5.dp, Color.White.copy(alpha = if (colors.isDark) 0.55f else 0.85f))
        ThemeMode.MATERIAL_GLASS -> BorderStroke(1.dp, Color.White.copy(alpha = if (colors.isDark) 0.28f else 0.65f))
    }

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .size(size)
                .shadow(
                    elevation = if (tokens.mode == ThemeMode.LIQUID_GLASS) 12.dp else 6.dp,
                    shape = shape,
                    ambientColor = accentColor.copy(alpha = 0.45f),
                    spotColor = accentColor.copy(alpha = 0.50f),
                )
                .clip(shape)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
            shape = shape,
            color = containerColor,
            border = border,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                if (isBuffering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(30.dp),
                        color = onAccent,
                        strokeWidth = 3.dp,
                    )
                } else {
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = {
                            (scaleIn(tween(170), initialScale = 0.72f) + fadeIn(tween(130))) togetherWith
                                (scaleOut(tween(120), targetScale = 0.72f) + fadeOut(tween(90)))
                        },
                        label = "hero_play_icon",
                    ) { playing ->
                        Icon(
                            imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = playPauseLabel(playing),
                            tint = onAccent,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
            }
        }

        if (isBuffering) {
            val pct = bufferPercent()
            if (pct in 1..99) {
                Canvas(modifier = Modifier.size(size + 8.dp)) {
                    val strokeWidth = 3.5.dp.toPx()
                    drawArc(
                        color = colors.textPrimary.copy(alpha = 0.88f),
                        startAngle = -90f,
                        sweepAngle = (pct / 100f) * 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
            }
        }
    }
}

/** Accessible volume row backed by [com.varuna.rustify.ui.AppServices.volumeLevel]; omitted if unsupported. */
@Composable
private fun TrackVolumeBar(accentColor: Color) {
    val services = LocalAppServices.current
    val initial = remember(services) { services.volumeLevel() } ?: return
    val colors = LocalDesignTokens.current.colors
    val flow = remember(services) { services.volumeFlow() }
    val observed by (flow?.collectAsState(initial = initial) ?: remember { mutableFloatStateOf(initial) })
    var localVolume by remember { mutableFloatStateOf(observed) }
    var dragging by remember { mutableStateOf(false) }
    var lastNonZero by remember { mutableFloatStateOf(if (observed > 0.05f) observed else 0.5f) }

    LaunchedEffect(observed, dragging) {
        if (!dragging) {
            localVolume = observed
            if (observed > 0.05f) lastNonZero = observed
        }
    }

    val shown = if (dragging) localVolume else observed
    val volumeIcon = when {
        shown <= 0.01f -> Icons.AutoMirrored.Filled.VolumeOff
        shown < 0.35f -> Icons.AutoMirrored.Filled.VolumeMute
        shown < 0.7f -> Icons.AutoMirrored.Filled.VolumeDown
        else -> Icons.AutoMirrored.Filled.VolumeUp
    }

    Spacer(modifier = Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = {
                val target = if (shown > 0.01f) {
                    lastNonZero = shown
                    0f
                } else {
                    lastNonZero.coerceIn(0.1f, 1f)
                }
                localVolume = target
                services.setVolumeLevel(target)
            },
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = volumeIcon,
                contentDescription = stringResource(Res.string.player_volume_mute),
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
        Slider(
            value = shown,
            onValueChange = {
                dragging = true
                localVolume = it
                services.setVolumeLevel(it)
            },
            onValueChangeFinished = { dragging = false },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = colors.textPrimary,
                activeTrackColor = accentColor,
                inactiveTrackColor = colors.textPrimary.copy(alpha = if (colors.isDark) 0.18f else 0.15f),
            ),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        )
        IconButton(
            onClick = {
                val target = (shown + 0.1f).coerceAtMost(1f)
                localVolume = target
                services.setVolumeLevel(target)
            },
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = stringResource(Res.string.player_volume_up),
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun LyricsPanelHost(
    track: FullTrack,
    lyricsResult: LyricsResult?,
    lyricsLoading: Boolean,
    isPlaying: Boolean,
    isCurrentTrack: Boolean,
    positionMs: () -> Long,
    accentColor: Color,
    audioPlayerService: PlayerController,
    onPlayPause: () -> Unit,
    onLyricsChanged: (LyricsResult?) -> Unit,
) {
    val lyricsListState = rememberLazyListState()
    val lyricsDir = com.varuna.rustify.ui.LocalAppPlatform.current.filesDir
    val lyricsOffsetVersion by com.varuna.rustify.bridge.LyricsOffsetStore.version.collectAsState()
    val lyricOffsetMs = remember(track.id, lyricsOffsetVersion) {
        com.varuna.rustify.bridge.LyricsOffsetStore.get(lyricsDir, track.id ?: "")
    }
    val sung = rememberSungLyrics(track.id, lyricsResult)
    val synced = sung?.synced.orEmpty()
    val currentLyricIdx by remember(synced, lyricOffsetMs) {
        derivedStateOf {
            if (synced.isEmpty()) -1
            else synced.indexOfLast { it.timeMs <= positionMs() + lyricOffsetMs }.coerceAtLeast(0)
        }
    }

    var browsingLyrics by remember(track.id) { mutableStateOf(false) }
    LaunchedEffect(lyricsListState) {
        lyricsListState.interactionSource.interactions.collectLatest { interaction ->
            when (interaction) {
                is androidx.compose.foundation.interaction.DragInteraction.Start -> browsingLyrics = true
                is androidx.compose.foundation.interaction.DragInteraction.Stop,
                is androidx.compose.foundation.interaction.DragInteraction.Cancel -> {
                    kotlinx.coroutines.delay(LYRICS_RESUME_MS)
                    browsingLyrics = false
                }
            }
        }
    }

    LaunchedEffect(currentLyricIdx, browsingLyrics) {
        if (browsingLyrics || currentLyricIdx < 0) return@LaunchedEffect
        try {
            lyricsListState.animateScrollToItem(currentLyricIdx)
        } catch (_: Exception) {}
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(14.dp))
        if (browsingLyrics && currentLyricIdx >= 0) {
            TextButton(
                onClick = { browsingLyrics = false },
                modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp),
            ) {
                Text(stringResource(Res.string.lyrics_follow_resume), color = accentColor, fontSize = 13.sp)
            }
        }
        var timing by remember(track.id) { mutableStateOf(false) }
        if (isCurrentTrack) KaraokeBar(Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) { LyricsOpen.full = true }

        @Composable
        fun Lyrics(large: Boolean) = LyricsView(
            lyricsResult = sung,
            isLoading = lyricsLoading,
            positionMs = positionMs,
            offsetMs = lyricOffsetMs,
            listState = lyricsListState,
            accentColor = accentColor,
            trackKey = track.id?.let { "$it|${lyricsResult?.providerId}" },
            track = track,
            playing = isPlaying && isCurrentTrack,
            onSeek = if (isCurrentTrack) { at -> browsingLyrics = false; audioPlayerService.seekTo(at) } else null,
            large = large,
            onExpand = if (large) null else { { LyricsOpen.full = true } },
            onEdit = if (large || !isCurrentTrack || track.id == null || TrackRef.isStream(track.id)) null else { { timing = true } },
        )

        if (timing) LyricsTimer(track, lyricsResult, audioPlayerService, onChanged = onLyricsChanged) { timing = false }
        if (LyricsOpen.full) {
            LyricsFullScreen(track, synced, isPlaying && isCurrentTrack, onPlayPause, onDismiss = { LyricsOpen.full = false }) {
                Lyrics(large = true)
            }
        } else {
            LyricsProviderSwitcher(track = track, current = lyricsResult, onChange = onLyricsChanged) {
                Lyrics(large = false)
            }
        }
    }
}

/**
 * Protagonist cover art with theme-matched geometry, ambient accent shadow and smooth pause scale.
 *
 * When [animatedUrl] is supplied, the static cover image stays mounted underneath as a stable
 * placeholder (zero layout jump), and the muted animated video crossfades in once its first frame
 * is rendered. No blur or Haze layer is ever placed over the video surface.
 */
@Composable
fun TrackCoverSimple(
    imgUrl: String?,
    contentDescription: String,
    size: Dp,
    playing: Boolean = true,
    accentColor: Color = LocalDesignTokens.current.colors.primary,
    animatedUrl: String? = null,
    animatedIsHls: Boolean = false,
    onAnimatedError: () -> Unit = {},
) {
    val tokens = LocalDesignTokens.current
    val colors = tokens.colors
    val services = LocalAppServices.current
    val scale = animateFloatAsState(
        targetValue = if (playing) 1f else 0.90f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "cover_scale",
    )
    var videoReady by remember(animatedUrl) { mutableStateOf(false) }
    val videoAlpha by animateFloatAsState(
        targetValue = if (videoReady && !animatedUrl.isNullOrBlank()) 1f else 0f,
        animationSpec = tween(380),
        label = "cover_video_alpha",
    )
    val shape = when (tokens.mode) {
        ThemeMode.LIQUID_GLASS -> ContinuousRoundedCornerShape(24.dp)
        ThemeMode.MATERIAL_YOU -> RoundedCornerShape(24.dp)
        ThemeMode.MATERIAL_GLASS -> RoundedCornerShape(18.dp)
    }

    Surface(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .shadow(
                elevation = if (playing) 22.dp else 8.dp,
                shape = shape,
                ambientColor = accentColor.copy(alpha = 0.45f),
                spotColor = accentColor.copy(alpha = 0.55f),
            )
            .clip(shape)
            .border(1.dp, colors.cardBorder, shape),
        shape = shape,
        color = colors.containerHigh,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!imgUrl.isNullOrEmpty()) {
                AsyncImage(
                    model = imgUrl,
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.padding(size * 0.3f),
                    )
                }
            }
            if (!animatedUrl.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = videoAlpha },
                ) {
                    services.AnimatedCoverVideo(
                        url = animatedUrl,
                        isHls = animatedIsHls,
                        playing = playing,
                        onFirstFrame = { videoReady = true },
                        onError = {
                            videoReady = false
                            onAnimatedError()
                        },
                    )
                }
            }
        }
    }
}

/** How long synced lyrics stay where the user left them before following the song again. */
private const val LYRICS_RESUME_MS = 4_000L
