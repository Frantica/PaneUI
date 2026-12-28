package io.github.frantica.paneui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.SemanticsModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateSemantics
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.frantica.paneui.motion.PaneMotion

/**
 * Opens a menu of actions for this item when it is held, such as Rename, Share and Delete on a
 * saved recipe. A right click opens it too, and screen readers get it as the item's long-press
 * action, named [openLabel].
 *
 * While the finger rests, the item sinks a little; when the menu opens, it springs back. A hold
 * never also counts as a tap. Many items can share one [anchor]: the menu opens from the one held.
 *
 * ```
 * val anchor = rememberPaneAnchor()
 * var held by remember { mutableStateOf<Recipe?>(null) }
 * recipes.forEach { recipe ->
 *     PaneListRow(recipe.name, Modifier.paneContextMenu(anchor, { held = recipe }), onClick = { open(recipe) })
 * }
 * // Last, in the box that fills the screen:
 * PaneMenu(held != null, { held = null }, anchor) { PaneMenuItem("Rename", { rename(held) }) }
 * ```
 */
public fun Modifier.paneContextMenu(
    anchor: PaneAnchor,
    onOpen: () -> Unit,
    enabled: Boolean = true,
    openLabel: String = "Show options",
): Modifier = this then ContextMenuElement(anchor, onOpen, enabled, openLabel)

private data class ContextMenuElement(
    val anchor: PaneAnchor,
    val onOpen: () -> Unit,
    val enabled: Boolean,
    val openLabel: String,
) : ModifierNodeElement<ContextMenuNode>() {
    override fun create(): ContextMenuNode = ContextMenuNode(anchor, onOpen, enabled, openLabel)

    override fun update(node: ContextMenuNode) {
        node.anchor = anchor
        node.onOpen = onOpen
        node.openLabel = openLabel
        if (node.enabled != enabled) {
            node.enabled = enabled
            node.invalidateSemantics()
        }
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "paneContextMenu"
        properties["enabled"] = enabled
        properties["openLabel"] = openLabel
    }
}

private class ContextMenuNode(
    var anchor: PaneAnchor,
    var onOpen: () -> Unit,
    var enabled: Boolean,
    var openLabel: String,
) : DelegatingNode(),
    LayoutModifierNode,
    SemanticsModifierNode,
    GlobalPositionAwareModifierNode,
    CompositionLocalConsumerModifierNode {

    private val sink = Animatable(1f)
    private var coordinates: LayoutCoordinates? = null
    private var sinking: Job? = null

    init {
        delegate(SuspendingPointerInputModifierNode { awaitEachGesture { hold() } })
    }

    private suspend fun AwaitPointerEventScope.hold() {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (!enabled) return
        if (currentEvent.buttons.isSecondaryPressed) {
            open()
            swallowRest()
            return
        }
        sinking = coroutineScope.launch {
            delay(PaneMotion.holdStartMillis)
            sink.animateTo(PressScale, PaneMotion.glide.spec())
        }
        val letGo = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { awaitLetGo(down) }
        sinking?.cancel()
        if (letGo == null) {
            open()
            swallowRest()
        } else {
            coroutineScope.launch { sink.animateTo(1f, PaneMotion.snap.spec()) }
        }
    }

    /** Waits until the finger lifts or moves past the touch slop, either of which ends a hold. */
    private suspend fun AwaitPointerEventScope.awaitLetGo(down: PointerInputChange): Boolean {
        while (true) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: return true
            val moved = (change.position - down.position).getDistance() > viewConfiguration.touchSlop
            if (!change.pressed || moved) return true
        }
    }

    /** Takes the rest of a gesture that opened the menu, so the item under it does not also click. */
    private suspend fun AwaitPointerEventScope.swallowRest() {
        while (true) {
            val event: PointerEvent = awaitPointerEvent(PointerEventPass.Initial)
            event.changes.forEach(PointerInputChange::consume)
            if (event.changes.none { it.pressed }) return
        }
    }

    private fun open() {
        anchor.owner = this
        coordinates?.takeIf { it.isAttached }?.let { anchor.bounds = it.boundsInRoot() }
        currentValueOf(LocalHapticFeedback).performHapticFeedback(HapticFeedbackType.LongPress)
        onOpen()
        // The item comes back up as its menu grows out of it.
        coroutineScope.launch { sink.animateTo(1f, PaneMotion.emerge.paced(currentValueOf(LocalPaneReducedMotion)).spec()) }
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                scaleX = sink.value
                scaleY = sink.value
            }
        }
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
        // A list that scrolls under an open menu keeps the menu beside the item it belongs to.
        if (anchor.owner === this) anchor.bounds = coordinates.boundsInRoot()
    }

    override fun SemanticsPropertyReceiver.applySemantics() {
        if (!enabled) return
        onLongClick(openLabel) {
            open()
            true
        }
    }

    override fun onDetach() {
        if (anchor.owner === this) anchor.owner = null
        coordinates = null
    }
}
