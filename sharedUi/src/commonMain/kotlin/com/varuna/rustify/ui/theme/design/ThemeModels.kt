package com.varuna.rustify.ui.theme.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.serialization.Serializable

/**
 * User-tunable optical parameters for [ThemeMode.LIQUID_GLASS].
 * All ranges are clamped inside safe WCAG-preserving bounds.
 */
@Serializable
@Immutable
data class LiquidGlassConfig(
    val blurRadiusDp: Float = 22f,
    val surfaceOpacity: Float = 0.62f,
    val borderGlow: Float = 0.48f,
    val surfaceTint: Float = 0.14f,
    val cornerRadiusDp: Float = 24f,
) {
    fun clamped(): LiquidGlassConfig = copy(
        blurRadiusDp = blurRadiusDp.coerceIn(MIN_BLUR_DP, MAX_BLUR_DP),
        surfaceOpacity = surfaceOpacity.coerceIn(MIN_OPACITY, MAX_OPACITY),
        borderGlow = borderGlow.coerceIn(0f, 1f),
        surfaceTint = surfaceTint.coerceIn(0f, MAX_TINT),
        cornerRadiusDp = cornerRadiusDp.coerceIn(MIN_RADIUS_DP, MAX_RADIUS_DP),
    )

    companion object {
        const val MIN_BLUR_DP = 8f
        const val MAX_BLUR_DP = 36f
        const val MIN_OPACITY = 0.42f
        const val MAX_OPACITY = 0.92f
        const val MAX_TINT = 0.38f
        const val MIN_RADIUS_DP = 12f
        const val MAX_RADIUS_DP = 32f

        val Default = LiquidGlassConfig()
    }
}

/**
 * The three complete visual systems selectable in hot across mjtify.
 * All three share the exact same ViewModels, state, actions and navigation contracts.
 */
enum class ThemeMode(val key: String) {
    /** Material 3 / Material 3 Expressive with dynamic colors and adaptive tonal surfaces. */
    MATERIAL_YOU("material_you"),

    /** Translucent layered glass with real-time refraction/blur on API 31+ and clean fallback on API < 31. */
    LIQUID_GLASS("liquid_glass"),

    /** Original cohesive mjtify design language blending Material structure with selective glass depth. */
    MATERIAL_GLASS("material_glass");

    companion object {
        fun fromKey(key: String?): ThemeMode? = entries.firstOrNull { it.key == key }
    }
}

/** User-selectable brightness mode resolved against the OS setting when set to [SYSTEM]. */
enum class BrightnessMode(val key: String) {
    SYSTEM("system"),
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromKey(key: String?): BrightnessMode? = entries.firstOrNull { it.key == key }
    }
}

/** Semantic surface hierarchy shared by [MjtSurface] and legacy glass modifiers. */
enum class SurfaceTier {
    DOCK,
    CARD,
    CHIP,
    SHEET,
    DIALOG,
    MENU,
    TOP_BAR,
}

/** Optional dynamic tonal colors supplied by the platform (e.g. Android 12+ Material You). */
@Immutable
data class SystemColorTokens(
    val primary: Color,
    val secondary: Color = primary,
    val tertiary: Color = primary,
    val neutralBackground: Color? = null,
    val neutralSurface: Color? = null,
)

/** Complete semantic color contract guaranteeing WCAG >= 4.5:1 on every primary pairing. */
@Immutable
data class ColorTokens(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val containerLowest: Color,
    val containerLow: Color,
    val container: Color,
    val containerHigh: Color,
    val containerHighest: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val outline: Color,
    val outlineVariant: Color,
    val divider: Color,
    val error: Color,
    val onError: Color,
    val success: Color,
    val warning: Color,
    val dockBackground: Color,
    val dockBorder: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val chipBackground: Color,
    val chipBorder: Color,
    val sheetContainer: Color,
    val menuContainer: Color,
    val dialogContainer: Color,
    val topBarContainer: Color,
    val scrim: Color,
    val ambientOrbSecondary: Color,
)

/** Typography tokens calibrated for music metadata and hierarchy per visual system. */
@Immutable
data class TypeTokens(
    val material: Typography,
    val displayWeight: FontWeight = FontWeight.Bold,
    val titleWeight: FontWeight = FontWeight.SemiBold,
    val labelWeight: FontWeight = FontWeight.Medium,
)

/** Spacing and touch-target invariants shared across all three visual systems. */
@Immutable
data class SpaceTokens(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val screenHorizontal: Dp = 16.dp,
    val cardPadding: Dp = 16.dp,
    val sectionGap: Dp = 20.dp,
    val listItemGap: Dp = 8.dp,
    val minTouchTarget: Dp = 48.dp,
)

