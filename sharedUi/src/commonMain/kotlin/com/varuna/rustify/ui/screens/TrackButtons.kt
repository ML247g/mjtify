package com.varuna.rustify.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.varuna.rustify.platform.currentTimeMillis
import com.varuna.rustify.player.PlayerController
import com.varuna.rustify.ui.formatMinSec
import com.varuna.rustify.ui.formatTemplate
import com.varuna.rustify.ui.formatTrimmed
import com.varuna.rustify.ui.resources.*
import com.varuna.rustify.ui.theme.design.LocalDesignTokens
import com.varuna.rustify.ui.theme.design.MjtChip
import com.varuna.rustify.ui.theme.design.MjtGlassIconButton
import com.varuna.rustify.ui.theme.design.SurfaceTier
import com.varuna.rustify.ui.theme.design.mjtMenuBorder
import com.varuna.rustify.ui.toast
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * The sleep timer (4.4): a moon in the track screen's header, a menu of durations, and the minutes
 * left beside it while one runs. The fading and pausing live in [PlayerController.setSleepTimer].
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun SleepTimerButton(audioPlayerService: PlayerController) {
    val tokens = LocalDesignTokens.current
    val colors = tokens.colors
    val endsAt by audioPlayerService.sleepTimer.collectAsState()
    val songsLeft by audioPlayerService.sleepTracks.collectAsState()
    var open by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(currentTimeMillis()) }
    LaunchedEffect(endsAt) {
        while (endsAt != null) {
            now = currentTimeMillis()
            kotlinx.coroutines.delay(15_000)
        }
    }
    var picking by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    if (picking) {
        val picker = androidx.compose.material3.rememberTimePickerState(0, 0, is24Hour = true)
        AlertDialog(
            onDismissRequest = { picking = false },
            containerColor = colors.dialogContainer,
            text = { androidx.compose.material3.TimeInput(picker) },
            confirmButton = {
                TextButton(onClick = {
                    picking = false
                    scope.launch {
                        val at = com.varuna.rustify.bridge.CoreRequests.alarmNext(
                            com.varuna.rustify.util.deviceZoneOffsetsJson(),
                            picker.hour * 60 + picker.minute,
                            0,
                        )
                        audioPlayerService.setSleepTimer(((at - currentTimeMillis() + 30_000) / 60_000).toInt().coerceAtLeast(1))
                    }
                }) { Text(stringResource(Res.string.ok), color = colors.primary) }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(stringResource(Res.string.cancel), color = colors.textMuted) }
            },
        )
    }
    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val active = endsAt != null
            val left = endsAt?.takeIf { it > 0 }?.let { ((it - now) / 60_000 + 1).coerceAtLeast(1) }
            if (left != null) Text("${left}m", color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            else if (songsLeft > 1) Text("${songsLeft}♪", color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            MjtGlassIconButton(
                onClick = { open = true },
                active = active,
                visualSize = 40.dp,
                modifier = Modifier.size(width = 40.dp, height = 48.dp),
            ) {
                Icon(
                    Icons.Default.Bedtime,
                    contentDescription = stringResource(Res.string.sleep_timer),
                    tint = if (active) colors.primary else colors.textPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = colors.menuContainer,
            border = mjtMenuBorder(tokens),
            shape = tokens.shapes.menu,
        ) {
            val options = listOf(15, 30, 45, 60).map { m -> stringResource(Res.string.sleep_timer_minutes, m) to m } +
                listOf(stringResource(Res.string.sleep_timer_track_end) to PlayerController.SLEEP_MINUTES_TRACK_END)
            val songOptions = listOf(2, 3, 5)
            options.forEach { (label, minutes) ->
                DropdownMenuItem(
                    text = { Text(label, color = colors.textPrimary) },
                    onClick = { audioPlayerService.setSleepTimer(minutes); open = false },
                )
            }
            songOptions.forEach { songs ->
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.sleep_timer_songs, songs), color = colors.textPrimary) },
                    onClick = { audioPlayerService.setSleepAfterTracks(songs); open = false },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.sleep_timer_at), color = colors.textPrimary) },
                onClick = { open = false; picking = true },
            )
            if (endsAt != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.sleep_timer_off), color = colors.error) },
                    onClick = { audioPlayerService.setSleepTimer(0); open = false },
                )
            }
        }
    }
}

/**
 * A-B repeat (4.10): marks A, loops A-B, or clears. The cycling lives in [com.varuna.rustify.player.AbRepeat].
 */
