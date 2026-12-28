package io.github.frantica.paneui.glass

import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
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
import io.github.frantica.paneui.tokens.PaneInternalApi
import io.github.frantica.paneui.tokens.PaneColors
import io.github.frantica.paneui.tokens.PaneCorner
import io.github.frantica.paneui.tokens.PaneGlassColors
import io.github.frantica.paneui.tokens.PaneOptic
import io.github.frantica.paneui.tokens.PaneOptics
import io.github.frantica.paneui.tokens.PaneShape
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.paneActiveGlassColors
import io.github.frantica.paneui.tokens.paneCorner
import io.github.frantica.paneui.tokens.paneGlassColors
import kotlin.math.ceil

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
    val soft = Shadow(radius = PaneOptics.shadowBlur, color = glass.shadow, offset = DpOffset(0.dp, PaneOptics.shadowDrop))
    val contact = Shadow(radius = PaneOptics.contactBlur, color = glass.contact, offset = DpOffset(0.dp, PaneOptics.contactDrop))
    return this
        .dropShadow(PaneShape(radius), soft)
        .dropShadow(PaneShape(radius), contact)
        .then(GlassElement(backdrop, glass, PaneOptics.pane, colors.floating, colors.hairline, radius, minOf(tier, bestGlassTier)))
}

/**
 * Draws the active item of a selector in the accent, made of whatever [tier] is made of: a denser
 * lens, tinted frost, a tinted veil or solid colour. Text on it uses `colors.onAccent`.
 *
 * Pass null as the [backdrop] for a selector that is part of the content, not floating above it.
 */
@PaneInternalApi
public fun Modifier.paneActiveGlass(
    backdrop: PaneBackdrop?,
    colors: PaneColors,
    radius: Dp,
    tier: PaneGlassTier,
): Modifier {
    val glass = paneActiveGlassColors(colors)
    return this then GlassElement(backdrop, glass, PaneOptics.active, colors.accent, null, radius, minOf(tier, bestGlassTier))
}

