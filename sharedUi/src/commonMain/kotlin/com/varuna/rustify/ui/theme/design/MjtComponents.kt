package com.varuna.rustify.ui.theme.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.varuna.rustify.ui.SoftCover
import com.varuna.rustify.ui.theme.LocalBackdropHazeState
import com.varuna.rustify.ui.theme.LocalLiquidHazeState
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import dev.chrisbanes.haze.glass.GlassOptics
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.OpticalSizeValue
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
    ThemeMode.LIQUID_GLASS -> {
        val rim = tokens.surfaces.rimIntensity.coerceIn(0f, 1f)
        BorderStroke(
            width = tokens.elevation.borderWidth,
            brush = Brush.linearGradient(
                if (tokens.isDark) {
                    listOf(
                        Color.White.copy(alpha = (0.08f + 0.44f * rim).coerceIn(0f, 0.65f)),
                        tokens.colors.primary.copy(alpha = (0.06f + 0.34f * rim).coerceIn(0f, 0.50f)),
                        Color.White.copy(alpha = (0.03f + 0.12f * rim).coerceIn(0f, 0.20f)),
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = (0.45f + 0.48f * rim).coerceIn(0f, 0.95f)),
                        tokens.colors.primary.copy(alpha = (0.08f + 0.32f * rim).coerceIn(0f, 0.48f)),
                        Color(0xFF2E2546).copy(alpha = (0.06f + 0.14f * rim).coerceIn(0f, 0.24f)),
                    )
                }
            ),
        )
    }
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
    hazeState: HazeState? = null,
    pressProgress: Float = 0f,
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
            val zoneEnabled = when (tier) {
                SurfaceTier.DOCK -> tokens.surfaces.glassOnDocks
                SurfaceTier.CARD, SurfaceTier.CHIP -> tokens.surfaces.glassOnCards
                SurfaceTier.SHEET, SurfaceTier.DIALOG, SurfaceTier.MENU, SurfaceTier.TOP_BAR -> tokens.surfaces.glassOnOverlays
            }
            val baseColor = when (tier) {
                SurfaceTier.DOCK -> tokens.colors.dockBackground
                SurfaceTier.CARD -> tokens.colors.cardBackground
                SurfaceTier.CHIP -> tokens.colors.chipBackground
                SurfaceTier.SHEET -> tokens.colors.sheetContainer
                SurfaceTier.DIALOG -> tokens.colors.dialogContainer
                SurfaceTier.MENU -> tokens.colors.menuContainer
                SurfaceTier.TOP_BAR -> tokens.colors.topBarContainer
            }
            if (!zoneEnabled) {
                val solid = baseColor.copy(alpha = 0.97f).compositeOver(tokens.colors.background)
                return this
                    .clip(effectiveShape)
                    .drawWithCache {
                        val outline = effectiveShape.createOutline(size, layoutDirection, this)
                        val strokePx = tokens.elevation.borderWidth.toPx()
                        onDrawWithContent {
                            drawOutline(outline, color = solid)
                            drawContent()
                            drawOutline(outline, color = tokens.colors.outlineVariant, style = Stroke(width = strokePx))
                        }
                    }
            }
            val glassTint = tokens.surfaces.tintOverride ?: effectiveTint
            val resolvedRadius = when (tier) {
                SurfaceTier.DOCK -> tokens.shapes.dockRadius
                SurfaceTier.CHIP -> 24.dp
                SurfaceTier.CARD -> tokens.shapes.cardRadius
                else -> 20.dp
            }
            val resolvedHaze = hazeState ?: when (tier) {
                SurfaceTier.DOCK, SurfaceTier.TOP_BAR -> LocalLiquidHazeState.current
                SurfaceTier.CARD, SurfaceTier.CHIP -> LocalBackdropHazeState.current ?: LocalLiquidHazeState.current
                else -> null
            }

            if (tokens.surfaces.useGlassRefraction && resolvedHaze != null) {
                val glassStyle = rememberLiquidGlassStyle(
                    shape = effectiveShape,
                    cornerRadius = resolvedRadius,
                    baseColor = baseColor,
                    tintBase = glassTint,
                    active = active,
                    tokens = tokens,
                    pressProgress = pressProgress,
                )
                if (glassStyle != null) {
                    return this
                        .clip(effectiveShape)
                        .hazeGlass(
                            input = HazeInput.Sources(resolvedHaze),
                            style = glassStyle,
                        )
                        .fresnelLiquidOverlay(
                            shape = effectiveShape,
                            cornerRadius = resolvedRadius,
                            tokens = tokens,
                            tint = glassTint,
                            active = active,
                            pressProgress = pressProgress,
                            tier = tier,
                        )
                }
            }

            if (tokens.surfaces.useBlur && resolvedHaze != null && tokens.surfaces.blurRadius.value.isFinite() && tokens.surfaces.blurRadius > 0.dp) {
                val blurRadius = tokens.surfaces.blurRadius
                val blurStyle = remember(isDark, tokens.colors.background, baseColor, blurRadius) {
                    runCatching {
                        HazeBlurStyle {
                            blurRadius(blurRadius)
                            backgroundColor(tokens.colors.background)
                            colorEffects(listOf(HazeColorEffect.tint(baseColor)))
                        }
                    }.getOrNull()
                }
                if (blurStyle != null) {
                    return this
                        .clip(effectiveShape)
                        .hazeBlur(
                            input = HazeInput.Sources(resolvedHaze),
                            style = blurStyle,
                        )
                        .fresnelLiquidOverlay(
                            shape = effectiveShape,
                            cornerRadius = resolvedRadius,
                            tokens = tokens,
                            tint = glassTint,
                            active = active,
                            pressProgress = pressProgress,
                            tier = tier,
                        )
                }
            }

            // API 29-30 / no-Haze layered translucent glass fallback with real Fresnel rim.
            val specStrength = tokens.surfaces.specularIntensity.coerceIn(0f, 1f)
            val shadowStrength = tokens.surfaces.shadowIntensity.coerceIn(0f, 1f)
            val tintWash = glassTint.copy(alpha = if (active) tokens.surfaces.activeTintAlpha else tokens.surfaces.inactiveTintAlpha)
            this
                .clip(effectiveShape)
                .drawWithCache {
                    val outline = effectiveShape.createOutline(size, layoutDirection, this)
                    val volumetric = Brush.linearGradient(
                        colors = if (isDark) {
                            listOf(
                                Color.White.copy(alpha = ((if (active) 0.18f else 0.11f) * (0.35f + 0.85f * specStrength)).coerceIn(0f, 0.28f)),
                                tintWash,
                                Color.Transparent,
                                Color.Black.copy(alpha = (0.05f + 0.28f * shadowStrength).coerceIn(0f, 0.36f)),
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = ((if (active) 0.46f else 0.34f) * (0.35f + 0.80f * specStrength)).coerceIn(0f, 0.62f)),
                                tintWash,
                                Color.Transparent,
                                Color(0xFF2B2242).copy(alpha = (0.02f + 0.12f * shadowStrength).coerceIn(0f, 0.16f)),
                            )
                        },
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    )
                    onDrawWithContent {
                        drawOutline(outline, color = baseColor)
                        drawOutline(outline, brush = volumetric)
                        drawContent()
                    }
                }
                .fresnelLiquidOverlay(
                    shape = effectiveShape,
                    cornerRadius = resolvedRadius,
                    tokens = tokens,
                    tint = glassTint,
                    active = active,
                    pressProgress = pressProgress,
                    tier = tier,
                )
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
            val startEdge = when {
                active -> effectiveTint.copy(alpha = 0.65f)
                isDark -> Color.White.copy(alpha = 0.16f)
                else -> Color.White.copy(alpha = 0.52f)
            }
            val endEdge = when {
                active -> effectiveTint.copy(alpha = 0.22f)
                isDark -> Color.White.copy(alpha = 0.05f)
                else -> Color(0xFF2B2242).copy(alpha = 0.10f)
            }

            this
                .clip(effectiveShape)
                .drawWithCache {
                    if (!size.width.isFinite() || !size.height.isFinite() || size.width <= 0f || size.height <= 0f) {
                        return@drawWithCache onDrawWithContent { drawContent() }
                    }
                    val outline = effectiveShape.createOutline(size, layoutDirection, this)
                    val strokePx = 1.dp.toPx()
                    val subtleDepth = Brush.linearGradient(
                        colors = if (isDark) {
                            listOf(Color.White.copy(alpha = 0.045f), wash, Color.Transparent)
                        } else {
                            listOf(Color.White.copy(alpha = 0.30f), wash, Color(0xFF2B2242).copy(alpha = 0.02f))
                        },
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    )
                    val hairline = Brush.linearGradient(
                        colors = listOf(startEdge, endEdge),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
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
    if (
        !tokens.surfaces.useBlur ||
        !tokens.surfaces.glassOnOverlays ||
        hazeState == null ||
        !effectiveRadius.value.isFinite() ||
        effectiveRadius <= 0.dp
    ) {
        val fallback = tokens.colors.topBarContainer.copy(alpha = if (tokens.mode == ThemeMode.MATERIAL_YOU) 0.96f else 0.94f)
        return this.background(fallback)
    }
    val isDark = tokens.isDark
    val bgBase = tokens.colors.background
    val tintColor = tokens.colors.topBarContainer
    val noise = tokens.surfaces.frostedTexture.safeIn(0f, 0.40f, 0f)
    val style = remember(isDark, bgBase, tintColor, effectiveRadius, noise) {
        runCatching {
            HazeBlurStyle {
                blurRadius(effectiveRadius)
                noiseFactor(noise)
                backgroundColor(bgBase)
                colorEffects(listOf(HazeColorEffect.tint(tintColor)))
            }
        }.getOrNull()
    }
    if (style == null) {
        val fallback = tokens.colors.topBarContainer.copy(alpha = if (tokens.mode == ThemeMode.MATERIAL_YOU) 0.96f else 0.94f)
        return this.background(fallback)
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
    hazeState: HazeState? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalDesignTokens.current
    Box(
        modifier = modifier.mjtSurface(
            shape = shape,
            tier = tier,
            tint = tint,
            active = active,
            tokens = tokens,
            hazeState = hazeState,
        ),
        content = content,
    )
}

/**
 * Interactive icon button with live Liquid Glass refraction/Fresnel optics and tactile
 * spring press bloom (`>= 48.dp` accessible touch target).
 */
@Composable
fun MjtGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    tint: Color? = null,
    hazeState: HazeState? = null,
    visualSize: Dp? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalDesignTokens.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressProgress by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        label = "glass_btn_press",
    )
    val scale = 1f - pressProgress * 0.08f
    val contentColor = when {
        !enabled -> tokens.colors.textMuted.copy(alpha = 0.45f)
        active -> tint ?: tokens.colors.primary
        else -> tokens.colors.textPrimary
    }

    if (visualSize != null) {
        Box(
            modifier = modifier
                .heightIn(min = tokens.spacing.minTouchTarget)
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(visualSize)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .mjtSurface(
                        shape = CircleShape,
                        tier = SurfaceTier.CHIP,
                        tint = tint,
                        active = active,
                        tokens = tokens,
                        hazeState = hazeState,
                        pressProgress = pressProgress,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(LocalContentColor provides contentColor) {
                    content()
                }
            }
        }
    } else {
        Box(
            modifier = modifier
                .heightIn(min = tokens.spacing.minTouchTarget)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .mjtSurface(
                    shape = CircleShape,
                    tier = SurfaceTier.CHIP,
                    tint = tint,
                    active = active,
                    tokens = tokens,
                    hazeState = hazeState,
                    pressProgress = pressProgress,
                )
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                content()
            }
        }
    }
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

    if (tokens.mode == ThemeMode.LIQUID_GLASS && tokens.surfaces.useGlassRefraction && tokens.surfaces.glassOnDocks && hazeState != null) {
        val continuous = remember(effectiveRadius) { ContinuousRoundedCornerShape(effectiveRadius) }
        val tintBase = tokens.surfaces.tintOverride ?: tokens.colors.primary
        val glassStyle = rememberLiquidGlassStyle(
            shape = continuous,
            cornerRadius = effectiveRadius,
            baseColor = tokens.colors.dockBackground,
            tintBase = tintBase,
            active = false,
            tokens = tokens,
            pressProgress = 0f,
        )
        if (glassStyle != null) {
            Box(
                modifier = modifier
                    .clip(continuous)
                    .hazeGlass(
                        input = HazeInput.Sources(hazeState),
                        style = glassStyle,
                    )
                    .fresnelLiquidOverlay(
                        shape = continuous,
                        cornerRadius = effectiveRadius,
                        tokens = tokens,
                        tint = tintBase,
                        active = false,
                        pressProgress = 0f,
                        tier = SurfaceTier.DOCK,
                    ),
                content = content,
            )
            return
        }
    }

    if (tokens.mode == ThemeMode.MATERIAL_GLASS && tokens.surfaces.useBlur && hazeState != null && tokens.surfaces.blurRadius.value.isFinite() && tokens.surfaces.blurRadius > 0.dp) {
        val blurRadius = tokens.surfaces.blurRadius
        val bgBase = tokens.colors.background
        val dockBg = tokens.colors.dockBackground
        val isDark = tokens.isDark
        val blurStyle = remember(isDark, bgBase, dockBg, blurRadius) {
            runCatching {
                HazeBlurStyle {
                    blurRadius(blurRadius)
                    backgroundColor(bgBase)
                    colorEffects(listOf(HazeColorEffect.tint(dockBg)))
                }
            }.getOrNull()
        }
        if (blurStyle != null) {
            val startEdge = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.52f)
            val endEdge = if (isDark) Color.White.copy(alpha = 0.05f) else Color(0xFF2B2242).copy(alpha = 0.10f)
            Box(
                modifier = modifier
                    .clip(effectiveShape)
                    .hazeBlur(
                        input = HazeInput.Sources(hazeState),
                        style = blurStyle,
                    )
                    .drawWithCache {
                        if (!size.width.isFinite() || !size.height.isFinite() || size.width <= 0f || size.height <= 0f) {
                            return@drawWithCache onDrawWithContent { drawContent() }
                        }
                        val outline = effectiveShape.createOutline(size, layoutDirection, this)
                        val strokePx = 1.dp.toPx()
                        val borderBrush = Brush.linearGradient(
                            colors = listOf(startEdge, endEdge),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height),
                        )
                        onDrawWithContent {
                            drawContent()
                            drawOutline(outline, brush = borderBrush, style = Stroke(width = strokePx))
                        }
                    },
                content = content,
            )
            return
        }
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

