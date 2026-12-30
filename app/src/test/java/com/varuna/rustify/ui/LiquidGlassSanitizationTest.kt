package com.varuna.rustify.ui

import androidx.compose.ui.graphics.Color
import com.varuna.rustify.bridge.RustifyJson
import com.varuna.rustify.platform.MemoryStore
import com.varuna.rustify.ui.theme.design.BrightnessMode
import com.varuna.rustify.ui.theme.design.LiquidGlassConfig
import com.varuna.rustify.ui.theme.design.LiquidGlassPreset
import com.varuna.rustify.ui.theme.design.ThemeEngine
import com.varuna.rustify.ui.theme.design.ThemeMode
import com.varuna.rustify.ui.theme.design.buildDesignTokens
import com.varuna.rustify.ui.theme.design.createLiquidGlassOpticalBrush
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassSanitizationTest {

    @Test
    fun corruptNumericParametersAreSanitizedWithoutCrashing() {
        val def = LiquidGlassConfig.Default
        val badValues = listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, -10f, 999f)

        for (bad in badValues) {
            val raw = LiquidGlassConfig(
                blurRadiusDp = bad,
                refractionStrength = bad,
                dockOpacity = bad,
                cardOpacity = bad,
                vibrancy = bad,
                borderGlow = bad,
                specularIntensity = bad,
                shadowIntensity = bad,
                frostedTexture = bad,
                surfaceTint = bad,
                tintMode = "unknown",
                cornerRadiusDp = bad,
            )
            assertFalse(raw.isValid())
            assertTrue(raw.clamped().isValid())
            assertEquals(def, raw.sanitizeLoaded())
        }

        val zeroed = LiquidGlassConfig(
            blurRadiusDp = 0f,
            refractionStrength = 0f,
            dockOpacity = 0f,
            cardOpacity = 0f,
            vibrancy = 0f,
            borderGlow = 0f,
            specularIntensity = 0f,
            shadowIntensity = 0f,
            frostedTexture = 0f,
            surfaceTint = 0f,
            cornerRadiusDp = 0f,
        )
        assertFalse(zeroed.isValid())
        val repaired = zeroed.sanitizeLoaded()
        assertTrue(repaired.isValid())
        assertEquals(def.blurRadiusDp, repaired.blurRadiusDp, 0f)
        assertEquals(def.dockOpacity, repaired.dockOpacity, 0f)
        assertEquals(def.cardOpacity, repaired.cardOpacity, 0f)
        assertEquals(def.vibrancy, repaired.vibrancy, 0f)
        assertEquals(def.cornerRadiusDp, repaired.cornerRadiusDp, 0f)
    }

    @Test
    fun themeEngineLoadRepairsCorruptJsonAndLegacyKeysOnDisk() {
        val def = LiquidGlassConfig.Default

        for (badJson in listOf(
            "",
            "{not-json",
            """{"specularIntensity":NaN,"refractionStrength":Infinity}""",
            """{"blurRadiusDp":0.0,"specularIntensity":-3.0,"dockOpacity":0.05}""",
        )) {
            val store = MemoryStore().apply { putString(ThemeEngine.KEY_LG_CONFIG_JSON, badJson) }
            ThemeEngine.load(store, null)
            assertEquals(def, ThemeEngine.liquidGlassConfig)

            val saved = store.getString(ThemeEngine.KEY_LG_CONFIG_JSON)
            assertTrue(!saved.isNullOrBlank() && saved != badJson)
            val parsed = RustifyJson.decodeFromString(LiquidGlassConfig.serializer(), saved!!)
            assertTrue(parsed.isValid())
        }

        val legacy = MemoryStore().apply {
            putFloat(ThemeEngine.KEY_LG_BLUR, Float.NaN)
            putFloat(ThemeEngine.KEY_LG_OPACITY, Float.NEGATIVE_INFINITY)
            putFloat(ThemeEngine.KEY_LG_GLOW, 4f)
            putFloat(ThemeEngine.KEY_LG_TINT, -1f)
            putFloat(ThemeEngine.KEY_LG_RADIUS, 0f)
        }
        ThemeEngine.load(legacy, null)
        assertEquals(def, ThemeEngine.liquidGlassConfig)
        assertTrue(legacy.contains(ThemeEngine.KEY_LG_CONFIG_JSON))
        assertEquals(def.blurRadiusDp, legacy.getFloat(ThemeEngine.KEY_LG_BLUR, -1f), 0f)
        assertEquals(def.dockOpacity, legacy.getFloat(ThemeEngine.KEY_LG_OPACITY, -1f), 0f)

        ThemeEngine.load(MemoryStore(), null)
    }

    @Test
    fun themeEngineSetSanitizesAndPersistsFiniteValues() {
        val store = MemoryStore()
        ThemeEngine.setLiquidGlassConfig(
            store,
            LiquidGlassConfig(
                blurRadiusDp = Float.NaN,
                refractionStrength = 2.5f,
                specularIntensity = Float.NEGATIVE_INFINITY,
                borderGlow = Float.POSITIVE_INFINITY,
                dockOpacity = -0.5f,
                cardOpacity = 0f,
                cornerRadiusDp = 500f,
            ),
        )
        assertTrue(ThemeEngine.liquidGlassConfig.isValid())
        ThemeEngine.load(store, null)
        assertTrue(ThemeEngine.liquidGlassConfig.isValid())
        ThemeEngine.load(MemoryStore(), null)
    }

    @Test
    fun opticalBrushSafelyHandlesInvalidDimensionsAndParameters() {
        assertNull(
            createLiquidGlassOpticalBrush(
                widthPx = 0f,
                heightPx = 0f,
                cornerRadiusPx = Float.NaN,
                refractionStrength = Float.POSITIVE_INFINITY,
                specularIntensity = Float.NEGATIVE_INFINITY,
                rimIntensity = -1f,
                pressProgress = 2f,
                tintColor = Color.White,
                isDark = true,
            )
        )
        assertNull(
            createLiquidGlassOpticalBrush(
                widthPx = Float.NaN,
                heightPx = 100f,
                cornerRadiusPx = 24f,
                refractionStrength = 0.5f,
                specularIntensity = 0.5f,
                rimIntensity = 0.5f,
                pressProgress = 0f,
                tintColor = Color.White,
                isDark = true,
            )
        )
    }

    @Test
    fun translucentThemesKeepReadableDockOpacityAndValidTokensAcrossPresets() {
        for (mode in listOf(ThemeMode.LIQUID_GLASS, ThemeMode.MATERIAL_GLASS)) {
            val tokens = buildDesignTokens(
                mode = mode,
                brightness = BrightnessMode.DARK,
                systemInDark = true,
                accent = ThemeEngine.LAVENDER,
                isOledBlack = false,
                hardwareBlurAvailable = true,
            )
            assertTrue(
                "Expected $mode dark dockAlpha in 0.65..0.78, was ${tokens.surfaces.dockAlpha}",
                tokens.surfaces.dockAlpha in 0.65f..0.78f,
            )
        }
        for (preset in LiquidGlassPreset.entries) {
            assertTrue(preset.config.isValid())
        }
    }
}