private data class GlassElement(
    val backdrop: PaneBackdrop?,
    val glass: PaneGlassColors,
    val optic: PaneOptic,
    val solid: Color,
    val hairline: Color?,
    val radius: Dp,
    val tier: PaneGlassTier,
) : ModifierNodeElement<GlassNode>() {
    /** The backdrop this tier looks through. Veil and Matte never read theirs. */
    val readBackdrop: PaneBackdrop? get() = backdrop.takeIf { tier >= PaneGlassTier.Frost }

    override fun create() = GlassNode(this)
    override fun InspectorInfo.inspectableProperties() {
        name = "paneGlass"
        properties["tier"] = tier
        properties["radius"] = radius
        properties["backdrop"] = backdrop
    }
    override fun update(node: GlassNode) {
        node.element = this
        node.follow(readBackdrop)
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

    private var following: PaneBackdrop? = null
    private var stopNudging: (() -> Unit)? = null

    override fun onAttach() {
        follow(element.readBackdrop)
        stopNudging = beforeEachFrame(::nudge)
    }

    /**
     * Gives the layer a new effect, the same as the old one. A platform that keeps an effect's
     * result until the effect itself changes then shows what is behind the glass now.
     */
    private fun nudge() {
        val layer = layer ?: return
        val spec = spec ?: return
        effect = glassEffect(spec)
        layer.renderEffect = effect
    }

    /** Tells the backdrop that this glass shows it, so it can keep one image for everyone. */
    fun follow(backdrop: PaneBackdrop?) {
        if (backdrop === following) return
        following?.let { it.readers-- }
        backdrop?.let { it.readers++ }
        following = backdrop
    }

    override fun onDetach() {
        follow(null)
        stopNudging?.invoke()
        stopNudging = null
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
        val backdrop = element.backdrop
        if (backdrop == null) {
            // Nothing to see through, so an effect would cost time and show nothing.
            drawSurface(outline(), element.solid, element.glass.rim, element.tier)
            drawHairline(outline(), element.glass.edge)
            drawContent()
            return
        }
        when (element.tier) {
            PaneGlassTier.Lens -> {
                // The lens is drawn at half resolution, so its outline and rim are drawn sharp here.
                val outline = outline()
                clipPath(outline) { drawBackdrop(backdrop, corner) }
                drawRim(outline, element.glass.rim)
                drawHairline(outline, element.glass.edge)
            }
            PaneGlassTier.Frost -> {
                val outline = outline()
                clipPath(outline) {
                    drawBackdrop(backdrop, corner)
                    if (element.glass.filters) drawRect(element.solid, blendMode = BlendMode.Multiply)
                    drawRect(element.glass.frost)
                }
                drawRim(outline, element.glass.rim)
                drawHairline(outline, element.glass.edge)
            }
            PaneGlassTier.Veil -> {
                val outline = outline()
                drawPath(outline, element.glass.veil)
                drawRim(outline, element.glass.rim)
                drawHairline(outline, element.glass.edge)
            }
            PaneGlassTier.Matte -> {
                val outline = outline()
                drawPath(outline, element.solid)
                element.hairline?.let { drawEdge(outline, SolidColor(it)) }
            }
        }
        drawContent()
    }

    /** Kept between frames, because a new path is slow to draw. The lens cuts its own edge. */
    private fun outline(): Path = outline ?: corner.path(outlineSize).also { outline = it }

    /** Copies the backdrop behind the glass into its own layer and runs the tier's effect on it. */
    private fun DrawScope.drawBackdrop(backdrop: PaneBackdrop, corner: PaneCorner) {
        if (size.isEmpty()) return
        val blur = if (element.tier == PaneGlassTier.Lens) element.optic.blur else PaneOptics.frostBlur
        val margin = ceil(blur.toPx() * 2)
        // Both see a blurred picture, so half resolution looks the same and costs a quarter.
        val k = BackdropResolution
        val next = GlassSpec(
            tier = element.tier,
            size = Size(size.width * k, size.height * k),
            margin = margin * k,
            corner = PaneCorner(corner.extent * k, corner.power),
            density = density * k,
            optic = element.optic,
            colors = element.glass,
            drawnEdge = k < 1f,
        )
        if (next != spec) {
            spec = next
            effect = glassEffect(next)
        }
        val layer = layer ?: requireGraphicsContext().createGraphicsLayer().also { layer = it }
        val shift = backdrop.position - position
        layer.renderEffect = effect
        layer.topLeft = IntOffset(-margin.toInt(), -margin.toInt())
        layer.pivotOffset = Offset.Zero
        layer.scaleX = 1 / k
        layer.scaleY = 1 / k
        layer.record(IntSize(ceil((size.width + 2 * margin) * k).toInt(), ceil((size.height + 2 * margin) * k).toInt())) {
            scale(k, k, Offset.Zero) { translate(margin + shift.x, margin + shift.y) { drawLayer(backdrop.layer) } }
        }
        drawLayer(layer)
    }
}

/** How finely Frost and Lens draw what they see through, as a share of the screen's resolution. */
private const val BackdropResolution = 0.5f

/**
 * A rim lit from above, brightest at the top and where light leaves the glass at the bottom. It is
 * even from side to side, because a change along a wide edge makes the shape look tilted.
 */
internal fun DrawScope.drawRim(outline: Path, rim: Color) {
    val brush = Brush.verticalGradient(
        0f to rim,
        0.5f to rim.copy(alpha = rim.alpha * 0.25f),
        1f to rim.copy(alpha = rim.alpha * 0.6f),
    )
    drawEdge(outline, brush)
}

/** A [PaneSize.hairline] line just inside the edge, in light themes only (see [PaneGlassColors.edge]). */
private fun DrawScope.drawHairline(outline: Path, color: Color) {
    if (color.alpha <= 0f) return
    clipPath(outline) { drawPath(outline, color, style = Stroke(PaneSize.hairline.toPx() * 2)) }
}

private fun DrawScope.drawEdge(outline: Path, brush: Brush) {
    // The clip hides the outer half of the stroke.
    clipPath(outline) { drawPath(outline, brush, style = Stroke(PaneOptics.rim.toPx() * 2)) }
}
