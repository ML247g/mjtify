package com.varuna.rustify.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.varuna.rustify.ui.SoftCover
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

/** Optical tier for a Liquid Glass surface. */
enum class LiquidGlassStyle { DOCK, CARD, CHIP, SHEET }

/** Shared Haze backdrop state captured by the root content layer for real-time refraction. */
val LocalLiquidHazeState = compositionLocalOf<HazeState?> { null }

/** Measured height of the floating bottom chrome (MiniPlayer + Dock) for full-bleed scroll lists. */
val LocalFloatingBottomInset = compositionLocalOf<Dp> { 0.dp }

/** Continuous squircle corner shape matching Apple/Haze Liquid Glass geometry. */
fun liquidShape(radius: Dp = 20.dp): ContinuousRoundedCornerShape = ContinuousRoundedCornerShape(radius)

/** Shared translucent container colours for sheets, menus and dialogs. */
object LiquidGlassColors {
    val sheetContainer: Color
        get() = when {
            !Look.liquidGlass -> if (Look.black) Color(0xFF0B0B0D) else Color(0xFF1A1822)
            Look.black -> Color(0xEB0D0B14)
            else -> Color(0xE0171424)
        }
    val menuContainer: Color
        get() = when {
            !Look.liquidGlass -> if (Look.black) Color(0xFF101014) else Color(0xFF201D2A)
            Look.black -> Color(0xED12101C)
            else -> Color(0xE61C182C)
        }
    val dialogContainer: Color
        get() = when {
            !Look.liquidGlass -> if (Look.black) Color(0xFF0F0F12) else Color(0xFF1E1B28)
            Look.black -> Color(0xF0110F1A)
            else -> Color(0xE81A162A)
        }

    fun menuBorder(): BorderStroke = if (!Look.liquidGlass) {
        BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    } else {
        BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.34f),
                    AccentColor.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.08f),
                )
            ),
        )
    }
}

/**
 * Draws the multi-layer Obsidian-Violet Liquid Glass surface (smoked base, diagonal volumetric
 * refraction, upper caustic sheen and specular Fresnel rim) behind sharp, unaffected content.
 * When [Look.liquidGlass] is turned off in Settings, falls back to a clean solid dark surface.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    style: LiquidGlassStyle = LiquidGlassStyle.CARD,
    tint: Color = AccentColor,
    active: Boolean = false,
): Modifier {
    val black = Look.black
    val glassOn = Look.liquidGlass
    if (!glassOn) {
        val solidBase = when (style) {
            LiquidGlassStyle.DOCK -> if (black) Color(0xFF0E0E12) else Color(0xFF1B1824)
            LiquidGlassStyle.CARD -> if (black) Color(0xFF101014) else Color(0xFF1E1B28)
            LiquidGlassStyle.CHIP -> if (black) Color(0xFF16161C) else Color(0xFF252130)
            LiquidGlassStyle.SHEET -> if (black) Color(0xFF0A0A0D) else Color(0xFF171420)
        }
        val stroke = if (active) tint.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.10f)
        return this
            .clip(shape)
            .drawWithCache {
                val outline = shape.createOutline(size, layoutDirection, this)
                val strokePx = 1.dp.toPx()
                onDrawWithContent {
                    drawOutline(outline, color = if (active) tint.copy(alpha = 0.16f) else solidBase)
                    drawContent()
                    drawOutline(outline, color = stroke, style = Stroke(width = strokePx))
                }
            }
    }

    val baseAlpha = when (style) {
        LiquidGlassStyle.DOCK -> if (black) 0.72f else 0.58f
        LiquidGlassStyle.CARD -> if (black) 0.60f else 0.48f
        LiquidGlassStyle.CHIP -> if (black) 0.50f else 0.38f
        LiquidGlassStyle.SHEET -> if (black) 0.90f else 0.84f
    }
    val baseColor = if (black) Color(0xFF0A0812) else Color(0xFF171326)
    val strokeWidth = if (style == LiquidGlassStyle.DOCK) 1.2.dp else 1.dp
    val borderTop = if (active) tint.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.42f)
    val borderMid = if (active) tint.copy(alpha = 0.48f) else tint.copy(alpha = 0.26f)
    val borderBot = if (active) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.09f)
    val tintWash = if (active) tint.copy(alpha = 0.28f) else tint.copy(alpha = 0.08f)

    return this
        .clip(shape)
        .drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            val strokePx = strokeWidth.toPx()
            val volumetricBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (active) 0.24f else 0.17f),
                    tintWash,
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.20f),
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
            val causticBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (style == LiquidGlassStyle.CARD) 0.11f else 0.15f),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = (size.height * 0.30f).coerceAtLeast(1f),
            )
            val rimBrush = Brush.linearGradient(
                colors = listOf(borderTop, borderMid, borderBot),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
            onDrawWithContent {
                drawOutline(outline, color = baseColor.copy(alpha = baseAlpha))
                drawOutline(outline, brush = volumetricBrush)
                drawOutline(outline, brush = causticBrush)
                drawContent()
                drawOutline(outline, brush = rimBrush, style = Stroke(width = strokePx))
            }
        }
}

/** Convenience card surface using continuous rounded corners and Liquid Glass styling. */
@Composable
fun Modifier.liquidCard(
    radius: Dp = 20.dp,
    tint: Color = AccentColor,
    active: Boolean = false,
): Modifier = liquidGlass(
    shape = liquidShape(radius),
    style = LiquidGlassStyle.CARD,
    tint = tint,
    active = active,
)

