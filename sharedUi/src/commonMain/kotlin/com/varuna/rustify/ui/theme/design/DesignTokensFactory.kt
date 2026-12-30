package com.varuna.rustify.ui.theme.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.varuna.rustify.ui.theme.BrandIconography
import com.varuna.rustify.ui.theme.BrandPalette
import com.varuna.rustify.ui.theme.BrandTypography

/** Default immutable token set used before the root theme binds platform preferences. */
fun defaultDesignTokens(): DesignTokens = buildDesignTokens(
    mode = ThemeMode.LIQUID_GLASS,
    brightness = BrightnessMode.DARK,
    systemInDark = true,
    accent = BrandPalette.LavenderCore,
    isOledBlack = false,
    hardwareBlurAvailable = true,
    systemColors = null,
)

/**
 * Pure deterministic factory generating complete, WCAG-verified [DesignTokens] for all
 * combinations of [ThemeMode], [BrightnessMode], OLED black, accent color, hardware blur support
 * and optional Android 12+ dynamic system colors.
 */
fun buildDesignTokens(
    mode: ThemeMode,
    brightness: BrightnessMode,
    systemInDark: Boolean,
    accent: Color,
    isOledBlack: Boolean,
    hardwareBlurAvailable: Boolean,
    systemColors: SystemColorTokens? = null,
    liquidGlassConfig: LiquidGlassConfig = LiquidGlassConfig.Default,
    batterySaverOn: Boolean = false,
): DesignTokens {
    val cfg = liquidGlassConfig.clamped()
    val isDark = when (brightness) {
        BrightnessMode.DARK -> true
        BrightnessMode.LIGHT -> false
        BrightnessMode.SYSTEM -> systemInDark
    }
    val effectiveOled = isDark && isOledBlack
    val resolvedPrimaryRaw = if (mode == ThemeMode.MATERIAL_YOU && systemColors != null) {
        systemColors.primary
    } else {
        accent
    }
    val resolvedSecondaryRaw = if (mode == ThemeMode.MATERIAL_YOU && systemColors != null) {
        systemColors.secondary
    } else {
        ContrastUtils.tonal(resolvedPrimaryRaw, if (isDark) BrandPalette.LavenderSheen else BrandPalette.LavenderDeep, 0.25f)
    }
    val resolvedTertiaryRaw = if (mode == ThemeMode.MATERIAL_YOU && systemColors != null) {
        systemColors.tertiary
    } else {
        ContrastUtils.tonal(resolvedPrimaryRaw, Color(0xFF7B61FF), 0.35f)
    }

    val surfaces = buildSurfaces(mode, isDark, effectiveOled, hardwareBlurAvailable, cfg, batterySaverOn, resolvedPrimaryRaw)
    val colors = buildColors(
        mode = mode,
        isDark = isDark,
        isOledBlack = effectiveOled,
        primaryRaw = resolvedPrimaryRaw,
        secondaryRaw = resolvedSecondaryRaw,
        tertiaryRaw = resolvedTertiaryRaw,
        systemColors = if (mode == ThemeMode.MATERIAL_YOU) systemColors else null,
        surfaces = surfaces,
    )
    val shapes = buildShapes(mode, cfg)
    val elevation = buildElevation(mode)
    val typography = buildTypography(mode)
    val spacing = buildSpacing(mode)
    val motion = buildMotion(mode)
    val states = buildStates(mode, isDark)

    return DesignTokens(
        mode = mode,
        brightness = brightness,
        isDark = isDark,
        isOledBlack = effectiveOled,
        hardwareBlurAvailable = hardwareBlurAvailable,
        colors = colors,
        typography = typography,
        spacing = spacing,
        shapes = shapes,
        elevation = elevation,
        surfaces = surfaces,
        motion = motion,
        states = states,
    )
}

