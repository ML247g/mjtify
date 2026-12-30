package com.varuna.rustify.ui.theme.design

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.varuna.rustify.bridge.RustifyJson
import com.varuna.rustify.platform.KeyValueStore
import com.varuna.rustify.ui.theme.BrandPalette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString

/**
 * Single source of truth for mjtify's reactive visual preferences and active resolved tokens.
 * Changing any setting updates snapshot state immediately without recreating activities or
 * interrupting Media3 playback, and persists automatically to [KeyValueStore].
 */
object ThemeEngine {
    const val KEY_THEME_MODE = "look_theme_mode"
    const val KEY_BRIGHTNESS_MODE = "look_brightness_mode"
    const val KEY_NAV_BAR_STYLE = "look_nav_bar_style"
    const val KEY_ACCENT = "look_accent"
    const val KEY_BLACK = "look_black"
    /** Kept synchronized with [themeMode] so older backups/checks stay compatible. */
    const val KEY_LEGACY_GLASS = "look_liquid_glass"
    const val KEY_LG_CONFIG_JSON = "look_lg_config_v2"
    const val KEY_LG_BLUR = "look_lg_blur"
    const val KEY_LG_OPACITY = "look_lg_opacity"
    const val KEY_LG_GLOW = "look_lg_glow"
    const val KEY_LG_TINT = "look_lg_tint"
    const val KEY_LG_RADIUS = "look_lg_radius"

    const val COVER = "cover"
    const val SYSTEM = "system"

    val LAVENDER = BrandPalette.LavenderCore
    val GREEN = Color(0xFF1DB954)
    val DEFAULT = LAVENDER
    val COLOURS = listOf(
        LAVENDER,
        GREEN,
        Color(0xFF4FC3F7),
        Color(0xFF7C9CFF),
        Color(0xFFB388FF),
        Color(0xFFFF80AB),
        Color(0xFFFF8A65),
        Color(0xFFFFB74D),
        Color(0xFFFFEB3B),
        Color(0xFF64FFDA),
        Color(0xFFE0E0E0),
    )

    var themeMode by mutableStateOf(ThemeMode.LIQUID_GLASS)
        private set
    var brightnessMode by mutableStateOf(BrightnessMode.DARK)
        private set
    var accent by mutableStateOf(DEFAULT)
        private set
    var isOledBlack by mutableStateOf(false)
        private set
    private val _navBarStyle = MutableStateFlow(NavBarStyle.COMPACT_CAPSULE)
    val navBarStyleFlow: StateFlow<NavBarStyle> = _navBarStyle.asStateFlow()
    var navBarStyle by mutableStateOf(NavBarStyle.COMPACT_CAPSULE)
        private set
    private val _liquidGlassConfig = MutableStateFlow(LiquidGlassConfig.Default)
    val liquidGlassConfigFlow: StateFlow<LiquidGlassConfig> = _liquidGlassConfig.asStateFlow()

    var liquidGlassConfig by mutableStateOf(LiquidGlassConfig.Default)
        private set
    /** Empty string means the default mjtify lavender accent. */
    var accentChoice by mutableStateOf("")
        private set
    /** Top window backdrop color reported on desktop while the player backdrop overrides [background]. */
    var topBarOverride by mutableStateOf<Color?>(null)

    /** Latest resolved tokens pushed by [com.varuna.rustify.ui.theme.RustifyTheme] for non-composable compatibility getters. */
    var activeTokens by mutableStateOf(defaultDesignTokens())
        private set

