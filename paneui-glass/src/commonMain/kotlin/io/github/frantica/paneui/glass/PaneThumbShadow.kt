package io.github.frantica.paneui.glass

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.shadow.DropShadowPainter
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.tokens.PaneLift
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneShape
import kotlin.math.ceil

/**
 * The shadow under a capsule that changes width while it moves, such as the thumb of a selector.
 *
 * A normal drop shadow is blurred again for every new size, which is too slow to do each frame.
 * This one is blurred once for a short capsule, and only its flat middle is stretched.
 */
public fun Modifier.paneThumbShadow(): Modifier = this then ThumbShadowElement

private data object ThumbShadowElement : ModifierNodeElement<ThumbShadowNode>() {
    override fun create() = ThumbShadowNode()
    override fun update(node: ThumbShadowNode) = Unit
}

private class ThumbShadowNode : Modifier.Node(), DrawModifierNode {
    private var painter: DropShadowPainter? = null
    private var painterHeight = Float.NaN

    override fun ContentDrawScope.draw() {
        if (!size.isEmpty()) drawShadow()
        drawContent()
    }

    private fun DrawScope.drawShadow() {
        val painter = painter?.takeIf { painterHeight == size.height } ?: create().also {
            painter = it
            painterHeight = size.height
        }
        // Wide enough that the blur from one round end never reaches the middle.
        val flat = PaneLift.blur.toPx()
        val half = ceil(size.height / 2 + PaneLift.blur.toPx() * 1.5f + flat / 2)
        val short = Size(half * 2, size.height)
        if (size.width <= short.width) {
            with(painter) { draw(size) }
            return
        }
        val reach = PaneLift.blur.toPx() * 3
        val spare = size.width - short.width
        clipRect(-reach, -reach, half, size.height + reach) { with(painter) { draw(short) } }
        clipRect(half, -reach, half + spare, size.height + reach) {
            withTransform({
                translate(left = spare / 2)
                scale(scaleX = spare / flat + 1f, scaleY = 1f, pivot = Offset(half, 0f))
            }) { with(painter) { draw(short) } }
        }
        clipRect(half + spare, -reach, size.width + reach, size.height + reach) {
            translate(left = spare) { with(painter) { draw(short) } }
        }
    }

    private fun DrawScope.create(): DropShadowPainter = requireGraphicsContext().shadowContext.createDropShadowPainter(
        PaneShape(PaneRadius.capsule(size.height.toDp())),
        Shadow(PaneLift.blur, PaneLift.color, offset = DpOffset(0.dp, PaneLift.drop)),
    )
}