private fun Float.safeIn(min: Float, max: Float, fallback: Float): Float =
    if (isFinite()) coerceIn(min, max) else fallback

internal data class SafeLiquidGlassParams(
    val blurDp: Float,
    val refractionStrength: Float,
    val refractionHeightFraction: Float,
    val depth: Float,
    val chromaMultiplier: Float,
    val ambientResponse: Float,
    val chromaticAberration: Float,
    val edgeShadowAlpha: Float,
    val backingTintColor: Color,
    val fallbackColor: Color,
)

internal fun computeSafeLiquidGlassParams(
    baseColor: Color,
    tintBase: Color,
    active: Boolean,
    tokens: DesignTokens,
    pressProgress: Float,
): SafeLiquidGlassParams {
    val def = LiquidGlassConfig.Default
    val blurDp = tokens.surfaces.blurRadius.value.safeIn(
        LiquidGlassConfig.MIN_BLUR_DP,
        LiquidGlassConfig.MAX_BLUR_DP,
        def.blurRadiusDp,
    )
    val refractionStrength = tokens.surfaces.refractionStrength.safeIn(0f, 1f, 0.5f)
    val refractionHeightFraction = (0.06f + refractionStrength * 0.20f).safeIn(0.05f, 0.30f, 0.16f)
    val depth = (0.20f + refractionStrength * 0.65f).safeIn(0.15f, 0.90f, 0.55f)
    val chromaMultiplier = tokens.surfaces.vibrancy.safeIn(0.5f, 2f, 1.2f)
    val ambientResponse = tokens.surfaces.ambientResponse.safeIn(0f, 1f, 0.2f)
    val chromaticAberration = tokens.surfaces.chromaticAberration.safeIn(0f, 1f, 0.1f)
    val shadowStrength = tokens.surfaces.shadowIntensity.safeIn(0f, 1f, def.shadowIntensity)
    val edgeShadowAlpha = (shadowStrength * 0.22f).safeIn(0f, 0.26f, 0.10f)
    val tintStrength = (tokens.surfaces.surfaceTintAlpha * (if (active) 1.35f else 0.90f)).safeIn(0f, 0.40f, 0.12f)
    val backingAlpha = baseColor.alpha.safeIn(LiquidGlassConfig.MIN_OPACITY, 0.96f, def.dockOpacity)
    val backingTintColor = lerp(baseColor.copy(alpha = 1f), tintBase.copy(alpha = 1f), tintStrength).copy(alpha = backingAlpha)
    val fallbackColor = backingTintColor.copy(alpha = maxOf(backingAlpha, 0.90f))
    return SafeLiquidGlassParams(
        blurDp = blurDp,
        refractionStrength = refractionStrength,
        refractionHeightFraction = refractionHeightFraction,
        depth = depth,
        chromaMultiplier = chromaMultiplier,
        ambientResponse = ambientResponse,
        chromaticAberration = chromaticAberration,
        edgeShadowAlpha = edgeShadowAlpha,
        backingTintColor = backingTintColor,
        fallbackColor = fallbackColor,
    )
}

