package com.varuna.rustify.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.compose.asPainter
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.varuna.rustify.bridge.CoreRequests
import com.varuna.rustify.platform.Log
import com.varuna.rustify.ui.theme.AppBackground
import com.varuna.rustify.ui.theme.Look
import com.varuna.rustify.ui.theme.design.LocalDesignTokens
import kotlinx.coroutines.CancellationException
import kotlin.math.abs

/**
 * Resolved accent and dynamic backdrop palette extracted from a track cover.
 * Achromatic covers (black, white, greyscale) produce an elegant neutral palette instead of
 * falling back to the theme's purple accent.
 */
@Immutable
data class CoverPalette(
    val accent: Color,
    val backdropPrimary: Color,
    val backdropSecondary: Color,
    val backdropTertiary: Color,
    val isMonochrome: Boolean,
)

/** Pixels that can be read back: Android would decode into video memory otherwise. */
expect fun ImageRequest.Builder.readable(): ImageRequest.Builder

private const val SIDE = 24

/** Dresses the app in the colour of [cover] while that is the choice in Settings. */
@Composable
fun CoverAccent(cover: String?) {
    val context = LocalPlatformContext.current
    val isDark = LocalDesignTokens.current.isDark
    LaunchedEffect(cover, Look.choice, isDark) {
        if (Look.choice != Look.COVER) return@LaunchedEffect
        try {
            Look.fromCover(cover?.let { coverPaletteOf(it, context, isDark)?.accent })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("CoverAccent", "no colour from the cover", e)
        }
    }
}

/** On a computer the window's frame goes on with the player's backdrop: [cover] blurred at half strength, or the dark over a video. */
@Composable
fun FrameLike(cover: String?, overVideo: Boolean) {
    if (LocalAppPlatform.current.kind != AppPlatform.Kind.DESKTOP) return
    val context = LocalPlatformContext.current
    LaunchedEffect(cover, overVideo, Look.black) {
        Look.top = if (overVideo) Color(0xFF0A0A0A) else cover?.let { pixelsOf(it, context) }?.let { half(it.take(SIDE * SIDE / 3), AppBackground) }
    }
    DisposableEffect(Unit) { onDispose { Look.top = null } }
}

/** The average of [pixels], halfway to [under]. */
internal fun half(pixels: List<Int>, under: Color): Color {
    fun average(shift: Int) = pixels.sumOf { it shr shift and 0xFF } / 255f / pixels.size
    return Color((average(16) + under.red) / 2, (average(8) + under.green) / 2, (average(0) + under.blue) / 2)
}

/** The colour that stands out in [cover], 0xRRGGBB; null for a grey one. */
internal suspend fun colourOf(cover: String, context: PlatformContext): Int? =
    pixelsOf(cover, context)?.let { CoreRequests.accentOf(it)?.and(0xFFFFFF) }

/** Full adaptive palette (chromatic or monochrome neutral) for [cover]. */
internal suspend fun coverPaletteOf(cover: String, context: PlatformContext, isDark: Boolean): CoverPalette? {
    val pixels = pixelsOf(cover, context) ?: return null
    val coreAccent = runCatching { CoreRequests.accentOf(pixels)?.and(0xFFFFFF) }.getOrNull()
    return analyzeCoverPixels(pixels, coreAccent, isDark)
}

/**
 * Pure pixel analyzer detecting chroma and saturation directly in ARGB pixels.
 * When a cover is monochrome/achromatic (black, white, greyscale), returns a refined neutral
 * charcoal/graphite/silver palette without forcing a purple tint.
 */
