package com.varuna.rustify.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Canonical product identity constants for mjtify. */
object BrandIdentity {
    const val APP_NAME = "mjtify"
    const val REPO_URL = "https://github.com/ML247g/mjtify"
}

/**
 * Base colour palette sampled from the official mjtify logo (`#1D1A25` obsidian canvas and
 * pastel lavender equalizer-bar monogram ramp `#76679E`..`#E4DAFD`).
 */
object BrandPalette {
    // Obsidian surfaces
    val ObsidianDeep = Color(0xFF0E0C16)
    val ObsidianCanvas = Color(0xFF1D1A25)
    val ObsidianSurface = Color(0xFF1A1726)
    val ObsidianSurfaceVariant = Color(0xFF28243A)
    val ObsidianContainerLow = Color(0xFF151220)
    val ObsidianContainerHigh = Color(0xFF1E1A2E)
    val ObsidianContainerHighest = Color(0xFF2A2540)

    // Lavender monogram ramp
    val LavenderShadow = Color(0xFF76679E)
    /** Deep lavender tuned for WCAG >= 4.5:1 contrast on light surfaces (Phase 3 Material You). */
    val LavenderDeep = Color(0xFF5D4C8A)
    val LavenderRich = Color(0xFFB69EF6)
    val LavenderCore = Color(0xFFC3ACFA)
    val LavenderBright = Color(0xFFC9B3FC)
    val LavenderSheen = Color(0xFFDCCFFA)
    val LavenderGlow = Color(0xFFE4DAFD)
    val OnLavender = Color(0xFF12101B)

    // Text and outlines
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFC4C0D4)
    val TextMuted = Color(0xFF8E88A3)
    val Outline = Color(0x55FFFFFF)
    val OutlineVariant = Color(0x24FFFFFF)

    // Semantic feedback
    val Error = Color(0xFFFF6B6B)
    val Success = Color(0xFF64FFDA)
    val Warning = Color(0xFFFFB74D)
}

/** Material 3 typographic scale calibrated for music titles, artists and dense metadata. */
object BrandTypography {
    val MaterialTypography = Typography(
        displaySmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = 36.sp,
            lineHeight = 42.sp,
            letterSpacing = (-0.5).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            letterSpacing = (-0.25).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.SemiBold,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            letterSpacing = 0.sp,
        ),
        titleLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = 0.sp,
        ),
        titleMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.1.sp,
        ),
        titleSmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.1.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.25.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.15.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.25.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.1.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.3.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.4.sp,
        ),
    )
}

/** Pill-inspired rounded geometry derived from the mjtify monogram bars. */
object BrandShapes {
    val RadiusXs = 10.dp
    val RadiusSm = 14.dp
    val RadiusMd = 20.dp
    val RadiusLg = 24.dp
    val RadiusXl = 28.dp
    const val RadiusPillPercent = 50

    val MaterialShapes = Shapes(
        extraSmall = RoundedCornerShape(16.dp),
        small = RoundedCornerShape(RadiusPillPercent),
        medium = RoundedCornerShape(RadiusMd),
        large = RoundedCornerShape(RadiusLg),
        extraLarge = RoundedCornerShape(RadiusXl),
    )
}

/** Stroke weights, icon sizes and accessibility touch-target invariant for mjtify UI. */
object BrandIconography {
    val StrokeHairline = 1.dp
    val StrokeThin = 1.5.dp
    val StrokeRegular = 2.dp
    val StrokeEmphasis = 2.5.dp

    val IconSm = 18.dp
    val IconMd = 24.dp
    val IconLg = 28.dp
    val IconHero = 40.dp

    val MinTouchTarget = 48.dp
}
