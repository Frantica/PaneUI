package io.github.frantica.paneui.glass

import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement

/** The content that glass sees through. Mark it with [paneBackdrop]. */
@Stable
public class PaneBackdrop internal constructor(internal val layer: GraphicsLayer) {
    internal var position by mutableStateOf(Offset.Zero)

    /** How many glass surfaces are showing this content right now. */
    internal var readers by mutableIntStateOf(0)
}

/**
 * Creates a [PaneBackdrop] that lasts as long as the screen. Mark the content behind your glass
 * with `Modifier.paneBackdrop(backdrop)` and hand the same backdrop to the glass.
 */
@Composable
public fun rememberPaneBackdrop(): PaneBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { PaneBackdrop(layer) }
}

/**
 * Makes this content visible through every glass surface that uses [backdrop].
 *
 * Put it before the background, on something that fills the area behind the glass. The glass
 * has to sit next to this content and never inside it, or it would have to draw itself.
 */
public fun Modifier.paneBackdrop(backdrop: PaneBackdrop): Modifier = this then BackdropElement(backdrop)

private data class BackdropElement(val backdrop: PaneBackdrop) : ModifierNodeElement<BackdropNode>() {
    override fun create() = BackdropNode(backdrop)
    override fun InspectorInfo.inspectableProperties() {
        name = "paneBackdrop"
        properties["backdrop"] = backdrop
    }
    override fun update(node: BackdropNode) {
        node.backdrop = backdrop
    }
}

private class BackdropNode(var backdrop: PaneBackdrop) :
    Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        backdrop.position = coordinates.positionOnScreen()
    }

    override fun ContentDrawScope.draw() {
        // Glass draws this content again for every surface, so render it once and let them share the image.
        backdrop.layer.compositingStrategy =
            if (backdrop.readers > 0) CompositingStrategy.Offscreen else CompositingStrategy.Auto
        backdrop.layer.record { this@draw.drawContent() }
        drawLayer(backdrop.layer)
    }
}
