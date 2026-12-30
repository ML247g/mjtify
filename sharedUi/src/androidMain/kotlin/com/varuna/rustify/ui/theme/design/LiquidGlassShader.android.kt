package com.varuna.rustify.ui.theme.design

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush

private const val LIQUID_GLASS_AGSL = """
uniform float2 uSize;
uniform float uRadius;
uniform float uRefraction;
uniform float uSpecular;
uniform float uRim;
uniform float uPress;
uniform float4 uTint;
uniform float uIsDark;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fragCoord) {
    float2 safeSize = max(uSize, float2(1.0));
    float2 halfSize = safeSize * 0.5;
    float2 p = fragCoord - halfSize;
    float minHalf = max(min(halfSize.x, halfSize.y), 1.0);
    float r = clamp(uRadius, 1.0, minHalf);
    float d = sdRoundedBox(p, halfSize, r);
    float inside = smoothstep(0.5, -0.5, d);
    if (inside <= 0.001) {
        return half4(0.0);
    }

    // Aspect-normalized UV prevents wide pills from warping or developing center edge peaks.
    float aspect = safeSize.x / safeSize.y;
    float2 uv = clamp(fragCoord / safeSize, float2(0.0), float2(1.0));

    // Monotonic corner-to-corner diagonal interior sheen (no radial/horizontal bulge at x = 0.5).
    float diag = clamp((uv.x + uv.y) * 0.5, 0.0, 1.0);
    float sheen = (1.0 - smoothstep(0.0, 0.82, diag)) * 0.08 * uSpecular;

    // Aspect-corrected interior spring press bloom.
    float2 delta = p / minHalf;
    delta.x /= max(aspect, 1.0);
    float pressBloom = (1.0 - smoothstep(0.0, 1.25, length(delta))) * uPress * 0.16;

    float darkFactor = uIsDark > 0.5 ? 1.0 : 0.72;
    float outA = clamp((sheen + pressBloom) * darkFactor * inside, 0.0, 0.28);
    float3 baseCol = mix(float3(1.0), uTint.rgb, clamp(uTint.a * 0.28, 0.0, 0.35));
    // Premultiplied alpha output required by AGSL.
    return half4(clamp(baseCol * outA, float3(0.0), float3(outA)), outA);
}
"""

private fun Float.safeUnit(): Float = if (isFinite()) coerceIn(0f, 1f) else 0f

actual fun createLiquidGlassOpticalBrush(
    widthPx: Float,
    heightPx: Float,
    cornerRadiusPx: Float,
    refractionStrength: Float,
    specularIntensity: Float,
    rimIntensity: Float,
    pressProgress: Float,
    tintColor: Color,
    isDark: Boolean,
): Brush? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
    if (!widthPx.isFinite() || !heightPx.isFinite() || widthPx <= 1f || heightPx <= 1f) return null
    val safeRadius = (if (cornerRadiusPx.isFinite()) cornerRadiusPx else 1f)
        .coerceIn(1f, minOf(widthPx, heightPx) * 0.5f)
    return runCatching {
        val shader = RuntimeShader(LIQUID_GLASS_AGSL)
        shader.setFloatUniform("uSize", widthPx, heightPx)
        shader.setFloatUniform("uRadius", safeRadius)
        shader.setFloatUniform("uRefraction", refractionStrength.safeUnit())
        shader.setFloatUniform("uSpecular", specularIntensity.safeUnit())
        shader.setFloatUniform("uRim", rimIntensity.safeUnit())
        shader.setFloatUniform("uPress", pressProgress.safeUnit())
        shader.setFloatUniform(
            "uTint",
            tintColor.red.safeUnit(),
            tintColor.green.safeUnit(),
            tintColor.blue.safeUnit(),
            tintColor.alpha.safeUnit(),
        )
        shader.setFloatUniform("uIsDark", if (isDark) 1f else 0f)
        ShaderBrush(shader)
    }.getOrNull()
}
