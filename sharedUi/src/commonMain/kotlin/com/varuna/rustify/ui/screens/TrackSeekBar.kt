package com.varuna.rustify.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.JoinInner
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.varuna.rustify.bridge.SongInsight
import com.varuna.rustify.ui.formatMinSecUs
import com.varuna.rustify.ui.resources.*
import com.varuna.rustify.ui.theme.design.LocalDesignTokens
import com.varuna.rustify.ui.theme.design.SurfaceTier
import com.varuna.rustify.ui.theme.design.ThemeMode
import com.varuna.rustify.ui.theme.design.mjtSurface
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SEEK_SETTLES_MS = 3_000L
private const val SEEK_NEAR_MS = 1_500L

/**
 * Compatibility overload accepting a fixed [positionMs] value (used by `TrackSeekBarTest`).
 */
@Composable
internal fun TrackSeekBar(
    positionMs: Long,
    durationMs: Long,
    insight: SongInsight?,
    onVisualizer: () -> Unit = {},
    onGoesWith: () -> Unit = {},
    onPractise: () -> Unit = {},
    onSeek: (Long) -> Unit,
) {
    TrackSeekBar(
        positionMs = { positionMs },
        durationMs = durationMs,
        insight = insight,
        accentColor = LocalDesignTokens.current.colors.primary,
        onVisualizer = onVisualizer,
        onGoesWith = onGoesWith,
        onPractise = onPractise,
        onSeek = onSeek,
    )
}

/**
 * Custom progress bar isolated from root 2 Hz recompositions via [positionMs] lambda.
 * Supports smooth settling after seek (`askedMs`), dynamic track thickness while dragging,
 * waveform visualization when [insight] provides it, tabular time labels, and theme-aware styling
 * across Material You, Liquid Glass and Material Glass.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TrackSeekBar(
    positionMs: () -> Long,
    durationMs: Long,
    insight: SongInsight?,
    accentColor: Color = LocalDesignTokens.current.colors.primary,
    onVisualizer: () -> Unit = {},
    onGoesWith: () -> Unit = {},
    onPractise: () -> Unit = {},
    onSeek: (Long) -> Unit,
) {
    val tokens = LocalDesignTokens.current
    val themeColors = tokens.colors
    var dragged by remember { mutableStateOf<Float?>(null) }
    var askedMs by remember(durationMs) { mutableStateOf<Long?>(null) }
    var chords by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(askedMs) {
        val target = askedMs ?: return@LaunchedEffect
        withTimeoutOrNull(SEEK_SETTLES_MS) {
            snapshotFlow { positionMs() }.first { abs(it - target) < SEEK_NEAR_MS }
        }
        askedMs = null
    }

    val end = durationMs.toFloat().coerceAtLeast(1f)
    val livePos = positionMs()
    val shown = (dragged ?: askedMs?.toFloat() ?: livePos.toFloat()).coerceIn(0f, end)
    val fraction = (shown / end).coerceIn(0f, 1f)
    val touches = remember { MutableInteractionSource() }
    val isDragged by touches.collectIsDraggedAsState()
    val dragging = isDragged || dragged != null
    val wave = insight?.wave.orEmpty()

    val trackThickness by animateDpAsState(
        targetValue = if (dragging) 8.dp else 5.dp,
        animationSpec = tween(140),
        label = "seek_track_thickness",
    )
    val thumbDiameter by animateDpAsState(
        targetValue = if (dragging) 18.dp else if (tokens.mode == ThemeMode.MATERIAL_GLASS) 12.dp else 14.dp,
        animationSpec = tween(140),
        label = "seek_thumb_size",
    )

    val inactiveColor = themeColors.textPrimary.copy(alpha = if (themeColors.isDark) 0.22f else 0.16f)
    val sliderColors = SliderDefaults.colors(
        thumbColor = if (tokens.mode == ThemeMode.MATERIAL_YOU) accentColor else themeColors.textPrimary,
        activeTrackColor = accentColor,
        inactiveTrackColor = inactiveColor,
    )

    val state = remember { SliderState(fraction) }
    state.value = fraction

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            state = state,
            onValueChange = { dragged = it * end },
            onValueChangeFinished = {
                dragged?.let { target ->
                    val ms = target.toLong().coerceIn(0L, durationMs.coerceAtLeast(0L))
                    askedMs = ms
                    onSeek(ms)
                }
                dragged = null
            },
            colors = sliderColors,
            interactionSource = touches,
            thumb = {
                if (wave.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(thumbDiameter)
                            .clip(CircleShape)
                            .background(if (tokens.mode == ThemeMode.MATERIAL_YOU) accentColor else themeColors.textPrimary),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(width = 3.5.dp, height = 42.dp)
                            .clip(CircleShape)
                            .background(themeColors.textPrimary),
                    )
                }
            },
            track = {
                if (wave.isEmpty()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp),
                    ) {
                        val h = trackThickness.toPx()
                        val y = (size.height - h) / 2f
                        val r = CornerRadius(h / 2f, h / 2f)
                        drawRoundRect(
                            color = inactiveColor,
                            topLeft = Offset(0f, y),
                            size = Size(size.width, h),
                            cornerRadius = r,
                        )
                        val activeW = (size.width * fraction).coerceIn(0f, size.width)
                        if (activeW > 0f) {
                            drawRoundRect(
                                color = accentColor,
                                topLeft = Offset(0f, y),
                                size = Size(activeW, h),
                                cornerRadius = r,
                            )
                        }
                    }
                } else {
                    Wave(
                        wave = wave,
                        played = fraction,
                        activeColor = accentColor,
                        inactiveColor = themeColors.textPrimary.copy(alpha = if (themeColors.isDark) 0.26f else 0.18f),
                        modifier = Modifier.fillMaxWidth().height(40.dp),
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 8.dp),
        )

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val timeStyle = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
                color = if (dragging) accentColor else themeColors.textSecondary,
            )
            Text(clock(shown.toLong()), style = timeStyle)
            val facts = insight?.let(::factsOf).orEmpty()
            if (facts.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .mjtSurface(
                            shape = CircleShape,
                            tier = SurfaceTier.CHIP,
                            tint = accentColor,
                            active = chords,
                        )
                        .noRippleClickable { chords = !chords }
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = facts,
                        color = if (chords) accentColor else themeColors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Text(clock(durationMs), style = timeStyle.copy(color = themeColors.textSecondary))
        }

        AnimatedVisibility(chords && insight?.chords?.isNotEmpty() == true) {
            insight?.let {
                Column { ChordsNow(it, shown.toLong(), accentColor, onVisualizer, onGoesWith, onPractise) }
            }
        }
    }
}

private fun clock(ms: Long): String = formatMinSecUs(ms / 60_000, ms / 1000 % 60)

/** "8A · Am · 124 BPM", what is known of it. */
internal fun factsOf(insight: SongInsight): String = listOfNotNull(
    insight.key?.let { SongInsight.camelot(it) },
    insight.key?.let { SongInsight.chordName(it, SongInsight.notesOf(it)) },
    insight.bpm?.let { "${it.roundToInt()} BPM" },
).joinToString(" · ")

