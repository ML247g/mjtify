package com.varuna.rustify.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.varuna.rustify.ui.LocalAppPlatform
import com.varuna.rustify.ui.LocalAppServices
import com.varuna.rustify.ui.theme.design.BrightnessMode
import com.varuna.rustify.ui.theme.design.LocalDesignTokens
import com.varuna.rustify.ui.theme.design.ThemeEngine
import com.varuna.rustify.ui.theme.design.buildDesignTokens

@Composable
fun RustifyTheme(
    content: @Composable () -> Unit,
) {
    val prefs = LocalAppPlatform.current.prefs()
    val services = LocalAppServices.current
    val systemInDark = isSystemInDarkTheme()
    val systemAccent = remember(services) { services.systemAccent() }
    remember(prefs, systemAccent) { ThemeEngine.load(prefs, systemAccent) }

    val mode = ThemeEngine.themeMode
    val brightness = ThemeEngine.brightnessMode
    val accent = ThemeEngine.accent
    val accentChoice = ThemeEngine.accentChoice
    val isOledBlack = ThemeEngine.isOledBlack
    val liquidGlassConfig by ThemeEngine.liquidGlassConfigFlow.collectAsState()
    val initialConstraints = remember(services) { services.artworkConstraints() }
    val constraintsFlow = remember(services) { services.artworkConstraintsFlow() }
    val deviceConstraints by (constraintsFlow?.collectAsState(initial = initialConstraints)
        ?: remember(initialConstraints) { mutableStateOf(initialConstraints) })
    val batterySaverOn = deviceConstraints.isBatterySaverOn
    val resolvedDark = when (brightness) {
        BrightnessMode.DARK -> true
        BrightnessMode.LIGHT -> false
        BrightnessMode.SYSTEM -> systemInDark
    }
    val hardwareBlur = remember(services) { services.supportsRealtimeBlur() }
    val dynamicColors = remember(services, resolvedDark, accentChoice) {
        if (accentChoice.isEmpty() || accentChoice == ThemeEngine.SYSTEM) {
            services.systemColorTokens(resolvedDark)
        } else {
            null
        }
    }

    val tokens = remember(mode, brightness, systemInDark, accent, isOledBlack, hardwareBlur, dynamicColors, liquidGlassConfig, batterySaverOn) {
        buildDesignTokens(
            mode = mode,
            brightness = brightness,
            systemInDark = systemInDark,
            accent = accent,
            isOledBlack = isOledBlack,
            hardwareBlurAvailable = hardwareBlur,
            systemColors = dynamicColors,
            liquidGlassConfig = liquidGlassConfig,
            batterySaverOn = batterySaverOn,
        )
    }

    // Keep global compatibility getters aligned with the active tokens right after recomposition.
    SideEffect { ThemeEngine.updateActiveTokens(tokens) }

    // Lockstep short transitions eliminate flicker when switching themes or brightness in hot.
    val spec = tween<androidx.compose.ui.graphics.Color>(durationMillis = tokens.motion.themeTransitionMs)
    val c = tokens.colors
    val animPrimary by animateColorAsState(c.primary, spec, label = "theme_primary")
    val animOnPrimary by animateColorAsState(c.onPrimary, spec, label = "theme_on_primary")
    val animBackground by animateColorAsState(c.background, spec, label = "theme_bg")
    val animOnBackground by animateColorAsState(c.textPrimary, spec, label = "theme_on_bg")
    val animSurface by animateColorAsState(c.surface, spec, label = "theme_surface")
    val animOnSurface by animateColorAsState(c.textPrimary, spec, label = "theme_on_surface")
    val animSurfaceVariant by animateColorAsState(c.surfaceVariant, spec, label = "theme_surface_var")
    val animOnSurfaceVariant by animateColorAsState(c.textSecondary, spec, label = "theme_on_surface_var")
    val animSecondaryContainer by animateColorAsState(c.secondaryContainer, spec, label = "theme_sec_container")
    val animOnSecondaryContainer by animateColorAsState(c.onSecondaryContainer, spec, label = "theme_on_sec_container")

    val colorScheme = remember(
        tokens.isDark,
        animPrimary,
        animOnPrimary,
        animBackground,
        animOnBackground,
        animSurface,
        animOnSurface,
        animSurfaceVariant,
        animOnSurfaceVariant,
        animSecondaryContainer,
        animOnSecondaryContainer,
        c,
    ) {
        if (tokens.isDark) {
            darkColorScheme(
                primary = animPrimary,
                onPrimary = animOnPrimary,
                primaryContainer = c.primaryContainer,
                onPrimaryContainer = c.onPrimaryContainer,
                secondary = c.secondary,
                onSecondary = c.onSecondary,
                secondaryContainer = animSecondaryContainer,
                onSecondaryContainer = animOnSecondaryContainer,
                tertiary = c.tertiary,
                onTertiary = c.onTertiary,
                background = animBackground,
                onBackground = animOnBackground,
                surface = animSurface,
                onSurface = animOnSurface,
                surfaceVariant = animSurfaceVariant,
                onSurfaceVariant = animOnSurfaceVariant,
                surfaceContainerLowest = c.containerLowest,
                surfaceContainerLow = c.containerLow,
                surfaceContainer = c.container,
                surfaceContainerHigh = c.containerHigh,
                surfaceContainerHighest = c.containerHighest,
                outline = c.outline,
                outlineVariant = c.outlineVariant,
                error = c.error,
                onError = c.onError,
            )
        } else {
            lightColorScheme(
                primary = animPrimary,
                onPrimary = animOnPrimary,
                primaryContainer = c.primaryContainer,
                onPrimaryContainer = c.onPrimaryContainer,
                secondary = c.secondary,
                onSecondary = c.onSecondary,
                secondaryContainer = animSecondaryContainer,
                onSecondaryContainer = animOnSecondaryContainer,
                tertiary = c.tertiary,
                onTertiary = c.onTertiary,
                background = animBackground,
                onBackground = animOnBackground,
                surface = animSurface,
                onSurface = animOnSurface,
                surfaceVariant = animSurfaceVariant,
                onSurfaceVariant = animOnSurfaceVariant,
                surfaceContainerLowest = c.containerLowest,
                surfaceContainerLow = c.containerLow,
                surfaceContainer = c.container,
                surfaceContainerHigh = c.containerHigh,
                surfaceContainerHighest = c.containerHighest,
                outline = c.outline,
                outlineVariant = c.outlineVariant,
                error = c.error,
                onError = c.onError,
            )
        }
    }

    CompositionLocalProvider(LocalDesignTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = tokens.typography.material,
            shapes = tokens.shapes.material,
            content = content,
        )
    }
}
