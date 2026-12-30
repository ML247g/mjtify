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
 * Every single field is wired directly to Haze 2.3.0 optics, Compose surfaces and DesignTokens —
 * zero decorative controls. All ranges are clamped inside safe WCAG-preserving bounds.
 */
@Serializable
@Immutable
data class LiquidGlassConfig(
    val blurRadiusDp: Float = 26f,
    val refractionStrength: Float = 0.62f,
    val dockOpacity: Float = 0.70f,
    val cardOpacity: Float = 0.66f,
    val vibrancy: Float = 1.20f,
    val borderGlow: Float = 0.60f,
    val specularIntensity: Float = 0.68f,
    val shadowIntensity: Float = 0.45f,
    val frostedTexture: Float = 0f,
    val surfaceTint: Float = 0.14f,
    val tintMode: String = TINT_ACCENT,
    val cornerRadiusDp: Float = 24f,
    val applyToDocks: Boolean = true,
    val applyToCards: Boolean = true,
    val applyToOverlays: Boolean = true,
    val respectBatterySaver: Boolean = true,
) {
    /**
     * Clamps every finite numeric parameter into its safe range and substitutes safe defaults
     * for non-finite values (`NaN`, `Infinity`, `-Infinity`) or invalid tint modes.
     */
    fun clamped(): LiquidGlassConfig {
        val def = Default
        return copy(
            blurRadiusDp = blurRadiusDp.clampFinite(def.blurRadiusDp, MIN_BLUR_DP, MAX_BLUR_DP),
            refractionStrength = refractionStrength.clampFinite(def.refractionStrength, 0f, 1f),
            dockOpacity = dockOpacity.clampFinite(def.dockOpacity, MIN_OPACITY, MAX_OPACITY),
            cardOpacity = cardOpacity.clampFinite(def.cardOpacity, MIN_OPACITY, MAX_OPACITY),
            vibrancy = vibrancy.clampFinite(def.vibrancy, MIN_VIBRANCY, MAX_VIBRANCY),
            borderGlow = borderGlow.clampFinite(def.borderGlow, 0f, 1f),
            specularIntensity = specularIntensity.clampFinite(def.specularIntensity, 0f, 1f),
            shadowIntensity = shadowIntensity.clampFinite(def.shadowIntensity, 0f, 1f),
            frostedTexture = frostedTexture.clampFinite(def.frostedTexture, 0f, MAX_FROST),
            surfaceTint = surfaceTint.clampFinite(def.surfaceTint, 0f, MAX_TINT),
            tintMode = if (tintMode in TINT_MODES) tintMode else def.tintMode,
            cornerRadiusDp = cornerRadiusDp.clampFinite(def.cornerRadiusDp, MIN_RADIUS_DP, MAX_RADIUS_DP),
        )
    }

    /** Returns true iff every numeric parameter is finite and inside its valid range, and tintMode is known. */
    fun isValid(): Boolean =
        blurRadiusDp.isFinite() && blurRadiusDp in MIN_BLUR_DP..MAX_BLUR_DP &&
            refractionStrength.isFinite() && refractionStrength in 0f..1f &&
            dockOpacity.isFinite() && dockOpacity in MIN_OPACITY..MAX_OPACITY &&
            cardOpacity.isFinite() && cardOpacity in MIN_OPACITY..MAX_OPACITY &&
            vibrancy.isFinite() && vibrancy in MIN_VIBRANCY..MAX_VIBRANCY &&
            borderGlow.isFinite() && borderGlow in 0f..1f &&
            specularIntensity.isFinite() && specularIntensity in 0f..1f &&
            shadowIntensity.isFinite() && shadowIntensity in 0f..1f &&
            frostedTexture.isFinite() && frostedTexture in 0f..MAX_FROST &&
            surfaceTint.isFinite() && surfaceTint in 0f..MAX_TINT &&
            tintMode in TINT_MODES &&
            cornerRadiusDp.isFinite() && cornerRadiusDp in MIN_RADIUS_DP..MAX_RADIUS_DP

    /**
     * Sanitizes a configuration read from disk: any `NaN`, `Infinity`, `-Infinity`, negative,
     * zero (when min > 0), or out-of-range value falls back to [Default]'s safe value.
     */
    fun sanitizeLoaded(): LiquidGlassConfig {
        val def = Default
        return copy(
            blurRadiusDp = blurRadiusDp.sanitizeLoadedField(def.blurRadiusDp, MIN_BLUR_DP, MAX_BLUR_DP),
            refractionStrength = refractionStrength.sanitizeLoadedField(def.refractionStrength, 0f, 1f),
            dockOpacity = dockOpacity.sanitizeLoadedField(def.dockOpacity, MIN_OPACITY, MAX_OPACITY),
            cardOpacity = cardOpacity.sanitizeLoadedField(def.cardOpacity, MIN_OPACITY, MAX_OPACITY),
            vibrancy = vibrancy.sanitizeLoadedField(def.vibrancy, MIN_VIBRANCY, MAX_VIBRANCY),
            borderGlow = borderGlow.sanitizeLoadedField(def.borderGlow, 0f, 1f),
            specularIntensity = specularIntensity.sanitizeLoadedField(def.specularIntensity, 0f, 1f),
            shadowIntensity = shadowIntensity.sanitizeLoadedField(def.shadowIntensity, 0f, 1f),
            frostedTexture = frostedTexture.sanitizeLoadedField(def.frostedTexture, 0f, MAX_FROST),
            surfaceTint = surfaceTint.sanitizeLoadedField(def.surfaceTint, 0f, MAX_TINT),
            tintMode = if (tintMode in TINT_MODES) tintMode else def.tintMode,
            cornerRadiusDp = cornerRadiusDp.sanitizeLoadedField(def.cornerRadiusDp, MIN_RADIUS_DP, MAX_RADIUS_DP),
        )
    }

    private fun Float.clampFinite(default: Float, min: Float, max: Float): Float =
        if (isFinite()) coerceIn(min, max) else default

    private fun Float.sanitizeLoadedField(default: Float, min: Float, max: Float): Float =
        if (isFinite() && this in min..max) this else default

    companion object {
        const val MIN_BLUR_DP = 6f
        const val MAX_BLUR_DP = 36f
        const val MIN_OPACITY = 0.36f
        const val MAX_OPACITY = 0.94f
        const val MIN_VIBRANCY = 0.75f
        const val MAX_VIBRANCY = 1.80f
        const val MAX_FROST = 0.40f
        const val MAX_TINT = 0.38f
        const val MIN_RADIUS_DP = 12f
        const val MAX_RADIUS_DP = 32f

        const val TINT_ACCENT = "accent"
        const val TINT_NEUTRAL = "neutral"
        const val TINT_COOL = "cool"
        const val TINT_WARM = "warm"
        val TINT_MODES = listOf(TINT_ACCENT, TINT_NEUTRAL, TINT_COOL, TINT_WARM)

        val Default = LiquidGlassConfig()
    }
}