internal fun buildSafeLiquidGlassOptics(params: SafeLiquidGlassParams): GlassOptics? =
    runCatching {
        GlassOptics.regular.copy(
            blurRadius = OpticalSizeValue.Fixed(params.blurDp.dp),
            refractionStrength = params.refractionStrength,
            refractionHeightFraction = params.refractionHeightFraction,
            depth = OpticalSizeValue.Fixed(params.depth),
        )
    }.getOrNull()

@Composable
private fun rememberLiquidGlassStyle(
    shape: Shape,
    cornerRadius: Dp,
    baseColor: Color,
    tintBase: Color,
    active: Boolean,
    tokens: DesignTokens,
    pressProgress: Float,
): GlassStyle? {
    val isDark = tokens.isDark
    val bgBase = tokens.colors.background
    val safeRadiusDp = if (cornerRadius.value.isFinite() && cornerRadius.value > 0f) cornerRadius else LiquidGlassConfig.Default.cornerRadiusDp.dp
    val params = remember(baseColor, tintBase, active, tokens.surfaces, pressProgress) {
        computeSafeLiquidGlassParams(
            baseColor = baseColor,
            tintBase = tintBase,
            active = active,
            tokens = tokens,
            pressProgress = pressProgress,
        )
    }
    return remember(shape, safeRadiusDp, isDark, bgBase, params) {
        val safeOptics = buildSafeLiquidGlassOptics(params) ?: return@remember null
        runCatching {
            GlassStyle.regular.then {
                runCatching {
                    when (shape) {
                        is ContinuousRoundedCornerShape -> shape(shape)
                        is RoundedCornerShape -> shape(shape)
                        else -> shape(ContinuousRoundedCornerShape(safeRadiusDp))
                    }
                    optics(safeOptics)
                    backgroundColor(bgBase)
                    tint(params.backingTintColor)
                    fallbackColor(params.fallbackColor)
                    chromaMultiplier(params.chromaMultiplier)
                    // Disable Haze specular/rim center-peaked glow so wide pills never bulge at x = 0.5.
                    specularIntensity(0f)
                    ambientResponse(params.ambientResponse)
                    chromaticAberrationStrength(params.chromaticAberration)
                    edgeShadow(Color.Black.copy(alpha = params.edgeShadowAlpha))
                    edgeSoftness(0.dp)
                    rimHighlight(intensity = 0f, width = 0.dp, sides = 0f)
                    edgeOutline(color = Color.Transparent, width = 0.dp, topAndBottomStrength = 0f)
                }
            }
        }.getOrNull()
    }
}

