package com.varuna.rustify.ui.theme

import androidx.compose.ui.graphics.Color
import com.varuna.rustify.platform.KeyValueStore
import com.varuna.rustify.ui.theme.design.ThemeEngine
import com.varuna.rustify.ui.theme.design.ThemeMode

/** The colour of what is on, chosen or playing. */
val AccentColor: Color get() = ThemeEngine.activeTokens.colors.primary

/** What the screens are drawn on. */
val AppBackground: Color get() = ThemeEngine.activeTokens.colors.background

/**
 * Compatibility facade over [ThemeEngine] preserving existing call sites (`Look.COLOURS`,
 * `Look.accent`, `Look.black`, `Look.liquidGlass`, `Look.named`, etc.).
 */
object Look {
    val LAVENDER = ThemeEngine.LAVENDER
    val GREEN = ThemeEngine.GREEN
    val DEFAULT = ThemeEngine.DEFAULT
    val COLOURS = ThemeEngine.COLOURS

    const val COVER = ThemeEngine.COVER
    const val SYSTEM = ThemeEngine.SYSTEM

    val accent: Color get() = ThemeEngine.accent
    val black: Boolean get() = ThemeEngine.isOledBlack
    val liquidGlass: Boolean get() = ThemeEngine.themeMode == ThemeMode.LIQUID_GLASS
    /** What the window shows along its top while that is not [AppBackground], for desktop window framing. */
    var top: Color?
        get() = ThemeEngine.topBarOverride
        set(value) { ThemeEngine.topBarOverride = value }
    val choice: String get() = ThemeEngine.accentChoice

    fun load(prefs: KeyValueStore, system: Color?) = ThemeEngine.load(prefs, system)

    fun choose(prefs: KeyValueStore, chosen: String, system: Color?) =
        ThemeEngine.setAccentChoice(prefs, chosen, system)

    fun setBlack(prefs: KeyValueStore, on: Boolean) = ThemeEngine.setOledBlack(prefs, on)

    fun setLiquidGlass(prefs: KeyValueStore, on: Boolean) =
        ThemeEngine.setThemeMode(prefs, if (on) ThemeMode.LIQUID_GLASS else ThemeMode.MATERIAL_YOU)

    fun fromCover(colour: Color?) = ThemeEngine.fromCover(colour)

    fun named(colour: Color): String = ThemeEngine.colorHex(colour)
}
