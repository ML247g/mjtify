package com.varuna.rustify.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.varuna.rustify.ui.SoftCover

/** Optical tier for a Liquid Glass surface. */
enum class LiquidGlassStyle { DOCK, CARD, CHIP, SHEET }

/** Shared translucent container colours for sheets, menus and dialogs. */
object LiquidGlassColors {
    val sheetContainer: Color
        get() = if (Look.black) Color(0xF20D0B14) else Color(0xEB171424)
    val menuContainer: Color
        get() = if (Look.black) Color(0xF412101C) else Color(0xF01C182C)
    val dialogContainer: Color
        get() = if (Look.black) Color(0xF5110F1A) else Color(0xF21A162A)

    fun menuBorder(): BorderStroke = BorderStroke(
        width = 1.dp,
        brush = Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.30f),
                AccentColor.copy(alpha = 0.22f),
                Color.White.copy(alpha = 0.08f),
            )
        ),
    )
}

/**
 * Draws the multi-layer Obsidian-Violet Liquid Glass surface (smoked base, diagonal volumetric
 * refraction, upper caustic sheen and specular Fresnel rim) behind sharp, unaffected content.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    style: LiquidGlassStyle = LiquidGlassStyle.CARD,
    tint: Color = AccentColor,
    active: Boolean = false,
): Modifier {
    val black = Look.black
    val baseAlpha = when (style) {
        LiquidGlassStyle.DOCK -> if (black) 0.72f else 0.62f
        LiquidGlassStyle.CARD -> if (black) 0.62f else 0.52f
        LiquidGlassStyle.CHIP -> if (black) 0.52f else 0.42f
        LiquidGlassStyle.SHEET -> if (black) 0.92f else 0.86f
    }
    val baseColor = if (black) Color(0xFF0A0812) else Color(0xFF171326)
    val strokeWidth = if (style == LiquidGlassStyle.DOCK) 1.2.dp else 1.dp
    val borderTop = if (active) tint.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.40f)
    val borderMid = if (active) tint.copy(alpha = 0.45f) else tint.copy(alpha = 0.26f)
    val borderBot = if (active) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.09f)
    val tintWash = if (active) tint.copy(alpha = 0.26f) else tint.copy(alpha = 0.07f)

    return this
        .clip(shape)
        .drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            val strokePx = strokeWidth.toPx()
            val volumetricBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (active) 0.22f else 0.16f),
                    tintWash,
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.22f),
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
            val causticBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (style == LiquidGlassStyle.CARD) 0.11f else 0.14f),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = (size.height * 0.28f).coerceAtLeast(1f),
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

/**
 * Ambient liquid light canvas placed behind the root Scaffold so translucent glass docks, cards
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
        if (!coverUrl.isNullOrEmpty()) {
            SoftCover(
                cover = coverUrl,
                alpha = if (black) 0.10f else 0.24f,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                bg.copy(alpha = if (black) 0.65f else 0.42f),
                                bg.copy(alpha = if (black) 0.88f else 0.72f),
                                bg.copy(alpha = if (black) 0.96f else 0.88f),
                            )
                        )
                    )
            )
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topOrbColor = accent.copy(alpha = if (black) 0.06f else 0.18f)
            val botOrbColor = Color(0xFF7B61FF).copy(alpha = if (black) 0.04f else 0.13f)
            val maxDim = size.maxDimension.coerceAtLeast(1f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(topOrbColor, Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.08f),
                    radius = maxDim * 0.62f,
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(botOrbColor, Color.Transparent),
                    center = Offset(size.width * 0.90f, size.height * 0.88f),
                    radius = maxDim * 0.58f,
                )
            )
        }
    }
}

/**
 * Floating glass surface with an isolated backdrop layer processed by the platform optical effect
 * (AGSL RuntimeShader + RenderEffect blur on Android 13+, RenderEffect blur on Android 12).
 * Content stays crisp on top of the frosted lens layer.
 */
@Composable
fun LiquidBackdropSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    cornerRadiusDp: Float = 24f,
    style: LiquidGlassStyle = LiquidGlassStyle.DOCK,
    coverUrl: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val accent = AccentColor
    Box(modifier = modifier.clip(shape)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .liquidGlassBackdropEffect(cornerRadiusDp = cornerRadiusDp, tint = accent)
        ) {
            if (!coverUrl.isNullOrEmpty()) {
                SoftCover(cover = coverUrl, alpha = if (Look.black) 0.18f else 0.35f, modifier = Modifier.fillMaxSize())
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accent.copy(alpha = if (Look.black) 0.07f else 0.16f),
                                Color(0xFF7B61FF).copy(alpha = if (Look.black) 0.04f else 0.10f),
                            )
                        )
                    )
            )
        }
        Box(
            modifier = Modifier.liquidGlass(shape = shape, style = style, tint = accent),
            content = content,
        )
    }
}

/**
 * Platform-specific optical backdrop filter applied ONLY to the background layer of a glass lens.
 */
expect fun Modifier.liquidGlassBackdropEffect(cornerRadiusDp: Float, tint: Color): Modifier
