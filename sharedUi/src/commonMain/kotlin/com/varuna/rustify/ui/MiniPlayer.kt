package com.varuna.rustify.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.varuna.rustify.bridge.FullTrack
import com.varuna.rustify.bridge.TrackFavorites
import com.varuna.rustify.bridge.effectiveCoverUrl
import com.varuna.rustify.ui.components.SpotifyLikeButton
import com.varuna.rustify.ui.resources.*
import com.varuna.rustify.ui.theme.design.LocalDesignTokens
import com.varuna.rustify.ui.theme.design.MjtDock
import com.varuna.rustify.ui.theme.design.ThemeMode
import com.varuna.rustify.util.bouncingMarquee
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Dedicated compact mini-player aligned to mjtify's three visual systems (`Material You`,
 * `Liquid Glass`, `Material Glass`). Every interactive control meets the `48.dp` minimum touch
 * target while [MiniSeekBar] reads the live clock strictly in the draw phase.
 */
@Composable
fun MiniPlayer(
    track: FullTrack,
    isPlaying: Boolean,
    isBuffering: Boolean,
    /** Asked while drawing, so that the bar moving lays nothing out again. */
    positionMs: () -> Long,
    durationMs: Long,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalDesignTokens.current
    val themeColors = tokens.colors
    val accent = themeColors.primary
    val imgUrl = track.effectiveCoverUrl()
    val seek = remember(track.id) { MiniSeek() }

    val artShape = when (tokens.mode) {
        ThemeMode.LIQUID_GLASS -> ContinuousRoundedCornerShape(12.dp)
        ThemeMode.MATERIAL_YOU -> RoundedCornerShape(12.dp)
        ThemeMode.MATERIAL_GLASS -> RoundedCornerShape(10.dp)
    }
    val dockRadius = tokens.shapes.dockRadius.value
    val seekInset = (dockRadius * 0.65f).dp.coerceAtLeast(12.dp)

    MjtDock(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 2.dp)
            .swipeSong(hasPrevious, hasNext, onSkipPrevious, onSkipNext)
            .clickable(onClick = onClick),
        cornerRadiusDp = dockRadius,
        coverUrl = imgUrl,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Integrated seek bar inset horizontally to stay cleanly inside rounded capsule corners.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = seekInset, end = seekInset, top = 1.dp)
                    .clip(RoundedCornerShape(50)),
            ) {
                MiniSeekBar(
                    seek = seek,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeek = onSeek,
                    modifier = Modifier.fillMaxWidth().height(12.dp),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .padding(start = 10.dp, end = 4.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(artShape)
                        .border(1.dp, themeColors.cardBorder, artShape),
                    shape = artShape,
                    color = themeColors.containerHighest,
                ) {
                    if (!imgUrl.isNullOrEmpty()) {
                        AsyncImage(
                            model = imgUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = themeColors.textSecondary,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.name,
                        color = themeColors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.bouncingMarquee(),
                    )
                    val dragMs = seek.dragMs
                    Text(
                        text = if (dragMs != null) "${clock(dragMs)} / ${clock(durationMs)}"
                        else if (com.varuna.rustify.bridge.TrackRef.isRadio(track.id) && com.varuna.rustify.bridge.Feeds.onAir.isNotEmpty()) com.varuna.rustify.bridge.Feeds.onAir
                        else track.artists.joinToString(", ") { it.name },
                        color = if (dragMs != null) accent else themeColors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (dragMs != null) FontWeight.Medium else FontWeight.Normal,
                        maxLines = 1,
                        modifier = if (dragMs != null) Modifier else Modifier.bouncingMarquee(),
                    )
                }

                // All 4 interactive controls preserve a strict >= 48.dp touch target.
                val favDir = LocalAppPlatform.current.filesDir
                val favScope = rememberCoroutineScope()
                SpotifyLikeButton(
                    isLiked = TrackFavorites.isSaved(favDir, track),
                    onClick = { favScope.launch { TrackFavorites.toggle(favDir, track) } },
                    touchSize = 48.dp,
                )

                IconButton(
                    onClick = onSkipPrevious,
                    enabled = hasPrevious,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = stringResource(Res.string.widget_previous),
                        tint = if (hasPrevious) themeColors.textPrimary else themeColors.textMuted.copy(alpha = 0.55f),
                        modifier = Modifier.size(24.dp),
                    )
                }

                // 48.dp touch zone housing a crisp 40.dp circular Play/Pause pill.
                val pillFill = when (tokens.mode) {
                    ThemeMode.MATERIAL_YOU -> accent
                    ThemeMode.LIQUID_GLASS -> accent.copy(alpha = if (themeColors.isDark) 0.24f else 0.18f)
                    ThemeMode.MATERIAL_GLASS -> themeColors.primaryContainer
                }
                val pillContent = when (tokens.mode) {
                    ThemeMode.MATERIAL_YOU -> themeColors.onPrimary
                    ThemeMode.LIQUID_GLASS -> if (themeColors.isDark) themeColors.textPrimary else themeColors.onPrimaryContainer
                    ThemeMode.MATERIAL_GLASS -> themeColors.onPrimaryContainer
                }
                val pillBorder = when (tokens.mode) {
                    ThemeMode.MATERIAL_YOU -> null
                    ThemeMode.LIQUID_GLASS -> BorderStroke(1.dp, accent.copy(alpha = 0.58f))
                    ThemeMode.MATERIAL_GLASS -> BorderStroke(1.dp, accent.copy(alpha = 0.36f))
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = pillFill,
                        border = pillBorder,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = if (tokens.mode == ThemeMode.MATERIAL_YOU) themeColors.onPrimary else accent,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                AnimatedContent(
                                    targetState = isPlaying,
                                    transitionSpec = {
                                        (scaleIn(tween(150), initialScale = 0.78f) + fadeIn(tween(120))) togetherWith
                                            (scaleOut(tween(120), targetScale = 0.78f) + fadeOut(tween(90)))
                                    },
                                    label = "mini_play_pause",
                                ) { playing ->
                                    Icon(
                                        imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = playPauseLabel(playing),
                                        tint = pillContent,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onSkipNext,
                    enabled = hasNext,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = stringResource(Res.string.widget_next),
                        tint = if (hasNext) themeColors.textPrimary else themeColors.textMuted.copy(alpha = 0.55f),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

private fun clock(ms: Long): String = formatMinSecUs(ms / 60_000, ms / 1000 % 60)

/** Pushed to a side, the miniplayer goes to the song on the other; let go halfway, it comes back. */
@Composable
private fun Modifier.swipeSong(hasPrevious: Boolean, hasNext: Boolean, onPrevious: () -> Unit, onNext: () -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    val moved = remember { Animatable(0f) }
    val touch = LocalHapticFeedback.current
    val previous by rememberUpdatedState(onPrevious)
    val next by rememberUpdatedState(onNext)
    // Where the text runs from right to left, forward is the other way.
    val forward = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 1f else -1f
    return pointerInput(hasPrevious, hasNext, forward) {
        val enough = 72.dp.toPx()
        detectHorizontalDragGestures(
            onDragEnd = {
                val way = moved.value * forward
                if (way > enough && hasNext) {
                    touch.performHapticFeedback(HapticFeedbackType.LongPress)
                    next()
                } else if (way < -enough && hasPrevious) {
                    touch.performHapticFeedback(HapticFeedbackType.LongPress)
                    previous()
                }
                scope.launch { moved.animateTo(0f) }
            },
            onDragCancel = { scope.launch { moved.animateTo(0f) } },
        ) { change, by ->
            change.consume()
            // It hardly gives where there is no song.
            val there = if ((moved.value + by) * forward > 0) hasNext else hasPrevious
            scope.launch { moved.snapTo((moved.value + by * if (there) 1f else 0.2f).coerceIn(-enough * 2, enough * 2)) }
        }
    }.graphicsLayer { translationX = moved.value * 0.6f }
}

/** What the button does now, for whoever hears the screen and does not see its icon. */
@Composable
internal fun playPauseLabel(playing: Boolean): String = stringResource(if (playing) Res.string.tile_pause else Res.string.tile_play)
