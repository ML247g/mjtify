package com.varuna.rustify.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.JoinInner
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.varuna.rustify.bridge.SongInsight
import com.varuna.rustify.platform.KeyValueStore
import com.varuna.rustify.ui.LocalAppPlatform
import com.varuna.rustify.ui.formatMinSecUs
import com.varuna.rustify.ui.resources.*
import com.varuna.rustify.ui.theme.design.LocalDesignTokens
import com.varuna.rustify.ui.theme.design.SurfaceTier
import com.varuna.rustify.ui.theme.design.ThemeMode
import com.varuna.rustify.ui.theme.design.mjtSurface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private const val SEEK_SETTLES_MS = 3_000L
private const val SEEK_NEAR_MS = 1_500L

/** Selectable progress bar styles for the full player (`TrackScreen`). */
enum class SeekBarStyle(val key: String) {
    CLASSIC("classic"),
    MINIMAL("minimal"),
    CAPSULE("capsule"),
    SQUIGGLY("squiggly"),
    WAVEFORM("waveform");

    companion object {
        fun fromKey(key: String?): SeekBarStyle = entries.firstOrNull { it.key == key } ?: CLASSIC
    }
}

/** Persistent reactive holder for the selected [SeekBarStyle]. */
object PlayerSeekBarSettings {
    const val KEY_STYLE = "player_seekbar_style"

    private val _style = MutableStateFlow(SeekBarStyle.CLASSIC)
    val style: StateFlow<SeekBarStyle> = _style.asStateFlow()

    fun load(prefs: KeyValueStore) {
        _style.value = SeekBarStyle.fromKey(prefs.getString(KEY_STYLE))
    }

    fun set(prefs: KeyValueStore, value: SeekBarStyle) {
        prefs.putString(KEY_STYLE, value.key)
        _style.value = value
    }
}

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
    onChordsExpandedChange: (Boolean) -> Unit = {},
    onSeek: (Long) -> Unit,
) {
    TrackSeekBar(
        positionMs = { positionMs },
        durationMs = durationMs,
        insight = insight,
        accentColor = LocalDesignTokens.current.colors.primary,
        isPlaying = false,
        style = SeekBarStyle.CLASSIC,
        seed = 0,
        onVisualizer = onVisualizer,
        onGoesWith = onGoesWith,
        onPractise = onPractise,
        onSeek = onSeek,
    )
}

