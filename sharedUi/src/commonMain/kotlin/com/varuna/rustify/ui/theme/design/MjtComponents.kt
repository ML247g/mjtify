package com.varuna.rustify.ui.theme.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.varuna.rustify.ui.SoftCover
import com.varuna.rustify.ui.theme.LocalLiquidHazeState
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

/** Resolves the shape belonging to [tier] in the active visual system. */
fun DesignTokens.shapeFor(tier: SurfaceTier): Shape = when (tier) {
    SurfaceTier.DOCK -> shapes.dock
    SurfaceTier.CARD -> shapes.card
    SurfaceTier.CHIP -> shapes.chip
    SurfaceTier.SHEET -> shapes.sheet
    SurfaceTier.DIALOG -> shapes.dialog
    SurfaceTier.MENU -> shapes.menu
    SurfaceTier.TOP_BAR -> shapes.md
}

/** Resolves a theme-aware container color for dialogs, sheets or menus. */
fun DesignTokens.containerColorFor(tier: SurfaceTier): Color = when (tier) {
    SurfaceTier.DOCK -> colors.dockBackground
    SurfaceTier.CARD -> colors.cardBackground
    SurfaceTier.CHIP -> colors.chipBackground
    SurfaceTier.SHEET -> colors.sheetContainer
    SurfaceTier.DIALOG -> colors.dialogContainer
    SurfaceTier.MENU -> colors.menuContainer
    SurfaceTier.TOP_BAR -> colors.topBarContainer
}

/** Builds a cohesive border stroke for floating menus, dialogs and sheets. */
fun mjtMenuBorder(tokens: DesignTokens = ThemeEngine.activeTokens): BorderStroke = when (tokens.mode) {
    ThemeMode.MATERIAL_YOU -> BorderStroke(
        width = tokens.elevation.borderWidth,
        color = tokens.colors.outlineVariant,
    )
    ThemeMode.LIQUID_GLASS -> BorderStroke(
        width = tokens.elevation.borderWidth,
        brush = Brush.linearGradient(
            if (tokens.isDark) {
                listOf(
                    Color.White.copy(alpha = 0.34f),
                    tokens.colors.primary.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.08f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.90f),
                    tokens.colors.primary.copy(alpha = 0.28f),
                    Color(0xFF2E2546).copy(alpha = 0.14f),
                )
            }
        ),
    )
    ThemeMode.MATERIAL_GLASS -> BorderStroke(
        width = tokens.elevation.borderWidth,
        color = if (tokens.isDark) {
            tokens.colors.primary.copy(alpha = 0.22f)
        } else {
            tokens.colors.primary.copy(alpha = 0.20f)
        },
    )
}

/** Unified high-contrast switch styling adapted for dark and light across all three themes. */
@Composable
fun mjtSwitchColors(tokens: DesignTokens = LocalDesignTokens.current): SwitchColors {
    val c = tokens.colors
    return SwitchDefaults.colors(
        checkedThumbColor = c.onPrimary,
        checkedTrackColor = c.primary,
        checkedBorderColor = Color.Transparent,
        uncheckedThumbColor = if (c.isDark) Color(0xFFE0DCEB) else c.textSecondary,
        uncheckedTrackColor = if (c.isDark) Color.White.copy(alpha = 0.14f) else c.containerHighest,
        uncheckedBorderColor = if (c.isDark) Color.White.copy(alpha = 0.26f) else c.outline,
    )
}

/**
 * Core surface modifier adapting identically across Material You, Liquid Glass (API 31+ optics
 * and API < 31 lightweight translucent fallback) and Material Glass.
 */