internal fun analyzeCoverPixels(pixels: IntArray, coreAccentRgb: Int?, isDark: Boolean): CoverPalette {
    var opaqueCount = 0
    var chromaticCount = 0
    var lightnessSum = 0f
    var wR = 0f
    var wG = 0f
    var wB = 0f
    var wSum = 0f

    for (argb in pixels) {
        val a = (argb ushr 24) and 0xFF
        if (a < 128) continue
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        val l = (max + min) * 0.5f
        val s = if (delta == 0f) 0f else (delta / (1f - abs(2f * l - 1f))).coerceIn(0f, 1f)

        opaqueCount++
        lightnessSum += l
        if (delta >= 0.14f && s >= 0.18f && l in 0.08f..0.92f) {
            chromaticCount++
            val weight = s * (0.4f + delta)
            wR += r * weight
            wG += g * weight
            wB += b * weight
            wSum += weight
        }
    }

    if (opaqueCount == 0) {
        return monochromePalette(avgLightness = 0.5f, isDark = isDark)
    }

    val avgLightness = lightnessSum / opaqueCount
    val chromaticFraction = chromaticCount.toFloat() / opaqueCount

    if (chromaticFraction < 0.06f || (coreAccentRgb == null && chromaticFraction < 0.12f)) {
        return monochromePalette(avgLightness = avgLightness, isDark = isDark)
    }

    val accent = when {
        coreAccentRgb != null -> Color(0xFF000000L or (coreAccentRgb and 0xFFFFFF).toLong())
        wSum > 0f -> Color(
            red = (wR / wSum).coerceIn(0f, 1f),
            green = (wG / wSum).coerceIn(0f, 1f),
            blue = (wB / wSum).coerceIn(0f, 1f),
        )
        else -> return monochromePalette(avgLightness = avgLightness, isDark = isDark)
    }

    return CoverPalette(
        accent = accent,
        backdropPrimary = accent,
        backdropSecondary = shiftCoverHue(accent, 34f),
        backdropTertiary = shiftCoverHue(accent, -42f),
        isMonochrome = false,
    )
}

private fun monochromePalette(avgLightness: Float, isDark: Boolean): CoverPalette =
    if (isDark) {
        when {
            avgLightness >= 0.65f -> CoverPalette(
                accent = Color(0xFFE8E8E8),
                backdropPrimary = Color(0xFF606060),
                backdropSecondary = Color(0xFF3E3E3E),
                backdropTertiary = Color(0xFF262626),
                isMonochrome = true,
            )
            avgLightness <= 0.30f -> CoverPalette(
                accent = Color(0xFFD8D8D8),
                backdropPrimary = Color(0xFF3B3B3B),
                backdropSecondary = Color(0xFF272727),
                backdropTertiary = Color(0xFF181818),
                isMonochrome = true,
            )
            else -> CoverPalette(
                accent = Color(0xFFDFDFDF),
                backdropPrimary = Color(0xFF505050),
                backdropSecondary = Color(0xFF333333),
                backdropTertiary = Color(0xFF212121),
                isMonochrome = true,
            )
        }
    } else {
        CoverPalette(
            accent = Color(0xFF2C2C2C),
            backdropPrimary = Color(0xFF7D7D7D),
            backdropSecondary = Color(0xFFA2A2A2),
            backdropTertiary = Color(0xFFCACACA),
            isMonochrome = true,
        )
    }

internal fun shiftCoverHue(color: Color, degrees: Float): Color {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    var h = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }
    if (h < 0f) h += 360f
    h = (h + degrees) % 360f
    if (h < 0f) h += 360f
    val l = (max + min) / 2f
    val s = if (delta == 0f) 0f else (delta / (1f - abs(2f * l - 1f))).coerceIn(0f, 1f)
    val c = (1f - abs(2f * l - 1f)) * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = l - c / 2f
    val (nr, ng, nb) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (nr + m).coerceIn(0f, 1f),
        green = (ng + m).coerceIn(0f, 1f),
        blue = (nb + m).coerceIn(0f, 1f),
        alpha = color.alpha,
    )
}

/** [side] by [side] pixels of [cover], 0xAARRGGBB. */
internal suspend fun pixelsOf(cover: String, context: PlatformContext, side: Int = SIDE): IntArray? {
    val request = ImageRequest.Builder(context).data(cover).size(side * 2).readable().build()
    val painter = (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.asPainter(context) ?: return null
    val small = ImageBitmap(side, side)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(small), Size(side.toFloat(), side.toFloat())) { with(painter) { draw(size) } }
    val pixels = IntArray(side * side)
    small.readPixels(pixels)
    return pixels
}
