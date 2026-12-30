package com.varuna.rustify.ui.theme

import androidx.compose.ui.graphics.Color
import com.varuna.rustify.ui.theme.design.ThemeEngine

/** Semantic color aliases backed by the active [ThemeEngine] tokens (react instantly on theme/brightness switch). */
val OnAccent: Color get() = ThemeEngine.activeTokens.colors.onPrimary
val DarkSurface: Color get() = ThemeEngine.activeTokens.colors.surface
val DarkSurfaceVariant: Color get() = ThemeEngine.activeTokens.colors.surfaceVariant
val ContainerLow: Color get() = ThemeEngine.activeTokens.colors.containerLow
val ContainerHigh: Color get() = ThemeEngine.activeTokens.colors.containerHigh
val ContainerHighest: Color get() = ThemeEngine.activeTokens.colors.containerHighest
val DialogSurface: Color get() = ThemeEngine.activeTokens.colors.dialogContainer
val SheetSurface: Color get() = ThemeEngine.activeTokens.colors.sheetContainer
val MenuSurface: Color get() = ThemeEngine.activeTokens.colors.menuContainer
val DividerInk: Color get() = ThemeEngine.activeTokens.colors.divider
val LightText: Color get() = ThemeEngine.activeTokens.colors.textPrimary
val SecondaryText: Color get() = ThemeEngine.activeTokens.colors.textSecondary
val MutedText: Color get() = ThemeEngine.activeTokens.colors.textMuted
