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
 * Base colour palette sampled from the official mjtify crystal logo (`#000000` obsidian backdrop
 * and faceted amethyst/lavender prism ramp `#11062E` → `#3B1F96` → `#7958EB` → `#CFC4FA` → `#E7E1FD`).
 */
object BrandPalette {
    // Obsidian surfaces calibrated to the faceted crystal logo
    val ObsidianDeep = Color(0xFF0A0812)
    val ObsidianCanvas = Color(0xFF120D1F)
    val ObsidianSurface = Color(0xFF171226)
    val ObsidianSurfaceVariant = Color(0xFF241D3B)
    val ObsidianContainerLow = Color(0xFF120E1E)
    val ObsidianContainerHigh = Color(0xFF1D1730)
    val ObsidianContainerHighest = Color(0xFF2A2146)

    // Amethyst / lavender crystal ramp
    val LavenderShadow = Color(0xFF3B1F96)
    /** Deep amethyst tuned for WCAG >= 4.5:1 contrast on light surfaces. */
    val LavenderDeep = Color(0xFF5636C7)
    val LavenderRich = Color(0xFF7958EB)
    val LavenderCore = Color(0xFFC3B5FC)
    val LavenderBright = Color(0xFFCFC4FA)
    val LavenderSheen = Color(0xFFDCD3FD)
    val LavenderGlow = Color(0xFFE7E1FD)
    val OnLavender = Color(0xFF120B24)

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
