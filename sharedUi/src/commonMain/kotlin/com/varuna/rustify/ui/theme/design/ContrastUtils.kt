package com.varuna.rustify.ui.theme.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import com.varuna.rustify.ui.theme.BrandPalette
import kotlin.math.pow

/**
 * Pure WCAG 2.1 contrast helpers in `commonMain`, used both by [buildDesignTokens] to guarantee
 * readable dynamic accents and by unit tests to verify every theme palette mathematically.
 */
object ContrastUtils {
    const val MIN_TEXT_CONTRAST = 4.5
    const val MIN_LARGE_TEXT_CONTRAST = 3.0

    /** Linearized sRGB channel according to WCAG 2.1. */
    private fun linearize(channel: Float): Double {
        val c = channel.toDouble().coerceIn(0.0, 1.0)
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    /** Relative luminance of an opaque color (0.0 black .. 1.0 white). */
    fun relativeLuminance(color: Color): Double =
        0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)

    /** WCAG 2.1 contrast ratio (1.0 .. 21.0) between [foreground] and opaque [background]. */
    fun contrastRatio(foreground: Color, background: Color): Double {
        val fg = if (foreground.alpha < 1f) foreground.compositeOver(background) else foreground
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(background)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    /**
     * Picks the candidate color with stronger contrast against [background], falling back to pure
     * black or white if neither custom candidate reaches [minRatio].
     */
    fun bestOnColor(
        background: Color,
        darkCandidate: Color = BrandPalette.OnLavender,
        lightCandidate: Color = Color.White,
        minRatio: Double = MIN_TEXT_CONTRAST,
    ): Color {
        val darkRatio = contrastRatio(darkCandidate, background)
        val lightRatio = contrastRatio(lightCandidate, background)
        val chosen = if (darkRatio >= lightRatio) darkCandidate else lightCandidate
        if (contrastRatio(chosen, background) >= minRatio) return chosen
        val blackRatio = contrastRatio(Color.Black, background)
        val whiteRatio = contrastRatio(Color.White, background)
        return if (blackRatio >= whiteRatio) Color.Black else Color.White
    }

    /**
     * Adjusts [foreground] toward white (on dark backgrounds) or black (on light backgrounds)
     * until it reaches at least [minRatio] against [background], preserving hue when possible.
     */
    fun ensureContrast(
        foreground: Color,
        background: Color,
        minRatio: Double = MIN_TEXT_CONTRAST,
    ): Color {
        val opaque = if (foreground.alpha < 1f) foreground.compositeOver(background) else foreground
        if (contrastRatio(opaque, background) >= minRatio) return opaque
        val target = if (relativeLuminance(background) < 0.5) Color.White else Color.Black
        var low = 0f
        var high = 1f
        var best = target
        repeat(16) {
            val mid = (low + high) * 0.5f
            val candidate = lerp(opaque, target, mid)
            if (contrastRatio(candidate, background) >= minRatio) {
                best = candidate
                high = mid
            } else {
                low = mid
            }
        }
        return best
    }

    /** Blends [tint] subtly over [base] to build cohesive tonal containers. */
    fun tonal(base: Color, tint: Color, amount: Float): Color = lerp(base, tint, amount.coerceIn(0f, 1f))
}
