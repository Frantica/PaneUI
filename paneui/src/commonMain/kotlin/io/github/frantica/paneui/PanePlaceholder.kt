package io.github.frantica.paneui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.hypot
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.SemanticsModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.invalidateSemantics
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneGlint
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.paneCorner
import kotlinx.coroutines.launch

/**
 * Stands in for content that is still loading, such as a recipe's title or picture: while
 * [visible], the element is drawn as a pane of frosted glass the size and place of what will come,
 * with [radius] corners and a lit top edge.
 *
 * While it waits, a glint of light crosses it now and then, two streaks like a reflection on glass, measured on the screen rather than on
 * each shape, so a group of placeholders lights up together like one sheet of glass. The first
 * glint waits [PaneMotion.glintRestMillis], so nothing moves on first render. When [visible] turns
 * false, the frost clears from the middle outward and the content shows through.
 *
 * With reduced motion ([PaneTheme.reducedMotion]) there is no glint, and the content fades in.
 *
 * While shown, what is under it is hidden from screen readers; give a [description] such as
 * "Loading recipe" to one placeholder of a group, so it is said once.
 */
public fun Modifier.panePlaceholder(
    visible: Boolean,
    radius: Dp = PaneRadius.mark,
    description: String? = null,
): Modifier = this then PlaceholderElement(visible, radius, description)

/**
 * A few lines of text that haven't loaded yet, such as a recipe's description: [lines] bars at the
 * height of body text, the last one shorter, the way a paragraph ends. With [visible] false it
 * shows nothing.
 *
 * It fills the width it is given.
 */
@Composable
public fun PanePlaceholderLines(
    modifier: Modifier = Modifier,
    lines: Int = 3,
    visible: Boolean = true,
    description: String? = null,
) {
    require(lines >= 1) { "lines must be at least 1, but it is $lines" }
    if (!visible) return
    val line = with(LocalDensity.current) { PaneTheme.type.body.lineHeight.toDp() }
    Column(modifier.fillMaxWidth()) {
        repeat(lines) { i ->
            Box(Modifier.fillMaxWidth().height(line), contentAlignment = Alignment.CenterStart) {
                Box(
                    Modifier
                        .fillMaxWidth(placeholderLineWidth(i, lines))
                        .height(line * PlaceholderLineShare)
                        .panePlaceholder(true, PaneRadius.capsule(line * PlaceholderLineShare), if (i == 0) description else null),
                )
            }
        }
    }
}

/**
 * A few lines of text that may not have loaded yet: while [visible], [lines] bars stand where the
 * text will be; once it turns false, [content] takes their place and fades in, the way every
 * other placeholder clears. Nothing fades on first render.
 *
 * It fills the width it is given.
 */
@Composable
public fun PanePlaceholderLines(
    visible: Boolean,
    modifier: Modifier = Modifier,
    lines: Int = 3,
    description: String? = null,
    content: @Composable () -> Unit,
) {
    // It starts as it is asked to; only a later change fades.
    val shown = remember { Animatable(if (visible) 0f else 1f) }
    LaunchedEffect(visible) {
        if (visible) shown.snapTo(0f) else shown.animateTo(1f, PaneMotion.settle.spec())
    }
    Box(modifier.fillMaxWidth()) {
        if (visible) {
            PanePlaceholderLines(lines = lines, description = description)
        } else {
            Box(Modifier.graphicsLayer { alpha = shown.value }) { content() }
        }
    }
}

/** How much of a text line's height its bar fills, about the height of its letters. */
private const val PlaceholderLineShare = 0.6f

/** How wide line [index] of [lines] is: full, but the last of several is shorter. */
internal fun placeholderLineWidth(index: Int, lines: Int): Float = if (lines > 1 && index == lines - 1) 0.6f else 1f

private data class PlaceholderElement(
    val visible: Boolean,
    val radius: Dp,
    val description: String?,
) : ModifierNodeElement<PlaceholderNode>() {
    override fun create(): PlaceholderNode = PlaceholderNode(visible, radius, description)

    override fun update(node: PlaceholderNode) {
        node.update(visible, radius, description)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "panePlaceholder"
        properties["visible"] = visible
        properties["radius"] = radius
    }
}

