package com.varuna.rustify.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.varuna.rustify.platform.KeyValueStore

/** The colour of what is on, chosen or playing. */
val AccentColor: Color get() = Look.accent

/** What the screens are drawn on. */
val AppBackground: Color get() = if (Look.black) Color.Black else BrandPalette.ObsidianDeep

/**
 * How the app looks (Settings, Appearance). [accent] and [black] are snapshot state: whatever drew
 * with them is drawn again when they change.
 */
object Look {
    val LAVENDER = BrandPalette.LavenderCore
    val GREEN = Color(0xFF1DB954)
    /** Default mjtify accent matching the pastel violet launcher icon. */
    val DEFAULT = LAVENDER
    /** Offered in Settings; all of them read on the dark background. */
    val COLOURS = listOf(LAVENDER, GREEN, Color(0xFF4FC3F7), Color(0xFF7C9CFF), Color(0xFFB388FF), Color(0xFFFF80AB), Color(0xFFFF8A65), Color(0xFFFFB74D), Color(0xFFFFEB3B), Color(0xFF64FFDA), Color(0xFFE0E0E0))

    /** Kept as `#AARRGGBB`, or one of these two. */
    const val COVER = "cover"
    const val SYSTEM = "system"

    private const val KEY_ACCENT = "look_accent"
    private const val KEY_BLACK = "look_black"
    private const val KEY_GLASS = "look_liquid_glass"

    var accent by mutableStateOf(DEFAULT)
        private set
    var black by mutableStateOf(false)
        private set
    /** Real-time Haze Liquid Glass refraction and frosted surfaces. */
    var liquidGlass by mutableStateOf(true)
        private set
    /** What the window shows along its top while that is not [AppBackground], for the frame around it on a computer. */
    var top by mutableStateOf<Color?>(null)

    /** Empty for the default mjtify lavender accent. */
    var choice by mutableStateOf("")
        private set

    fun load(prefs: KeyValueStore, system: Color?) {
        black = prefs.getBoolean(KEY_BLACK, false)
        liquidGlass = prefs.getBoolean(KEY_GLASS, true)
        choice = prefs.getString(KEY_ACCENT).orEmpty()
        accent = colourOf(choice, system) ?: DEFAULT
    }

    fun choose(prefs: KeyValueStore, chosen: String, system: Color?) {
        prefs.putString(KEY_ACCENT, chosen)
        choice = chosen
        accent = colourOf(chosen, system) ?: DEFAULT
    }

    fun setBlack(prefs: KeyValueStore, on: Boolean) {
        prefs.putBoolean(KEY_BLACK, on)
        black = on
    }

    fun setLiquidGlass(prefs: KeyValueStore, on: Boolean) {
        prefs.putBoolean(KEY_GLASS, on)
        liquidGlass = on
    }

    /** The cover's colour, when that is the choice; null (a grey cover, nothing playing) falls back to [DEFAULT]. */
    fun fromCover(colour: Color?) {
        if (choice == COVER) accent = colour ?: DEFAULT
    }

    fun named(colour: Color): String = "#" + colour.value.shr(32).toString(16).padStart(8, '0')

    private fun colourOf(choice: String, system: Color?): Color? =
        if (choice == SYSTEM) system else choice.removePrefix("#").takeIf { it.length == 8 && choice != it }?.toLongOrNull(16)?.let { Color(it) }
}
