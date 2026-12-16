package com.example.ui.island

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Color
import org.intellij.lang.annotations.Language

/**
 * AGSL shaders implementing crystal-clear iOS 26 / 27 Liquid Glass optics:
 * 1) WATER_LENS_AGSL: Refracts an underlying Compose backdrop (in-app studio & lower deck).
 * 2) GLASS_SURFACE_AGSL: Renders a self-contained 3D convex Fresnel glass surface with
 *    standing water-ripple caustics, chromatic meniscus rim, and optical depth directly
 *    inside any pill—including the system-wide WindowManager overlay!
 */
object LiquidGlassShader {

    @Language("AGSL")
    private const val LIQUID_GLASS_AGSL = """
        uniform shader backdrop;
        uniform float2 pillCenter;
        uniform float2 pillHalfSize;
        uniform float cornerRadius;
        uniform float refractionStrength;
        uniform float causticShimmer;
        uniform float ripplePhase;
        uniform float pulseProgress;

        float sdRoundedBox(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + float2(r);
            return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
        }

        half4 main(float2 fragCoord) {
            float2 rel = fragCoord - pillCenter;
            float dist = sdRoundedBox(rel, pillHalfSize, cornerRadius);

            if (dist > 1.5) {
                return backdrop.eval(fragCoord);
            }

            float eps = 1.6;
            float dx = sdRoundedBox(rel + float2(eps, 0.0), pillHalfSize, cornerRadius) -
                       sdRoundedBox(rel - float2(eps, 0.0), pillHalfSize, cornerRadius);
            float dy = sdRoundedBox(rel + float2(0.0, eps), pillHalfSize, cornerRadius) -
                       sdRoundedBox(rel - float2(0.0, eps), pillHalfSize, cornerRadius);
            float lenN = max(length(float2(dx, dy)), 0.0001);
            float2 n = float2(dx, dy) / lenN;

            // Curved outer glass meniscus zone (strong optical bend near boundary, clear center)
            float rimThickness = max(min(pillHalfSize.x, pillHalfSize.y) * 0.72, 16.0);
            float innerDepth = clamp(-dist / rimThickness, 0.0, 1.0);
            float meniscus = pow(1.0 - innerDepth, 2.5);

            // Subtle convex center bulge so background through center looks submerged in clear glass
            float2 centerBulge = rel * (-0.035 * (1.0 - meniscus) * (0.4 + 0.6 * refractionStrength));

            // Standing still-water ripple distortion inside the glass
            float radialDist = length(rel * float2(0.45, 1.0));
            float standingWave = sin(radialDist * 0.19 - ripplePhase) * exp(-radialDist * 0.009);

            // Tap / event ripple wave
            float pulseWave = 0.0;
            if (pulseProgress > 0.001 && pulseProgress < 0.999) {
                float ringRadius = pulseProgress * max(pillHalfSize.x, pillHalfSize.y) * 1.35;
                float ringDelta = abs(radialDist - ringRadius);
                pulseWave = exp(-ringDelta * 0.14) * sin(ringDelta * 0.42) * (1.0 - pulseProgress);
            }

            float bendPx = (16.0 + 26.0 * refractionStrength);
            float2 lensWarp = n * meniscus * bendPx;
            float2 rippleDir = normalize(rel + float2(0.001, 0.001));
            float2 waterWarp = rippleDir * (standingWave * 3.8 * refractionStrength + pulseWave * 9.0);

            float2 sampleCoord = fragCoord - lensWarp - waterWarp + centerBulge;

            // Delicate prismatic edge dispersion like curved iOS 26 crystal glass
            float dispersion = meniscus * 2.4 * refractionStrength;
            half r = backdrop.eval(sampleCoord + n * dispersion).r;
            half g = backdrop.eval(sampleCoord).g;
            half b = backdrop.eval(sampleCoord - n * dispersion).b;
            half a = backdrop.eval(sampleCoord).a;

            // Crisp specular top/bottom edge highlight (clear center)
            float topEdge = clamp(dot(-n, normalize(float2(-0.25, -0.97))), 0.0, 1.0);
            float bottomEdge = clamp(dot(-n, normalize(float2(0.25, 0.97))), 0.0, 1.0);
            float rimSpecular = pow(meniscus, 2.0) * (topEdge * 0.28 + bottomEdge * 0.14) * causticShimmer;
            float waterHighlight = max(standingWave, 0.0) * 0.045 * causticShimmer;

            half3 refracted = half3(r, g, b) + half3(rimSpecular + waterHighlight);
            return half4(clamp(refracted, 0.0, 1.0), a);
        }
    """