    fun load(prefs: KeyValueStore, systemAccent: Color?) {
        isOledBlack = prefs.getBoolean(KEY_BLACK, false)
        val savedMode = ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE))
        themeMode = when {
            savedMode != null -> savedMode
            // Preserve pre-Phase-3 user preference when look_liquid_glass was explicitly turned off.
            !prefs.getBoolean(KEY_LEGACY_GLASS, true) -> ThemeMode.MATERIAL_YOU
            else -> ThemeMode.LIQUID_GLASS
        }
        brightnessMode = BrightnessMode.fromKey(prefs.getString(KEY_BRIGHTNESS_MODE)) ?: BrightnessMode.DARK
        accentChoice = prefs.getString(KEY_ACCENT).orEmpty()
        accent = resolveAccent(accentChoice, systemAccent) ?: DEFAULT
        val def = LiquidGlassConfig.Default
        var needsDiskRepair = false
        val loadedConfig = if (prefs.contains(KEY_LG_CONFIG_JSON)) {
            val jsonRaw = prefs.getString(KEY_LG_CONFIG_JSON)
            if (jsonRaw.isNullOrBlank()) {
                needsDiskRepair = true
                def
            } else {
                val decoded = runCatching {
                    RustifyJson.decodeFromString(LiquidGlassConfig.serializer(), jsonRaw)
                }.getOrNull()
                if (decoded == null) {
                    needsDiskRepair = true
                    def
                } else {
                    if (!decoded.isValid()) {
                        needsDiskRepair = true
                    }
                    decoded.sanitizeLoaded()
                }
            }
        } else if (
            prefs.contains(KEY_LG_BLUR) ||
            prefs.contains(KEY_LG_OPACITY) ||
            prefs.contains(KEY_LG_GLOW) ||
            prefs.contains(KEY_LG_TINT) ||
            prefs.contains(KEY_LG_RADIUS)
        ) {
            // Migrate legacy individual float keys to look_lg_config_v2 once.
            val rawOpacity = prefs.getFloat(KEY_LG_OPACITY, def.dockOpacity)
            val safeOpacity = if (rawOpacity.isFinite() && rawOpacity in LiquidGlassConfig.MIN_OPACITY..LiquidGlassConfig.MAX_OPACITY) {
                rawOpacity
            } else {
                def.dockOpacity
            }
            val rawCardOpacity = if (rawOpacity.isFinite() && rawOpacity in LiquidGlassConfig.MIN_OPACITY..LiquidGlassConfig.MAX_OPACITY) {
                (safeOpacity - 0.04f).coerceIn(LiquidGlassConfig.MIN_OPACITY, LiquidGlassConfig.MAX_OPACITY)
            } else {
                def.cardOpacity
            }
            needsDiskRepair = true
            LiquidGlassConfig(
                blurRadiusDp = prefs.getFloat(KEY_LG_BLUR, def.blurRadiusDp),
                dockOpacity = rawOpacity,
                cardOpacity = rawCardOpacity,
                borderGlow = prefs.getFloat(KEY_LG_GLOW, def.borderGlow),
                surfaceTint = prefs.getFloat(KEY_LG_TINT, def.surfaceTint),
                cornerRadiusDp = prefs.getFloat(KEY_LG_RADIUS, def.cornerRadiusDp),
            ).sanitizeLoaded()
        } else {
            def
        }.clamped()
        if (needsDiskRepair) {
            persistLiquidGlassConfig(prefs, loadedConfig)
        }
        liquidGlassConfig = loadedConfig
        _liquidGlassConfig.value = loadedConfig
        val loadedNav = NavBarStyle.fromKey(prefs.getString(KEY_NAV_BAR_STYLE)) ?: NavBarStyle.COMPACT_CAPSULE
        navBarStyle = loadedNav
        _navBarStyle.value = loadedNav
    }

    private fun persistLiquidGlassConfig(prefs: KeyValueStore, clean: LiquidGlassConfig) {
        runCatching {
            prefs.putString(KEY_LG_CONFIG_JSON, RustifyJson.encodeToString(LiquidGlassConfig.serializer(), clean))
        }
        // Keep legacy float keys synchronized for older backup readers.
        prefs.putFloat(KEY_LG_BLUR, clean.blurRadiusDp)
        prefs.putFloat(KEY_LG_OPACITY, clean.dockOpacity)
        prefs.putFloat(KEY_LG_GLOW, clean.borderGlow)
        prefs.putFloat(KEY_LG_TINT, clean.surfaceTint)
        prefs.putFloat(KEY_LG_RADIUS, clean.cornerRadiusDp)
    }

    fun setThemeMode(prefs: KeyValueStore, mode: ThemeMode) {
        prefs.putString(KEY_THEME_MODE, mode.key)
        prefs.putBoolean(KEY_LEGACY_GLASS, mode == ThemeMode.LIQUID_GLASS)
        themeMode = mode
    }

    fun setBrightnessMode(prefs: KeyValueStore, mode: BrightnessMode) {
        prefs.putString(KEY_BRIGHTNESS_MODE, mode.key)
        brightnessMode = mode
    }

    fun setNavBarStyle(prefs: KeyValueStore, style: NavBarStyle) {
        prefs.putString(KEY_NAV_BAR_STYLE, style.key)
        navBarStyle = style
        _navBarStyle.value = style
    }

    fun setAccentChoice(prefs: KeyValueStore, chosen: String, systemAccent: Color?) {
        prefs.putString(KEY_ACCENT, chosen)
        accentChoice = chosen
        accent = resolveAccent(chosen, systemAccent) ?: DEFAULT
    }

    fun setOledBlack(prefs: KeyValueStore, on: Boolean) {
        prefs.putBoolean(KEY_BLACK, on)
        isOledBlack = on
    }

    fun setLiquidGlassConfig(prefs: KeyValueStore, config: LiquidGlassConfig) {
        val clean = config.clamped()
        persistLiquidGlassConfig(prefs, clean)
        liquidGlassConfig = clean
        _liquidGlassConfig.value = clean
    }

    fun applyLiquidGlassPreset(prefs: KeyValueStore, preset: LiquidGlassPreset) {
        setLiquidGlassConfig(prefs, preset.config)
    }

    fun resetLiquidGlassConfig(prefs: KeyValueStore) {
        setLiquidGlassConfig(prefs, LiquidGlassConfig.Default)
    }

    /** Updates the live accent from the current cover art when [COVER] is selected. */
    fun fromCover(colour: Color?) {
        if (accentChoice == COVER) accent = colour ?: DEFAULT
    }

    internal fun updateActiveTokens(tokens: DesignTokens) {
        activeTokens = tokens
    }

    fun colorHex(colour: Color): String = "#" + colour.value.shr(32).toString(16).padStart(8, '0')

    internal fun resolveAccent(choice: String, systemAccent: Color?): Color? =
        if (choice == SYSTEM) systemAccent
        else choice.removePrefix("#")
            .takeIf { it.length == 8 && choice != it }
            ?.toLongOrNull(16)
            ?.let { Color(it) }
}