private fun buildSurfaces(
    mode: ThemeMode,
    isDark: Boolean,
    oled: Boolean,
    hardwareBlurAvailable: Boolean,
    cfg: LiquidGlassConfig,
    batterySaverOn: Boolean,
    primaryRaw: Color,
): SurfaceTokens = when (mode) {
    ThemeMode.MATERIAL_YOU -> SurfaceTokens(
        useBlur = false,
        useGlassRefraction = false,
        useAmbientBackdrop = false,
        useLightFallback = false,
        blurRadius = 0.dp,
        dockAlpha = 1f,
        cardAlpha = 1f,
        chipAlpha = 1f,
        sheetAlpha = 1f,
        specularIntensity = 0f,
        rimIntensity = 0f,
        ambientResponse = 0f,
        chromaticAberration = 0f,
        ambientOrbAlpha = 0f,
        coverBackdropAlpha = 0f,
        activeTintAlpha = if (isDark) 0.24f else 0.16f,
        inactiveTintAlpha = if (isDark) 0.08f else 0.05f,
    )

    ThemeMode.LIQUID_GLASS -> {
        val batteryReduced = batterySaverOn && cfg.respectBatterySaver
        val realBlur = hardwareBlurAvailable && !batteryReduced
        val oledBoost = if (oled) 0.10f else 0f
        val tintColor = when (cfg.tintMode) {
            LiquidGlassConfig.TINT_NEUTRAL -> Color(0xFF9E9E9E)
            LiquidGlassConfig.TINT_COOL -> Color(0xFF64B5F6)
            LiquidGlassConfig.TINT_WARM -> Color(0xFFFFB74D)
            else -> primaryRaw
        }
        SurfaceTokens(
            useBlur = realBlur,
            useGlassRefraction = realBlur,
            useAmbientBackdrop = !batteryReduced,
            useLightFallback = !realBlur,
            blurRadius = if (realBlur) cfg.blurRadiusDp.dp else 0.dp,
            dockAlpha = when {
                !cfg.applyToDocks -> 0.96f
                !realBlur -> maxOf(cfg.dockOpacity + 0.18f, 0.86f).coerceAtMost(0.96f)
                else -> (cfg.dockOpacity + oledBoost + if (isDark) 0.02f else 0.08f).coerceIn(LiquidGlassConfig.MIN_OPACITY, 0.96f)
            },
            cardAlpha = when {
                !cfg.applyToCards -> 0.96f
                !realBlur -> maxOf(cfg.cardOpacity + 0.16f, 0.84f).coerceAtMost(0.96f)
                else -> (cfg.cardOpacity + oledBoost).coerceIn(LiquidGlassConfig.MIN_OPACITY, 0.94f)
            },
            chipAlpha = when {
                !cfg.applyToCards -> 0.94f
                !realBlur -> maxOf(cfg.cardOpacity + 0.10f, 0.78f).coerceAtMost(0.94f)
                else -> (cfg.cardOpacity + oledBoost - 0.05f).coerceIn(LiquidGlassConfig.MIN_OPACITY, 0.90f)
            },
            sheetAlpha = if (!cfg.applyToOverlays) 0.97f else if (oled) 0.92f else (cfg.cardOpacity + 0.24f).coerceIn(0.76f, 0.96f),
            specularIntensity = if (realBlur) cfg.specularIntensity else (cfg.specularIntensity * 0.35f).coerceIn(0f, 0.4f),
            rimIntensity = cfg.borderGlow.coerceIn(0f, 1f),
            ambientResponse = if (realBlur) (0.14f + cfg.vibrancy * 0.14f).coerceIn(0.1f, 0.45f) else 0f,
            chromaticAberration = if (realBlur) (0.04f + cfg.refractionStrength * 0.24f).coerceIn(0f, 0.30f) else 0f,
            ambientOrbAlpha = if (batteryReduced) 0f else if (oled) 0.08f else ((if (isDark) 0.18f else 0.14f) * (cfg.vibrancy / 1.15f)).coerceIn(0.08f, 0.34f),
            coverBackdropAlpha = if (oled) 0.12f else ((if (isDark) 0.24f else 0.14f) * (cfg.vibrancy / 1.15f)).coerceIn(0.10f, 0.40f),
            activeTintAlpha = if (isDark) 0.28f else 0.20f,
            inactiveTintAlpha = (if (isDark) 0.04f else 0.03f) + cfg.surfaceTint * 0.35f,
            surfaceTintAlpha = cfg.surfaceTint,
            vibrancy = cfg.vibrancy,
            shadowIntensity = cfg.shadowIntensity,
            frostedTexture = cfg.frostedTexture,
            refractionStrength = if (realBlur) cfg.refractionStrength else (cfg.refractionStrength * 0.35f).coerceIn(0f, 0.35f),
            glassOnDocks = cfg.applyToDocks,
            glassOnCards = cfg.applyToCards,
            glassOnOverlays = cfg.applyToOverlays,
            tintOverride = tintColor,
            batterySaverActive = batteryReduced,
        )
    }

    ThemeMode.MATERIAL_GLASS -> {
        val realBlur = hardwareBlurAvailable
        SurfaceTokens(
            useBlur = realBlur,
            useGlassRefraction = false,
            useAmbientBackdrop = true,
            useLightFallback = !realBlur,
            blurRadius = if (realBlur) 18.dp else 0.dp,
            dockAlpha = when {
                !realBlur -> if (oled) 0.94f else if (isDark) 0.92f else 0.94f
                oled -> 0.82f
                isDark -> 0.74f
                else -> 0.86f
            },
            cardAlpha = if (oled) 0.90f else if (isDark) 0.82f else 0.88f,
            chipAlpha = if (oled) 0.86f else if (isDark) 0.78f else 0.84f,
            sheetAlpha = if (oled) 0.95f else if (isDark) 0.92f else 0.96f,
            specularIntensity = if (realBlur) 0.26f else 0.12f,
            rimIntensity = if (isDark) 0.24f else 0.22f,
            ambientResponse = if (realBlur) 0.12f else 0f,
            chromaticAberration = 0f,
            ambientOrbAlpha = if (oled) 0.05f else if (isDark) 0.11f else 0.09f,
            coverBackdropAlpha = if (oled) 0.06f else if (isDark) 0.14f else 0.08f,
            activeTintAlpha = if (isDark) 0.22f else 0.16f,
            inactiveTintAlpha = if (isDark) 0.06f else 0.05f,
        )
    }
}

