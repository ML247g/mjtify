package com.varuna.rustify.player

import androidx.compose.ui.graphics.Color
import com.varuna.rustify.bridge.FullTrack
import com.varuna.rustify.ui.theme.design.ContrastUtils
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class Phase4PlayerControlsTest {
    private val sampleTrack = FullTrack(id = "t1", name = "Song", durationMs = 180_000)

    @Test
    fun withoutClockIgnoresTwoHzPositionAndBufferTicks() {
        val base = AudioPlayerState(
            currentTrack = sampleTrack,
            isPlaying = true,
            positionMs = 10_000L,
            durationMs = 180_000L,
            bufferPercent = 12,
        )
        val ticked = base.copy(positionMs = 45_500L, bufferPercent = 87)
        assertEquals(base.withoutClock(), ticked.withoutClock())
    }

    @Test
    fun withoutClockDetectsMeaningfulStructuralChanges() {
        val base = AudioPlayerState(
            currentTrack = sampleTrack,
            isPlaying = true,
            isShuffle = false,
            isRepeat = false,
            isBuffering = false,
            isError = false,
            queue = listOf(sampleTrack),
            positionMs = 10_000L,
            bufferPercent = 20,
        )
        assertNotEquals(base.withoutClock(), base.copy(isPlaying = false).withoutClock())
        assertNotEquals(base.withoutClock(), base.copy(isShuffle = true).withoutClock())
        assertNotEquals(base.withoutClock(), base.copy(isRepeat = true).withoutClock())
        assertNotEquals(base.withoutClock(), base.copy(isBuffering = true).withoutClock())
        assertNotEquals(base.withoutClock(), base.copy(isError = true).withoutClock())
        assertNotEquals(base.withoutClock(), base.copy(currentTrack = sampleTrack.copy(id = "t2")).withoutClock())
        assertNotEquals(base.withoutClock(), base.copy(queue = emptyList()).withoutClock())
    }

    @Test
    fun adaptiveCoverAccentAlwaysMeetsWcagContrast() {
        val extremeCovers = listOf(
            Color.Black,
            Color.White,
            Color(0xFF1A1A1A),
            Color(0xFFEEEEEE),
            Color(0xFFFF00AA),
            Color(0xFF00FF66),
            Color(0xFF001188),
        )
        val backgrounds = listOf(Color(0xFF0E0C16), Color.Black, Color(0xFFF7F5FC))
        for (bg in backgrounds) {
            for (cover in extremeCovers) {
                val safe = ContrastUtils.ensureContrast(cover, bg)
                val ratio = ContrastUtils.contrastRatio(safe, bg)
                assertTrue(ratio >= ContrastUtils.MIN_TEXT_CONTRAST, "cover=$cover bg=$bg ratio=$ratio")
                val onSafe = ContrastUtils.bestOnColor(safe)
                val onRatio = ContrastUtils.contrastRatio(onSafe, safe)
                assertTrue(onRatio >= ContrastUtils.MIN_TEXT_CONTRAST, "onSafe=$onSafe safe=$safe ratio=$onRatio")
            }
        }
    }
}