@Composable
fun Modifier.mjtSurface(
    shape: Shape? = null,
    tier: SurfaceTier = SurfaceTier.CARD,
    tint: Color? = null,
    active: Boolean = false,
    tokens: DesignTokens = LocalDesignTokens.current,
): Modifier {
    val effectiveShape = shape ?: tokens.shapeFor(tier)
    val effectiveTint = tint ?: tokens.colors.primary
    val isDark = tokens.isDark

    return when (tokens.mode) {
        ThemeMode.MATERIAL_YOU -> {
            val fill = if (active) {
                effectiveTint.copy(alpha = tokens.surfaces.activeTintAlpha).compositeOver(tokens.colors.containerHigh)
            } else {
                when (tier) {
                    SurfaceTier.DOCK -> tokens.colors.containerHigh
                    SurfaceTier.CARD -> tokens.colors.containerHigh
                    SurfaceTier.CHIP -> tokens.colors.containerHighest
                    SurfaceTier.SHEET -> tokens.colors.container
                    SurfaceTier.DIALOG -> tokens.colors.containerHigh
                    SurfaceTier.MENU -> tokens.colors.containerHigh
                    SurfaceTier.TOP_BAR -> tokens.colors.background
                }
            }
            val borderColor = if (active) effectiveTint.copy(alpha = 0.72f) else tokens.colors.cardBorder
            this
                .clip(effectiveShape)
                .drawWithCache {
                    val outline = effectiveShape.createOutline(size, layoutDirection, this)
                    val strokePx = tokens.elevation.borderWidth.toPx()
                    onDrawWithContent {
                        drawOutline(outline, color = fill)
                        drawContent()
                        if (strokePx > 0f) {
                            drawOutline(outline, color = borderColor, style = Stroke(width = strokePx))
                        }
                    }
                }
        }

        ThemeMode.LIQUID_GLASS -> {
            val baseColor = when (tier) {
                SurfaceTier.DOCK -> tokens.colors.dockBackground
                SurfaceTier.CARD -> tokens.colors.cardBackground
                SurfaceTier.CHIP -> tokens.colors.chipBackground
                SurfaceTier.SHEET -> tokens.colors.sheetContainer
                SurfaceTier.DIALOG -> tokens.colors.dialogContainer
                SurfaceTier.MENU -> tokens.colors.menuContainer
                SurfaceTier.TOP_BAR -> tokens.colors.topBarContainer
            }
            val strokeWidth = if (tier == SurfaceTier.DOCK) tokens.elevation.rimWidth else tokens.elevation.borderWidth
            val rimStrength = tokens.surfaces.rimIntensity.coerceIn(0f, 1f)
            val highlightTop = when {
                active -> effectiveTint.copy(alpha = if (isDark) 0.84f else 0.90f)
                isDark -> Color.White.copy(alpha = ((if (tokens.surfaces.useLightFallback) 0.28f else 0.42f) * (0.45f + 0.95f * rimStrength)).coerceIn(0f, 0.72f))
                else -> Color.White.copy(alpha = (0.55f + 0.40f * rimStrength).coerceIn(0f, 0.95f))
            }
            val highlightMid = if (active) effectiveTint.copy(alpha = 0.50f) else effectiveTint.copy(alpha = ((if (isDark) 0.24f else 0.20f) * (0.5f + 0.85f * rimStrength)).coerceIn(0f, 0.55f))
            val highlightBot = if (isDark) Color.White.copy(alpha = (0.04f + 0.14f * rimStrength).coerceIn(0f, 0.24f)) else Color(0xFF2B2242).copy(alpha = 0.14f)
            val tintWash = effectiveTint.copy(alpha = if (active) tokens.surfaces.activeTintAlpha else tokens.surfaces.inactiveTintAlpha)

            this
                .clip(effectiveShape)
                .drawWithCache {
                    val outline = effectiveShape.createOutline(size, layoutDirection, this)
                    val strokePx = strokeWidth.toPx()
                    val volumetric = Brush.linearGradient(
                        colors = if (isDark) {
                            listOf(
                                Color.White.copy(alpha = if (tokens.surfaces.useLightFallback) 0.10f else if (active) 0.22f else 0.15f),
                                tintWash,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.18f),
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = if (active) 0.52f else 0.42f),
                                tintWash,
                                Color.Transparent,
                                Color(0xFF2B2242).copy(alpha = 0.04f),
                            )
                        },
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    )
                    val caustic = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(
                                alpha = if (tokens.surfaces.useLightFallback) 0.07f else if (tier == SurfaceTier.CARD) 0.11f else 0.15f
                            ),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = (size.height * 0.30f).coerceAtLeast(1f),
                    )
                    val rim = Brush.linearGradient(
                        colors = listOf(highlightTop, highlightMid, highlightBot),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    )
                    onDrawWithContent {
                        drawOutline(outline, color = baseColor)
                        drawOutline(outline, brush = volumetric)
                        drawOutline(outline, brush = caustic)
                        drawContent()
                        drawOutline(outline, brush = rim, style = Stroke(width = strokePx))
                    }
                }
        }

        ThemeMode.MATERIAL_GLASS -> {
            val baseColor = when (tier) {
                SurfaceTier.DOCK -> tokens.colors.dockBackground
                SurfaceTier.CARD -> tokens.colors.cardBackground
                SurfaceTier.CHIP -> tokens.colors.chipBackground
                SurfaceTier.SHEET -> tokens.colors.sheetContainer
                SurfaceTier.DIALOG -> tokens.colors.dialogContainer
                SurfaceTier.MENU -> tokens.colors.menuContainer
                SurfaceTier.TOP_BAR -> tokens.colors.topBarContainer
            }
            val wash = effectiveTint.copy(alpha = if (active) tokens.surfaces.activeTintAlpha else tokens.surfaces.inactiveTintAlpha * 0.8f)
            val topEdge = when {
                active -> effectiveTint.copy(alpha = 0.72f)
                isDark -> Color.White.copy(alpha = 0.20f)
                else -> Color.White.copy(alpha = 0.86f)
            }
            val bottomEdge = if (active) effectiveTint.copy(alpha = 0.38f) else tokens.colors.cardBorder

            this
                .clip(effectiveShape)
                .drawWithCache {
                    val outline = effectiveShape.createOutline(size, layoutDirection, this)
                    val strokePx = tokens.elevation.borderWidth.toPx()
                    val subtleDepth = Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(Color.White.copy(alpha = 0.055f), wash, Color.Transparent)
                        } else {
                            listOf(Color.White.copy(alpha = 0.38f), wash, Color(0xFF2B2242).copy(alpha = 0.025f))
                        },
                        startY = 0f,
                        endY = size.height.coerceAtLeast(1f),
                    )
                    val hairline = Brush.verticalGradient(
                        colors = listOf(topEdge, bottomEdge),
                        startY = 0f,
                        endY = size.height.coerceAtLeast(1f),
                    )
                    onDrawWithContent {
                        drawOutline(outline, color = baseColor)
                        drawOutline(outline, brush = subtleDepth)
                        drawContent()
                        drawOutline(outline, brush = hairline, style = Stroke(width = strokePx))
                    }
                }
        }
    }
}

