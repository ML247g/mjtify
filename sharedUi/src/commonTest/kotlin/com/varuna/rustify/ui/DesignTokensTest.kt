package com.varuna.rustify.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import com.varuna.rustify.platform.MemoryStore
import com.varuna.rustify.ui.theme.Look
import com.varuna.rustify.ui.theme.design.BrightnessMode
import com.varuna.rustify.ui.theme.design.ContrastUtils
import com.varuna.rustify.ui.theme.design.SystemColorTokens
import com.varuna.rustify.ui.theme.design.ThemeEngine
import com.varuna.rustify.ui.theme.design.ThemeMode
import com.varuna.rustify.ui.theme.design.buildDesignTokens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class DesignTokensTest {
    private val minContrast = ContrastUtils.MIN_TEXT_CONTRAST

    private fun checkContrast(label: String, fg: Color, bg: Color) {
        val ratio = ContrastUtils.contrastRatio(fg, bg)
        assertTrue(ratio >= minContrast, "$label contrast $ratio < $minContrast (fg=$fg, bg=$bg)")
    }

    @Test
    fun allThreeThemesAndAccentsMeetWcagContrastInDarkAndLight() {
        for (mode in ThemeMode.entries) {
            for (brightness in listOf(BrightnessMode.DARK, BrightnessMode.LIGHT)) {
                for (oled in listOf(false, true)) {
                    for (blur in listOf(true, false)) {
                        for (accent in ThemeEngine.COLOURS) {
                            val tokens = buildDesignTokens(
                                mode = mode,
                                brightness = brightness,
                                systemInDark = brightness == BrightnessMode.DARK,
                                accent = accent,
                                isOledBlack = oled,
                                hardwareBlurAvailable = blur,
                                systemColors = null,
                            )
                            val c = tokens.colors
                            val tag = "$mode/$brightness/oled=$oled/blur=$blur/accent=${ThemeEngine.colorHex(accent)}"
                            val cardBg = c.cardBackground.compositeOver(c.background)
                            val dockBg = c.dockBackground.compositeOver(c.background)
                            val sheetBg = c.sheetContainer.compositeOver(c.background)
                            val dialogBg = c.dialogContainer.compositeOver(c.background)
                            val menuBg = c.menuContainer.compositeOver(c.background)

                            checkContrast("$tag textPrimary/bg", c.textPrimary, c.background)
                            checkContrast("$tag textPrimary/surface", c.textPrimary, c.surface)
                            checkContrast("$tag textPrimary/card", c.textPrimary, cardBg)
                            checkContrast("$tag textPrimary/dock", c.textPrimary, dockBg)
                            checkContrast("$tag textPrimary/sheet", c.textPrimary, sheetBg)
                            checkContrast("$tag textPrimary/dialog", c.textPrimary, dialogBg)
                            checkContrast("$tag textPrimary/menu", c.textPrimary, menuBg)
                            checkContrast("$tag textSecondary/bg", c.textSecondary, c.background)
                            checkContrast("$tag textSecondary/card", c.textSecondary, cardBg)
                            checkContrast("$tag textSecondary/containerHighest", c.textSecondary, c.containerHighest)
                            checkContrast("$tag textMuted/bg", c.textMuted, c.background)
                            checkContrast("$tag textMuted/card", c.textMuted, cardBg)
                            checkContrast("$tag primary/bg", c.primary, c.background)
                            checkContrast("$tag onPrimary/primary", c.onPrimary, c.primary)
                            checkContrast("$tag onPrimaryContainer/primaryContainer", c.onPrimaryContainer, c.primaryContainer)
                            checkContrast("$tag onSecondaryContainer/secondaryContainer", c.onSecondaryContainer, c.secondaryContainer)
                            checkContrast("$tag error/bg", c.error, c.background)
                            checkContrast("$tag onError/error", c.onError, c.error)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun materialYouRespectsDynamicSystemColors() {
        val dynamic = SystemColorTokens(
            primary = Color(0xFF0061A4),
            secondary = Color(0xFF535F70),
            tertiary = Color(0xFF6B5778),
        )
        val tokens = buildDesignTokens(
            mode = ThemeMode.MATERIAL_YOU,
            brightness = BrightnessMode.LIGHT,
            systemInDark = false,
            accent = ThemeEngine.LAVENDER,
            isOledBlack = false,
            hardwareBlurAvailable = true,
            systemColors = dynamic,
        )
        assertFalse(tokens.isDark)
        assertFalse(tokens.surfaces.useBlur)
        assertFalse(tokens.surfaces.useGlassRefraction)
        assertEquals(dynamic.primary, tokens.colors.primary)
        checkContrast("dynamic onPrimary/primary", tokens.colors.onPrimary, tokens.colors.primary)
    }

    @Test
    fun apiBelow31UsesCleanTranslucentFallbackWithoutBlur() {
        val liquidFallback = buildDesignTokens(
            mode = ThemeMode.LIQUID_GLASS,
            brightness = BrightnessMode.DARK,
            systemInDark = true,
            accent = ThemeEngine.LAVENDER,
            isOledBlack = false,
            hardwareBlurAvailable = false,
        )
        assertFalse(liquidFallback.surfaces.useBlur)
        assertFalse(liquidFallback.surfaces.useGlassRefraction)
        assertTrue(liquidFallback.surfaces.useLightFallback)
        assertTrue(liquidFallback.surfaces.dockAlpha >= 0.85f)

        val materialGlassFallback = buildDesignTokens(
            mode = ThemeMode.MATERIAL_GLASS,
            brightness = BrightnessMode.DARK,
            systemInDark = true,
            accent = ThemeEngine.LAVENDER,
            isOledBlack = false,
            hardwareBlurAvailable = false,
        )
        assertFalse(materialGlassFallback.surfaces.useBlur)
        assertTrue(materialGlassFallback.surfaces.useLightFallback)
        assertEquals(0f, materialGlassFallback.surfaces.chromaticAberration)

        val materialYou = buildDesignTokens(
            mode = ThemeMode.MATERIAL_YOU,
            brightness = BrightnessMode.DARK,
            systemInDark = true,
            accent = ThemeEngine.LAVENDER,
            isOledBlack = false,
            hardwareBlurAvailable = true,
        )
        assertFalse(materialYou.surfaces.useBlur)
        assertFalse(materialYou.surfaces.useGlassRefraction)
        assertFalse(materialYou.surfaces.useAmbientBackdrop)
    }

    @Test
    fun eachThemeSystemHasDistinctOpticalIdentity() {
        val you = buildDesignTokens(ThemeMode.MATERIAL_YOU, BrightnessMode.DARK, true, ThemeEngine.LAVENDER, false, true)
        val liquid = buildDesignTokens(ThemeMode.LIQUID_GLASS, BrightnessMode.DARK, true, ThemeEngine.LAVENDER, false, true)
        val matGlass = buildDesignTokens(ThemeMode.MATERIAL_GLASS, BrightnessMode.DARK, true, ThemeEngine.LAVENDER, false, true)

        assertTrue(liquid.surfaces.useGlassRefraction)
        assertFalse(matGlass.surfaces.useGlassRefraction)
        assertTrue(matGlass.surfaces.useBlur)
        assertFalse(you.surfaces.useBlur)
        assertNotEquals(liquid.shapes.cardRadius, matGlass.shapes.cardRadius)
        assertNotEquals(you.shapes.cardRadius, matGlass.shapes.cardRadius)
        assertTrue(matGlass.surfaces.cardAlpha > liquid.surfaces.cardAlpha)
        assertTrue(you.surfaces.cardAlpha > matGlass.surfaces.cardAlpha)
    }

    @Test
    fun themeEnginePersistsChangesAndMigratesLegacyGlassFlag() {
        val legacyOff = MemoryStore()
        legacyOff.putBoolean(ThemeEngine.KEY_LEGACY_GLASS, false)
        ThemeEngine.load(legacyOff, null)
        assertEquals(ThemeMode.MATERIAL_YOU, ThemeEngine.themeMode)
        assertFalse(Look.liquidGlass)

        val fresh = MemoryStore()
        ThemeEngine.load(fresh, null)
        assertEquals(ThemeMode.LIQUID_GLASS, ThemeEngine.themeMode)
        assertEquals(BrightnessMode.DARK, ThemeEngine.brightnessMode)
        assertTrue(Look.liquidGlass)

        ThemeEngine.setThemeMode(fresh, ThemeMode.MATERIAL_GLASS)
        ThemeEngine.setBrightnessMode(fresh, BrightnessMode.LIGHT)
        ThemeEngine.setOledBlack(fresh, true)
        ThemeEngine.setAccentChoice(fresh, ThemeEngine.colorHex(ThemeEngine.GREEN), null)

        assertEquals(ThemeMode.MATERIAL_GLASS, ThemeEngine.themeMode)
        assertEquals(BrightnessMode.LIGHT, ThemeEngine.brightnessMode)
        assertTrue(ThemeEngine.isOledBlack)
        assertEquals(ThemeEngine.GREEN, ThemeEngine.accent)

        // Reset in-memory state via another store, then reload from fresh to verify persistence.
        ThemeEngine.load(MemoryStore(), null)
        assertEquals(ThemeMode.LIQUID_GLASS, ThemeEngine.themeMode)

        ThemeEngine.load(fresh, null)
        assertEquals(ThemeMode.MATERIAL_GLASS, ThemeEngine.themeMode)
        assertEquals(BrightnessMode.LIGHT, ThemeEngine.brightnessMode)
        assertTrue(ThemeEngine.isOledBlack)
        assertEquals(ThemeEngine.GREEN, ThemeEngine.accent)
        assertFalse(Look.liquidGlass)

        // Leave clean defaults.
        ThemeEngine.load(MemoryStore(), null)
    }

    @Test
    fun appearanceProfilesSaveApplyDeleteAndReset() {
        val store = MemoryStore()
        ThemeEngine.load(store, null)

        val initial = com.varuna.rustify.ui.theme.design.AppearanceProfileStore.list(store)
        assertTrue(initial.size == 4 && initial.all { it.builtIn })

        // Cannot delete built-in profiles.
        assertFalse(com.varuna.rustify.ui.theme.design.AppearanceProfileStore.delete(store, initial.first().id))

        ThemeEngine.setThemeMode(store, ThemeMode.MATERIAL_GLASS)
        ThemeEngine.setBrightnessMode(store, BrightnessMode.LIGHT)
        ThemeEngine.setOledBlack(store, false)
        ThemeEngine.setAccentChoice(store, ThemeEngine.colorHex(ThemeEngine.GREEN), null)

        val saved = com.varuna.rustify.ui.theme.design.AppearanceProfileStore.saveCurrent(store, "My Studio Light")
        assertFalse(saved.builtIn)
        assertEquals("My Studio Light", saved.name)

        // Reset to default and verify state reverted.
        com.varuna.rustify.ui.theme.design.AppearanceProfileStore.resetToDefaults(store, null)
        assertEquals(ThemeMode.LIQUID_GLASS, ThemeEngine.themeMode)
        assertEquals(BrightnessMode.DARK, ThemeEngine.brightnessMode)
        assertEquals("", ThemeEngine.accentChoice)

        // Reload and apply saved custom profile.
        val reloaded = com.varuna.rustify.ui.theme.design.AppearanceProfileStore.list(store)
        val found = reloaded.firstOrNull { it.id == saved.id }
        assertTrue(found != null)
        com.varuna.rustify.ui.theme.design.AppearanceProfileStore.apply(store, found, null)
        assertEquals(ThemeMode.MATERIAL_GLASS, ThemeEngine.themeMode)
        assertEquals(BrightnessMode.LIGHT, ThemeEngine.brightnessMode)
        assertEquals(ThemeEngine.GREEN, ThemeEngine.accent)

        // Delete custom profile.
        assertTrue(com.varuna.rustify.ui.theme.design.AppearanceProfileStore.delete(store, saved.id))
        assertEquals(4, com.varuna.rustify.ui.theme.design.AppearanceProfileStore.list(store).size)

        // Leave clean defaults.
        ThemeEngine.load(MemoryStore(), null)
    }

    @Test
    fun liquidGlassExtremeConfigsMaintainWcagContrastAndPersist() {
        val store = MemoryStore()
        ThemeEngine.load(store, null)

        val extremes = listOf(
            com.varuna.rustify.ui.theme.design.LiquidGlassConfig(
                blurRadiusDp = 8f,
                surfaceOpacity = com.varuna.rustify.ui.theme.design.LiquidGlassConfig.MIN_OPACITY,
                borderGlow = 0f,
                surfaceTint = com.varuna.rustify.ui.theme.design.LiquidGlassConfig.MAX_TINT,
                cornerRadiusDp = 12f,
            ),
            com.varuna.rustify.ui.theme.design.LiquidGlassConfig(
                blurRadiusDp = 36f,
                surfaceOpacity = com.varuna.rustify.ui.theme.design.LiquidGlassConfig.MAX_OPACITY,
                borderGlow = 1f,
                surfaceTint = 0f,
                cornerRadiusDp = 32f,
            ),
        )
        for (cfg in extremes) {
            for (brightness in listOf(BrightnessMode.DARK, BrightnessMode.LIGHT)) {
                for (blur in listOf(true, false)) {
                    val tokens = buildDesignTokens(
                        mode = ThemeMode.LIQUID_GLASS,
                        brightness = brightness,
                        systemInDark = brightness == BrightnessMode.DARK,
                        accent = ThemeEngine.LAVENDER,
                        isOledBlack = false,
                        hardwareBlurAvailable = blur,
                        liquidGlassConfig = cfg,
                    )
                    val c = tokens.colors
                    val tag = "lg/$cfg/$brightness/blur=$blur"
                    checkContrast("$tag textPrimary/card", c.textPrimary, c.cardBackground.compositeOver(c.background))
                    checkContrast("$tag textPrimary/dock", c.textPrimary, c.dockBackground.compositeOver(c.background))
                    checkContrast("$tag textSecondary/card", c.textSecondary, c.cardBackground.compositeOver(c.background))
                    checkContrast("$tag textMuted/bg", c.textMuted, c.background)
                    assertEquals(cfg.cornerRadiusDp.dp, tokens.shapes.cardRadius)
                }
            }
        }

        // Verify persistence and clamping.
        val over = com.varuna.rustify.ui.theme.design.LiquidGlassConfig(
            blurRadiusDp = 999f,
            surfaceOpacity = 0.05f,
            borderGlow = 5f,
            surfaceTint = 0.9f,
            cornerRadiusDp = 100f,
        )
        ThemeEngine.setLiquidGlassConfig(store, over)
        ThemeEngine.load(MemoryStore(), null)
        assertEquals(com.varuna.rustify.ui.theme.design.LiquidGlassConfig.Default, ThemeEngine.liquidGlassConfig)

        ThemeEngine.load(store, null)
        assertEquals(com.varuna.rustify.ui.theme.design.LiquidGlassConfig.MAX_BLUR_DP, ThemeEngine.liquidGlassConfig.blurRadiusDp)
        assertEquals(com.varuna.rustify.ui.theme.design.LiquidGlassConfig.MIN_OPACITY, ThemeEngine.liquidGlassConfig.surfaceOpacity)
        assertEquals(1f, ThemeEngine.liquidGlassConfig.borderGlow)
        assertEquals(com.varuna.rustify.ui.theme.design.LiquidGlassConfig.MAX_TINT, ThemeEngine.liquidGlassConfig.surfaceTint)
        assertEquals(com.varuna.rustify.ui.theme.design.LiquidGlassConfig.MAX_RADIUS_DP, ThemeEngine.liquidGlassConfig.cornerRadiusDp)

        ThemeEngine.load(MemoryStore(), null)
    }
}
