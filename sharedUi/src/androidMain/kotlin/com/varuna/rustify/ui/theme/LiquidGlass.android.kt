package com.varuna.rustify.ui.theme

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

private const val LIQUID_GLASS_AGSL = """
uniform shader content;
uniform float2 resolution;
uniform float cornerRadius;
uniform float4 tintColor;

float roundedBoxSdf(float2 p, float2 halfSize, float r) {
    float2 q = abs(p) - halfSize + float2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fragCoord) {
    float2 halfSize = max(resolution * 0.5, float2(1.0));
    float2 p = fragCoord - halfSize;
    float r = clamp(cornerRadius, 1.0, min(halfSize.x, halfSize.y));
    float dist = roundedBoxSdf(p, halfSize, r);

    // Normal approximation from analytical corner vector for subtle edge lens refraction.
    float2 edgeVec = max(abs(p) - halfSize + float2(r), float2(0.0));
    float edgeLen = length(edgeVec);
    float2 n = edgeLen > 0.001 ? (edgeVec / edgeLen) * sign(p) : normalize(p + float2(0.0001));

    // Refraction band along the inner bezel (~16 px wide).
    float bezel = smoothstep(-16.0, 0.0, dist);
    float2 offset = -n * bezel * 7.5;

    // Slight RGB chromatic dispersion on the curved rim.
    half4 cR = content.eval(clamp(fragCoord + offset * 1.15, float2(0.0), resolution));
    half4 cG = content.eval(clamp(fragCoord + offset, float2(0.0), resolution));
    half4 cB = content.eval(clamp(fragCoord + offset * 0.85, float2(0.0), resolution));
    half4 refracted = half4(cR.r, cG.g, cB.b, cG.a);

    // Specular Fresnel highlight catching overhead-left light.
    float2 lightDir = normalize(float2(-0.55, -0.83));
    float fresnel = pow(bezel, 2.2) * (0.45 + 0.55 * max(dot(n, lightDir), 0.0));
    half3 sheen = mix(half3(1.0), half3(tintColor.rgb), 0.35) * half(fresnel * 0.24);

    return half4(clamp(refracted.rgb + sheen, half3(0.0), half3(1.0)), refracted.a);
}
"""

actual fun Modifier.liquidGlassBackdropEffect(cornerRadiusDp: Float, tint: Color): Modifier = composed {
    val sdk = Build.VERSION.SDK_INT
    if (sdk < Build.VERSION_CODES.S) return@composed this

    val density = LocalDensity.current
    val radiusPx = with(density) { cornerRadiusDp.dp.toPx() }
    val shader = remember(sdk) {
        if (sdk >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_GLASS_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    graphicsLayer {
        if (size.width <= 0f || size.height <= 0f) return@graphicsLayer
        val blur = RenderEffect.createBlurEffect(
            if (sdk >= Build.VERSION_CODES.TIRAMISU) 22f else 18f,
            if (sdk >= Build.VERSION_CODES.TIRAMISU) 22f else 18f,
            Shader.TileMode.CLAMP,
        )
        val effect = if (sdk >= Build.VERSION_CODES.TIRAMISU && shader != null) {
            runCatching {
                shader.setFloatUniform("resolution", size.width, size.height)
                shader.setFloatUniform("cornerRadius", radiusPx)
                shader.setFloatUniform("tintColor", tint.red, tint.green, tint.blue, tint.alpha)
                val refraction = RenderEffect.createRuntimeShaderEffect(shader, "content")
                RenderEffect.createChainEffect(refraction, blur)
            }.getOrDefault(blur)
        } else {
            blur
        }
        renderEffect = effect.asComposeRenderEffect()
        clip = true
    }
}
