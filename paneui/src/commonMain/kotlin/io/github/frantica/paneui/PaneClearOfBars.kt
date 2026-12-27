package io.github.frantica.paneui

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.relocation.BringIntoViewModifierNode
import androidx.compose.ui.relocation.bringIntoView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.Modifier.Node

/**
 * Keeps what scrolls into view clear of the floating bars over a scrolling page, such as a
 * [PaneTopBar] covering its [top] and a [PaneTabBar] covering its [bottom].
 *
 * Put it straight after the scroll modifier: `Modifier.verticalScroll(state).paneClearOfBars(top, bottom)`.
 * When a control inside gets keyboard focus, or a text field opens, the page then scrolls it
 * fully into the open part of the screen rather than just under a bar.
 */
public fun Modifier.paneClearOfBars(top: Dp, bottom: Dp): Modifier = this then ClearOfBarsElement(top, bottom)

private data class ClearOfBarsElement(val top: Dp, val bottom: Dp) : ModifierNodeElement<ClearOfBarsNode>() {
    override fun create() = ClearOfBarsNode(top, bottom)

    override fun update(node: ClearOfBarsNode) {
        node.top = top
        node.bottom = bottom
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "paneClearOfBars"
        properties["top"] = top
        properties["bottom"] = bottom
    }
}

private class ClearOfBarsNode(var top: Dp, var bottom: Dp) : Node(), BringIntoViewModifierNode {
    override suspend fun bringIntoView(childCoordinates: LayoutCoordinates, boundsProvider: () -> Rect?) {
        val here = requireLayoutCoordinates()
        val density = requireDensity()
        // Asks the scroll for the child's box grown by the bars, so the box itself lands between them.
        bringIntoView {
            if (!childCoordinates.isAttached || !here.isAttached) return@bringIntoView null
            val box = boundsProvider() ?: return@bringIntoView null
            val at = here.localPositionOf(childCoordinates, box.topLeft)
            with(density) { Rect(at.x, at.y - top.toPx(), at.x + box.width, at.y + box.height + bottom.toPx()) }
        }
    }
}