private fun buildColors(
    mode: ThemeMode,
    isDark: Boolean,
    isOledBlack: Boolean,
    primaryRaw: Color,
    secondaryRaw: Color,
    tertiaryRaw: Color,
    systemColors: SystemColorTokens?,
    surfaces: SurfaceTokens,
): ColorTokens {
    val background = when {
        isOledBlack -> Color.Black
        isDark -> when (mode) {
            ThemeMode.MATERIAL_YOU -> systemColors?.neutralBackground
                ?: ContrastUtils.tonal(Color(0xFF13111B), primaryRaw, 0.04f)
            ThemeMode.LIQUID_GLASS -> BrandPalette.ObsidianDeep
            ThemeMode.MATERIAL_GLASS -> ContrastUtils.tonal(Color(0xFF11101A), primaryRaw, 0.03f)
        }
        else -> when (mode) {
            ThemeMode.MATERIAL_YOU -> systemColors?.neutralBackground
                ?: ContrastUtils.tonal(Color(0xFFF7F5FC), primaryRaw, 0.03f)
            ThemeMode.LIQUID_GLASS -> Color(0xFFF1EEF9)
            ThemeMode.MATERIAL_GLASS -> ContrastUtils.tonal(Color(0xFFF3F0F8), primaryRaw, 0.025f)
        }
    }

    val surfaceBase = when {
        isOledBlack -> Color(0xFF0C0B10)
        isDark -> when (mode) {
            ThemeMode.MATERIAL_YOU -> systemColors?.neutralSurface
                ?: ContrastUtils.tonal(Color(0xFF191624), primaryRaw, 0.05f)
            ThemeMode.LIQUID_GLASS -> BrandPalette.ObsidianSurface
            ThemeMode.MATERIAL_GLASS -> ContrastUtils.tonal(Color(0xFF181625), primaryRaw, 0.045f)
        }
        else -> when (mode) {
            ThemeMode.MATERIAL_YOU -> systemColors?.neutralSurface ?: Color(0xFFFFFFFF)
            ThemeMode.LIQUID_GLASS -> Color(0xFFFBFAFE)
            ThemeMode.MATERIAL_GLASS -> Color(0xFFFCFBFD)
        }
    }

    val containerLowest = if (isOledBlack) Color.Black else if (isDark) lerp(background, Color.Black, 0.16f) else Color.White
    val containerLow = if (isDark) lerp(background, surfaceBase, 0.65f) else lerp(background, Color.White, 0.55f)
    val container = surfaceBase
    val containerHigh = if (isDark) {
        ContrastUtils.tonal(lerp(surfaceBase, Color.White, 0.055f), primaryRaw, 0.05f)
    } else {
        ContrastUtils.tonal(Color(0xFFEDE8F6), primaryRaw, 0.05f)
    }
    val containerHighest = if (isDark) {
        ContrastUtils.tonal(lerp(surfaceBase, Color.White, 0.105f), primaryRaw, 0.07f)
    } else {
        ContrastUtils.tonal(Color(0xFFE3DCF0), primaryRaw, 0.07f)
    }

    // Ensure primary works crisply both as accent ink on background and as a button fill with onPrimary.
    val primary = ContrastUtils.ensureContrast(primaryRaw, background, minRatio = ContrastUtils.MIN_TEXT_CONTRAST)
    val onPrimary = ContrastUtils.bestOnColor(primary)
    val primaryContainer = if (isDark) {
        ContrastUtils.tonal(background, primary, 0.28f)
    } else {
        ContrastUtils.tonal(Color.White, primary, 0.18f)
    }
    val onPrimaryContainer = ContrastUtils.ensureContrast(
        if (isDark) Color(0xFFF3EEFF) else Color(0xFF1E1733),
        primaryContainer,
        minRatio = ContrastUtils.MIN_TEXT_CONTRAST,
    )

    val secondary = ContrastUtils.ensureContrast(secondaryRaw, background, minRatio = ContrastUtils.MIN_TEXT_CONTRAST)
    val onSecondary = ContrastUtils.bestOnColor(secondary)
    val secondaryContainer = if (isDark) {
        primary.copy(alpha = if (mode == ThemeMode.LIQUID_GLASS) 0.30f else 0.24f).compositeOver(background)
    } else {
        ContrastUtils.tonal(background, primary, 0.15f)
    }
    val onSecondaryContainer = ContrastUtils.ensureContrast(
        if (isDark) Color(0xFFF7F4FF) else Color(0xFF1E1830),
        secondaryContainer,
        minRatio = ContrastUtils.MIN_TEXT_CONTRAST,
    )

    val tertiary = ContrastUtils.ensureContrast(tertiaryRaw, background, minRatio = ContrastUtils.MIN_TEXT_CONTRAST)
    val onTertiary = ContrastUtils.bestOnColor(tertiary)

    val tintSource = surfaces.tintOverride ?: primaryRaw
    val cardBaseSolid = when (mode) {
        ThemeMode.MATERIAL_YOU -> containerHigh
        ThemeMode.LIQUID_GLASS -> {
            val base = if (isOledBlack) Color(0xFF0A0812) else if (isDark) Color(0xFF171326) else Color(0xFFFFFFFF)
            ContrastUtils.tonal(base, tintSource, surfaces.surfaceTintAlpha)
        }
        ThemeMode.MATERIAL_GLASS -> if (isOledBlack) Color(0xFF100E16) else if (isDark) Color(0xFF1D1A2B) else Color(0xFFFFFFFF)
    }
    val dockBaseSolid = when (mode) {
        ThemeMode.MATERIAL_YOU -> containerHigh
        ThemeMode.LIQUID_GLASS -> {
            val base = if (isOledBlack) Color(0xFF0A0812) else if (isDark) Color(0xFF151226) else Color(0xFFFCFAFF)
            ContrastUtils.tonal(base, tintSource, surfaces.surfaceTintAlpha)
        }
        ThemeMode.MATERIAL_GLASS -> if (isOledBlack) Color(0xFF0F0D15) else if (isDark) Color(0xFF1A1728) else Color(0xFFFAF8FE)
    }
    val chipBaseSolid = when (mode) {
        ThemeMode.MATERIAL_YOU -> containerHighest
        ThemeMode.LIQUID_GLASS -> {
            val base = if (isOledBlack) Color(0xFF12101A) else if (isDark) Color(0xFF1E1930) else Color(0xFFFFFFFF)
            ContrastUtils.tonal(base, tintSource, surfaces.surfaceTintAlpha)
        }
        ThemeMode.MATERIAL_GLASS -> if (isOledBlack) Color(0xFF15131E) else if (isDark) Color(0xFF231F33) else Color(0xFFF5F2FB)
    }

    val cardBackground = cardBaseSolid.copy(alpha = surfaces.cardAlpha)
    val dockBackground = dockBaseSolid.copy(alpha = surfaces.dockAlpha)
    val chipBackground = chipBaseSolid.copy(alpha = surfaces.chipAlpha)

    val sheetContainer = when (mode) {
        ThemeMode.MATERIAL_YOU -> container
        ThemeMode.LIQUID_GLASS -> (if (isOledBlack) Color(0xFF0D0B14) else if (isDark) Color(0xFF171424) else Color(0xFFF7F4FC)).copy(alpha = surfaces.sheetAlpha)
        ThemeMode.MATERIAL_GLASS -> (if (isOledBlack) Color(0xFF100E17) else if (isDark) Color(0xFF1A1727) else Color(0xFFF8F6FC)).copy(alpha = surfaces.sheetAlpha)
    }
    val menuContainer = when (mode) {
        ThemeMode.MATERIAL_YOU -> containerHigh
        ThemeMode.LIQUID_GLASS -> {
            val base = if (isOledBlack) Color(0xFF12101C) else if (isDark) Color(0xFF1C182C) else Color(0xFFFCFAFF)
            ContrastUtils.tonal(base, tintSource, surfaces.surfaceTintAlpha * 0.7f)
                .copy(alpha = if (!surfaces.glassOnOverlays) 0.98f else surfaces.sheetAlpha)
        }
        ThemeMode.MATERIAL_GLASS -> (if (isOledBlack) Color(0xFF13111C) else if (isDark) Color(0xFF1F1B2E) else Color(0xFFFCFBFD)).copy(alpha = if (isDark) 0.94f else 0.96f)
    }
    val dialogContainer = when (mode) {
        ThemeMode.MATERIAL_YOU -> containerHigh
        ThemeMode.LIQUID_GLASS -> {
            val base = if (isOledBlack) Color(0xFF110F1A) else if (isDark) Color(0xFF1A162A) else Color(0xFFFAF8FE)
            ContrastUtils.tonal(base, tintSource, surfaces.surfaceTintAlpha * 0.7f)
                .copy(alpha = if (!surfaces.glassOnOverlays) 0.98f else (surfaces.sheetAlpha + 0.02f).coerceAtMost(0.98f))
        }
        ThemeMode.MATERIAL_GLASS -> (if (isOledBlack) Color(0xFF12101A) else if (isDark) Color(0xFF1D1A2B) else Color(0xFFFAF9FD)).copy(alpha = if (isDark) 0.95f else 0.97f)
    }
    val topBarContainer = when (mode) {
        ThemeMode.MATERIAL_YOU -> background
        ThemeMode.LIQUID_GLASS -> (if (isOledBlack) Color(0xFF0A0812) else if (isDark) Color(0xFF141122) else Color(0xFFF6F3FC))
            .copy(alpha = if (!surfaces.glassOnOverlays) 0.98f else if (surfaces.useBlur) surfaces.dockAlpha else 0.90f)
        ThemeMode.MATERIAL_GLASS -> (if (isOledBlack) Color(0xFF0D0B14) else if (isDark) Color(0xFF161324) else Color(0xFFF6F3FB)).copy(alpha = if (surfaces.useBlur) 0.78f else 0.94f)
    }

    // Verify all text tiers against the worst-case composited surface background.
    val worstCardBg = cardBackground.compositeOver(background)
    val worstDockBg = dockBackground.compositeOver(background)
    val rawPrimaryText = if (isDark) Color(0xFFFFFFFF) else Color(0xFF1A1726)
    val rawSecondaryText = if (isDark) Color(0xFFC9C4D8) else Color(0xFF433D56)
    val rawMutedText = if (isDark) Color(0xFF9A94AF) else Color(0xFF5D5670)

    val textPrimary = ContrastUtils.ensureContrast(
        ContrastUtils.ensureContrast(rawPrimaryText, background),
        worstCardBg,
    ).let { ContrastUtils.ensureContrast(it, worstDockBg) }
    val textSecondary = ContrastUtils.ensureContrast(
        ContrastUtils.ensureContrast(rawSecondaryText, background),
        worstCardBg,
    ).let { ContrastUtils.ensureContrast(it, containerHighest) }
    val textMuted = ContrastUtils.ensureContrast(
        ContrastUtils.ensureContrast(rawMutedText, background),
        worstCardBg,
    )

    val outline = when (mode) {
        ThemeMode.MATERIAL_YOU -> if (isDark) Color(0x66FFFFFF) else Color(0xFF79718E)
        ThemeMode.LIQUID_GLASS -> if (isDark) Color.White.copy(alpha = 0.28f) else Color(0xFF2B2242).copy(alpha = 0.22f)
        ThemeMode.MATERIAL_GLASS -> if (isDark) Color.White.copy(alpha = 0.18f) else Color(0xFF2E2546).copy(alpha = 0.18f)
    }
    val outlineVariant = if (isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF2E2546).copy(alpha = 0.10f)
    val divider = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF2B2242).copy(alpha = 0.12f)

    val rimScale = surfaces.rimIntensity.coerceIn(0f, 1f)
    val dockBorder = when (mode) {
        ThemeMode.MATERIAL_YOU -> outlineVariant
        ThemeMode.LIQUID_GLASS -> if (isDark) Color.White.copy(alpha = (0.08f + 0.44f * rimScale).coerceIn(0f, 0.65f)) else Color.White.copy(alpha = (0.45f + 0.45f * rimScale).coerceIn(0f, 0.95f))
        ThemeMode.MATERIAL_GLASS -> if (isDark) primary.copy(alpha = 0.24f) else primary.copy(alpha = 0.22f)
    }
    val cardBorder = when (mode) {
        ThemeMode.MATERIAL_YOU -> if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF2E2546).copy(alpha = 0.09f)
        ThemeMode.LIQUID_GLASS -> if (isDark) Color.White.copy(alpha = (0.06f + 0.36f * rimScale).coerceIn(0f, 0.55f)) else Color.White.copy(alpha = (0.40f + 0.44f * rimScale).coerceIn(0f, 0.90f))
        ThemeMode.MATERIAL_GLASS -> if (isDark) Color.White.copy(alpha = 0.13f) else Color(0xFF2E2546).copy(alpha = 0.11f)
    }
    val chipBorder = when (mode) {
        ThemeMode.MATERIAL_YOU -> if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFF5D5374).copy(alpha = 0.28f)
        ThemeMode.LIQUID_GLASS -> if (isDark) Color.White.copy(alpha = (0.08f + 0.38f * rimScale).coerceIn(0f, 0.58f)) else Color.White.copy(alpha = (0.42f + 0.44f * rimScale).coerceIn(0f, 0.92f))
        ThemeMode.MATERIAL_GLASS -> if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFF473E5E).copy(alpha = 0.16f)
    }

    val error = ContrastUtils.ensureContrast(
        if (isDark) BrandPalette.Error else Color(0xFFB3261E),
        background,
    )
    val onError = ContrastUtils.bestOnColor(error)
    val success = ContrastUtils.ensureContrast(
        if (isDark) BrandPalette.Success else Color(0xFF00695C),
        background,
    )
    val warning = ContrastUtils.ensureContrast(
        if (isDark) BrandPalette.Warning else Color(0xFF9A5B00),
        background,
    )

    return ColorTokens(
        isDark = isDark,
        background = background,
        surface = surfaceBase,
        surfaceVariant = containerHighest,
        containerLowest = containerLowest,
        containerLow = containerLow,
        container = container,
        containerHigh = containerHigh,
        containerHighest = containerHighest,
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textMuted = textMuted,
        outline = outline,
        outlineVariant = outlineVariant,
        divider = divider,
        error = error,
        onError = onError,
        success = success,
        warning = warning,
        dockBackground = dockBackground,
        dockBorder = dockBorder,
        cardBackground = cardBackground,
        cardBorder = cardBorder,
        chipBackground = chipBackground,
        chipBorder = chipBorder,
        sheetContainer = sheetContainer,
        menuContainer = menuContainer,
        dialogContainer = dialogContainer,
        topBarContainer = topBarContainer,
        scrim = if (isDark) Color(0x99000000) else Color(0x66161224),
        ambientOrbSecondary = if (isDark) Color(0xFF7B61FF) else BrandPalette.LavenderRich,
    )
}