@Composable
private fun Wave(
    wave: List<Int>,
    played: Float,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier,
) {
    Canvas(modifier) {
        val step = 4.dp.toPx()
        val bars = (size.width / step).toInt().coerceIn(1, wave.size)
        val each = size.width / bars
        val thick = (each * 0.6f).coerceAtLeast(1f)
        for (i in 0 until bars) {
            val from = i * wave.size / bars
            val level = (from until ((i + 1) * wave.size / bars).coerceAtLeast(from + 1)).maxOf { wave[it] } / 255f
            val tall = (size.height * level).coerceAtLeast(thick)
            drawRoundRect(
                color = if ((i + 0.5f) / bars <= played) activeColor else inactiveColor,
                topLeft = Offset(i * each + (each - thick) / 2, (size.height - tall) / 2),
                size = Size(thick, tall),
                cornerRadius = CornerRadius(thick / 2),
            )
        }
    }
}

/** The chord sounding, the one that comes, and the beat of the bar. */
@Composable
private fun ChordsNow(
    insight: SongInsight,
    positionMs: Long,
    accentColor: Color,
    onVisualizer: () -> Unit,
    onGoesWith: () -> Unit,
    onPractise: () -> Unit,
) {
    val colors = LocalDesignTokens.current.colors
    val (now, next) = insight.chordsAt(positionMs)
    val beat = insight.beatAt(positionMs)
    val count = insight.meter ?: 4
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (insight.beats.isNotEmpty()) Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                for (i in 0 until count) {
                    val color = if (i == beat) accentColor else colors.outlineVariant
                    Box(Modifier.padding(2.dp).size(if (i == 0) 9.dp else 7.dp).clip(CircleShape).background(color))
                }
            }
            Text(if (count == 6) "6/8" else "$count/4", color = colors.textMuted, fontSize = 11.sp)
        }
        Text(
            now ?: next ?: "–",
            color = colors.textPrimary.copy(alpha = if (now == null) 0.42f else 1f),
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(16.sp, 30.sp),
            modifier = Modifier.padding(horizontal = 12.dp).width(92.dp),
            textAlign = TextAlign.Center,
        )
        Column {
            Text(stringResource(Res.string.chord_next), color = colors.textMuted, fontSize = 11.sp)
            Text(next ?: "–", color = colors.textSecondary, fontSize = 18.sp)
        }
        Spacer(Modifier.width(8.dp))
        IconButton(onClick = onPractise, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.MusicNote, contentDescription = stringResource(Res.string.practise), tint = colors.textPrimary)
        }
        IconButton(onClick = onVisualizer, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.GraphicEq, contentDescription = stringResource(Res.string.visualizer), tint = colors.textPrimary)
        }
        IconButton(onClick = onGoesWith, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.JoinInner, contentDescription = stringResource(Res.string.goes_with_title), tint = colors.textPrimary)
        }
    }
    val words = insight.sound?.words.orEmpty().map { com.varuna.rustify.ui.components.soundWord(it) }
    if (words.isNotEmpty()) Text(
        stringResource(Res.string.sounds_like, words.joinToString(", ")),
        color = colors.textMuted,
        fontSize = 12.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    )
}
