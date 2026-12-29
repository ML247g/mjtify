package com.varuna.rustify.ui.theme

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.varuna.rustify.ui.LocalAppPlatform
import com.varuna.rustify.ui.LocalAppServices

@Composable
fun RustifyTheme(
    content: @Composable () -> Unit
) {
    val prefs = LocalAppPlatform.current.prefs()
    val services = LocalAppServices.current
    remember(prefs) { Look.load(prefs, services.systemAccent()) }
    val accent = AccentColor
    val background = AppBackground
    val colorScheme = remember(accent, background) {
        darkColorScheme(
            primary = accent,
            secondary = accent,
            tertiary = accent,
            background = background,
            surface = DarkSurface,
            surfaceVariant = DarkSurfaceVariant,
            onPrimary = OnAccent,
            onSecondary = OnAccent,
            onTertiary = OnAccent,
            onBackground = LightText,
            onSurface = LightText,
            onSurfaceVariant = SecondaryText,
            // A chosen chip and the empty part of a slider.
            secondaryContainer = accent.copy(alpha = 0.32f).compositeOver(background),
            onSecondaryContainer = LightText,
            // Menus, sheets and dialogs (obsidian-glass containers).
            surfaceContainerLow = Color(0xFF151220),
            surfaceContainer = DarkSurface,
            surfaceContainerHigh = Color(0xFF1E1A2E),
            surfaceContainerHighest = Color(0xFF2A2540),
            outline = Color(0x55FFFFFF),
            outlineVariant = Color(0x24FFFFFF),
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SHAPES,
        content = content
    )
}

/** Menus and text fields, chips, and then the larger liquid glass containers. */
private val SHAPES = Shapes(
    extraSmall = RoundedCornerShape(16.dp),
    small = RoundedCornerShape(50),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
