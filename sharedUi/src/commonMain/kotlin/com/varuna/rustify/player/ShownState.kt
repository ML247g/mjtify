package com.varuna.rustify.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.combine

/**
 * [PlayerController.state] for something drawn. While the app is not on screen (the phone's off, the
 * window minimised) the song's clock is left out: Compose goes on composing a stopped activity, and with
 * the screen off the miniplayer was laid out again twice a second for as long as the music played.
 * What else changes still arrives, since screens act on it (the song they follow, the DJ's queue).
 */
@Composable
fun PlayerController.shownState(): State<AudioPlayerState> {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    return produceState(state.value, this, lifecycle) {
        combine(state, lifecycle.currentStateFlow) { now, stage -> now to stage.isAtLeast(Lifecycle.State.STARTED) }
            .collect { (now, shown) -> if (shown || !now.sameButTheClock(value)) value = now }
    }
}

/**
 * [shownState] stripped of the 2 Hz playback clock (`positionMs` and `bufferPercent`) using
 * structural equality, so root screens like `TrackScreen` only recompose when track metadata,
 * queue, play/pause, buffering, error, shuffle, or repeat actually change.
 */
@Composable
fun PlayerController.structuralState(): State<AudioPlayerState> {
    val raw = shownState()
    return remember(raw) {
        derivedStateOf(structuralEqualityPolicy()) { raw.value.withoutClock() }
    }
}

/** Strips clock fields that tick at 2 Hz so structural comparisons ignore progress updates. */
internal fun AudioPlayerState.withoutClock(): AudioPlayerState =
    copy(positionMs = 0L, bufferPercent = 0)

/** Whether nothing but where the song is, and how much of it has loaded, sets the two apart. */
internal fun AudioPlayerState.sameButTheClock(other: AudioPlayerState): Boolean =
    copy(positionMs = other.positionMs, bufferPercent = other.bufferPercent) == other