/** Curated presets configuring real [LiquidGlassConfig] optics in one tap. */
enum class LiquidGlassPreset(val id: String, val config: LiquidGlassConfig) {
    CRYSTAL("crystal", LiquidGlassConfig.Default),
    FROSTED(
        "frosted",
        LiquidGlassConfig(
            blurRadiusDp = 32f,
            refractionStrength = 0.32f,
            dockOpacity = 0.74f,
            cardOpacity = 0.70f,
            vibrancy = 1.05f,
            borderGlow = 0.48f,
            specularIntensity = 0.42f,
            shadowIntensity = 0.52f,
            frostedTexture = 0.18f,
            surfaceTint = 0.12f,
            tintMode = LiquidGlassConfig.TINT_NEUTRAL,
            cornerRadiusDp = 24f,
        ),
    ),
    ULTRA_CLEAR(
        "ultra_clear",
        LiquidGlassConfig(
            blurRadiusDp = 12f,
            refractionStrength = 0.90f,
            dockOpacity = 0.38f,
            cardOpacity = 0.36f,
            vibrancy = 1.55f,
            borderGlow = 0.78f,
            specularIntensity = 0.88f,
            shadowIntensity = 0.34f,
            frostedTexture = 0f,
            surfaceTint = 0.16f,
            tintMode = LiquidGlassConfig.TINT_ACCENT,
            cornerRadiusDp = 26f,
        ),
    ),
    HIGH_CONTRAST(
        "high_contrast",
        LiquidGlassConfig(
            blurRadiusDp = 20f,
            refractionStrength = 0.25f,
            dockOpacity = 0.88f,
            cardOpacity = 0.86f,
            vibrancy = 0.95f,
            borderGlow = 0.80f,
            specularIntensity = 0.28f,
            shadowIntensity = 0.65f,
            frostedTexture = 0f,
            surfaceTint = 0.08f,
            tintMode = LiquidGlassConfig.TINT_NEUTRAL,
            cornerRadiusDp = 20f,
        ),
    ),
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

/** Selectable bottom navigation bar layout styles (persisted immediately). */
enum class NavBarStyle(val key: String) {
    COMPACT_CAPSULE("compact_capsule"),
    ULTRA_COMPACT("ultra_compact"),
    STANDARD("standard");

    companion object {
        fun fromKey(key: String?): NavBarStyle? = entries.firstOrNull { it.key == key }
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
    val vibrancy: Float = 1f,
    val shadowIntensity: Float = 0f,
    val frostedTexture: Float = 0f,
    val refractionStrength: Float = 0f,
    val glassOnDocks: Boolean = true,
    val glassOnCards: Boolean = true,
    val glassOnOverlays: Boolean = true,
    val tintOverride: Color? = null,
    val batterySaverActive: Boolean = false,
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