    @Language("AGSL")
    private const val GLASS_SURFACE_AGSL = """
        uniform float2 size;
        uniform float cornerRadius;
        uniform float4 tintColor;
        uniform float clarityAlpha;
        uniform float refractionStrength;
        uniform float borderGlowAlpha;
        uniform float causticShimmer;
        uniform float ripplePhase;
        uniform float pulseProgress;

        float sdRoundedBox(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + float2(r);
            return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
        }

        half4 main(float2 fragCoord) {
            float2 halfSize = size * 0.5;
            float2 rel = fragCoord - halfSize;
            float dist = sdRoundedBox(rel, halfSize, cornerRadius);
            if (dist > 0.5) {
                return half4(0.0);
            }

            float eps = 1.5;
            float dx = sdRoundedBox(rel + float2(eps, 0.0), halfSize, cornerRadius) -
                       sdRoundedBox(rel - float2(eps, 0.0), halfSize, cornerRadius);
            float dy = sdRoundedBox(rel + float2(0.0, eps), halfSize, cornerRadius) -
                       sdRoundedBox(rel - float2(0.0, eps), halfSize, cornerRadius);
            float2 n2 = normalize(float2(dx, dy) + float2(0.0001));

            float rimWidth = max(min(halfSize.x, halfSize.y) * 0.65, 14.0);
            float innerDepth = clamp(-dist / rimWidth, 0.0, 1.0);
            float meniscus = pow(1.0 - innerDepth, 2.2);

            // 3D water-surface wave normal perturbation
            float2 uv = rel / max(min(halfSize.x, halfSize.y), 1.0);
            float rDist = length(rel * float2(0.45, 1.0));
            float w1 = sin(rDist * 0.16 - ripplePhase) * exp(-rDist * 0.008);
            float w2 = cos(uv.x * 3.1 + uv.y * 2.4 + ripplePhase * 0.7) * 0.5;
            float waterRelief = (w1 * 0.7 + w2 * 0.3) * refractionStrength;

            // Interactive tap pulse wave
            float pulse = 0.0;
            if (pulseProgress > 0.001 && pulseProgress < 0.999) {
                float ringR = pulseProgress * max(halfSize.x, halfSize.y) * 1.25;
                float dR = abs(rDist - ringR);
                pulse = exp(-dR * 0.14) * (1.0 - pulseProgress);
            }

            // 3D surface normal tilted by meniscus + standing water ripples
            float nz = clamp(innerDepth * 0.92 + 0.15, 0.12, 1.0);
            float3 normal3 = normalize(float3(
                n2.x * meniscus * 1.35 + waterRelief * 0.22,
                n2.y * meniscus * 1.35 + waterRelief * 0.18,
                nz
            ));

            // Fresnel grazing reflection (bright curved rim, clear center)
            float fresnel = pow(1.0 - clamp(normal3.z, 0.0, 1.0), 1.85);

            // Directional studio light from top-left + subtle bottom bounce light
            float3 lightDir1 = normalize(float3(-0.32, -0.88, 0.35));
            float3 lightDir2 = normalize(float3(0.28, 0.85, 0.42));
            float spec1 = pow(max(dot(normal3, lightDir1), 0.0), 6.0);
            float spec2 = pow(max(dot(normal3, lightDir2), 0.0), 5.0);

            // Subtle chromatic prism dispersion along curved glass boundary (cyan / silver / warm)
            float angle = atan(n2.y, n2.x);
            half3 prism = half3(
                0.78 + 0.22 * sin(angle + 0.4),
                0.88 + 0.12 * sin(angle + 2.3),
                0.96 + 0.04 * cos(angle)
            );

            // Underwater caustic sheen across curved surface
            float caustic = max(w1, 0.0) * 0.18 * causticShimmer + pulse * 0.34;
            float rimLine = smoothstep(3.2, 0.0, -dist) * borderGlowAlpha;

            // Base glass body: subtle smoked clarity in center + thicker optical edge
            half3 baseRgb = tintColor.rgb * 0.55 + half3(0.06, 0.07, 0.09);
            half3 glassRgb = baseRgb
                + prism * (fresnel * 0.48 * borderGlowAlpha + spec1 * 0.52 * causticShimmer)
                + half3(spec2 * 0.24 * causticShimmer + caustic + rimLine * 0.42);

            float alpha = clamp(
                clarityAlpha * 0.72 + fresnel * 0.34 + spec1 * 0.24 + rimLine * 0.45 + pulse * 0.22,
                0.08,
                0.88
            );

            return half4(clamp(glassRgb, 0.0, 1.0) * alpha, alpha);
        }
    """

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createWaterLensEffect(
        pillCenterX: Float,
        pillCenterY: Float,
        pillWidthPx: Float,
        pillHeightPx: Float,
        cornerRadiusPx: Float,
        refractionStrength: Float,
        causticShimmer: Float,
        ripplePhase: Float,
        pulseProgress: Float
    ): RenderEffect {
        val shader = RuntimeShader(LIQUID_GLASS_AGSL)
        val halfW = (pillWidthPx * 0.5f).coerceAtLeast(8f)
        val halfH = (pillHeightPx * 0.5f).coerceAtLeast(8f)
        val clampedCorner = cornerRadiusPx.coerceIn(4f, minOf(halfW, halfH))

        shader.setFloatUniform("pillCenter", pillCenterX, pillCenterY)
        shader.setFloatUniform("pillHalfSize", halfW, halfH)
        shader.setFloatUniform("cornerRadius", clampedCorner)
        shader.setFloatUniform("refractionStrength", refractionStrength.coerceIn(0f, 1f))
        shader.setFloatUniform("causticShimmer", causticShimmer.coerceIn(0f, 1f))
        shader.setFloatUniform("ripplePhase", ripplePhase)
        shader.setFloatUniform("pulseProgress", pulseProgress)

        return RenderEffect.createRuntimeShaderEffect(shader, "backdrop")
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createGlassSurfaceShader(
        widthPx: Float,
        heightPx: Float,
        cornerRadiusPx: Float,
        tintColor: Color,
        clarityAlpha: Float,
        refractionStrength: Float,
        borderGlowAlpha: Float,
        causticShimmer: Float,
        ripplePhase: Float,
        pulseProgress: Float
    ): RuntimeShader {
        val shader = RuntimeShader(GLASS_SURFACE_AGSL)
        shader.setFloatUniform("size", widthPx.coerceAtLeast(16f), heightPx.coerceAtLeast(16f))
        shader.setFloatUniform("cornerRadius", cornerRadiusPx.coerceIn(4f, minOf(widthPx, heightPx) * 0.5f))
        shader.setFloatUniform("tintColor", tintColor.red, tintColor.green, tintColor.blue, 1f)
        shader.setFloatUniform("clarityAlpha", clarityAlpha.coerceIn(0.02f, 0.85f))
        shader.setFloatUniform("refractionStrength", refractionStrength.coerceIn(0f, 1f))
        shader.setFloatUniform("borderGlowAlpha", borderGlowAlpha.coerceIn(0.05f, 1f))
        shader.setFloatUniform("causticShimmer", causticShimmer.coerceIn(0f, 1f))
        shader.setFloatUniform("ripplePhase", ripplePhase)
        shader.setFloatUniform("pulseProgress", pulseProgress)
        return shader
    }
}
