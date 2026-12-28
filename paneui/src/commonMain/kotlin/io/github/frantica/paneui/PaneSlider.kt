package io.github.frantica.paneui

import androidx.compose.ui.semantics.contentDescription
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
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import kotlin.math.roundToInt
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneActiveGlass
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import io.github.frantica.paneui.tokens.paneCorner

/**
 * Picks a value from [valueRange] by dragging a thumb along a track. With [steps] above 0 it stops
 * at that many points between the ends, and the thumb springs to the nearest one when let go.
 *
 * It fills the width it is given. [onValueChangeFinished] runs once the finger lifts. Screen readers
 * call it [description], such as "Volume", and read its value after.
 */
@Composable
public fun PaneSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    description: String? = null,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    require(steps >= 0) { "steps is $steps but cannot be negative" }
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val dragged by interactions.collectIsDraggedAsState()
    val focused by interactions.collectIsFocusedAsState()
    val thrown = interactions.collectThrownAsState()
    val grow = rememberGrow(enabled && (pressed || dragged), thrown)

    val fraction = sliderFraction(value, valueRange)
    val position = remember { Animatable(fraction) }
    var dragAt by remember { mutableStateOf<Float?>(null) }
    var flung by remember { mutableStateOf(false) }
    var releases by remember { mutableIntStateOf(0) }
    val reduced by rememberUpdatedState(PaneTheme.reducedMotion)
    LaunchedEffect(fraction, releases) {
        if (dragAt != null) return@LaunchedEffect
        val spring = settleSpring(flung, reduced)
        flung = false
        if (position.value != fraction || position.isRunning) position.animateTo(fraction, spring.spec())
    }

    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onValueChangeFinished)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val thumbWidth = with(LocalDensity.current) { (PaneSize.thumb + PaneSpace.m).toPx() }
    var width by remember { mutableIntStateOf(0) }
    val room = { (width - thumbWidth).coerceAtLeast(1f) }
    /** The fraction under a finger at [x], measured from the left edge. */
    val fractionAt = { x: Float -> (((if (rtl) width - x else x) - thumbWidth / 2) / room()).coerceIn(0f, 1f) }
    val report = { at: Float ->
        val next = sliderValue(at, valueRange, steps)
        if (next != current) change(next)
    }

    val drag = rememberDraggableState { delta ->
        val at = ((dragAt ?: position.value) + delta / room()).coerceIn(0f, 1f)
        dragAt = at
        report(at)
    }
    val gestures = if (!enabled) Modifier else Modifier
        .pointerInput(valueRange, steps, rtl) {
            detectTapGestures(
                onPress = { at ->
                    val press = PressInteraction.Press(at)
                    interactions.emit(press)
                    val released = tryAwaitRelease()
                    interactions.emit(if (released) PressInteraction.Release(press) else PressInteraction.Cancel(press))
                },
                onTap = { at ->
                    report(fractionAt(at.x))
                    finished?.invoke()
                },
            )
        }
        .draggable(
            state = drag,
            orientation = Orientation.Horizontal,
            interactionSource = interactions,
            reverseDirection = rtl,
            onDragStarted = { at ->
                position.stop()
                val from = position.value
                val centre = thumbWidth / 2 + from * room()
                val x = if (rtl) width - at.x else at.x
                // Grabbing the thumb keeps it under the finger; anywhere else it jumps there first.
                dragAt = if (abs(x - centre) <= thumbWidth) from else fractionAt(at.x)
                dragAt?.let(report)
            },
            onDragStopped = {
                position.snapTo(dragAt ?: position.value)
                dragAt = null
                flung = true
                releases++
                finished?.invoke()
            },
        )
        .onKeyEvent { event ->
            val direction = when (event.key) {
                Key.DirectionRight, Key.DirectionUp -> 1
                Key.DirectionLeft, Key.DirectionDown -> -1
                else -> 0
            } * (if (rtl && event.key.isHorizontal) -1 else 1)
            if (event.type != KeyEventType.KeyDown || direction == 0) return@onKeyEvent false
            val next = sliderNudge(current, valueRange, steps, direction)
            if (next != current) change(next)
            finished?.invoke()
            true
        }


    val colors = PaneTheme.colors
    val trackRadius = PaneRadius.capsule(PaneSize.track)
    val trackHeight = with(LocalDensity.current) { PaneSize.track.toPx() }
    Layout(
        contents = listOf(
            { Box(Modifier.paneSurface(colors.well, colors, trackRadius, PaneGlassTier.Matte)) },
            {
                Box(
                    if (enabled) Modifier.paneActiveGlass(null, colors, trackRadius, tier)
                    else Modifier.paneSurface(colors.accentSoft, colors, trackRadius, PaneGlassTier.Matte),
                )
            },
            {
                Thumb(
                    grow = { grow.value },
                    tier = tier,
                    enabled = enabled,
                    modifier = Modifier.focusRing(focused, colors.accentInk, PaneRadius.capsule(PaneSize.thumb)),
                ) {
                    // The track again, in the thumb's coordinates, for the lens to magnify.
                    val track = Size(width.toFloat(), trackHeight)
                    val start = (dragAt ?: position.value) * room()
                    val rtlDraw = layoutDirection == LayoutDirection.Rtl
                    val left = if (rtlDraw) track.width - start - size.width else start
                    val fill = Size(start + size.width / 2, trackHeight)
                    translate(-left, (size.height - trackHeight) / 2) {
                        drawPath(paneCorner(trackHeight / 2, track).path(track), colors.well)
                        translate(if (rtlDraw) track.width - fill.width else 0f, 0f) {
                            drawPath(paneCorner(trackHeight / 2, fill).path(fill), colors.accent)
                            // A square end under the lens, where the fill meets the groove.
                            val end = if (rtlDraw) 0f else fill.width - trackHeight
                            drawRect(colors.accent, Offset(end, 0f), Size(trackHeight, trackHeight))
                        }
                    }
                }
            },
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(PaneSize.touch)
            .onSizeChanged { width = it.width }
            .semantics {
                description?.let { contentDescription = it }
                if (!enabled) disabled()
                setProgress { target ->
                    val next = sliderValue(sliderFraction(target, valueRange), valueRange, steps)
                    if (next == current) return@setProgress false
                    change(next)
                    finished?.invoke()
                    true
                }
            }
            .progressSemantics(value, valueRange, steps)
            .focusable(enabled, interactions)
            .then(gestures),
    ) { (wellSlot, fillSlot, thumbSlot), constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val tw = thumbWidth.roundToInt()
        val th = PaneSize.thumb.roundToPx()
        val gh = PaneSize.track.roundToPx()
        val left = ((w - tw).coerceAtLeast(0) * (dragAt ?: position.value)).roundToInt()
        val well = wellSlot.first().measure(Constraints.fixed(w, gh))
        val fill = fillSlot.first().measure(Constraints.fixed(left + tw / 2, gh))
        val thumb = thumbSlot.first().measure(Constraints.fixed(tw, th))
        layout(w, h) {
            well.placeRelative(0, (h - gh) / 2)
            fill.placeRelative(0, (h - gh) / 2)
            thumb.placeRelative(left, (h - th) / 2)
        }
    }
}

