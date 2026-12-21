package io.github.frantica.paneui.glass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.tokens.PaneColors
import io.github.frantica.paneui.tokens.PaneCorner
import io.github.frantica.paneui.tokens.PaneGlassColors
import io.github.frantica.paneui.tokens.PaneOptics
import io.github.frantica.paneui.tokens.PaneShape
import io.github.frantica.paneui.tokens.paneCorner
import io.github.frantica.paneui.tokens.paneGlassColors
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws a sheet of glass behind this content, showing [backdrop] through it.
 *
 * Text on the glass should use `colors.ink`, which stays readable over any content. A [tier]
 * the platform cannot draw falls back to the best one it can.
 */
public fun Modifier.paneGlass(
    backdrop: PaneBackdrop,
    colors: PaneColors,
    radius: Dp,
    tier: PaneGlassTier,
): Modifier {
    val glass = paneGlassColors(colors)
    val shadow = Shadow(radius = PaneOptics.shadowBlur, color = glass.shadow, offset = DpOffset(0.dp, PaneOptics.shadowDrop))
    return this
        .dropShadow(PaneShape(radius), shadow)
        .then(GlassElement(backdrop, colors, glass, radius, minOf(tier, bestGlassTier)))
}

private data class GlassElement(
    val backdrop: PaneBackdrop,
    val colors: PaneColors,
    val glass: PaneGlassColors,
    val radius: Dp,
    val tier: PaneGlassTier,
) : ModifierNodeElement<GlassNode>() {
    override fun create() = GlassNode(this)
    override fun update(node: GlassNode) {
        node.element = this
    }
}

private class GlassNode(var element: GlassElement) :
    Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {

    private var position by mutableStateOf(Offset.Zero)
    private var layer: GraphicsLayer? = null
    private var spec: GlassSpec? = null
    private var effect: RenderEffect? = null
    private var corner = PaneCorner(extent = 0f, power = 2f)
    private var outline: Path? = null
    private var outlineSize = Size.Unspecified

    override fun onDetach() {
        layer?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
        layer = null
        spec = null
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        position = coordinates.positionOnScreen()
    }

    override fun ContentDrawScope.draw() {
        val next = paneCorner(element.radius.toPx(), size)
        if (next != corner || size != outlineSize) {
            corner = next
            outlineSize = size
            outline = null
        }
        when (element.tier) {
            PaneGlassTier.Lens -> drawBackdrop(corner)
            PaneGlassTier.Frost -> {
                val outline = outline()
                clipPath(outline) {
                    drawBackdrop(corner)
                    drawRect(element.glass.frost)
                }
                drawRim(outline)
            }
            PaneGlassTier.Veil -> {
                val outline = outline()
                drawPath(outline, element.glass.veil)
                drawRim(outline)
            }
            PaneGlassTier.Matte -> {
                val outline = outline()
                drawPath(outline, element.colors.surface)
                drawEdge(outline, SolidColor(element.colors.hairline))
            }
        }
        drawContent()
    }

    /** Kept between frames, because a new path is slow to draw. The lens cuts its own edge. */
    private fun outline(): Path = outline ?: corner.path(outlineSize).also { outline = it }

    /** Copies the backdrop behind the glass into its own layer and runs the tier's effect on it. */
    private fun DrawScope.drawBackdrop(corner: PaneCorner) {
        if (size.isEmpty()) return
        val blur = if (element.tier == PaneGlassTier.Lens) PaneOptics.lensBlur else PaneOptics.frostBlur
        val margin = ceil(blur.toPx() * 2)
        val next = GlassSpec(element.tier, size, margin, corner, density, element.glass, element.colors.isDark)
        if (next != spec) {
            spec = next
            effect = glassEffect(next)
        }
        val layer = layer ?: requireGraphicsContext().createGraphicsLayer().also { layer = it }
        val shift = element.backdrop.position - position
        layer.renderEffect = effect
        layer.topLeft = IntOffset(-margin.toInt(), -margin.toInt())
        layer.record(IntSize(ceil(size.width + 2 * margin).toInt(), ceil(size.height + 2 * margin).toInt())) {
            translate(margin + shift.x, margin + shift.y) { drawLayer(element.backdrop.layer) }
        }
        drawLayer(layer)
    }

    /** A rim lit from one side, brightest where it faces the light and where light leaves the glass. */
    private fun DrawScope.drawRim(outline: Path) {
        val angle = PaneOptics.lightAngle * PI.toFloat() / 180f
        val reach = Offset(sin(angle), -cos(angle)) * (size.minDimension / 2)
        val rim = element.glass.rim
        val brush = Brush.linearGradient(
            0f to rim,
            0.5f to rim.copy(alpha = rim.alpha * 0.2f),
            1f to rim.copy(alpha = rim.alpha * 0.6f),
            start = center + reach,
            end = center - reach,
        )
        drawEdge(outline, brush)
    }

    private fun DrawScope.drawEdge(outline: Path, brush: Brush) {
        // The clip hides the outer half of the stroke.
        clipPath(outline) { drawPath(outline, brush, style = Stroke(PaneOptics.rim.toPx() * 2)) }
    }
}