/** Real-time Haze blur bar when the active theme enables blur on capable hardware, else clean fallback. */
@Composable
fun Modifier.mjtBlurBar(
    hazeState: HazeState? = LocalLiquidHazeState.current,
    blurRadius: Dp? = null,
    tokens: DesignTokens = LocalDesignTokens.current,
): Modifier {
    val effectiveRadius = blurRadius ?: tokens.surfaces.blurRadius
    if (!tokens.surfaces.useBlur || hazeState == null || effectiveRadius <= 0.dp) {
        val fallback = tokens.colors.topBarContainer.copy(alpha = if (tokens.mode == ThemeMode.MATERIAL_YOU) 0.96f else 0.92f)
        return this.background(fallback)
    }
    val isDark = tokens.isDark
    val bgBase = tokens.colors.background
    val tintColor = tokens.colors.topBarContainer
    val style = remember(isDark, bgBase, tintColor, effectiveRadius) {
        HazeBlurStyle {
            blurRadius(effectiveRadius)
            backgroundColor(bgBase)
            colorEffects(listOf(HazeColorEffect.tint(tintColor)))
        }
    }
    return this.hazeBlur(
        input = HazeInput.Sources(hazeState),
        style = style,
    )
}

/** Unified surface component shared across Material You, Liquid Glass and Material Glass. */
@Composable
fun MjtSurface(
    modifier: Modifier = Modifier,
    tier: SurfaceTier = SurfaceTier.CARD,
    shape: Shape? = null,
    tint: Color? = null,
    active: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalDesignTokens.current
    Box(
        modifier = modifier.mjtSurface(shape = shape, tier = tier, tint = tint, active = active, tokens = tokens),
        content = content,
    )
}

/** Unified card container respecting theme geometry, surfaces and optional click target (>= 48.dp when interactive). */
@Composable
fun MjtCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    active: Boolean = false,
    tint: Color? = null,
    contentPadding: PaddingValues? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalDesignTokens.current
    val padding = contentPadding ?: PaddingValues(tokens.spacing.cardPadding)
    val interactive = if (onClick != null) {
        Modifier
            .heightIn(min = tokens.spacing.minTouchTarget)
            .clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .mjtSurface(shape = tokens.shapes.card, tier = SurfaceTier.CARD, tint = tint, active = active, tokens = tokens)
            .then(interactive)
            .padding(padding),
        content = content,
    )
}

/** Unified button adhering to theme shape, contrast and >= 48.dp touch target height. */
@Composable
fun MjtButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val tokens = LocalDesignTokens.current
    val minHeight = modifier.heightIn(min = tokens.spacing.minTouchTarget)
    if (primary) {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = tokens.shapes.button,
            colors = ButtonDefaults.buttonColors(
                containerColor = tokens.colors.primary,
                contentColor = tokens.colors.onPrimary,
                disabledContainerColor = tokens.colors.containerHighest,
                disabledContentColor = tokens.colors.textMuted,
            ),
            modifier = minHeight,
            content = content,
        )
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = tokens.shapes.button,
            border = BorderStroke(tokens.elevation.borderWidth, tokens.colors.outline),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = tokens.colors.textPrimary,
                disabledContentColor = tokens.colors.textMuted,
            ),
            modifier = minHeight,
            content = content,
        )
    }
}