/** Distinct corner geometries differentiating Material You, Liquid Glass and Material Glass. */
@Immutable
data class ShapeTokens(
    val xs: Shape,
    val sm: Shape,
    val md: Shape,
    val lg: Shape,
    val xl: Shape,
    val dock: Shape,
    val dockRadius: Dp,
    val card: Shape,
    val cardRadius: Dp,
    val chip: Shape,
    val chipRadius: Dp,
    val sheet: Shape,
    val dialog: Shape,
    val menu: Shape,
    val button: Shape,
    val material: Shapes,
) {
    companion object {
        fun rounded(
            xs: Dp,
            sm: Dp,
            md: Dp,
            lg: Dp,
            xl: Dp,
            dock: Dp,
            card: Dp,
            chip: Dp,
            sheet: Dp,
            dialog: Dp,
            menu: Dp,
            button: Dp,
            pillChip: Boolean = false,
            pillButton: Boolean = false,
        ): ShapeTokens = ShapeTokens(
            xs = RoundedCornerShape(xs),
            sm = RoundedCornerShape(sm),
            md = RoundedCornerShape(md),
            lg = RoundedCornerShape(lg),
            xl = RoundedCornerShape(xl),
            dock = RoundedCornerShape(dock),
            dockRadius = dock,
            card = RoundedCornerShape(card),
            cardRadius = card,
            chip = if (pillChip) RoundedCornerShape(percent = 50) else RoundedCornerShape(chip),
            chipRadius = chip,
            sheet = RoundedCornerShape(topStart = sheet, topEnd = sheet),
            dialog = RoundedCornerShape(dialog),
            menu = RoundedCornerShape(menu),
            button = if (pillButton) RoundedCornerShape(percent = 50) else RoundedCornerShape(button),
            material = Shapes(
                extraSmall = RoundedCornerShape(xs),
                small = if (pillChip) RoundedCornerShape(percent = 50) else RoundedCornerShape(sm),
                medium = RoundedCornerShape(md),
                large = RoundedCornerShape(lg),
                extraLarge = RoundedCornerShape(xl),
            ),
        )
    }
}

/** Tonal elevation and border weight tokens per visual system. */
@Immutable
data class ElevationTokens(
    val none: Dp = 0.dp,
    val low: Dp = 1.dp,
    val medium: Dp = 3.dp,
    val high: Dp = 6.dp,
    val dock: Dp = 8.dp,
    val sheet: Dp = 8.dp,
    val dialog: Dp = 10.dp,
    val borderWidth: Dp = 1.dp,
    val rimWidth: Dp = 1.dp,
)

/** Optical surface controls, including explicit API < 31 translucent fallback behavior. */
@Immutable
data class SurfaceTokens(
    /** True only when real-time blur should be attached (Haze blur/glass on capable hardware). */
    val useBlur: Boolean,
    /** True only for full Haze Liquid Glass refraction with Fresnel rims/aberration. */
    val useGlassRefraction: Boolean,
    /** True when the root backdrop renders ambient cover glow or soft color orbs. */
    val useAmbientBackdrop: Boolean,
    /** True when a glass theme falls back to lightweight translucent fills (e.g. Android API < 31). */
    val useLightFallback: Boolean,
    val blurRadius: Dp,
    val dockAlpha: Float,
    val cardAlpha: Float,
    val chipAlpha: Float,
    val sheetAlpha: Float,
    val specularIntensity: Float,
    val rimIntensity: Float,
    val ambientResponse: Float,
    val chromaticAberration: Float,
    val ambientOrbAlpha: Float,
    val coverBackdropAlpha: Float,
    val activeTintAlpha: Float,
    val inactiveTintAlpha: Float,
    val surfaceTintAlpha: Float = 0f,
)

/** Motion durations and spring feel calibrated for each visual system. */
@Immutable
data class MotionTokens(
    val quickMs: Int = 140,
    val standardMs: Int = 220,
    val emphasizedMs: Int = 340,
    val themeTransitionMs: Int = 180,
    val springDamping: Float = 0.84f,
    val springStiffness: Float = 380f,
)

/** Interaction state opacity tokens. */
@Immutable
data class StateTokens(
    val pressedAlpha: Float = 0.14f,
    val hoverAlpha: Float = 0.08f,
    val focusAlpha: Float = 0.16f,
    val disabledContentAlpha: Float = 0.38f,
    val disabledContainerAlpha: Float = 0.12f,
    val selectedContainerAlpha: Float = 0.24f,
)

/** Root immutable design-token bundle exposed via [LocalDesignTokens]. */
@Immutable
data class DesignTokens(
    val mode: ThemeMode,
    val brightness: BrightnessMode,
    val isDark: Boolean,
    val isOledBlack: Boolean,
    val hardwareBlurAvailable: Boolean,
    val colors: ColorTokens,
    val typography: TypeTokens,
    val spacing: SpaceTokens,
    val shapes: ShapeTokens,
    val elevation: ElevationTokens,
    val surfaces: SurfaceTokens,
    val motion: MotionTokens,
    val states: StateTokens,
)

/** CompositionLocal providing the active immutable [DesignTokens] across all screens. */
val LocalDesignTokens = compositionLocalOf { defaultDesignTokens() }
