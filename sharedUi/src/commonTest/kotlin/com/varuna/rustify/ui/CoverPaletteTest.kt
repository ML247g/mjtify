package com.varuna.rustify.ui

import androidx.compose.ui.graphics.Color
import com.varuna.rustify.ui.theme.design.BrightnessMode
import com.varuna.rustify.ui.theme.design.ContrastUtils
import com.varuna.rustify.ui.theme.design.ThemeMode
import com.varuna.rustify.ui.theme.design.buildDesignTokens
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CoverPaletteTest {
    private fun saturationOf(c: Color): Float {
        val max = maxOf(c.red, c.green, c.blue)
        val min = minOf(c.red, c.green, c.blue)
        val delta = max - min
        val l = (max + min) * 0.5f
        return if (delta == 0f) 0f else (delta / (1f - abs(2f * l - 1f))).coerceIn(0f, 1f)
    }

    private fun checkNeutral(label: String, pixels: IntArray) {
        for (isDark in listOf(true, false)) {
            val palette = analyzeCoverPixels(pixels, coreAccentRgb = null, isDark = isDark)
            assertTrue(palette.isMonochrome, "$label (dark=$isDark) should be monochrome")
            assertTrue(saturationOf(palette.accent) < 0.08f, "$label accent should be neutral, got ${palette.accent}")
            assertTrue(saturationOf(palette.backdropPrimary) < 0.08f, "$label backdropPrimary should be neutral")
            assertTrue(saturationOf(palette.backdropSecondary) < 0.08f, "$label backdropSecondary should be neutral")
            assertTrue(saturationOf(palette.backdropTertiary) < 0.08f, "$label backdropTertiary should be neutral")

            val bg = buildDesignTokens(
                mode = ThemeMode.LIQUID_GLASS,
                brightness = if (isDark) BrightnessMode.DARK else BrightnessMode.LIGHT,
                systemInDark = isDark,
                accent = Color(0xFF7958EB),
                isOledBlack = false,
                hardwareBlurAvailable = true,
            ).colors.background
            val ratio = ContrastUtils.contrastRatio(palette.accent, bg)
            assertTrue(ratio >= ContrastUtils.MIN_TEXT_CONTRAST, "$label (dark=$isDark) contrast $ratio < 4.5")
        }
    }

    @Test
    fun pureBlackCoverUsesNeutralPalette() {
        val pixels = IntArray(64) { 0xFF000000.toInt() }
        checkNeutral("pureBlack", pixels)
    }

    @Test
    fun pureWhiteCoverUsesNeutralPalette() {
        val pixels = IntArray(64) { 0xFFFFFFFF.toInt() }
        checkNeutral("pureWhite", pixels)
    }

    @Test
    fun blackAndWhiteCheckerboardUsesNeutralPalette() {
        val pixels = IntArray(64) { idx -> if (idx % 2 == 0) 0xFF050505.toInt() else 0xFFFAFAFA.toInt() }
        checkNeutral("checkerboard", pixels)
    }

    @Test
    fun greyscaleGradientUsesNeutralPalette() {
        val pixels = IntArray(64) { idx ->
            val v = (idx * 4).coerceIn(0, 255)
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        checkNeutral("greyGradient", pixels)
    }

    @Test
    fun chromaticCoverPreservesRealHue() {
        val redPixels = IntArray(64) { 0xFFD82B36.toInt() }
        val redPalette = analyzeCoverPixels(redPixels, coreAccentRgb = 0xD82B36, isDark = true)
        assertFalse(redPalette.isMonochrome)
        assertTrue(redPalette.accent.red > redPalette.accent.blue && redPalette.accent.red > redPalette.accent.green)

        val bluePixels = IntArray(64) { 0xFF1F6FE5.toInt() }
        val bluePalette = analyzeCoverPixels(bluePixels, coreAccentRgb = null, isDark = true)
        assertFalse(bluePalette.isMonochrome)
        assertTrue(bluePalette.accent.blue > bluePalette.accent.red)
    }
}
