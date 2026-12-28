package io.github.frantica.paneui

import kotlin.math.max
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.size
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneActiveGlass
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import io.github.frantica.paneui.tokens.paneCorner
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Picks a stretch of [valueRange], such as a price from 10 to 40, with two thumbs on one track.
 * The accent fills the track between them. With [steps] above 0 both stop at that many points
 * between the ends.
 *
 * A finger moves the nearer thumb, and a tap sends it there. The thumbs can meet but never pass;
 * when they sit together, the way the finger first moves picks which one goes. Each thumb is its
 * own stop for the keyboard and screen readers, named [startDescription] and [endDescription].
 *
 * It fills the width it is given. [onValueChangeFinished] runs once the finger lifts.
 */
@Composable
public fun PaneRangeSlider(
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    startDescription: String = "Lowest",
    endDescription: String = "Highest",
    onValueChangeFinished: (() -> Unit)? = null,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    require(steps >= 0) { "steps is $steps but cannot be negative" }
    val colors = PaneTheme.colors
    val density = LocalDensity.current
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val dragged by interactions.collectIsDraggedAsState()
    val thrown = interactions.collectThrownAsState()
    // Which thumb the finger holds: 0 the start, 1 the end.
    var active by remember { mutableIntStateOf(0) }
    val held = enabled && (pressed || dragged)
    val grows = listOf(rememberGrow(held && active == 0, thrown), rememberGrow(held && active == 1, thrown))

    val fractions = listOf(sliderFraction(value.start, valueRange), sliderFraction(value.endInclusive, valueRange))
    val positions = listOf(remember { Animatable(fractions[0]) }, remember { Animatable(fractions[1]) })
    var dragAt by remember { mutableStateOf<Float?>(null) }
    // Set while the thumbs sit together under the finger, until it first moves.
    var undecided by remember { mutableStateOf(false) }
    var flung by remember { mutableStateOf(false) }
    var releases by remember { mutableIntStateOf(0) }
    val reduced by rememberUpdatedState(PaneTheme.reducedMotion)
    for (i in 0..1) {
        LaunchedEffect(fractions[i], releases) {
            if (dragAt != null && active == i) return@LaunchedEffect
            val spring = settleSpring(flung && active == i, reduced)
            if (positions[i].value != fractions[i] || positions[i].isRunning) positions[i].animateTo(fractions[i], spring.spec())
            if (active == i) flung = false
        }
    }
    val shown = { i: Int -> if (i == active) dragAt ?: positions[i].value else positions[i].value }

    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onValueChangeFinished)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val thumbWidth = with(density) { (PaneSize.thumb + PaneSpace.m).toPx() }
    var width by remember { mutableIntStateOf(0) }
    val room = { (width - thumbWidth).coerceAtLeast(1f) }
    val fractionAt = { x: Float -> (((if (rtl) width - x else x) - thumbWidth / 2) / room()).coerceIn(0f, 1f) }
    /** Moves thumb [i] to [at], kept on its own side of the other one. */
    val report = { i: Int, at: Float ->
        val now = current
        val other = sliderFraction(if (i == 0) now.endInclusive else now.start, valueRange)
        val next = sliderValue(rangeMove(i, at, other), valueRange, steps)
        val range = if (i == 0) next..now.endInclusive else now.start..next
        if (range != now) change(range)
    }
    val nearest = { x: Float ->
        val fx = if (rtl) width - x else x
        nearestThumb(fx, thumbWidth / 2 + positions[0].value * room(), thumbWidth / 2 + positions[1].value * room())
    }

    val drag = rememberDraggableState { delta ->
        if (undecided && delta != 0f) {
            // Thumbs together: moving toward the end takes the end thumb.
            active = if ((delta > 0f) != rtl) 1 else 0
            undecided = false
        }
        val step = if (rtl) -delta else delta
        val at = ((dragAt ?: positions[active].value) + step / room()).coerceIn(0f, 1f)
        dragAt = at
        report(active, at)
    }
    val gestures = if (!enabled) Modifier else Modifier
        .pointerInput(valueRange, steps, rtl) {
            detectTapGestures(
                onPress = { at ->
                    active = nearest(at.x)
                    val press = PressInteraction.Press(at)
                    interactions.emit(press)
                    val released = tryAwaitRelease()
                    interactions.emit(if (released) PressInteraction.Release(press) else PressInteraction.Cancel(press))
                },
                onTap = { at ->
                    report(nearest(at.x), fractionAt(at.x))
                    finished?.invoke()
                },
            )
        }
        .draggable(
            state = drag,
            orientation = Orientation.Horizontal,
            interactionSource = interactions,
            onDragStarted = { at ->
                positions.forEach { it.stop() }
                val x = if (rtl) width - at.x else at.x
                val centres = positions.map { thumbWidth / 2 + it.value * room() }
                undecided = abs(centres[0] - centres[1]) < 1f && abs(x - centres[0]) <= thumbWidth
                active = nearestThumb(x, centres[0], centres[1])
                val from = positions[active].value
                // Grabbing a thumb keeps it under the finger; anywhere else it jumps there first.
                dragAt = if (abs(x - centres[active]) <= thumbWidth) from else fractionAt(at.x)
                if (!undecided) dragAt?.let { report(active, it) }
            },
            onDragStopped = {
                positions[active].snapTo(dragAt ?: positions[active].value)
                dragAt = null
                undecided = false
                flung = true
                releases++
                finished?.invoke()
            },
        )

    val trackRadius = PaneRadius.capsule(PaneSize.track)
    val trackHeight = with(density) { PaneSize.track.toPx() }
    /** The whole track as it looks under a thumb whose left edge is at [left], for the lens. */
    val under: DrawScope.(Float) -> Unit = { left ->
        val track = Size(width.toFloat(), trackHeight)
        val a = thumbWidth / 2 + shown(0) * room()
        val b = thumbWidth / 2 + shown(1) * room()
        val from = if (rtl) width - b else a
        val fill = Size((b - a).coerceAtLeast(0f), trackHeight)
        translate(-left, (size.height - trackHeight) / 2) {
            drawPath(paneCorner(trackHeight / 2, track).path(track), colors.well)
            translate(from, 0f) { drawRect(colors.accent, Offset.Zero, fill) }
        }
    }
    val thumbs = (0..1).map { i ->
        @Composable {
            val focus = remember { MutableInteractionSource() }
            val focused by focus.collectIsFocusedAsState()
            val here = if (i == 0) value.start else value.endInclusive
            // Screen readers and touch find each thumb by a full touch target round the drawn thumb.
            Box(
                Modifier
                    .semantics {
                        contentDescription = if (i == 0) startDescription else endDescription
                        if (!enabled) disabled()
                        setProgress { target ->
                            report(i, sliderFraction(target, valueRange))
                            finished?.invoke()
                            true
                        }
                    }
                    .progressSemantics(here, valueRange, steps)
                    .focusable(enabled, focus)
                    .onKeyEvent { event ->
                        val direction = when (event.key) {
                            Key.DirectionRight, Key.DirectionUp -> 1
                            Key.DirectionLeft, Key.DirectionDown -> -1
                            else -> 0
                        } * (if (rtl && (event.key == Key.DirectionLeft || event.key == Key.DirectionRight)) -1 else 1)
                        if (event.type != KeyEventType.KeyDown || direction == 0 || !enabled) return@onKeyEvent false
                        active = i
                        report(i, sliderFraction(sliderNudge(here, valueRange, steps, direction), valueRange))
                        finished?.invoke()
                        true
                    },
                contentAlignment = Alignment.Center,
            ) {
                Thumb(
                    grow = { grows[i].value },
                    tier = tier,
                    enabled = enabled,
                    modifier = Modifier
                        .size(PaneSize.thumb + PaneSpace.m, PaneSize.thumb)
                        .focusRing(focused, colors.accentInk, PaneRadius.capsule(PaneSize.thumb)),
                ) {
                    val visual = shown(i) * room()
                    under(if (rtl) width - thumbWidth - visual else visual)
                }
            }
        }
    }

    Layout(
        contents = listOf(
            { Box(Modifier.paneSurface(colors.well, colors, trackRadius, PaneGlassTier.Matte)) },
            {
                Box(
                    if (enabled) Modifier.paneActiveGlass(null, colors, trackRadius, tier)
                    else Modifier.paneSurface(colors.accentSoft, colors, trackRadius, PaneGlassTier.Matte),
                )
            },
            thumbs[0],
            thumbs[1],
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(PaneSize.touch)
            .onSizeChanged { width = it.width }
            .then(gestures),
    ) { (wellSlot, fillSlot, startSlot, endSlot), constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val tw = thumbWidth.roundToInt()
        val gh = PaneSize.track.roundToPx()
        val span = (w - tw).coerceAtLeast(0)
        val a = (span * shown(0)).roundToInt()
        val b = (span * shown(1)).roundToInt()
        val well = wellSlot.first().measure(Constraints.fixed(w, gh))
        // The fill runs between the thumbs' middles, with rounded ends hidden under them.
        val fill = fillSlot.first().measure(Constraints.fixed((b - a + gh).coerceAtLeast(gh), gh))
        // Each thumb's slot is a touch target wide (or the thumb, if wider) and the slider tall.
        val slot = max(tw, PaneSize.touch.roundToPx())
        val edge = (slot - tw) / 2
        val start = startSlot.first().measure(Constraints.fixed(slot, h))
        val end = endSlot.first().measure(Constraints.fixed(slot, h))
        layout(w, h) {
            well.placeRelative(0, (h - gh) / 2)
            fill.placeRelative(a + tw / 2 - gh / 2, (h - gh) / 2)
            // Placed start then end, so keys move focus in that order; the thumb being held sits on top.
            start.placeRelative(a - edge, 0, zIndex = if (active == 0) 1f else 0f)
            end.placeRelative(b - edge, 0, zIndex = if (active == 1) 1f else 0f)
        }
    }
}

/**
 * Where thumb [which] (0 the start, 1 the end) goes when moved to fraction [at]: no further than
 * [other], the other thumb's fraction, so the two meet but never pass.
 */
internal fun rangeMove(which: Int, at: Float, other: Float): Float =
    if (which == 0) at.coerceIn(0f, other) else at.coerceIn(other, 1f)

/**
 * Which thumb a finger at [x] takes: the one whose middle is nearer, of [start] and [end]. On a
 * tie, the start when the finger is at or before the start's middle, else the end.
 */
internal fun nearestThumb(x: Float, start: Float, end: Float): Int {
    val toStart = abs(x - start)
    val toEnd = abs(x - end)
    return when {
        toStart < toEnd -> 0
        toEnd < toStart -> 1
        x <= start -> 0
        else -> 1
    }
}
