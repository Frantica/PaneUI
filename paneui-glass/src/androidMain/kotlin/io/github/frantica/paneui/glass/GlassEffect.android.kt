package io.github.frantica.paneui.glass

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect as PlatformEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.view.ViewTreeObserver
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.requireView
import io.github.frantica.paneui.tokens.PaneOptics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// Android 12 keeps the result of an effect until the effect itself changes, so glass kept showing
// the page as it was when the glass was drawn, even after it scrolled or changed. Android 13 draws
// it again. A new, equal effect before each frame the window draws costs no extra frames.
internal actual fun DelegatableNode.beforeEachFrame(onFrame: () -> Unit): (() -> Unit)? {
    if (Build.VERSION.SDK_INT >= 33) return null
    val observer = requireView().viewTreeObserver
    val listener = ViewTreeObserver.OnPreDrawListener { onFrame(); true }
    observer.addOnPreDrawListener(listener)
    return { if (observer.isAlive) observer.removeOnPreDrawListener(listener) }
}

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

/** Compiled once. Each effect copies the values it was built with, so surfaces can share it. */
@RequiresApi(33)
private object Lens {
    val shader = RuntimeShader(LensShader)
}

@RequiresApi(33)
private fun lens(spec: GlassSpec): PlatformEffect {
    val angle = PaneOptics.lightAngle * PI.toFloat() / 180f
    val optic = spec.optic
    val wash = spec.colors?.wash ?: Color.Transparent
    val shader = Lens.shader.apply {
        setFloatUniform("size", spec.size.width, spec.size.height)
        setFloatUniform("margin", spec.margin)
        setFloatUniform("extent", spec.corner.extent)
        setFloatUniform("power", spec.corner.power)
        setFloatUniform("edge", min(optic.edge.value * spec.density, spec.size.minDimension / 2))
        setFloatUniform("bend", min(optic.bend.value * spec.density, spec.size.minDimension / 2))
        setFloatUniform("zoom", optic.zoom)
        setFloatUniform("clear", if (spec.colors == null) 1f else 0f)
        setFloatUniform("dispersion", PaneOptics.dispersion)
        setFloatUniform("vibrancy", PaneOptics.vibrancy)
        setFloatUniform("wash", wash.red, wash.green, wash.blue, wash.alpha)
        setFloatUniform("filters", if (spec.colors?.filters == true) 1f else 0f)
        setFloatUniform("limit", spec.colors?.luminanceLimit ?: 0f)
        setFloatUniform("dims", if (spec.colors?.dims == true) 1f else 0f)
        setFloatUniform("light", sin(angle), -cos(angle))
        setFloatUniform("rimWidth", PaneOptics.rim.value * spec.density)
        setFloatUniform("rimStrength", spec.colors?.rim?.alpha ?: 0f)
        setFloatUniform("drawnEdge", if (spec.drawnEdge) 1f else 0f)
    }
    val lens = PlatformEffect.createRuntimeShaderEffect(shader, "content")
    val blur = optic.blur.value * spec.density
    return if (blur > 0f) PlatformEffect.createChainEffect(lens, blur(blur)) else lens
}
