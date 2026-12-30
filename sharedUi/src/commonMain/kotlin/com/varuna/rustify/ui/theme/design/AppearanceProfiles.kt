package com.varuna.rustify.ui.theme.design

import androidx.compose.ui.graphics.Color
import com.varuna.rustify.bridge.RustifyJson
import com.varuna.rustify.platform.KeyValueStore
import com.varuna.rustify.platform.currentTimeMillis
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

/**
 * Named visual appearance preset (built-in or user-saved) that can be applied in hot
 * without restarting or interrupting playback.
 */
@Serializable
data class AppearanceProfile(
    val id: String,
    val name: String,
    val themeMode: String,
    val brightnessMode: String,
    val accentChoice: String,
    val isOledBlack: Boolean,
    val builtIn: Boolean = false,
    val liquidGlassConfig: LiquidGlassConfig? = null,
) {
    fun resolvedThemeMode(): ThemeMode = ThemeMode.fromKey(themeMode) ?: ThemeMode.LIQUID_GLASS
    fun resolvedBrightnessMode(): BrightnessMode = BrightnessMode.fromKey(brightnessMode) ?: BrightnessMode.DARK
    fun resolvedAccentColor(systemAccent: Color?): Color =
        ThemeEngine.resolveAccent(accentChoice, systemAccent) ?: ThemeEngine.DEFAULT
}

/**
 * Persistent registry for built-in and user-defined appearance profiles.
 */
object AppearanceProfileStore {
    const val KEY_PROFILES = "look_appearance_profiles_v1"
    const val MAX_CUSTOM_PROFILES = 12

    val DEFAULT_PROFILE = AppearanceProfile(
        id = "obsidian_crystal",
        name = "Obsidian Crystal",
        themeMode = ThemeMode.LIQUID_GLASS.key,
        brightnessMode = BrightnessMode.DARK.key,
        accentChoice = "",
        isOledBlack = false,
        builtIn = true,
    )

    val BUILT_IN: List<AppearanceProfile> = listOf(
        DEFAULT_PROFILE,
        AppearanceProfile(
            id = "oled_amethyst",
            name = "OLED Amethyst",
            themeMode = ThemeMode.MATERIAL_GLASS.key,
            brightnessMode = BrightnessMode.DARK.key,
            accentChoice = "#ff7958eb",
            isOledBlack = true,
            builtIn = true,
        ),
        AppearanceProfile(
            id = "daylight_material",
            name = "Daylight Material You",
            themeMode = ThemeMode.MATERIAL_YOU.key,
            brightnessMode = BrightnessMode.LIGHT.key,
            accentChoice = ThemeEngine.SYSTEM,
            isOledBlack = false,
            builtIn = true,
        ),
        AppearanceProfile(
            id = "frosted_daylight",
            name = "Frosted Daylight",
            themeMode = ThemeMode.MATERIAL_GLASS.key,
            brightnessMode = BrightnessMode.LIGHT.key,
            accentChoice = "",
            isOledBlack = false,
            builtIn = true,
        ),
    )

    fun listCustom(store: KeyValueStore): List<AppearanceProfile> {
        val raw = store.getString(KEY_PROFILES)?.takeIf { it.isNotBlank() } ?: return emptyList()
        return try {
            RustifyJson.decodeFromString<List<AppearanceProfile>>(raw)
                .map { it.copy(builtIn = false) }
                .take(MAX_CUSTOM_PROFILES)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun list(store: KeyValueStore): List<AppearanceProfile> = BUILT_IN + listCustom(store)

    fun saveCurrent(store: KeyValueStore, name: String): AppearanceProfile {
        val cleanName = name.trim().ifEmpty { "Profile" }.take(32)
        val existing = listCustom(store)
        val profile = AppearanceProfile(
            id = "custom_${currentTimeMillis()}_${existing.size}",
            name = cleanName,
            themeMode = ThemeEngine.themeMode.key,
            brightnessMode = ThemeEngine.brightnessMode.key,
            accentChoice = ThemeEngine.accentChoice,
            isOledBlack = ThemeEngine.isOledBlack,
            builtIn = false,
            liquidGlassConfig = ThemeEngine.liquidGlassConfig,
        )
        val updated = (listOf(profile) + existing).take(MAX_CUSTOM_PROFILES)
        persist(store, updated)
        return profile
    }

    fun apply(store: KeyValueStore, profile: AppearanceProfile, systemAccent: Color?) {
        ThemeEngine.setThemeMode(store, profile.resolvedThemeMode())
        ThemeEngine.setBrightnessMode(store, profile.resolvedBrightnessMode())
        ThemeEngine.setOledBlack(store, profile.isOledBlack)
        ThemeEngine.setAccentChoice(store, profile.accentChoice, systemAccent)
        profile.liquidGlassConfig?.let { ThemeEngine.setLiquidGlassConfig(store, it) }
    }

    fun delete(store: KeyValueStore, id: String): Boolean {
        if (BUILT_IN.any { it.id == id }) return false
        val existing = listCustom(store)
        val filtered = existing.filterNot { it.id == id }
        if (filtered.size == existing.size) return false
        persist(store, filtered)
        return true
    }

    fun resetToDefaults(store: KeyValueStore, systemAccent: Color?) {
        apply(store, DEFAULT_PROFILE, systemAccent)
        ThemeEngine.resetLiquidGlassConfig(store)
    }

    private fun persist(store: KeyValueStore, list: List<AppearanceProfile>) {
        try {
            store.putString(KEY_PROFILES, RustifyJson.encodeToString(list))
        } catch (_: Exception) {
            // Best-effort persistence.
        }
    }
}
