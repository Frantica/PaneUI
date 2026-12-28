package io.github.frantica.paneui.glass

import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import io.github.frantica.paneui.tokens.PaneInternalApi
import io.github.frantica.paneui.tokens.PaneColors
import io.github.frantica.paneui.tokens.PaneOptics
import io.github.frantica.paneui.tokens.paneCorner
import kotlin.math.ceil

/**
 * Fills a control that is part of the content, where there is nothing behind it to see through.
 * Glass tiers light its edge, so it belongs with the glass floating above it. Matte is plain.
 */
@PaneInternalApi
public fun Modifier.paneSurface(color: Color, colors: PaneColors, radius: Dp, tier: PaneGlassTier): Modifier =
    drawWithCache {
        val outline = paneCorner(radius.toPx(), size).path(size)
        val rim = Color.White.copy(alpha = if (colors.isDark) 0.22f else 0.45f)
        onDrawBehind { drawSurface(outline, color, rim, tier) }
    }

/**
 * The same surface with a [radius] that changes, such as a button's corner as it is pressed. The
 * radius is read while drawing, so an animated corner redraws the surface without recomposing it.
 */
@PaneInternalApi
public fun Modifier.paneSurface(color: Color, colors: PaneColors, radius: () -> Dp, tier: PaneGlassTier): Modifier =
    drawWithCache {
        val outline = paneCorner(radius().toPx(), size).path(size)
        val rim = Color.White.copy(alpha = if (colors.isDark) 0.22f else 0.45f)
        onDrawBehind { drawSurface(outline, color, rim, tier) }
    }

/** Ends above the label, so it never lowers the contrast of light text. */
private val sheen = Brush.verticalGradient(0f to Color.White.copy(alpha = 0.10f), 0.3f to Color.Transparent)

internal fun DrawScope.drawSurface(outline: Path, color: Color, rim: Color, tier: PaneGlassTier) {
    drawPath(outline, color)
    if (tier == PaneGlassTier.Lens) drawPath(outline, sheen)
    if (tier > PaneGlassTier.Matte) drawRim(outline, rim)
}

/**
 * Shows this content inside a clear lens, which bends it at the edge. Lower tiers only cut the shape.
 *
 * While [crossing] is false nothing may touch the curved edge, and the content is drawn directly.
 * That is much cheaper, so return true only while something slides under the edge.
 */
@PaneInternalApi
public fun Modifier.paneLens(radius: Dp, tier: PaneGlassTier, crossing: () -> Boolean): Modifier =
    this then LensElement(radius, minOf(tier, bestGlassTier), crossing)

private data class LensElement(
    val radius: Dp,
    val tier: PaneGlassTier,
    val crossing: () -> Boolean,
) : ModifierNodeElement<LensNode>() {
    override fun create() = LensNode(this)
    override fun InspectorInfo.inspectableProperties() {
        name = "paneLens"
        properties["radius"] = radius
        properties["tier"] = tier
    }
    override fun update(node: LensNode) {
        node.element = this
    }
}

private class LensNode(var element: LensElement) : Modifier.Node(), DrawModifierNode {
    private var layer: GraphicsLayer? = null
    private var spec: GlassSpec? = null
    private var effect: RenderEffect? = null
    private var outline: Path? = null
    private var outlineSize = Size.Unspecified

    override fun onDetach() {
        layer?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
        layer = null
        spec = null
    }

    override fun ContentDrawScope.draw() {
        if (size.isEmpty()) return
        if (!element.crossing()) {
            clipRect { this@draw.drawContent() }
            return
        }
        val corner = paneCorner(element.radius.toPx(), size)
        if (element.tier < PaneGlassTier.Lens) {
            val shape = outline?.takeIf { outlineSize == size } ?: corner.path(size)
            outline = shape
            outlineSize = size
            clipPath(shape) { this@draw.drawContent() }
            return
        }
        val next = GlassSpec(element.tier, size, margin = 0f, corner, density, PaneOptics.label, colors = null)
        if (next != spec) {
            spec = next
            effect = glassEffect(next)
        }
        val layer = layer ?: requireGraphicsContext().createGraphicsLayer().also { layer = it }
        layer.renderEffect = effect
        layer.record(IntSize(ceil(size.width).toInt(), ceil(size.height).toInt())) { this@draw.drawContent() }
        drawLayer(layer)
    }
}
