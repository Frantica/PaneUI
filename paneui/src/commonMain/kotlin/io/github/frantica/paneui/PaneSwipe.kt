package io.github.frantica.paneui

import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace

/**
 * Something a swiped row can do, such as "Delete" or "Pin". A [destructive] action is red, and
 * the row slides away before [onAction] runs: remove the item there.
 */
@Immutable
public class PaneSwipeAction(
    /** What it does, such as "Delete". Screen readers offer it as an action on the row. */
    public val label: String,
    /** Runs when the action is tapped or the row is swiped all the way. */
    public val onAction: () -> Unit,
    /** Shown above the label. */
    public val icon: ImageVector? = null,
    /** True for something that can't be undone; it is red. */
    public val destructive: Boolean = false,
)

/**
 * Lets a row be swiped sideways to show actions beside it. Swipe toward the start to show
 * [endActions], toward the end to show [startActions]; each is [PaneSize.swipeAction] wide, and
 * the first sits furthest out. Let go past half way and the row stays open; tap the row to close
 * it. Swipe far enough and the first action takes the whole space, with a tick: let go and it runs.
 *
 * Screen readers get every action on a [PaneListRow] inside, so no swipe is ever needed. Wrap each
 * row in `key(item)`, so a deleted row's place goes to the next item.
 */
@Composable
public fun PaneSwipeBox(
    modifier: Modifier = Modifier,
    endActions: List<PaneSwipeAction> = emptyList(),
    startActions: List<PaneSwipeAction> = emptyList(),
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val reduced by rememberUpdatedState(PaneTheme.reducedMotion)
    val haptics = LocalHapticFeedback.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    var dragAt by remember { mutableStateOf<Float?>(null) }
    var width by remember { mutableIntStateOf(0) }
    var full by remember { mutableStateOf(false) }
    val grow by animateFloatAsState(if (full) 1f else 0f, PaneMotion.snap.spec())
    val actionPx = with(LocalDensity.current) { PaneSize.swipeAction.toPx() }
    val ends by rememberUpdatedState(endActions)
    val starts by rememberUpdatedState(startActions)
    val shown = { dragAt ?: offset.value }
    // Actions behind a closed row can't be seen, so screen readers and keys skip them; the row offers
    // them as its own actions instead.
    val endOpen by remember { derivedStateOf { shown() < 0f } }
    val startOpen by remember { derivedStateOf { shown() > 0f } }

    fun close() = scope.launch { offset.animateTo(0f, PaneMotion.snap.spec()) }
    fun run(action: PaneSwipeAction, towardStart: Boolean) = scope.launch {
        if (action.destructive) {
            offset.animateTo(if (towardStart) -width.toFloat() else width.toFloat(), PaneMotion.glide.spec())
            action.onAction()
            // Still here a frame later: the caller kept the item, so the row comes back.
            withFrameNanos {}
            offset.animateTo(0f, PaneMotion.glide.spec())
        } else {
            action.onAction()
            offset.animateTo(0f, PaneMotion.snap.spec())
        }
    }

    val drag = rememberDraggableState { delta ->
        val low = if (ends.isEmpty()) 0f else -width.toFloat()
        val high = if (starts.isEmpty()) 0f else width.toFloat()
        val next = ((dragAt ?: offset.value) + delta).coerceIn(low, high)
        dragAt = next
        val nowFull = abs(next) > width * FullSwipe
        if (nowFull != full) {
            full = nowFull
            haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
        }
    }
    val described = remember(endActions, startActions) {
        endActions.map { action -> CustomAccessibilityAction(action.label) { run(action, towardStart = true); true } } +
            startActions.map { action -> CustomAccessibilityAction(action.label) { run(action, towardStart = false); true } }
    }

    Layout(
        contents = listOf(
            {
                Box(
                    Modifier.pointerInput(Unit) {
                        // A tap on an open row closes it instead of opening the row.
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            if (abs(offset.value) < 1f || dragAt != null) return@awaitEachGesture
                            while (true) {
                                val change = awaitPointerEvent(PointerEventPass.Initial).changes
                                    .firstOrNull { it.id == down.id } ?: break
                                if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                                if (!change.pressed) {
                                    change.consume()
                                    close()
                                    break
                                }
                            }
                        }
                    },
                ) {
                    CompositionLocalProvider(LocalSwipeActions provides described) { content() }
                }
            },
            { endActions.forEachIndexed { i, action -> ActionPanel(action, primary = i == 0, reachable = endOpen) { run(action, towardStart = true) } } },
            { startActions.forEachIndexed { i, action -> ActionPanel(action, primary = i == 0, reachable = startOpen) { run(action, towardStart = false) } } },
        ),
        modifier = modifier
            .clipToBounds()
            .draggable(
                state = drag,
                orientation = Orientation.Horizontal,
                enabled = enabled && (endActions.isNotEmpty() || startActions.isNotEmpty()),
                reverseDirection = rtl,
                onDragStarted = {
                    offset.stop()
                    dragAt = offset.value
                },
                onDragStopped = { velocity ->
                    val at = dragAt ?: offset.value
                    offset.snapTo(at)
                    dragAt = null
                    full = false
                    val open = { count: Int -> count * actionPx }
                    when (swipeRest(at, velocity, open(starts.size), open(ends.size), width.toFloat())) {
                        SwipeRest.FullEnd -> run(ends.first(), towardStart = true)
                        SwipeRest.FullStart -> run(starts.first(), towardStart = false)
                        // Dragged, so it may overshoot a little as it lands.
                        SwipeRest.OpenEnd -> offset.animateTo(-open(ends.size), PaneMotion.liquid.paced(reduced).spec(), velocity)
                        SwipeRest.OpenStart -> offset.animateTo(open(starts.size), PaneMotion.liquid.paced(reduced).spec(), velocity)
                        SwipeRest.Closed -> offset.animateTo(0f, PaneMotion.liquid.paced(reduced).spec(), velocity)
                    }
                },
            ),
    ) { (rowSlot, endSlot, startSlot), constraints ->
        val row = rowSlot.first().measure(constraints.copy(minWidth = constraints.maxWidth))
        width = row.width
        val h = row.height
        val x = shown().roundToInt()
        val endWidths = panelWidths(max(0, -x), endSlot.size, grow)
        val startWidths = panelWidths(max(0, x), startSlot.size, grow)
        val endPanels = endSlot.mapIndexed { i, m -> m.measure(Constraints.fixed(endWidths[i], h)) }
        val startPanels = startSlot.mapIndexed { i, m -> m.measure(Constraints.fixed(startWidths[i], h)) }
        layout(row.width, h) {
            row.placeRelative(x, 0)
            // The first action sits furthest out, at the edge the row left.
            var right = row.width
            endPanels.forEach { right -= it.width; it.placeRelative(right, 0) }
            var left = 0
            startPanels.forEach { it.placeRelative(left, 0); left += it.width }
        }
    }
}

