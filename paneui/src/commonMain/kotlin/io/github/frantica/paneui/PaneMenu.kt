package io.github.frantica.paneui

import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.CompositingStrategy
import kotlin.math.roundToInt
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import io.github.frantica.paneui.glass.PaneBackdrop
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneGlass
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneGap
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import io.github.frantica.paneui.tokens.paneCorner

/** What a menu or popover opens from. Give the same anchor to the button and to the menu. */
@Stable
public class PaneAnchor internal constructor() {
    internal var bounds: Rect? by mutableStateOf(null)
    /** Which of several marked places last opened the menu, when they share one anchor. */
    internal var owner: Any? = null
    /** Set by a select field, whose menu is as wide as the field. */
    internal var widen: Boolean = false
    /** Gives focus back to what the menu opened from, when it closes. */
    internal val focus: FocusRequester = FocusRequester()
}

/**
 * Creates a [PaneAnchor] for a menu, popover or select field. Put it on what opens it with
 * `Modifier.paneAnchor(anchor)`.
 */
@Composable
public fun rememberPaneAnchor(): PaneAnchor = remember { PaneAnchor() }

/** Marks what a menu or popover opens from, such as a "More" button. */
public fun Modifier.paneAnchor(anchor: PaneAnchor): Modifier =
    onGloballyPositioned { anchor.bounds = it.boundsInRoot() }.focusRequester(anchor.focus)

/**
 * A short list of actions that opens from [anchor], such as Share or Sort. Fill it with
 * [PaneMenuItem]s; choosing one runs it and closes the menu. A tap anywhere else, or the back
 * button, calls [onDismiss].
 *
 * It opens below its anchor, or above when there's more room there, and grows out of it. Put it
 * last in a box that fills the screen. With a [backdrop] it is glass.
 */
@Composable
public fun PaneMenu(
    visible: Boolean,
    onDismiss: () -> Unit,
    anchor: PaneAnchor,
    modifier: Modifier = Modifier,
    backdrop: PaneBackdrop? = null,
    tier: PaneGlassTier = PaneTheme.tier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dismiss by rememberUpdatedState(onDismiss)
    Floating(visible, onDismiss, anchor, backdrop, tier, PaneSize.menu, PaneSpace.xs, modifier, widenToAnchor = anchor.widen) {
        CompositionLocalProvider(LocalMenuClose provides { dismiss() }) { content() }
    }
}

/**
 * One action in a [PaneMenu], labelled with what it does, such as "Share list". An [icon] sits at
 * the end of the row.
 */
@Composable
public fun PaneMenuItem(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val colors = PaneTheme.colors
    val close = LocalMenuClose.current
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val focused by interactions.collectIsFocusedAsState()
    val shade by animateFloatAsState(if (pressed && enabled) 1f else 0f, PaneMotion.snap.spec())
    // Each row is inset from the menu's edge, so its corner follows the menu's.
    val radius = PaneRadius.concentric(PaneRadius.group, PaneSpace.xs)
    val ink = if (enabled) colors.ink else colors.inkMuted
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(interactions, indication = null, enabled = enabled, role = Role.Button) {
                onClick()
                close()
            }
            .drawBehind {
                val outline = paneCorner(radius.toPx(), size).path(size)
                if (shade > 0f) drawPath(outline, colors.well, alpha = shade)
                if (focused) {
                    val ring = PaneSize.focusRing.toPx()
                    val inner = size.copy(width = size.width - ring, height = size.height - ring)
                    translate(ring / 2, ring / 2) {
                        drawPath(paneCorner(radius.toPx() - ring / 2, inner).path(inner), colors.accentInk, style = Stroke(ring))
                    }
                }
            }
            .defaultMinSize(minHeight = PaneSize.touch)
            // Text sits as far in as it does in a list or a field.
            .padding(horizontal = PaneGap.inset),
        horizontalArrangement = Arrangement.spacedBy(PaneGap.item),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = label,
            style = PaneTheme.type.body.copy(color = ink),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        icon?.let { ControlIcon(it, ink) }
    }
}

/**
 * A small surface that opens from [anchor] to explain or hold a few controls, such as what an
 * option means. A tap anywhere else, or the back button, calls [onDismiss]. Put it last in a box
 * that fills the screen. With a [backdrop] it is glass.
 */
@Composable
public fun PanePopover(
    visible: Boolean,
    onDismiss: () -> Unit,
    anchor: PaneAnchor,
    modifier: Modifier = Modifier,
    backdrop: PaneBackdrop? = null,
    tier: PaneGlassTier = PaneTheme.tier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Floating(visible, onDismiss, anchor, backdrop, tier, 0.dp, PaneSpace.l, modifier, content = content)
}

internal val LocalMenuClose = staticCompositionLocalOf<() -> Unit> { {} }