private val Key.isHorizontal: Boolean get() = this == Key.DirectionLeft || this == Key.DirectionRight

/** Where [value] sits in [range], from 0 at the start to 1 at the end. */
internal fun sliderFraction(value: Float, range: ClosedFloatingPointRange<Float>): Float {
    val span = range.endInclusive - range.start
    return if (span <= 0f) 0f else ((value - range.start) / span).coerceIn(0f, 1f)
}

/** The value at [fraction] of [range], on the nearest of [steps] stops between the ends when there are any. */
internal fun sliderValue(fraction: Float, range: ClosedFloatingPointRange<Float>, steps: Int): Float {
    val at = fraction.coerceIn(0f, 1f)
    val snapped = if (steps > 0) (at * (steps + 1)).roundToInt() / (steps + 1f) else at
    return range.start + (range.endInclusive - range.start) * snapped
}

/** How many key presses cross a slider without steps. */
private const val KeyPresses = 20

/** The value one key press in [direction] (1 or -1) from [value]: one stop, or a twentieth of the range. */
internal fun sliderNudge(value: Float, range: ClosedFloatingPointRange<Float>, steps: Int, direction: Int): Float {
    val parts = if (steps > 0) steps + 1 else KeyPresses
    return sliderValue(sliderFraction(value, range) + direction.toFloat() / parts, range, steps)
}
