package io.github.frantica.paneui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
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
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.paneCorner
import kotlinx.coroutines.launch

/**
 * Stands in for content that is still loading, such as a recipe's title or picture: while
 * [visible], the element is drawn as a still shape in the groove's colour, the size and place of
 * what will come, with [radius] corners. When it turns false the shape fades into the content.
 *
 * Nothing moves while it waits; a spinner or progress bar elsewhere can say that something is
 * happening. While shown, what is under it is hidden from screen readers; give a [description] such
 * as "Loading recipe" to one placeholder of a group, so it is said once.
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
    lines: Int = 3,
    modifier: Modifier = Modifier,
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
) : Modifier.Node(), DrawModifierNode, SemanticsModifierNode, CompositionLocalConsumerModifierNode {
    // It starts as it is asked to: nothing fades on first render.
    private val cover = Animatable(if (visible) 1f else 0f)
    private val paint = Paint()

    fun update(visible: Boolean, radius: Dp, description: String?) {
        if (visible != this.visible) {
            this.visible = visible
            // The content takes the shape's place without a bounce.
            coroutineScope.launch { cover.animateTo(if (visible) 1f else 0f, PaneMotion.snap.spec()) }
        }
        this.radius = radius
        this.description = description
        invalidateSemantics()
        invalidateDraw()
    }

    override val shouldClearDescendantSemantics: Boolean get() = visible

    override fun SemanticsPropertyReceiver.applySemantics() {
        if (visible) description?.let { contentDescription = it }
    }

    override fun ContentDrawScope.draw() {
        val shape = cover.value.coerceIn(0f, 1f)
        if (shape < 1f) {
            if (shape <= 0f) {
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
        if (shape > 0f) {
            val colors = currentValueOf(LocalPaneColors)
            drawPath(paneCorner(radius.toPx(), size).path(size), colors.well, alpha = shape)
        }
    }
}
