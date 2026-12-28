// Zhinmusic • SPDX-License-Identifier: AGPL-3.0-or-later
// Noise warp from Sweet Lyrics iOS (AGPL-3.0); simplex noise by Ashima Arts (MIT).
package org.spotube.spotube.core.ui.component

import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

private const val WARP = """
uniform shader content;
uniform float2 resolution;
uniform float time;

float3 mod289(float3 x) { return x - floor(x * (1.0 / 289.0)) * 289.0; }
float2 mod289(float2 x) { return x - floor(x * (1.0 / 289.0)) * 289.0; }
float3 permute(float3 x) { return mod289(((x * 34.0) + 1.0) * x); }

float snoise(float2 v) {
    const float4 C = float4(0.211324865405187, 0.366025403784439, -0.577350269189626, 0.024390243902439);
    float2 i = floor(v + dot(v, C.yy));
    float2 x0 = v - i + dot(i, C.xx);
    float2 i1 = (x0.x > x0.y) ? float2(1.0, 0.0) : float2(0.0, 1.0);
    float4 x12 = x0.xyxy + C.xxzz;
    x12.xy -= i1;
    i = mod289(i);
    float3 p = permute(permute(i.y + float3(0.0, i1.y, 1.0)) + i.x + float3(0.0, i1.x, 1.0));
    float3 m = max(0.5 - float3(dot(x0, x0), dot(x12.xy, x12.xy), dot(x12.zw, x12.zw)), 0.0);
    m = m * m;
    m = m * m;
    float3 x = 2.0 * fract(p * C.www) - 1.0;
    float3 h = abs(x) - 0.5;
    float3 ox = floor(x + 0.5);
    float3 a0 = x - ox;
    m *= 1.79284291400159 - 0.85373472095314 * (a0 * a0 + h * h);
    float3 g;
    g.x = a0.x * x0.x + h.x * x0.y;
    g.yz = a0.yz * x12.xz + h.yz * x12.yw;
    return 130.0 * dot(m, g);
}

half4 main(float2 position) {
    float2 uv = position / resolution;
    float t = time * 0.05;
    float weight = 1.0 - smoothstep(0.0, 0.7, length(uv - 0.5));
    float n1 = snoise(uv * 0.35 + float2(t, t * 0.7));
    float n2 = snoise(uv * 0.35 + float2(-t * 0.8, t * 0.5) + float2(50.0, 50.0));
    float n3 = snoise(uv * 0.9 + float2(t * 1.2, -t) + float2(100.0, 0.0));
    float n4 = snoise(uv * 0.9 + float2(-t, t * 1.1) + float2(0.0, 100.0));
    float2 warp = float2(n1 * 0.65 + n3 * 0.35, n2 * 0.65 + n4 * 0.35) * weight * 0.6;
    float2 warped = clamp(uv + warp, 0.001, 0.999);
    half4 color = content.eval(warped * resolution);
    half gray = dot(color.rgb, half3(0.299, 0.587, 0.114));
    color.rgb = clamp(mix(half3(gray), color.rgb, 1.6), 0.0, 1.0);
    return color;
}
"""

internal actual class ZhinWarp actual constructor() {
    private val builder = runCatching { RuntimeShaderBuilder(RuntimeEffect.makeForShader(WARP)) }.getOrNull()

    actual fun effect(width: Float, height: Float, seconds: Float): RenderEffect? {
        val shader = builder ?: return null
        if (width < 1f || height < 1f) return null
        shader.uniform("resolution", width, height)
        shader.uniform("time", seconds)
        return ImageFilter.makeRuntimeShader(shader, "content", null).asComposeRenderEffect()
    }
}