/** Unified selectable chip adhering to theme shape, contrast and >= 48.dp touch height. */
@Composable
fun MjtChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val tokens = LocalDesignTokens.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        leadingIcon = leadingIcon,
        shape = tokens.shapes.chip,
        modifier = modifier.heightIn(min = tokens.spacing.minTouchTarget),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = tokens.colors.chipBorder,
            selectedBorderColor = tokens.colors.primary,
            borderWidth = tokens.elevation.borderWidth,
            selectedBorderWidth = tokens.elevation.borderWidth,
        ),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = tokens.colors.chipBackground,
            labelColor = tokens.colors.textSecondary,
            iconColor = tokens.colors.textSecondary,
            selectedContainerColor = tokens.colors.secondaryContainer,
            selectedLabelColor = tokens.colors.onSecondaryContainer,
            selectedLeadingIconColor = tokens.colors.onSecondaryContainer,
        ),
    )
}

/** Unified bottom/overlay sheet container adapting across all three visual systems. */
@Composable
fun MjtSheet(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalDesignTokens.current
    Box(
        modifier = modifier.mjtSurface(
            shape = shape ?: tokens.shapes.sheet,
            tier = SurfaceTier.SHEET,
            tokens = tokens,
        ),
        content = content,
    )
}

/** Unified dialog wrapper adopting the active theme's container, border and corner geometry. */
@Composable
fun MjtDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: DialogProperties = DialogProperties(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalDesignTokens.current
    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        Surface(
            modifier = modifier,
            shape = tokens.shapes.dialog,
            color = tokens.colors.dialogContainer,
            border = mjtMenuBorder(tokens),
            tonalElevation = tokens.elevation.dialog,
        ) {
            Column(
                modifier = Modifier.padding(tokens.spacing.xl),
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm),
                content = content,
            )
        }
    }
}

/** Unified top bar container respecting the active theme's blur/tonal policy. */
@Composable
fun MjtTopBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val tokens = LocalDesignTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .mjtBlurBar(tokens = tokens)
            .padding(horizontal = tokens.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (navigationIcon != null) {
            Box(
                modifier = Modifier.heightIn(min = tokens.spacing.minTouchTarget),
                contentAlignment = Alignment.Center,
            ) { navigationIcon() }
        }
        Box(modifier = Modifier.weight(1f).padding(horizontal = tokens.spacing.xs)) { title() }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

/**
 * Floating dock / mini-player chrome supporting:
 * - Material You: crisp elevated tonal pill surface (no blur overhead).
 * - Liquid Glass: Haze 2.3.0 real-time refraction on API 31+ with clean translucent fallback on API < 31.
 * - Material Glass: selective Haze blur with calm architectural rim on API 31+ and clean fallback on API < 31.
 */
@Composable
fun MjtDock(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    cornerRadiusDp: Float? = null,
    coverUrl: String? = null,
    hazeState: HazeState? = LocalLiquidHazeState.current,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalDesignTokens.current
    val effectiveRadius = cornerRadiusDp?.dp ?: tokens.shapes.dockRadius
    val effectiveShape = when (tokens.mode) {
        ThemeMode.LIQUID_GLASS -> remember(effectiveRadius) { ContinuousRoundedCornerShape(effectiveRadius) }
        else -> shape ?: tokens.shapes.dock
    }

    if (tokens.mode == ThemeMode.LIQUID_GLASS && tokens.surfaces.useGlassRefraction && hazeState != null) {
        val continuous = remember(effectiveRadius) { ContinuousRoundedCornerShape(effectiveRadius) }
        val isDark = tokens.isDark
        val accent = tokens.colors.primary
        val dockBg = tokens.colors.dockBackground
        val fallback = tokens.colors.dockBackground.copy(alpha = 0.90f)
        val tintStrength = (tokens.surfaces.surfaceTintAlpha * 0.85f).coerceIn(0f, 0.34f)
        val rimScale = tokens.surfaces.rimIntensity.coerceIn(0f, 1f)
        val edgeColor = if (isDark) {
            Color.White.copy(alpha = (0.06f + 0.30f * rimScale).coerceIn(0f, 0.50f))
        } else {
            Color.White.copy(alpha = (0.45f + 0.45f * rimScale).coerceIn(0f, 0.95f))
        }
        val glassStyle = remember(continuous, isDark, accent, dockBg, fallback, tintStrength, edgeColor, tokens.surfaces) {
            GlassStyle.regular.then {
                shape(continuous)
                backgroundColor(dockBg)
                tint(accent.copy(alpha = tintStrength))
                fallbackColor(fallback)
                specularIntensity(tokens.surfaces.specularIntensity)
                ambientResponse(tokens.surfaces.ambientResponse)
                chromaticAberrationStrength(tokens.surfaces.chromaticAberration)
                rimHighlight(
                    intensity = tokens.surfaces.rimIntensity,
                    width = tokens.elevation.borderWidth,
                    sides = 0.35f,
                )
                edgeOutline(
                    color = edgeColor,
                    width = 0.75.dp,
                    topAndBottomStrength = 0.85f,
                )
            }
        }
        Box(
            modifier = modifier
                .clip(continuous)
                .hazeGlass(
                    input = HazeInput.Sources(hazeState),
                    style = glassStyle,
                ),
            content = content,
        )
        return
    }

    if (tokens.mode == ThemeMode.MATERIAL_GLASS && tokens.surfaces.useBlur && hazeState != null) {
        Box(
            modifier = modifier
                .clip(effectiveShape)
                .mjtBlurBar(hazeState = hazeState, blurRadius = tokens.surfaces.blurRadius, tokens = tokens)
                .mjtSurface(shape = effectiveShape, tier = SurfaceTier.DOCK, tokens = tokens),
            content = content,
        )
        return
    }

    Box(modifier = modifier.clip(effectiveShape)) {
        if (tokens.surfaces.useAmbientBackdrop && !coverUrl.isNullOrEmpty() && tokens.mode == ThemeMode.LIQUID_GLASS) {
            Box(modifier = Modifier.matchParentSize()) {
                SoftCover(
                    cover = coverUrl,
                    alpha = if (tokens.isOledBlack) 0.14f else if (tokens.isDark) 0.24f else 0.12f,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    tokens.colors.primary.copy(alpha = if (tokens.isDark) 0.10f else 0.06f),
                                    tokens.colors.ambientOrbSecondary.copy(alpha = if (tokens.isDark) 0.06f else 0.04f),
                                )
                            )
                        )
                )
            }
        }
        Box(
            modifier = Modifier.mjtSurface(shape = effectiveShape, tier = SurfaceTier.DOCK, tokens = tokens),
            content = content,
        )
    }
}