private fun buildShapes(mode: ThemeMode, cfg: LiquidGlassConfig): ShapeTokens = when (mode) {
    // Expressive pill-driven Material 3 geometry.
    ThemeMode.MATERIAL_YOU -> ShapeTokens.rounded(
        xs = 12.dp, sm = 16.dp, md = 20.dp, lg = 26.dp, xl = 32.dp,
        dock = 28.dp, card = 24.dp, chip = 20.dp, sheet = 28.dp,
        dialog = 28.dp, menu = 20.dp, button = 24.dp,
        pillChip = true, pillButton = true,
    )
    // Continuous rounded corners aligned with Liquid Glass, dynamically scaled by user config.
    ThemeMode.LIQUID_GLASS -> {
        val r = cfg.cornerRadiusDp
        ShapeTokens.rounded(
            xs = (r * 0.50f).coerceAtLeast(8f).dp,
            sm = (r * 0.72f).coerceAtLeast(10f).dp,
            md = r.dp,
            lg = (r + 2f).coerceAtMost(32f).dp,
            xl = (r + 6f).coerceAtMost(34f).dp,
            dock = (r + 4f).coerceIn(14f, 34f).dp,
            card = r.dp,
            chip = 999.dp,
            sheet = (r + 4f).coerceAtMost(32f).dp,
            dialog = (r + 2f).coerceAtMost(30f).dp,
            menu = (r * 0.84f).coerceAtLeast(12f).dp,
            button = (r * 0.85f).coerceAtLeast(12f).dp,
            pillChip = true, pillButton = false,
        )
    }
    // Crisp, balanced architectural geometry unique to Material Glass.
    ThemeMode.MATERIAL_GLASS -> ShapeTokens.rounded(
        xs = 10.dp, sm = 12.dp, md = 16.dp, lg = 20.dp, xl = 24.dp,
        dock = 24.dp, card = 18.dp, chip = 14.dp, sheet = 24.dp,
        dialog = 22.dp, menu = 16.dp, button = 16.dp,
        pillChip = false, pillButton = false,
    )
}