/** Convenience pill/chip surface using continuous corners and Liquid Glass styling. */
@Composable
fun Modifier.liquidChip(
    active: Boolean = false,
    tint: Color = AccentColor,
): Modifier = liquidGlass(
    shape = liquidShape(999.dp),
    style = LiquidGlassStyle.CHIP,
    tint = tint,
    active = active,
)

/**
 * Frosted blur bar for sticky headers and pinned overlays, sampling [LocalLiquidHazeState]
 * through Haze Blur when Liquid Glass is active.
 */
@Composable
fun Modifier.liquidBlurBar(
    hazeState: HazeState? = LocalLiquidHazeState.current,
    blurRadius: Dp = 20.dp,
): Modifier {
    val black = Look.black
    val tintColor = if (black) Color(0xFF0A0812).copy(alpha = 0.62f) else Color(0xFF141122).copy(alpha = 0.52f)
    if (!Look.liquidGlass || hazeState == null) {
        val fallback = if (black) Color(0xEE08070D) else Color(0xE8110E1B)
        return this.background(fallback)
    }
    val style = remember(black, tintColor, blurRadius) {
        HazeBlurStyle {
            blurRadius(blurRadius)
            backgroundColor(if (black) Color(0xFF08070D) else Color(0xFF110E1B))
            colorEffects(listOf(HazeColorEffect.tint(tintColor)))
        }
    }
    return this.hazeBlur(
        input = HazeInput.Sources(hazeState),
        style = style,
    )
}

/**
 * Ambient liquid light canvas placed behind the root content so translucent glass docks, cards
 * and chips catch colour from the currently playing track and subtle violet-lavender orbs.
 */
@Composable
fun LiquidAmbientBackdrop(
    coverUrl: String?,
    modifier: Modifier = Modifier,
) {
    val black = Look.black
    val accent = AccentColor
    val bg = AppBackground

    Box(modifier = modifier.fillMaxSize().background(bg)) {
        if (!Look.liquidGlass) return@Box
        if (!coverUrl.isNullOrEmpty()) {
            SoftCover(
                cover = coverUrl,
                alpha = if (black) 0.12f else 0.28f,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                bg.copy(alpha = if (black) 0.62f else 0.38f),
                                bg.copy(alpha = if (black) 0.86f else 0.68f),
                                bg.copy(alpha = if (black) 0.94f else 0.84f),
                            )
                        )
                    )
            )
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topOrbColor = accent.copy(alpha = if (black) 0.08f else 0.22f)
            val botOrbColor = Color(0xFF7B61FF).copy(alpha = if (black) 0.05f else 0.16f)
            val maxDim = size.maxDimension.coerceAtLeast(1f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(topOrbColor, Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.08f),
                    radius = maxDim * 0.64f,
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(botOrbColor, Color.Transparent),
                    center = Offset(size.width * 0.90f, size.height * 0.88f),
                    radius = maxDim * 0.60f,
                )
            )
        }
    }
}

/**
 * Floating glass surface powered by Haze 2.3.0 real-time Liquid Glass refraction when a
 * [LocalLiquidHazeState] is provided and [Look.liquidGlass] is enabled. Falls back cleanly
 * to the multi-layer Obsidian-Violet [liquidGlass] surface otherwise.
 */
@Composable
fun LiquidBackdropSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    cornerRadiusDp: Float = 24f,
    style: LiquidGlassStyle = LiquidGlassStyle.DOCK,
    coverUrl: String? = null,
    hazeState: HazeState? = LocalLiquidHazeState.current,
    content: @Composable BoxScope.() -> Unit,
) {
    val accent = AccentColor
    val black = Look.black
    val continuous = remember(cornerRadiusDp) { ContinuousRoundedCornerShape(cornerRadiusDp.dp) }

    if (Look.liquidGlass && hazeState != null) {
        val glassStyle = remember(continuous, style, black, accent) {
            val isDock = style == LiquidGlassStyle.DOCK
            GlassStyle.regular.then {
                shape(continuous)
                backgroundColor(
                    if (black) Color(0xFF0A0812).copy(alpha = if (isDock) 0.56f else 0.48f)
                    else Color(0xFF151226).copy(alpha = if (isDock) 0.40f else 0.34f)
                )
                tint(accent.copy(alpha = if (black) 0.07f else 0.13f))
                fallbackColor(
                    if (black) Color(0xDD0A0812) else Color(0xCC171326)
                )
                specularIntensity(if (isDock) 0.62f else 0.48f)
                ambientResponse(if (isDock) 0.28f else 0.22f)
                chromaticAberrationStrength(if (isDock) 0.22f else 0.12f)
                rimHighlight(
                    intensity = if (black) 0.38f else 0.48f,
                    width = 1.dp,
                    sides = 0.35f,
                )
                edgeOutline(
                    color = Color.White.copy(alpha = if (black) 0.16f else 0.24f),
                    width = 0.75.dp,
                    topAndBottomStrength = 0.85f,
                )
            }
        }
        Box(
            modifier = modifier.hazeGlass(
                input = HazeInput.Sources(hazeState),
                style = glassStyle,
            ),
            content = content,
        )
        return
    }

    Box(modifier = modifier.clip(continuous)) {
        if (Look.liquidGlass) {
            Box(modifier = Modifier.matchParentSize()) {
                if (!coverUrl.isNullOrEmpty()) {
                    SoftCover(cover = coverUrl, alpha = if (black) 0.18f else 0.35f, modifier = Modifier.fillMaxSize())
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    accent.copy(alpha = if (black) 0.07f else 0.16f),
                                    Color(0xFF7B61FF).copy(alpha = if (black) 0.04f else 0.10f),
                                )
                            )
                        )
                )
            }
        }
        Box(
            modifier = Modifier.liquidGlass(shape = continuous, style = style, tint = accent),
            content = content,
        )
    }
}
