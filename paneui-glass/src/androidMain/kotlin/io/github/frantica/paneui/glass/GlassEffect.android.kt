package io.github.frantica.paneui.glass

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect as PlatformEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import io.github.frantica.paneui.tokens.PaneOptics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Suppress("NewApi") // Tiers are clamped to bestGlassTier, so each branch only runs where it exists.
internal actual fun glassEffect(spec: GlassSpec): RenderEffect =
    (if (spec.tier == PaneGlassTier.Lens) lens(spec) else frost(spec)).asComposeRenderEffect()

@RequiresApi(31)
private fun blur(radius: Float) = PlatformEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)

@RequiresApi(31)
private fun frost(spec: GlassSpec): PlatformEffect {
    val vibrancy = ColorMatrix().apply { setSaturation(PaneOptics.vibrancy) }
    return PlatformEffect.createColorFilterEffect(
        ColorMatrixColorFilter(vibrancy),
        blur(PaneOptics.frostBlur.value * spec.density),
    )
}

@RequiresApi(33)
private fun lens(spec: GlassSpec): PlatformEffect {
    val angle = PaneOptics.lightAngle * PI.toFloat() / 180f
    val wash = spec.colors.wash
    val rim = spec.colors.rim
    val shader = RuntimeShader(LensShader).apply {
        setFloatUniform("size", spec.size.width, spec.size.height)
        setFloatUniform("margin", spec.margin)
        setFloatUniform("extent", spec.corner.extent)
        setFloatUniform("power", spec.corner.power)
        setFloatUniform("edge", min(PaneOptics.edge.value * spec.density, spec.size.minDimension / 2))
        setFloatUniform("bend", min(PaneOptics.bend.value * spec.density, spec.size.minDimension / 2))
        setFloatUniform("dispersion", PaneOptics.dispersion)
        setFloatUniform("vibrancy", PaneOptics.vibrancy)
        setFloatUniform("wash", wash.red, wash.green, wash.blue, wash.alpha)
        setFloatUniform("limit", spec.colors.luminanceLimit)
        setFloatUniform("dark", if (spec.isDark) 1f else 0f)
        setFloatUniform("light", sin(angle), -cos(angle))
        setFloatUniform("rimWidth", PaneOptics.rim.value * spec.density)
        setFloatUniform("rimStrength", rim.alpha)
    }
    return PlatformEffect.createChainEffect(
        PlatformEffect.createRuntimeShaderEffect(shader, "content"),
        blur(PaneOptics.lensBlur.value * spec.density),
    )
}
