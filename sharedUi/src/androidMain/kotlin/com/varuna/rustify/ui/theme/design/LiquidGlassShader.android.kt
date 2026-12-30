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
    float2 halfSize = uSize * 0.5;
    float2 p = fragCoord - halfSize;
    float maxR = min(halfSize.x, halfSize.y);
    float r = clamp(uRadius, 1.0, maxR);
    float d = sdRoundedBox(p, halfSize, r);
    if (d > 0.5) {
        return half4(0.0);
    }

    // Analytical SDF gradient normal pointing outward.
    float2 q = abs(p) - halfSize + float2(r);
    float2 sgn = float2(p.x < 0.0 ? -1.0 : 1.0, p.y < 0.0 ? -1.0 : 1.0);
    float2 n;
    if (q.x > 0.0 || q.y > 0.0) {
        float2 mq = max(q, float2(0.0));
        float len = max(length(mq), 0.0001);
        n = (mq / len) * sgn;
    } else if (q.x > q.y) {
        n = float2(sgn.x, 0.0);
    } else {
        n = float2(0.0, sgn.y);
    }

    float inner = max(-d, 0.0);
    // Curved optical lens bevel width scales with refraction strength.
    float bevelW = mix(5.0, 26.0, uRefraction);
    float bevel = 1.0 - smoothstep(0.0, bevelW, inner);
    float bevelCurve = bevel * bevel;

    // Directional Fresnel rim: sharp top edge, faded sides, subtle bottom reflection bounce.
    float topDir = clamp(-n.y, 0.0, 1.0);
    float botDir = clamp(n.y, 0.0, 1.0);
    float sideFade = 1.0 - abs(n.x) * 0.78;
    float fineEdge = 1.0 - smoothstep(0.0, mix(1.3, 2.2, uRim), inner);
    float rimWeight = fineEdge * (topDir * 0.95 + botDir * 0.36 + 0.14 * sideFade) * uRim;

    // Curved upper internal specular caustic sheen.
    float yNorm = fragCoord.y / max(uSize.y, 1.0);
    float causticBand = smoothstep(0.42, 0.0, yNorm) * (0.28 + 0.72 * (1.0 - abs(p.x) / max(halfSize.x, 1.0)));
    float innerLensLift = bevelCurve * (topDir * 0.42 + botDir * 0.18) * (0.45 + 0.55 * uRefraction);
    float caustic = (causticBand * 0.14 + innerLensLift * 0.16) * uSpecular;

    // Subtle chromatic dispersion tint shift along horizontal curvature.
    float disp = bevelCurve * uRefraction * 0.10;
    float warmShift = clamp(-n.x, 0.0, 1.0) * disp;
    float coolShift = clamp(n.x, 0.0, 1.0) * disp;

    // Spring press luminous bloom centered slightly above midpoint.
    float2 pressCenter = halfSize - float2(0.0, halfSize.y * 0.18);
    float distFrac = length(fragCoord - pressCenter) / max(max(halfSize.x, halfSize.y), 1.0);
    float pressBloom = (1.0 - smoothstep(0.0, 1.15, distFrac)) * uPress * 0.22;

    float darkFactor = uIsDark > 0.5 ? 1.0 : 0.72;
    float rimBoost = 1.0 + uPress * 0.42;
    float alphaWhite = clamp((rimWeight * 0.62 * rimBoost + caustic + pressBloom) * darkFactor, 0.0, 0.85);

    float3 baseCol = float3(1.0);
    baseCol += float3(warmShift * 0.55, warmShift * 0.15, coolShift * 0.65);
    baseCol = mix(baseCol, uTint.rgb, clamp(0.18 * (1.0 - fineEdge) + uTint.a * 0.35, 0.0, 0.55));
    // Premultiplied alpha output required by AGSL.
    float outA = clamp(alphaWhite + (warmShift + coolShift) * 0.35, 0.0, 0.88);
    return half4(clamp(baseCol * outA, float3(0.0), float3(outA)), outA);
}
"""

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
    if (widthPx <= 1f || heightPx <= 1f) return null
    return runCatching {
        val shader = RuntimeShader(LIQUID_GLASS_AGSL)
        shader.setFloatUniform("uSize", widthPx, heightPx)
        shader.setFloatUniform("uRadius", cornerRadiusPx.coerceAtLeast(1f))
        shader.setFloatUniform("uRefraction", refractionStrength.coerceIn(0f, 1f))
        shader.setFloatUniform("uSpecular", specularIntensity.coerceIn(0f, 1f))
        shader.setFloatUniform("uRim", rimIntensity.coerceIn(0f, 1f))
        shader.setFloatUniform("uPress", pressProgress.coerceIn(0f, 1f))
        shader.setFloatUniform("uTint", tintColor.red, tintColor.green, tintColor.blue, tintColor.alpha)
        shader.setFloatUniform("uIsDark", if (isDark) 1f else 0f)
        ShaderBrush(shader)
    }.getOrNull()
}