/**
 * Root backdrop differentiating all three visual systems cleanly without flicker:
 * - Material You: calm adaptive tonal canvas (respecting OLED black and Light mode).
 * - Liquid Glass: rich ambient orbs + soft cover wash.
 * - Material Glass: disciplined calibrated ambient tint over structured base.
 */
@Composable
fun MjtBackdrop(
    coverUrl: String?,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalDesignTokens.current
    val bg = tokens.colors.background
    val primary = tokens.colors.primary
    val orbSecondary = tokens.colors.ambientOrbSecondary
    val surfaces = tokens.surfaces

    Box(modifier = modifier.fillMaxSize().background(bg)) {
        if (!surfaces.useAmbientBackdrop) return@Box
        if (!coverUrl.isNullOrEmpty() && surfaces.coverBackdropAlpha > 0f) {
            SoftCover(
                cover = coverUrl,
                alpha = surfaces.coverBackdropAlpha,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                bg.copy(alpha = if (tokens.isOledBlack) 0.68f else if (tokens.isDark) 0.44f else 0.68f),
                                bg.copy(alpha = if (tokens.isOledBlack) 0.88f else if (tokens.isDark) 0.72f else 0.84f),
                                bg.copy(alpha = if (tokens.isOledBlack) 0.95f else if (tokens.isDark) 0.88f else 0.93f),
                            )
                        )
                    )
            )
        }
        if (surfaces.ambientOrbAlpha > 0f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxDim = size.maxDimension.coerceAtLeast(1f)
                val primaryOrb = primary.copy(alpha = surfaces.ambientOrbAlpha)
                val secondaryOrb = orbSecondary.copy(alpha = surfaces.ambientOrbAlpha * 0.72f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(primaryOrb, Color.Transparent),
                        center = Offset(size.width * 0.14f, size.height * 0.08f),
                        radius = maxDim * if (tokens.mode == ThemeMode.MATERIAL_GLASS) 0.56f else 0.66f,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(secondaryOrb, Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.88f),
                        radius = maxDim * if (tokens.mode == ThemeMode.MATERIAL_GLASS) 0.50f else 0.60f,
                    )
                )
            }
        }
    }
}

/** Exposes active theme typography cleanly for reusable headings. */
@Composable
fun mjtTypography() = MaterialTheme.typography
