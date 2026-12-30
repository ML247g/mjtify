package com.varuna.rustify.ui.theme.design

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Lightweight single-pass optical lens / Fresnel rim brush for Liquid Glass surfaces.
 *
 * - Android 13+ (API 33+): backed by an AGSL `RuntimeShader` computing exact rounded-box SDF,
 *   curved bevel lens refraction, directional Fresnel rim (top crisp, sides faded, subtle bottom
 *   bounce), subtle chromatic edge dispersion and spring press bloom.
 * - API 31–32 / API 29–30 / non-Android: returns `null`, falling back cleanly to Compose's
 *   procedural directional Fresnel gradients + Haze blur where supported.
 */
expect fun createLiquidGlassOpticalBrush(
    widthPx: Float,
    heightPx: Float,
    cornerRadiusPx: Float,
    refractionStrength: Float,
    specularIntensity: Float,
    rimIntensity: Float,
    pressProgress: Float,
    tintColor: Color,
    isDark: Boolean,
): Brush?
