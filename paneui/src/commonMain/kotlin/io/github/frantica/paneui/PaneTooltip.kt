package io.github.frantica.paneui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.max

/**
 * Shows [text] in a small label over [content] while it is held, and for a moment after, such as
 * the name of an icon button. A held press shows the tooltip instead of clicking.
 *
 * The text is for sight only; give [content] its own description for screen readers.
 */
@Composable
public fun PaneTooltipBox(text: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    TooltipBox(text, modifier, also = false, content)
}

/**
 * True inside a bar down the side of the screen, such as [PaneNavRail]: its tooltips sit beside what
 * they name, not over the item above.
 */
internal val LocalTooltipBeside = staticCompositionLocalOf { false }

/** [PaneTooltipBox], also shown while [also] is true, such as while a pointer hovers or the keyboard focuses it. */
@Composable
internal fun TooltipBox(text: String, modifier: Modifier, also: Boolean, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    var lifts by remember { mutableIntStateOf(0) }
    LaunchedEffect(lifts) {
        if (lifts > 0) {
            delay(PaneMotion.tooltipMillis)
            shown = false
        }
    }
    Box(
        modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val slop = viewConfiguration.touchSlop
                // Ends early, with true, if the finger lifts or wanders off before the hold counts.
                val ended = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    var gone = false
                    while (!gone) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
                        gone = change == null || !change.pressed || (change.position - down.position).getDistance() > slop
                    }
                    true
                }
                if (ended == null) {
                    shown = true
                    // The hold took the press, so the content underneath doesn't click.
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                    lifts++
                }
            }
        },
    ) {
        content()
        Tooltip(text, shown || also, LocalTooltipBeside.current)
    }
}

@Composable
private fun Tooltip(text: String, shown: Boolean, beside: Boolean) {
    val colors = PaneTheme.colors
    val progress = remember { Animatable(0f) }
    val reduced by rememberUpdatedState(PaneTheme.reducedMotion)
    LaunchedEffect(shown) {
        // It grows out of what it names, and goes without overshoot.
        progress.animateTo(if (shown) 1f else 0f, (if (shown) PaneMotion.emerge.paced(reduced) else PaneMotion.snap).spec())
    }
    val present by remember { derivedStateOf { progress.value > 0f } }
    if (!shown && !present) return
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val position = remember(density, beside, rtl) {
        with(density) { TooltipPosition(PaneSpace.s.roundToPx(), PaneSpace.s.roundToPx(), beside, rtl) }
    }
    Popup(popupPositionProvider = position, properties = PopupProperties(focusable = false)) {
        BasicText(
            text = text,
            style = PaneTheme.type.label.copy(color = colors.background, textAlign = TextAlign.Center),
            modifier = Modifier
                .widthIn(max = PaneSize.alert)
                .graphicsLayer {
                    val p = progress.value
                    alpha = p.coerceIn(0f, 1f)
                    scaleX = 0.8f + 0.2f * p
                    scaleY = 0.8f + 0.2f * p
                    // Grows out of the side or the top that faces what it names.
                    transformOrigin = if (beside) TransformOrigin(if (rtl) 1f else 0f, 0.5f) else TransformOrigin(0.5f, 1f)
                }
                .clearAndSetSemantics {}
                // Ink on the page's own colour, the reverse of body text, so it stands out from anything.
                .paneSurface(colors.ink, colors, PaneRadius.capsule(PaneSize.small), PaneGlassTier.Matte)
                .padding(horizontal = PaneSpace.m, vertical = PaneSpace.s),
        )
    }
}

/**
 * Above what it names when there is room, otherwise below; or, [beside] it, at its end side, else its
 * start side. Kept [margin] inside the window.
 */
private class TooltipPosition(
    private val gap: Int,
    private val margin: Int,
    private val beside: Boolean,
    private val rtl: Boolean,
) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset =
        if (beside) tooltipBeside(anchorBounds, windowSize, popupContentSize, gap, margin, rtl)
        else tooltipPlace(anchorBounds, windowSize, popupContentSize, gap, margin)
}

internal fun tooltipPlace(anchor: IntRect, window: IntSize, size: IntSize, gap: Int, margin: Int): IntOffset {
    val x = (anchor.center.x - size.width / 2).coerceIn(margin, max(margin, window.width - margin - size.width))
    val above = anchor.top - gap - size.height
    return IntOffset(x, if (above >= margin) above else anchor.bottom + gap)
}

/** At the [anchor]'s end side when there is room, otherwise its start side, level with its middle. */
internal fun tooltipBeside(anchor: IntRect, window: IntSize, size: IntSize, gap: Int, margin: Int, rtl: Boolean): IntOffset {
    val after = anchor.right + gap
    val before = anchor.left - gap - size.width
    val fitsAfter = after + size.width <= window.width - margin
    val fitsBefore = before >= margin
    val x = if (rtl) { if (fitsBefore || !fitsAfter) before else after } else { if (fitsAfter || !fitsBefore) after else before }
    val y = (anchor.center.y - size.height / 2).coerceIn(margin, max(margin, window.height - margin - size.height))
    return IntOffset(x.coerceIn(margin, max(margin, window.width - margin - size.width)), y)
}
