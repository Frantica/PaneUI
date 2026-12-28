package io.github.frantica.paneui

import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.time.TimeSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import io.github.frantica.paneui.tokens.paneCorner

// What every control shares, so they all feel like one family.

/** How far a pressed control shrinks under the finger. */
internal const val PressScale: Float = 0.97f

/** How far a small mark, such as a checkbox, shrinks under the finger, so the press shows on a small part. */
internal const val MarkPressScale: Float = 0.85f

/** Grows the space around a small control to a full touch target. Put it after the click handler. */
internal fun Modifier.touchTarget(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val least = PaneSize.touch.roundToPx()
    val width = maxOf(placeable.width, least)
    val height = maxOf(placeable.height, least)
    layout(width, height) { placeable.place((width - placeable.width) / 2, (height - placeable.height) / 2) }
}

/** How much longer a press has to show after a finger that held it for [heldMillis] lifts. */
internal fun releaseDelay(heldMillis: Long, leastMillis: Long = PaneMotion.pressHoldMillis): Long =
    (leastMillis - heldMillis).coerceAtLeast(0)

/**
 * True while this control is pressed, and for at least [PaneMotion.pressHoldMillis] after a press
 * starts, so a quick tap still shows. The look of the press is the same in every glass tier.
 */
@Composable
internal fun InteractionSource.collectPressAsState(): State<Boolean> {
    val shown = remember(this) { mutableStateOf(false) }
    LaunchedEffect(this) {
        var since = TimeSource.Monotonic.markNow()
        var held = 0
        var ending: Job? = null
        interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    held++
                    ending?.cancel()
                    since = TimeSource.Monotonic.markNow()
                    shown.value = true
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    held = (held - 1).coerceAtLeast(0)
                    if (held == 0) {
                        ending = launch {
                            delay(releaseDelay(since.elapsedNow().inWholeMilliseconds))
                            shown.value = false
                        }
                    }
                }
            }
        }
    }
    return shown
}

/** A ring just outside the control, so it shows on any fill. */
internal fun Modifier.focusRing(focused: Boolean, color: Color, radius: Dp): Modifier =
    focusRing(focused, color) { radius }

/** The same ring around a corner that changes, read while drawing. */
internal fun Modifier.focusRing(focused: Boolean, color: Color, radius: () -> Dp): Modifier =
    if (!focused) this else drawBehind {
        val gap = PaneSize.focusGap.toPx()
        val ring = Size(size.width + 2 * gap, size.height + 2 * gap)
        translate(-gap, -gap) {
            drawPath(paneCorner(radius().toPx() + gap, ring).path(ring), color, style = Stroke(PaneSize.focusRing.toPx()))
        }
    }

/**
 * A line just inside the edge of a field, [width] wide, faded by [alpha]. A field being typed in
 * draws it in the accent, so the outline sits on the field instead of floating around it.
 */
internal fun Modifier.fieldOutline(color: Color, width: Dp, radius: Dp, alpha: Float = 1f): Modifier =
    if (alpha <= 0f) this else drawBehind {
        val w = width.toPx()
        val inner = Size(size.width - w, size.height - w)
        translate(w / 2, w / 2) {
            drawPath(paneCorner(radius.toPx() - w / 2, inner).path(inner), color, alpha, Stroke(w))
        }
    }

@Composable
internal fun ControlIcon(icon: ImageVector, tint: Color) {
    Image(icon, contentDescription = null, modifier = Modifier.size(PaneSize.icon), colorFilter = ColorFilter.tint(tint))
}

/**
 * A [label] at the start and a [control] at the end, at least a touch target tall. It is as wide as
 * both; stretched with `fillMaxWidth()`, the control moves to the end and a long label wraps.
 */
@Composable
internal fun LabelRow(
    label: String,
    enabled: Boolean,
    modifier: Modifier,
    leading: Boolean = false,
    control: @Composable () -> Unit,
) {
    val colors = PaneTheme.colors
    Layout(
        contents = listOf(
            { BasicText(label, style = PaneTheme.type.body.copy(color = if (enabled) colors.ink else colors.inkMuted)) },
            control,
        ),
        modifier = modifier,
    ) { (textSlot, controlSlot), constraints ->
        val gap = PaneSpace.m.roundToPx()
        val end = controlSlot.first().measure(Constraints())
        val room = if (constraints.hasBoundedWidth) constraints.maxWidth - end.width - gap else Constraints.Infinity
        val text = textSlot.first().measure(Constraints(maxWidth = room.coerceAtLeast(0)))
        val natural = text.width + gap + end.width
        val width = natural.coerceIn(constraints.minWidth, max(constraints.minWidth, constraints.maxWidth))
        val height = maxOf(text.height, end.height, PaneSize.touch.roundToPx(), constraints.minHeight)
        layout(width, height) {
            // A leading control, such as a checkbox, comes first and its label follows it.
            val textX = if (leading) end.width + gap else 0
            text.placeRelative(textX, (height - text.height) / 2)
            end.placeRelative(if (leading) 0 else width - end.width, (height - end.height) / 2)
        }
    }
}

/** Runs [onBack] when the back button or gesture is used while [enabled], instead of leaving the screen. */
@Composable
internal fun PaneBackHandler(enabled: Boolean, onBack: () -> Unit) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = enabled,
        onBackCompleted = onBack,
    )
}

/**
 * Moves keyboard focus into what just opened, such as a menu or an alert, so the arrow and tab keys
 * start inside it, and Escape calls [onEscape]. Only for keyboard use: a finger that opened it sees no
 * focus ring.
 */
@Composable
internal fun Modifier.focusOnOpen(open: Boolean, onEscape: () -> Unit): Modifier {
    val requester = remember { FocusRequester() }
    val input = LocalInputModeManager.current
    val escape by rememberUpdatedState(onEscape)
    LaunchedEffect(open) {
        if (open && input.inputMode == InputMode.Keyboard) requester.requestFocus(FocusDirection.Enter)
    }
    return focusRequester(requester)
        // While open, Tab and the arrows stay inside, as they would in any dialog.
        .focusProperties { onExit = { if (open) cancelFocusChange() } }
        .focusGroup()
        // Escape closes it, as the back button does. What has focus inside sees the key first.
        .onKeyEvent { event ->
            if (event.key != Key.Escape) return@onKeyEvent false
            if (event.type == KeyEventType.KeyDown && open) escape()
            true
        }
}

/**
 * [base], or taller when [lines] of text plus [room] above and below don't fit in it, as with the
 * phone's largest text sizes. Each line is as tall as its style's line height; [plus] adds
 * anything else stacked with them, such as an icon.
 */
@Composable
internal fun textHeight(base: Dp, vararg lines: TextStyle, room: Dp = PaneSpace.s, plus: Dp = 0.dp): Dp {
    val density = LocalDensity.current
    val text = with(density) { lines.fold(0.dp) { sum, style -> sum + style.lineHeight.toDp() } }
    return maxOf(base, text + plus + room * 2)
}