@Composable
private fun Floating(
    visible: Boolean,
    onDismiss: () -> Unit,
    anchor: PaneAnchor,
    backdrop: PaneBackdrop?,
    tier: PaneGlassTier,
    minWidth: Dp,
    padding: Dp,
    modifier: Modifier,
    // A menu is never narrower than what it opens from, such as a select field.
    widenToAnchor: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PaneTheme.colors
    val progress = remember { Animatable(if (visible) 1f else 0f) }
    val dismiss by rememberUpdatedState(onDismiss)
    val reduced by rememberUpdatedState(PaneTheme.reducedMotion)
    LaunchedEffect(visible) {
        val target = if (visible) 1f else 0f
        // It grows out of its anchor with a little overshoot, and goes without one.
        val spring = if (visible) PaneMotion.emerge.paced(reduced) else PaneMotion.snap
        if (progress.value != target) progress.animateTo(target, spring.spec())
    }
    val present by remember { derivedStateOf { progress.value > 0f } }
    PaneBackHandler(visible) { dismiss() }
    if (!visible && !present) return
    // Closed from the keyboard, focus goes back to what the menu opened from.
    var focusInside by remember { mutableStateOf(false) }
    LaunchedEffect(visible) { if (!visible && focusInside) runCatching { anchor.focus.requestFocus() } }
    val bounds = anchor.bounds ?: return
    var origin by remember { mutableStateOf(Offset.Zero) }
    val insets = WindowInsets.safeDrawing

    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.boundsInRoot().topLeft }) {
        // Catches a tap anywhere else, without dimming the page.
        if (visible) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(interactionSource = null, indication = null, onClickLabel = "Close", role = Role.Button) { dismiss() }
                    // Screen readers reach it last, after what floats, as a button that closes it.
                    .semantics { contentDescription = "Close"; traversalIndex = 1f },
            )
        }
        Layout(
            content = {
                Column(
                    modifier = modifier
                        .width(IntrinsicSize.Max)
                        .semantics { isTraversalGroup = true }
                        .onFocusChanged { focusInside = it.hasFocus }
                        .focusOnOpen(visible) { dismiss() }
                        .then(
                            if (backdrop != null) Modifier.paneGlass(backdrop, colors, PaneRadius.group, tier)
                            else Modifier.paneSurface(colors.raised, colors, PaneRadius.group, PaneGlassTier.Matte),
                        )
                        .padding(padding),
                    content = content,
                )
            },
            modifier = Modifier.fillMaxSize(),
        ) { measurables, constraints ->
            val margin = PaneSpace.s.roundToPx()
            val area = IntRect(
                left = insets.getLeft(this, layoutDirection) + margin,
                top = insets.getTop(this) + margin,
                right = constraints.maxWidth - insets.getRight(this, layoutDirection) - margin,
                bottom = constraints.maxHeight - insets.getBottom(this) - margin,
            )
            val widest = (if (widenToAnchor) area.width else minOf(area.width, PaneSize.alert.roundToPx())).coerceAtLeast(0)
            val surface = measurables.first().measure(
                Constraints(
                    minWidth = minOf(maxOf(minWidth.roundToPx(), if (widenToAnchor) bounds.width.roundToInt() else 0), widest),
                    maxWidth = widest,
                    maxHeight = area.height.coerceAtLeast(0),
                ),
            )
            val place = popoverPlace(
                anchor = bounds.translate(-origin).roundToIntRect(),
                size = IntSize(surface.width, surface.height),
                area = area,
                gap = PaneSpace.s.roundToPx(),
            )
            layout(constraints.maxWidth, constraints.maxHeight) {
                surface.placeWithLayer(place.offset) {
                    // Fading reaches each part on its own, so growing and fading redraw nothing. An offscreen
                    // layer would clip the shadow to a rectangle, square past the rounded corners.
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    val p = progress.value
                    alpha = p.coerceIn(0f, 1f)
                    scaleX = FloatingFrom + (1f - FloatingFrom) * p
                    scaleY = scaleX
                    transformOrigin = TransformOrigin(place.pivotX, place.pivotY)
                }
            }
        }
    }
}

/** How large a menu starts as it grows out of its anchor. */
private const val FloatingFrom = 0.6f

/** Where a floating surface goes, and the point it grows from as shares of its width and height. */
internal data class PopoverPlace(val offset: IntOffset, val pivotX: Float, val pivotY: Float)

/**
 * Places a surface of [size] next to [anchor], inside [area], [gap] away: below the anchor, or
 * above it when there's more room there and too little below. It lines up with the anchor's
 * start edge, or with its end edge when the anchor sits in the end half of the area.
 */
internal fun popoverPlace(anchor: IntRect, size: IntSize, area: IntRect, gap: Int): PopoverPlace {
    val below = area.bottom - (anchor.bottom + gap)
    val aboveRoom = anchor.top - gap - area.top
    val above = below < size.height && aboveRoom > below
    val y = (if (above) anchor.top - gap - size.height else anchor.bottom + gap)
        .coerceIn(area.top, maxOf(area.top, area.bottom - size.height))
    val atEnd = anchor.center.x > (area.left + area.right) / 2
    val x = (if (atEnd) anchor.right - size.width else anchor.left)
        .coerceIn(area.left, maxOf(area.left, area.right - size.width))
    val pivotX = if (size.width == 0) 0.5f else ((anchor.center.x - x).toFloat() / size.width).coerceIn(0f, 1f)
    return PopoverPlace(IntOffset(x, y), pivotX, if (above) 1f else 0f)
}