/**
 * Custom progress bar isolated from root 2 Hz recompositions via [positionMs] lambda.
 * Supports smooth settling after seek (`askedMs`), 5 selectable visual styles (`CLASSIC`,
 * `MINIMAL`, `CAPSULE`, `SQUIGGLY`, `WAVEFORM`), insight waveform rendering when available,
 * tabular time labels, and theme-aware styling across Material You, Liquid Glass and Material Glass.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TrackSeekBar(
    positionMs: () -> Long,
    durationMs: Long,
    insight: SongInsight?,
    accentColor: Color = LocalDesignTokens.current.colors.primary,
    isPlaying: Boolean = true,
    style: SeekBarStyle? = null,
    seed: Int = 0,
    onVisualizer: () -> Unit = {},
    onGoesWith: () -> Unit = {},
    onPractise: () -> Unit = {},
    onChordsExpandedChange: (Boolean) -> Unit = {},
    onSeek: (Long) -> Unit,
) {
    val selectedStyle by PlayerSeekBarSettings.style.collectAsState()
    val activeStyle = if (style != null) {
        style
    } else {
        val platform = LocalAppPlatform.current
        LaunchedEffect(platform) {
            PlayerSeekBarSettings.load(platform.prefs())
        }
        selectedStyle
    }

    val tokens = LocalDesignTokens.current
    val themeColors = tokens.colors
    var dragged by remember { mutableStateOf<Float?>(null) }
    var askedMs by remember(durationMs) { mutableStateOf<Long?>(null) }
    var chords by rememberSaveable { mutableStateOf(false) }
    val hasChords = insight?.chords?.isNotEmpty() == true
    LaunchedEffect(chords, hasChords) {
        onChordsExpandedChange(chords && hasChords)
    }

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
    val useInsightWave = wave.isNotEmpty() && activeStyle == SeekBarStyle.CLASSIC

    val trackThickness by animateDpAsState(
        targetValue = when (activeStyle) {
            SeekBarStyle.MINIMAL -> if (dragging) 5.dp else 2.5.dp
            SeekBarStyle.CAPSULE -> if (dragging) 12.dp else 7.dp
            SeekBarStyle.SQUIGGLY -> if (dragging) 6.dp else 4.dp
            else -> if (dragging) 8.dp else 5.dp
        },
        animationSpec = tween(140),
        label = "seek_track_thickness",
    )
    val thumbDiameter by animateDpAsState(
        targetValue = when (activeStyle) {
            SeekBarStyle.MINIMAL -> if (dragging) 12.dp else 0.dp
            SeekBarStyle.CAPSULE -> 0.dp
            SeekBarStyle.WAVEFORM -> 0.dp
            else -> if (dragging) 18.dp else if (tokens.mode == ThemeMode.MATERIAL_GLASS) 12.dp else 14.dp
        },
        animationSpec = tween(140),
        label = "seek_thumb_size",
    )

    val waveAmp by animateFloatAsState(
        targetValue = if (activeStyle == SeekBarStyle.SQUIGGLY && isPlaying && !dragging) 1f else 0f,
        animationSpec = tween(260),
        label = "seek_wave_amp",
    )
    val phase = if (activeStyle == SeekBarStyle.SQUIGGLY && isPlaying) {
        val transition = rememberInfiniteTransition(label = "seek_squiggly")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "seek_squiggly_phase",
        )
        p
    } else {
        0f
    }

    val inactiveColor = themeColors.textPrimary.copy(alpha = if (themeColors.isDark) 0.22f else 0.16f)
    val sliderColors = SliderDefaults.colors(
        thumbColor = if (tokens.mode == ThemeMode.MATERIAL_YOU) accentColor else themeColors.textPrimary,
        activeTrackColor = accentColor,
        inactiveTrackColor = inactiveColor,
    )

    val syntheticBars = remember(seed, durationMs) {
        if (activeStyle == SeekBarStyle.WAVEFORM) deterministicWaveformBars(seed xor durationMs.hashCode(), 40)
        else emptyList()
    }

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
                when {
                    useInsightWave -> Box(
                        modifier = Modifier
                            .size(width = 3.5.dp, height = 42.dp)
                            .clip(CircleShape)
                            .background(themeColors.textPrimary),
                    )
                    activeStyle == SeekBarStyle.SQUIGGLY -> Box(
                        modifier = Modifier
                            .size(width = if (dragging) 6.dp else 4.dp, height = if (dragging) 20.dp else 16.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                    )
                    thumbDiameter > 0.dp -> Box(
                        modifier = Modifier
                            .size(thumbDiameter)
                            .clip(CircleShape)
                            .background(if (tokens.mode == ThemeMode.MATERIAL_YOU) accentColor else themeColors.textPrimary),
                    )
                    else -> Spacer(Modifier.size(1.dp))
                }
            },
            track = {
                when {
                    useInsightWave -> Wave(
                        wave = wave,
                        played = fraction,
                        activeColor = accentColor,
                        inactiveColor = themeColors.textPrimary.copy(alpha = if (themeColors.isDark) 0.26f else 0.18f),
                        modifier = Modifier.fillMaxWidth().height(40.dp),
                    )
                    activeStyle == SeekBarStyle.WAVEFORM -> {
                        val bars = if (wave.isNotEmpty()) wave else syntheticBars
                        val pulsePhase = if (isPlaying) {
                            val inf = rememberInfiniteTransition(label = "seek_waveform_pulse")
                            val p by inf.animateFloat(
                                initialValue = 0f,
                                targetValue = (2f * PI).toFloat(),
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1800, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart,
                                ),
                                label = "wave_pulse",
                            )
                            p
                        } else {
                            0f
                        }
                        ReactiveWaveformTrack(
                            wave = bars,
                            played = fraction,
                            pulsePhase = pulsePhase,
                            isPlaying = isPlaying && !dragging,
                            activeColor = accentColor,
                            inactiveColor = inactiveColor,
                            modifier = Modifier.fillMaxWidth().height(34.dp),
                        )
                    }
                    activeStyle == SeekBarStyle.SQUIGGLY -> SquigglyTrack(
                        fraction = fraction,
                        thickness = trackThickness.value,
                        waveAmplitude = waveAmp,
                        phase = phase,
                        activeColor = accentColor,
                        inactiveColor = inactiveColor,
                        modifier = Modifier.fillMaxWidth().height(26.dp),
                    )
                    else -> Canvas(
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

private fun deterministicWaveformBars(seed: Int, count: Int): List<Int> {
    var x = seed xor 0x5F3759DF
    return List(count) { i ->
        x = x * 1664525 + 1013904223
        val rand = ((x ushr 16) and 0xFF) / 255f
        val envelope = 0.52f + 0.38f * sin(i / (count - 1f) * PI).toFloat()
        ((0.22f + rand * 0.78f) * envelope * 255f).toInt().coerceIn(48, 255)
    }
}

@Composable
private fun SquigglyTrack(
    fraction: Float,
    thickness: Float,
    waveAmplitude: Float,
    phase: Float,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier,
) {
    Canvas(modifier) {
        val h = thickness.dp.toPx()
        val cy = size.height / 2f
        val activeX = (size.width * fraction).coerceIn(0f, size.width)
        val r = CornerRadius(h / 2f, h / 2f)

        // Inactive straight track from activeX to end.
        if (activeX < size.width) {
            drawRoundRect(
                color = inactiveColor,
                topLeft = Offset(activeX, cy - h / 2f),
                size = Size((size.width - activeX).coerceAtLeast(0f), h),
                cornerRadius = r,
            )
        }

        // Active squiggly sine wave (flattens smoothly when paused or dragging).
        if (activeX > 0f) {
            val amp = 4.2.dp.toPx() * waveAmplitude
            if (amp < 0.25f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(0f, cy - h / 2f),
                    size = Size(activeX, h),
                    cornerRadius = r,
                )
            } else {
                val wavelength = 34.dp.toPx()
                val step = 2.dp.toPx()
                val path = Path()
                var x = 0f
                var first = true
                while (x <= activeX) {
                    val y = cy + sin((x / wavelength) * (2f * PI).toFloat() - phase) * amp
                    if (first) {
                        path.moveTo(x, y)
                        first = false
                    } else {
                        path.lineTo(x, y)
                    }
                    x += step
                }
                val endY = cy + sin((activeX / wavelength) * (2f * PI).toFloat() - phase) * amp
                path.lineTo(activeX, endY)
                drawPath(
                    path = path,
                    color = activeColor,
                    style = Stroke(width = h, cap = StrokeCap.Round),
                )
            }
        }
    }
}

@Composable
private fun ReactiveWaveformTrack(
    wave: List<Int>,
    played: Float,
    pulsePhase: Float,
    isPlaying: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier,
) {
    Canvas(modifier) {
        val count = wave.size.coerceAtMost(48).coerceAtLeast(1)
        val gap = 3.dp.toPx()
        val totalGap = gap * (count - 1)
        val barW = ((size.width - totalGap) / count).coerceAtLeast(2.dp.toPx())
        for (i in 0 until count) {
            val idx = (i * wave.size / count).coerceIn(0, wave.lastIndex)
            val baseLevel = (wave[idx] / 255f).coerceIn(0.18f, 1f)
            val barPos = (i + 0.5f) / count
            val isPlayed = barPos <= played
            val pulse = if (isPlaying && isPlayed) {
                1f + 0.14f * sin(pulsePhase + i * 0.65f)
            } else {
                1f
            }
            val barH = (size.height * baseLevel * pulse).coerceIn(barW, size.height)
            val left = i * (barW + gap)
            drawRoundRect(
                color = if (isPlayed) activeColor else inactiveColor,
                topLeft = Offset(left, (size.height - barH) / 2f),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
        }
    }
}

/** Settings selector with live mini-previews for all 5 [SeekBarStyle] options. */
@Composable
internal fun SeekBarStyleSection() {
    val platform = LocalAppPlatform.current
    val prefs = remember(platform) { platform.prefs() }
    LaunchedEffect(prefs) { PlayerSeekBarSettings.load(prefs) }
    val selected by PlayerSeekBarSettings.style.collectAsState()
    val colors = LocalDesignTokens.current.colors

    SettingsTitle(stringResource(Res.string.player_seekbar_style_title))
    SettingsCard {
        Text(
            text = stringResource(Res.string.player_seekbar_style_desc),
            color = colors.textMuted,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        )
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SeekBarStyle.entries.forEach { option ->
                val isSelected = option == selected
                val labelRes = when (option) {
                    SeekBarStyle.CLASSIC -> Res.string.player_seekbar_classic
                    SeekBarStyle.MINIMAL -> Res.string.player_seekbar_minimal
                    SeekBarStyle.CAPSULE -> Res.string.player_seekbar_capsule
                    SeekBarStyle.SQUIGGLY -> Res.string.player_seekbar_squiggly
                    SeekBarStyle.WAVEFORM -> Res.string.player_seekbar_waveform
                }
                val shape = RoundedCornerShape(14.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(shape)
                        .selectable(selected = isSelected, role = Role.RadioButton) {
                            PlayerSeekBarSettings.set(prefs, option)
                        },
                    shape = shape,
                    color = if (isSelected) colors.secondaryContainer else colors.containerLow,
                    border = BorderStroke(
                        if (isSelected) 1.5.dp else 1.dp,
                        if (isSelected) colors.primary else colors.outlineVariant,
                    ),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(labelRes),
                                color = if (isSelected) colors.onSecondaryContainer else colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(6.dp))
                            SeekBarStylePreview(
                                style = option,
                                activeColor = colors.primary,
                                inactiveColor = colors.textPrimary.copy(alpha = if (colors.isDark) 0.22f else 0.16f),
                                thumbColor = if (isSelected) colors.primary else colors.textPrimary,
                            )
                        }
                        if (isSelected) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeekBarStylePreview(
    style: SeekBarStyle,
    activeColor: Color,
    inactiveColor: Color,
    thumbColor: Color,
) {
    val previewBars = remember { deterministicWaveformBars(42, 24) }
    val fraction = 0.58f
    when (style) {
        SeekBarStyle.SQUIGGLY -> SquigglyTrack(
            fraction = fraction,
            thickness = 3.5f,
            waveAmplitude = 0.9f,
            phase = 0.6f,
            activeColor = activeColor,
            inactiveColor = inactiveColor,
            modifier = Modifier.fillMaxWidth().height(16.dp),
        )
        SeekBarStyle.WAVEFORM -> ReactiveWaveformTrack(
            wave = previewBars,
            played = fraction,
            pulsePhase = 0f,
            isPlaying = false,
            activeColor = activeColor,
            inactiveColor = inactiveColor,
            modifier = Modifier.fillMaxWidth().height(18.dp),
        )
        else -> Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
            val h = when (style) {
                SeekBarStyle.MINIMAL -> 2.5.dp.toPx()
                SeekBarStyle.CAPSULE -> 7.dp.toPx()
                else -> 4.dp.toPx()
            }
            val y = (size.height - h) / 2f
            val r = CornerRadius(h / 2f, h / 2f)
            drawRoundRect(inactiveColor, Offset(0f, y), Size(size.width, h), r)
            val activeW = size.width * fraction
            drawRoundRect(activeColor, Offset(0f, y), Size(activeW, h), r)
            if (style == SeekBarStyle.CLASSIC) {
                drawCircle(thumbColor, radius = 5.5.dp.toPx(), center = Offset(activeW, size.height / 2f))
            }
        }
    }
}
