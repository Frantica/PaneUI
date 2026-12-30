package io.github.frantica.paneui.glass

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.node.DelegatableNode
import io.github.frantica.paneui.tokens.PaneOptics
import org.jetbrains.skia.ColorFilter
import org.jetbrains.skia.ColorMatrix
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// The browser draws with Skia, which runs the lens shader as written.
internal actual val bestGlassTier: PaneGlassTier = PaneGlassTier.Lens

@Composable
public actual fun rememberPaneGlassTier(): PaneGlassTier =
    if (reducedTransparency()) PaneGlassTier.Matte else bestGlassTier

private fun reducedTransparency(): Boolean =
    js("window.matchMedia('(prefers-reduced-transparency: reduce)').matches")

internal actual fun DelegatableNode.beforeEachFrame(onFrame: () -> Unit): (() -> Unit)? = null

internal actual fun glassEffect(spec: GlassSpec): RenderEffect =
    (if (spec.tier == PaneGlassTier.Lens) lens(spec) else frost(spec)).asComposeRenderEffect()

/** Android's blur radius, as the sigma Skia takes. */
private fun blur(radius: Float): ImageFilter =
    ImageFilter.makeBlur(radius * 0.57735f + 0.5f, radius * 0.57735f + 0.5f, FilterTileMode.CLAMP, null, null)

private fun frost(spec: GlassSpec): ImageFilter =
    ImageFilter.makeColorFilter(saturation(PaneOptics.vibrancy), blur(PaneOptics.frostBlur.value * spec.density), null)

/** The colour matrix Android's ColorMatrix.setSaturation makes. */
private fun saturation(s: Float): ColorFilter {
    val r = 0.213f * (1 - s)
    val g = 0.715f * (1 - s)
    val b = 0.072f * (1 - s)
    return ColorFilter.makeMatrix(
        ColorMatrix(
            r + s, g, b, 0f, 0f,
            r, g + s, b, 0f, 0f,
            r, g, b + s, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
}

/** Compiled once. Each effect copies the values it was built with, so surfaces can share it. */
private val lensEffect by lazy { RuntimeEffect.makeForShader(LensShader) }

private fun lens(spec: GlassSpec): ImageFilter {
    val angle = PaneOptics.lightAngle * PI.toFloat() / 180f
    val optic = spec.optic
    val wash = spec.colors?.wash ?: Color.Transparent
    val shader = RuntimeShaderBuilder(lensEffect).apply {
        uniform("size", spec.size.width, spec.size.height)
        uniform("margin", spec.margin)
        uniform("extent", spec.corner.extent)
        uniform("power", spec.corner.power)
        uniform("edge", min(optic.edge.value * spec.density, spec.size.minDimension / 2))
        uniform("bend", min(optic.bend.value * spec.density, spec.size.minDimension / 2))
        uniform("zoom", optic.zoom)
        uniform("clear", if (spec.colors == null) 1f else 0f)
        uniform("dispersion", PaneOptics.dispersion)
        uniform("vibrancy", PaneOptics.vibrancy)
        uniform("wash", wash.red, wash.green, wash.blue, wash.alpha)
        uniform("filters", if (spec.colors?.filters == true) 1f else 0f)
        uniform("limit", spec.colors?.luminanceLimit ?: 0f)
        uniform("dims", if (spec.colors?.dims == true) 1f else 0f)
        uniform("light", sin(angle), -cos(angle))
        uniform("rimWidth", PaneOptics.rim.value * spec.density)
        uniform("rimStrength", spec.colors?.rim?.alpha ?: 0f)
        uniform("drawnEdge", if (spec.drawnEdge) 1f else 0f)
    }
    val blur = optic.blur.value * spec.density
    return ImageFilter.makeRuntimeShader(shader, "content", if (blur > 0f) blur(blur) else null)
}
