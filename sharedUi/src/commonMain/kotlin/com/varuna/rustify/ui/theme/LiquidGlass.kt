package com.varuna.rustify.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.varuna.rustify.ui.theme.design.LocalDesignTokens
import com.varuna.rustify.ui.theme.design.MjtBackdrop
import com.varuna.rustify.ui.theme.design.MjtDock
import com.varuna.rustify.ui.theme.design.SurfaceTier
import com.varuna.rustify.ui.theme.design.ThemeEngine
import com.varuna.rustify.ui.theme.design.ThemeMode
import com.varuna.rustify.ui.theme.design.mjtBlurBar
import com.varuna.rustify.ui.theme.design.mjtMenuBorder
import com.varuna.rustify.ui.theme.design.mjtSurface
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape

/** Optical tier for a surface; mapped directly onto [SurfaceTier]. */
enum class LiquidGlassStyle { DOCK, CARD, CHIP, SHEET }

private fun LiquidGlassStyle.toTier(): SurfaceTier = when (this) {
    LiquidGlassStyle.DOCK -> SurfaceTier.DOCK
    LiquidGlassStyle.CARD -> SurfaceTier.CARD
    LiquidGlassStyle.CHIP -> SurfaceTier.CHIP
    LiquidGlassStyle.SHEET -> SurfaceTier.SHEET
}

/** Shared Haze backdrop state captured by the root content layer for floating chrome (MiniPlayer, Dock). */
val LocalLiquidHazeState = compositionLocalOf<HazeState?> { null }

/** Haze state capturing only the root ambient backdrop so cards/chips inside scrolling screens blur cleanly without self-capturing. */
val LocalBackdropHazeState = compositionLocalOf<HazeState?> { null }

/** Measured height of the floating bottom chrome (MiniPlayer + Dock) for full-bleed scroll lists. */
val LocalFloatingBottomInset = compositionLocalOf<Dp> { 0.dp }

/** Continuous squircle corner shape for Liquid Glass; rounded corner shape in Material You / Material Glass. */
fun liquidShape(radius: Dp = 20.dp): ContinuousRoundedCornerShape = ContinuousRoundedCornerShape(radius)

/** Shared container colours for sheets, menus and dialogs driven by active [ThemeEngine] tokens. */
object LiquidGlassColors {
    val sheetContainer: Color get() = ThemeEngine.activeTokens.colors.sheetContainer
    val menuContainer: Color get() = ThemeEngine.activeTokens.colors.menuContainer
    val dialogContainer: Color get() = ThemeEngine.activeTokens.colors.dialogContainer

    fun menuBorder(): BorderStroke = mjtMenuBorder(ThemeEngine.activeTokens)
}

/**
 * Legacy-named surface modifier now delegating directly to [Modifier.mjtSurface], so every
 * existing screen automatically adapts to Material You, Liquid Glass (API 31+ optics / API < 31
 * translucent fallback) and Material Glass.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    style: LiquidGlassStyle = LiquidGlassStyle.CARD,
    tint: Color = AccentColor,
    active: Boolean = false,
): Modifier {
    val tokens = LocalDesignTokens.current
    val resolvedShape = when {
        shape === androidx.compose.foundation.shape.CircleShape -> shape
        tokens.mode == ThemeMode.LIQUID_GLASS -> when (style) {
            LiquidGlassStyle.DOCK -> ContinuousRoundedCornerShape(tokens.shapes.dockRadius)
            LiquidGlassStyle.CARD -> ContinuousRoundedCornerShape(tokens.shapes.cardRadius)
            LiquidGlassStyle.CHIP -> shape
            LiquidGlassStyle.SHEET -> tokens.shapes.sheet
        }
        else -> when (style) {
            LiquidGlassStyle.DOCK -> tokens.shapes.dock
            LiquidGlassStyle.CARD -> tokens.shapes.card
            LiquidGlassStyle.CHIP -> tokens.shapes.chip
            LiquidGlassStyle.SHEET -> tokens.shapes.sheet
        }
    }
    return this.mjtSurface(
        shape = resolvedShape,
        tier = style.toTier(),
        tint = tint,
        active = active,
        tokens = tokens,
    )
}

/** Convenience card surface adapting automatically to the active visual system. */
@Composable
fun Modifier.liquidCard(
    radius: Dp = 20.dp,
    tint: Color = AccentColor,
    active: Boolean = false,
): Modifier {
    val tokens = LocalDesignTokens.current
    val shape = if (tokens.mode == ThemeMode.LIQUID_GLASS) ContinuousRoundedCornerShape(tokens.shapes.cardRadius) else tokens.shapes.card
    return this.mjtSurface(shape = shape, tier = SurfaceTier.CARD, tint = tint, active = active, tokens = tokens)
}

/** Convenience pill/chip surface adapting automatically to the active visual system. */
@Composable
fun Modifier.liquidChip(
    active: Boolean = false,
    tint: Color = AccentColor,
): Modifier {
    val tokens = LocalDesignTokens.current
    val shape = if (tokens.mode == ThemeMode.LIQUID_GLASS) liquidShape(999.dp) else tokens.shapes.chip
    return this.mjtSurface(shape = shape, tier = SurfaceTier.CHIP, tint = tint, active = active, tokens = tokens)
}

/** Frosted blur bar for sticky headers/overlays, delegating to [Modifier.mjtBlurBar]. */
@Composable
fun Modifier.liquidBlurBar(
    hazeState: HazeState? = LocalLiquidHazeState.current,
    blurRadius: Dp? = null,
): Modifier {
    val tokens = LocalDesignTokens.current
    val effective = blurRadius ?: tokens.surfaces.blurRadius
    val capped = if (tokens.mode == ThemeMode.MATERIAL_GLASS) minOf(effective, tokens.surfaces.blurRadius) else effective
    return this.mjtBlurBar(hazeState = hazeState, blurRadius = capped, tokens = tokens)
}

/** Root ambient backdrop delegating to [MjtBackdrop]. */
@Composable
fun LiquidAmbientBackdrop(
    coverUrl: String?,
    modifier: Modifier = Modifier,
) = MjtBackdrop(coverUrl = coverUrl, modifier = modifier)

/** Floating chrome surface delegating to [MjtDock]. */
@Composable
fun LiquidBackdropSurface(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    cornerRadiusDp: Float? = null,
    style: LiquidGlassStyle = LiquidGlassStyle.DOCK,
    coverUrl: String? = null,
    hazeState: HazeState? = LocalLiquidHazeState.current,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalDesignTokens.current
    if (style == LiquidGlassStyle.DOCK) {
        MjtDock(
            modifier = modifier,
            shape = shape ?: tokens.shapes.dock,
            cornerRadiusDp = cornerRadiusDp,
            coverUrl = coverUrl,
            hazeState = hazeState,
            content = content,
        )
    } else {
        androidx.compose.foundation.layout.Box(
            modifier = modifier.liquidGlass(shape = shape ?: tokens.shapes.card, style = style),
            content = content,
        )
    }
}
