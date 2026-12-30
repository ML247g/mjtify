package com.varuna.rustify.ui.theme

import androidx.compose.material3.SwitchColors
import androidx.compose.runtime.Composable
import com.varuna.rustify.ui.theme.design.mjtSwitchColors

/** One consistent switch look adapted to the active design system and brightness mode. */
object RustifySwitch {
    @Composable
    fun colors(): SwitchColors = mjtSwitchColors()
}