private class PlaceholderNode(
    private var visible: Boolean,
    private var radius: Dp,
    private var description: String?,
) : Modifier.Node(), DrawModifierNode, SemanticsModifierNode, CompositionLocalConsumerModifierNode,
    GlobalPositionAwareModifierNode {
    // It starts as it is asked to: nothing fades on first render.
    private val cover = Animatable(if (visible) 1f else 0f)
    private val paint = Paint()

    // Where this shape sits on the screen, so every placeholder's glint is one band of light.
    private var origin = Offset.Zero
    private var screen = Offset.Zero
    private var glintJob: Job? = null
    private var now = 0L
    private var since = -1L

    override fun onAttach() {
        startGlint()
    }

    override fun onDetach() {
        glintJob = null
    }

    fun update(visible: Boolean, radius: Dp, description: String?) {
        if (visible != this.visible) {
            this.visible = visible
            // Clearing settles without a bounce: the content takes the shape's place.
            coroutineScope.launch { cover.animateTo(if (visible) 1f else 0f, PaneMotion.settle.spec()) }
            if (visible) startGlint()
        }
        this.radius = radius
        this.description = description
        invalidateSemantics()
        invalidateDraw()
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        origin = coordinates.positionInRoot()
        val root = coordinates.findRootCoordinates().size
        screen = Offset(root.width.toFloat(), root.height.toFloat())
    }

    /** Redraws while a glint crosses and sleeps through the rest between glints. */
    private fun startGlint() {
        if (!isAttached || glintJob?.isActive == true) return
        since = -1L
        glintJob = coroutineScope.launch {
            val period = PaneMotion.glintMillis + PaneMotion.glintRestMillis
            while (isActive && visible) {
                if (currentValueOf(LocalPaneReducedMotion)) {
                    delay(period)
                    continue
                }
                withInfiniteAnimationFrameMillis { t ->
                    if (since < 0) since = t
                    now = t
                }
                invalidateDraw()
                // Every placeholder shares the frame clock, so they cross in step.
                val phase = now % period
                if (phase >= PaneMotion.glintMillis) delay(period - phase)
            }
        }
    }

    override val shouldClearDescendantSemantics: Boolean get() = visible

    override fun SemanticsPropertyReceiver.applySemantics() {
        if (visible) description?.let { contentDescription = it }
    }

    override fun ContentDrawScope.draw() {
        val shape = cover.value.coerceIn(0f, 1f)
        val reduced = currentValueOf(LocalPaneReducedMotion)
        val colors = currentValueOf(LocalPaneColors)
        if (shape < 1f) {
            if (!reduced || shape <= 0f) {
                // The frost clears over content that is already there.
                drawContent()
            } else {
                paint.alpha = 1f - shape
                drawIntoCanvas { canvas ->
                    canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
                    drawContent()
                    canvas.restore()
                }
            }
        }
        if (shape <= 0f) return
        val outline = paneCorner(radius.toPx(), size).path(size)
        if (reduced || shape >= 1f) {
            drawPath(outline, colors.well, alpha = if (reduced) shape else 1f)
        } else {
            drawPath(outline, frostClearing(shape, colors.well))
        }
        clipPath(outline) {
            // A lit top edge, as on PaneUI's glass.
            val lit = Brush.verticalGradient(0f to colors.glint, 0.5f to Color.Transparent, endY = size.height)
            drawPath(outline, lit, alpha = shape, style = Stroke(PaneSize.hairline.toPx() * 2))
            if (!reduced) drawGlint(colors.glint, shape)
        }
    }

    /** The well, with a clear hole that grows from the middle as [shape] falls to 0. */
    private fun DrawScope.frostClearing(shape: Float, well: Color): Brush {
        val soft = PaneGlint.clearEdge.toPx()
        val reach = hypot(size.width, size.height) / 2 + soft
        val hole = (1f - shape) * reach
        val inner = ((hole - soft) / reach).coerceIn(0f, 1f)
        val outer = (hole / reach).coerceIn(inner, 1f)
        return Brush.radialGradient(
            0f to Color.Transparent,
            inner to Color.Transparent,
            outer to well,
            1f to well,
            center = Offset(size.width / 2, size.height / 2),
            radius = reach,
        )
    }

    /** The band of light where it crosses this shape, if it is crossing now. */
    private fun DrawScope.drawGlint(glint: Color, shape: Float) {
        if (since < 0 || now - since < PaneMotion.glintRestMillis) return
        val period = PaneMotion.glintMillis + PaneMotion.glintRestMillis
        val phase = now % period
        if (phase >= PaneMotion.glintMillis) return
        val t = phase / PaneMotion.glintMillis.toFloat()
        val eased = t * t * (3f - 2f * t)
        val k = PaneGlint.slope
        val band = PaneGlint.band.toPx()
        // Along the band's direction (1, k), measured on the screen.
        val centre = -band + eased * (screen.x + k * screen.y + band * 2)
        val here = origin.x + k * origin.y
        val unit = 1f + k * k
        val from = (centre - band - here) / unit
        val to = (centre + band - here) / unit
        // Light on glass shows as two streaks, a wide one and a thin one, in a faint halo: the
        // mark of a reflection, not the soft band of a shimmer.
        val halo = glint.copy(alpha = glint.alpha * 0.18f)
        val brush = Brush.linearGradient(
            0f to Color.Transparent,
            0.30f to halo,
            0.36f to glint,
            0.44f to glint,
            0.50f to halo,
            0.56f to halo,
            0.585f to glint,
            0.615f to halo,
            0.70f to halo,
            1f to Color.Transparent,
            start = Offset(from, from * k),
            end = Offset(to, to * k),
        )
        drawRect(brush, alpha = shape)
    }
}