/**
 * Draws a clean, uniform `1.dp` diagonal corner-to-corner glass border and subtle monotonic
 * interior sheen (eliminating center-peaked bulges on wide pills).
 * Uses Android 13+ AGSL `RuntimeShader` when available, otherwise clean Compose diagonal gradients.
 */
private fun Modifier.fresnelLiquidOverlay(
    shape: Shape,
    cornerRadius: Dp,
    tokens: DesignTokens,
    tint: Color,
    active: Boolean,
    pressProgress: Float,
    tier: SurfaceTier,
): Modifier {
    val isDark = tokens.isDark
    val rimStrength = tokens.surfaces.rimIntensity.safeIn(0f, 1f, 0f)
    val specStrength = tokens.surfaces.specularIntensity.safeIn(0f, 1f, 0f)
    val refract = tokens.surfaces.refractionStrength.safeIn(0f, 1f, 0f)
    val safePress = pressProgress.safeIn(0f, 1f, 0f)

    return this.drawWithCache {
        if (!size.width.isFinite() || !size.height.isFinite() || size.width <= 0f || size.height <= 0f) {
            return@drawWithCache onDrawWithContent { drawContent() }
        }
        val outline = shape.createOutline(size, layoutDirection, this)
        val rawRadiusPx = if (cornerRadius.value.isFinite() && cornerRadius.value > 0f) cornerRadius.toPx() else 1f
        val radiusPx = rawRadiusPx.coerceIn(1f, (size.minDimension * 0.5f).coerceAtLeast(1f))
        val agslBrush = if (specStrength > 0.01f || safePress > 0.01f) {
            createLiquidGlassOpticalBrush(
                widthPx = size.width,
                heightPx = size.height,
                cornerRadiusPx = radiusPx,
                refractionStrength = refract,
                specularIntensity = specStrength,
                rimIntensity = rimStrength,
                pressProgress = safePress,
                tintColor = tint,
                isDark = isDark,
            )
        } else {
            null
        }
        val diagonalSheen = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(
                    alpha = ((if (isDark) 0.07f else 0.22f) * specStrength + safePress * 0.08f).coerceIn(0f, 0.28f),
                ),
                Color.Transparent,
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        )
        val borderStart = when {
            active -> tint.copy(alpha = 0.65f)
            isDark -> Color.White.copy(alpha = (0.04f + 0.20f * rimStrength).coerceIn(0f, 0.26f))
            else -> Color.White.copy(alpha = (0.30f + 0.30f * rimStrength).coerceIn(0f, 0.65f))
        }
        val borderEnd = when {
            active -> tint.copy(alpha = 0.22f)
            isDark -> Color.White.copy(alpha = (0.014f + 0.06f * rimStrength).coerceIn(0f, 0.09f))
            else -> Color(0xFF2B2242).copy(alpha = (0.06f + 0.08f * rimStrength).coerceIn(0f, 0.16f))
        }
        val diagonalBorder = Brush.linearGradient(
            colors = listOf(borderStart, borderEnd),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        )
        val strokePx = 1.dp.toPx()

        onDrawWithContent {
            drawContent()
            if (agslBrush != null) {
                drawOutline(outline, brush = agslBrush)
            } else {
                if (specStrength > 0.02f || safePress > 0.01f) {
                    drawOutline(outline, brush = diagonalSheen)
                }
                if (safePress > 0.01f) {
                    drawOutline(outline, color = tint.copy(alpha = (safePress * 0.14f).coerceIn(0f, 0.18f)))
                }
            }
            if (active || rimStrength > 0.01f) {
                drawOutline(outline, brush = diagonalBorder, style = Stroke(width = strokePx))
            }
        }
    }
}