private fun buildElevation(mode: ThemeMode): ElevationTokens = when (mode) {
    ThemeMode.MATERIAL_YOU -> ElevationTokens(
        low = 1.dp, medium = 3.dp, high = 6.dp, dock = 6.dp,
        sheet = 6.dp, dialog = 8.dp, borderWidth = 1.dp, rimWidth = 0.dp,
    )
    ThemeMode.LIQUID_GLASS -> ElevationTokens(
        low = 0.dp, medium = 2.dp, high = 8.dp, dock = 10.dp,
        sheet = 10.dp, dialog = 12.dp, borderWidth = 1.dp, rimWidth = 1.2.dp,
    )
    ThemeMode.MATERIAL_GLASS -> ElevationTokens(
        low = 1.dp, medium = 3.dp, high = 6.dp, dock = 6.dp,
        sheet = 8.dp, dialog = 8.dp, borderWidth = 0.9.dp, rimWidth = 0.9.dp,
    )
}

private fun buildTypography(mode: ThemeMode): TypeTokens = when (mode) {
    ThemeMode.MATERIAL_YOU -> TypeTokens(
        material = BrandTypography.MaterialTypography,
        displayWeight = FontWeight.ExtraBold,
        titleWeight = FontWeight.SemiBold,
        labelWeight = FontWeight.SemiBold,
    )
    ThemeMode.LIQUID_GLASS -> TypeTokens(
        material = BrandTypography.MaterialTypography,
        displayWeight = FontWeight.Bold,
        titleWeight = FontWeight.SemiBold,
        labelWeight = FontWeight.Medium,
    )
    ThemeMode.MATERIAL_GLASS -> TypeTokens(
        material = BrandTypography.MaterialTypography,
        displayWeight = FontWeight.Bold,
        titleWeight = FontWeight.SemiBold,
        labelWeight = FontWeight.SemiBold,
    )
}

