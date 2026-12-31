package com.sipun.sonora.feature.nowplaying

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.asComposeRenderEffect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

internal const val HERO_HOLD_FRACTION = 0.44f
internal const val HERO_MORPH_DURATION_MS = 1_220
internal const val HERO_SQUARE_CORNER_DP = 20f
internal const val HERO_DEFAULT_HEIGHT_FRACTION = 0.63f

internal fun shouldRunHeroMorph(
    animatedAlbumArt: Boolean,
    currentSongId: Long,
    lastMorphedSongId: Long?,
): Boolean = animatedAlbumArt && lastMorphedSongId != currentSongId

internal fun heroFrameTargetHeightDp(
    containerHeightDp: Float,
    measuredControlsTopDp: Float?,
    fallbackFraction: Float = HERO_DEFAULT_HEIGHT_FRACTION,
): Float {
    val safeHeight = containerHeightDp.coerceAtLeast(0f)
    val candidate = measuredControlsTopDp ?: (safeHeight * fallbackFraction)
    return candidate.coerceIn(safeHeight * 0.35f, safeHeight * 0.80f)
}

internal fun heroMorphExpandFraction(rawProgress: Float): Float {
    val p = rawProgress.coerceIn(0f, 1f)
    if (p <= HERO_HOLD_FRACTION) return 0f
    val t = ((p - HERO_HOLD_FRACTION) / (1f - HERO_HOLD_FRACTION)).coerceIn(0f, 1f)
    return 1f - (1f - t).pow(3)
}

internal fun heroMorphWaveStrength(rawProgress: Float): Float {
    val p = rawProgress.coerceIn(0f, 1f)
    if (p <= HERO_HOLD_FRACTION || p >= 1f) return 0f
    val t = ((p - HERO_HOLD_FRACTION) / (1f - HERO_HOLD_FRACTION)).coerceIn(0f, 1f)
    return sin(t * PI.toFloat()).coerceIn(0f, 1f).pow(1.15f)
}

internal fun heroMorphCornerDp(
    expandFraction: Float,
    startCornerDp: Float = HERO_SQUARE_CORNER_DP,
): Float = startCornerDp * (1f - expandFraction.coerceIn(0f, 1f))

internal fun heroDriftScale(elapsedSec: Float): Float =
    1f + 0.02f * (1f - cos(elapsedSec * 0.70f))

internal fun heroDriftShiftX(elapsedSec: Float): Float =
    6f * sin(elapsedSec * 0.55f)

internal fun heroDriftShiftY(elapsedSec: Float): Float =
    4f * sin(elapsedSec * 0.48f)

internal const val HERO_LIQUID_MORPH_AGSL = """
uniform shader content;
uniform float2 resolution;
uniform float progress;
uniform float strength;
uniform float feather;

half4 main(float2 fragCoord) {
    float2 size = max(resolution, float2(1.0));
    float2 uv = fragCoord / size;
    float mask = feather > 0.002
        ? (1.0 - smoothstep(1.0 - clamp(feather, 0.0, 0.5), 1.0, uv.y))
        : 1.0;
    if (strength <= 0.002) {
        return content.eval(fragCoord) * mask;
    }
    float2 center = float2(0.5, 0.44);
    float2 delta = uv - center;
    float dist = length(delta);
    float2 dir = dist > 0.0001 ? delta / dist : float2(0.0, 1.0);

    float waveFront = progress * 1.15;
    float d = (dist - waveFront) * 3.6;
    float band = exp(-(d * d));
    float ripple = sin((dist * 19.0) - (progress * 11.5)) * band;

    float swirlX = sin(uv.y * 14.0 + progress * 8.0) * cos(uv.x * 8.5 - progress * 5.6);
    float swirlY = cos(uv.x * 12.0 + progress * 6.8) * sin(uv.y * 9.5 + progress * 5.2);
    float2 flow = float2(swirlX, swirlY) * (0.015 * strength);

    float2 disp = dir * (ripple * 0.030 * strength) + flow;
    float2 sampleUv = clamp((uv - disp) * size, float2(0.0), size - 1.0);
    float2 tapA = clamp((uv - disp * 1.55) * size, float2(0.0), size - 1.0);
    float2 tapB = clamp((uv - disp * 0.45) * size, float2(0.0), size - 1.0);

    half4 c0 = content.eval(sampleUv);
    half4 c1 = content.eval(tapA);
    half4 c2 = content.eval(tapB);
    return mix(c0, (c0 * 0.48 + c1 * 0.26 + c2 * 0.26), strength * 0.68) * mask;
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal fun buildLiquidMorphRenderEffect(
    shader: RuntimeShader,
    widthPx: Float,
    heightPx: Float,
    expandProgress: Float,
    strength: Float,
    featherFraction: Float = 0f,
): androidx.compose.ui.graphics.RenderEffect? {
    if ((strength <= 0.002f && featherFraction <= 0.002f) || widthPx <= 1f || heightPx <= 1f) {
        return null
    }
    shader.setFloatUniform("resolution", widthPx, heightPx)
    shader.setFloatUniform("progress", expandProgress.coerceIn(0f, 1f))
    shader.setFloatUniform("strength", strength.coerceIn(0f, 1f))
    shader.setFloatUniform("feather", featherFraction.coerceIn(0f, 0.5f))
    return RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
}