@Composable
internal fun AbRepeatButton(audioPlayerService: PlayerController) {
    val tokens = LocalDesignTokens.current
    val colors = tokens.colors
    val platform = com.varuna.rustify.ui.LocalAppPlatform.current
    val ab by audioPlayerService.abRepeat.collectAsState()
    val badge = when {
        ab.isLooping -> "A-B"
        ab.a != null -> "A"
        else -> null
    }
    val description = stringResource(
        when {
            ab.isLooping -> Res.string.ab_repeat_clear
            ab.a != null -> Res.string.ab_repeat_set_b
            else -> Res.string.ab_repeat_set_a
        }
    )
    val markedA = stringResource(Res.string.ab_repeat_marked_a)
    val looping = stringResource(Res.string.ab_repeat_looping)
    val cleared = stringResource(Res.string.ab_repeat_cleared)
    fun mmss(ms: Long) = formatMinSec(ms / 60_000, (ms / 1000) % 60)
    MjtGlassIconButton(
        onClick = {
            audioPlayerService.pressAbRepeat()
            val now = audioPlayerService.abRepeat.value
            val text = when {
                now.isLooping -> formatTemplate(looping, mmss(now.a ?: 0), mmss(now.b ?: 0))
                now.a != null -> formatTemplate(markedA, mmss(now.a ?: 0))
                else -> cleared
            }
            platform.toast(text)
        },
        active = ab.a != null,
        visualSize = 40.dp,
        modifier = Modifier
            .size(width = 40.dp, height = 48.dp)
            .semantics { contentDescription = description },
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.Repeat,
                contentDescription = null,
                tint = if (ab.a != null) colors.primary else colors.textPrimary,
                modifier = Modifier.size(if (badge != null) 18.dp else 20.dp),
            )
            if (badge != null) {
                Text(badge, color = colors.primary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Speed, pitch and reverb (4.9): a gauge beside the sleep timer, showing the speed when it is not 1×.
 */
@Composable
internal fun SpeedButton(audioPlayerService: PlayerController) {
    val tokens = LocalDesignTokens.current
    val colors = tokens.colors
    val platform = com.varuna.rustify.ui.LocalAppPlatform.current
    val ps = com.varuna.rustify.player.PlaybackSpeed
    var open by remember { mutableStateOf(false) }
    var speed by remember { mutableStateOf(ps.speed(platform.prefs())) }
    var semitones by remember { mutableStateOf(ps.semitones(platform.prefs())) }
    var reverb by remember { mutableStateOf(ps.reverb(platform.prefs())) }
    fun apply() {
        ps.set(platform.prefs(), speed, semitones)
        ps.setReverb(platform.prefs(), reverb)
        audioPlayerService.applyPlaybackSpeed()
    }
    val changed = !ps.isDefault(speed, semitones) || reverb > 0
    val supported = audioPlayerService.can(com.varuna.rustify.player.PlayerFeature.SPEED)
    val notHere = stringResource(Res.string.feature_not_on_platform)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (supported && ps.snap(speed) != 1f) {
            Text("${formatSpeed(ps.snap(speed))}×", color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        MjtGlassIconButton(
            onClick = { if (supported) open = true else platform.toast(notHere) },
            active = supported && changed,
            visualSize = 40.dp,
            modifier = Modifier.size(width = 40.dp, height = 48.dp),
        ) {
            Icon(
                Icons.Default.Speed,
                contentDescription = stringResource(Res.string.playback_speed),
                tint = when {
                    !supported -> colors.textMuted.copy(alpha = 0.45f)
                    changed -> colors.primary
                    else -> colors.textPrimary
                },
                modifier = Modifier.size(20.dp),
            )
        }
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            containerColor = colors.dialogContainer,
            title = { Text(stringResource(Res.string.playback_speed), color = colors.textPrimary) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            com.varuna.rustify.player.PlaybackSpeed.Mood.SLOWED to Res.string.mood_slowed,
                            com.varuna.rustify.player.PlaybackSpeed.Mood.NIGHTCORE to Res.string.mood_nightcore,
                            com.varuna.rustify.player.PlaybackSpeed.Mood.HALL to Res.string.mood_hall,
                        ).forEach { (mood, name) ->
                            val on = ps.snap(speed) == mood.speed && semitones == mood.semitones && reverb == mood.reverb
                            MjtChip(
                                selected = on,
                                onClick = {
                                    speed = if (on) 1f else mood.speed
                                    semitones = if (on) 0 else mood.semitones
                                    reverb = if (on) 0 else mood.reverb
                                    apply()
                                },
                                label = { Text(stringResource(name)) },
                            )
                        }
                    }
                    Text(stringResource(Res.string.playback_speed_value, formatSpeed(ps.snap(speed))), color = colors.textPrimary)
                    Slider(
                        value = speed,
                        onValueChange = { speed = ps.step(it) },
                        onValueChangeFinished = { apply() },
                        valueRange = ps.MIN_SPEED..ps.MAX_SPEED,
                        steps = ((ps.MAX_SPEED - ps.MIN_SPEED) / ps.SPEED_STEP).toInt() - 1,
                    )
                    Text(
                        stringResource(Res.string.playback_pitch_value, if (semitones > 0) "+$semitones" else "$semitones"),
                        color = colors.textPrimary,
                    )
                    Slider(
                        value = semitones.toFloat(),
                        onValueChange = { semitones = it.toInt() },
                        onValueChangeFinished = { apply() },
                        valueRange = -ps.MAX_SEMITONES.toFloat()..ps.MAX_SEMITONES.toFloat(),
                        steps = ps.MAX_SEMITONES * 2 - 1,
                    )
                    Text(stringResource(Res.string.playback_reverb_value, reverb), color = colors.textPrimary)
                    Slider(
                        value = reverb.toFloat(),
                        onValueChange = { reverb = it.roundToInt() },
                        onValueChangeFinished = { apply() },
                        valueRange = 0f..100f,
                    )
                    Text(stringResource(Res.string.playback_speed_desc), color = colors.textMuted, fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) {
                    Text(stringResource(Res.string.settings_close), color = colors.primary)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = changed,
                    onClick = { speed = 1f; semitones = 0; reverb = 0; apply() },
                ) { Text(stringResource(Res.string.playback_speed_reset), color = if (changed) colors.textPrimary else colors.textMuted) }
            },
        )
    }
}

/** 1.25 → "1.25", 1.5 → "1.5", 2 → "2". */
private fun formatSpeed(speed: Float): String =
    formatTrimmed(speed.toDouble(), 2)