private fun buildSpacing(mode: ThemeMode): SpaceTokens = when (mode) {
    ThemeMode.MATERIAL_YOU -> SpaceTokens(
        cardPadding = 16.dp,
        sectionGap = 22.dp,
        listItemGap = 8.dp,
        minTouchTarget = BrandIconography.MinTouchTarget,
    )
    ThemeMode.LIQUID_GLASS -> SpaceTokens(
        cardPadding = 16.dp,
        sectionGap = 20.dp,
        listItemGap = 10.dp,
        minTouchTarget = BrandIconography.MinTouchTarget,
    )
    ThemeMode.MATERIAL_GLASS -> SpaceTokens(
        cardPadding = 15.dp,
        sectionGap = 18.dp,
        listItemGap = 8.dp,
        minTouchTarget = BrandIconography.MinTouchTarget,
    )
}

private fun buildMotion(mode: ThemeMode): MotionTokens = when (mode) {
    ThemeMode.MATERIAL_YOU -> MotionTokens(
        quickMs = 150, standardMs = 240, emphasizedMs = 360,
        themeTransitionMs = 200, springDamping = 0.78f, springStiffness = 380f,
    )
    ThemeMode.LIQUID_GLASS -> MotionTokens(
        quickMs = 160, standardMs = 240, emphasizedMs = 360,
        themeTransitionMs = 200, springDamping = 0.84f, springStiffness = 340f,
    )
    ThemeMode.MATERIAL_GLASS -> MotionTokens(
        quickMs = 130, standardMs = 200, emphasizedMs = 300,
        themeTransitionMs = 180, springDamping = 0.88f, springStiffness = 420f,
    )
}

private fun buildStates(mode: ThemeMode, isDark: Boolean): StateTokens = StateTokens(
    pressedAlpha = if (isDark) 0.16f else 0.12f,
    hoverAlpha = if (isDark) 0.08f else 0.06f,
    focusAlpha = 0.16f,
    disabledContentAlpha = 0.38f,
    disabledContainerAlpha = 0.12f,
    selectedContainerAlpha = when (mode) {
        ThemeMode.MATERIAL_YOU -> if (isDark) 0.24f else 0.18f
        ThemeMode.LIQUID_GLASS -> if (isDark) 0.28f else 0.20f
        ThemeMode.MATERIAL_GLASS -> if (isDark) 0.22f else 0.16f
    },
)