/** The swipe actions of the [PaneSwipeBox] around a row, for the row to offer screen readers. */
internal val LocalSwipeActions = staticCompositionLocalOf { emptyList<CustomAccessibilityAction>() }

@Composable
private fun ActionPanel(action: PaneSwipeAction, primary: Boolean, reachable: Boolean, onClick: () -> Unit) {
    val colors = PaneTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val shade by animateFloatAsState(if (pressed) 1f else 0f, PaneMotion.snap.spec())
    val (fill, ink) = when {
        action.destructive -> colors.danger to colors.onDanger
        primary -> colors.accent to colors.onAccent
        else -> colors.well to colors.ink
    }
    Box(
        Modifier
            .focusProperties { canFocus = reachable }
            .semantics { if (!reachable) hideFromAccessibility() }
            .clickable(interactions, indication = null, role = Role.Button, onClickLabel = action.label, onClick = onClick)
            .drawBehind {
                drawRect(fill)
                if (shade > 0f) drawRect(colors.scrim, alpha = shade)
            }
            .clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.wrapContentWidth(unbounded = true),
            verticalArrangement = Arrangement.spacedBy(PaneSpace.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            action.icon?.let { ControlIcon(it, ink) }
            BasicText(action.label, style = PaneTheme.type.smallLabel.copy(color = ink), maxLines = 1)
        }
    }
}

/** Where a swiped row comes to rest when let go. */
internal enum class SwipeRest { Closed, OpenStart, OpenEnd, FullStart, FullEnd }

/**
 * Where a row let go at [offset] with [velocity] comes to rest: running the first action when
 * pulled past [FullSwipe] of [width], open when it would travel past half of [openStart] or
 * [openEnd], and closed otherwise. A side with no room has no actions.
 */
internal fun swipeRest(offset: Float, velocity: Float, openStart: Float, openEnd: Float, width: Float): SwipeRest {
    val fullAt = width * FullSwipe
    if (openEnd > 0f && -offset > fullAt) return SwipeRest.FullEnd
    if (openStart > 0f && offset > fullAt) return SwipeRest.FullStart
    val travels = offset + velocity * FlingSeconds
    return when {
        openEnd > 0f && -travels > openEnd / 2 -> SwipeRest.OpenEnd
        openStart > 0f && travels > openStart / 2 -> SwipeRest.OpenStart
        else -> SwipeRest.Closed
    }
}

/**
 * How [revealed] pixels split among [count] panels: evenly, with the first taking [grow] of the
 * rest of the space as a full swipe nears. The widths always add up to [revealed].
 */
internal fun panelWidths(revealed: Int, count: Int, grow: Float): List<Int> {
    if (count == 0) return emptyList()
    if (count == 1) return listOf(revealed)
    val even = revealed.toFloat() / count
    val first = (even + (revealed - even) * grow.coerceIn(0f, 1f)).roundToInt()
    val rest = revealed - first
    val others = List(count - 1) { i -> rest * (i + 1) / (count - 1) - rest * i / (count - 1) }
    return listOf(first) + others
}

/** The share of a row's width past which letting go runs the first action. */
private const val FullSwipe: Float = 0.6f

/** How far ahead a let-go row's speed carries it, for deciding where it rests. */
private const val FlingSeconds: Float = 0.15f
