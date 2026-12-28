package io.github.frantica.paneui

import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.tokens.paneCorner
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.focusable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime

/**
 * Picks one of a long list of [items], such as a quantity or a unit, by turning a wheel. The row in
 * the middle band is the choice. It is reported through [onSelect] once the wheel comes to rest,
 * and tapping a row turns the wheel to it.
 *
 * It is as wide as its longest item. [label] names it for screen readers, such as "Servings". A [cyclic]
 * wheel turns round and round, so the first item follows the last.
 */
@Composable
public fun PaneWheel(
    items: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    cyclic: Boolean = false,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    WheelFrame(modifier, enabled, tier) {
        WheelColumn(items, selected, onSelect, enabled, label, cyclic)
    }
}

/**
 * Picks a time of day on wheels: hours and minutes, with a morning and afternoon wheel when
 * [use24Hour] is false. [minuteStep] thins the minutes, such as 5 for 0, 5, 10 and on; a time
 * between steps shows the step before it. The clock follows the phone's setting unless [use24Hour] is given.
 * Hours and minutes turn round, so 59 is followed by 00.
 */
@Composable
public fun PaneTimePicker(
    time: LocalTime,
    onTimeChange: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
    use24Hour: Boolean = localUses24HourClock(),
    minuteStep: Int = 1,
    enabled: Boolean = true,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    require(minuteStep in 1..30 && 60 % minuteStep == 0) { "minuteStep must divide an hour, but it is $minuteStep" }
    val now by rememberUpdatedState(time)
    val change by rememberUpdatedState(onTimeChange)
    val hours = remember(use24Hour) { hourLabels(use24Hour) }
    val minutes = remember(minuteStep) { (0 until 60 step minuteStep).map { it.toString().padStart(2, '0') } }
    val colors = PaneTheme.colors
    WheelFrame(modifier, enabled, tier) {
        // A time reads hours then minutes, left to right, even in right-to-left languages.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WheelColumn(
                    items = hours,
                    selected = if (use24Hour) time.hour else time.hour % 12,
                    onSelect = { change(LocalTime(wheelHour(it, now.hour, use24Hour), now.minute)) },
                    enabled = enabled,
                    label = "Hour",
                    cyclic = true,
                )
                BasicText(":", style = PaneTheme.type.headline.copy(color = if (enabled) colors.ink else colors.inkMuted))
                WheelColumn(
                    items = minutes,
                    selected = time.minute / minuteStep,
                    onSelect = { change(LocalTime(now.hour, it * minuteStep)) },
                    enabled = enabled,
                    label = "Minute",
                    cyclic = true,
                )
                if (!use24Hour) {
                    WheelColumn(
                        items = listOf("AM", "PM"),
                        selected = if (time.hour < 12) 0 else 1,
                        onSelect = { change(LocalTime(now.hour % 12 + 12 * it, now.minute)) },
                        enabled = enabled,
                        label = "Morning or afternoon",
                    )
                }
            }
        }
    }
}

/** The hour labels, from midnight. On a 12-hour clock midnight and noon read 12. */
internal fun hourLabels(use24Hour: Boolean): List<String> =
    if (use24Hour) List(24) { it.toString().padStart(2, '0') } else List(12) { if (it == 0) "12" else it.toString() }

/** The hour of day once the hour wheel rests at [index], keeping the half of the day of [current]. */
internal fun wheelHour(index: Int, current: Int, use24Hour: Boolean): Int =
    if (use24Hour) index else index + if (current >= 12) 12 else 0

/**
 * The middle band behind one or more wheels, a control tall in the middle row. The rows fade out
 * toward the top and bottom, as if the drum turned away into shadow.
 */
@Composable
internal fun WheelFrame(modifier: Modifier, enabled: Boolean, tier: PaneGlassTier, content: @Composable () -> Unit) {
    val colors = PaneTheme.colors
    val row = wheelRow()
    val band = row - (PaneSize.touch - PaneSize.control)
    Box(
        modifier
            .height(row * VisibleRows)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(DrumShade, blendMode = BlendMode.DstIn)
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .padding(vertical = (row * VisibleRows - band) / 2)
                .paneSurface(colors.well, colors, PaneRadius.capsule(band), if (enabled) tier else PaneGlassTier.Matte),
        )
        content()
    }
}

@Composable
internal fun WheelColumn(
    items: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    enabled: Boolean,
    label: String?,
    cyclic: Boolean = false,
) {
    require(items.isNotEmpty()) { "A wheel needs at least one item" }
    // A cyclic wheel repeats its items many times and starts in the middle, so it turns round and
    // round: after 23 comes 00 again.
    val size = items.size
    val count = if (cyclic) size * WheelLaps else size
    val colors = PaneTheme.colors
    val style = PaneTheme.type.headline
    val density = LocalDensity.current
    val row = wheelRow()
    val rowPx = with(density) { row.toPx() }
    val start = selected.coerceIn(items.indices)
    val state = rememberLazyListState(initialFirstVisibleItemIndex = if (cyclic) WheelLaps / 2 * size + start else start)
    val scope = rememberCoroutineScope()
    val pick by rememberUpdatedState(onSelect)
    val current by rememberUpdatedState(start)
    val measurer = rememberTextMeasurer()
    val width = remember(items, style, density) {
        val widest = items.maxOf { measurer.measure(it, style).size.width }
        with(density) { widest.toDp() } + PaneSpace.l * 2
    }
    val centred by remember(state) { derivedStateOf { wheelCentre(state, rowPx, count) } }
    val haptics = LocalHapticFeedback.current
    val keys = remember { MutableInteractionSource() }
    val focused by keys.collectIsFocusedAsState()

    // A light tick for every row that passes the middle, like the detents of a real dial.
    LaunchedEffect(state) {
        snapshotFlow { centred }.drop(1).collect {
            if (state.isScrollInProgress) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
    }

    // Reports the choice once the wheel rests, not on every row it passes.
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.filter { !it }.collect {
            val at = wheelCentre(state, rowPx, count) % size
            if (at != current) pick(at)
        }
    }
    // A choice made elsewhere turns the wheel to it.
    LaunchedEffect(start) {
        val at = wheelCentre(state, rowPx, count)
        if (!state.isScrollInProgress && at % size != start) state.animateScrollToItem(if (cyclic) nearestLap(at, start, size) else start)
    }

    LazyColumn(
        state = state,
        modifier = Modifier
            .width(width)
            .height(row * VisibleRows)
            .semantics {
                isTraversalGroup = true
                label?.let { contentDescription = it }
            }
            // For keys the wheel is one stop: up and down turn it a row at a time, and a ring marks
            // the middle band while it has focus.
            .drawWithContent {
                drawContent()
                if (focused) {
                    val band = Size(this.size.width, (row - (PaneSize.touch - PaneSize.control)).toPx())
                    translate(0f, (this.size.height - band.height) / 2) {
                        drawPath(paneCorner(band.height / 2, band).path(band), colors.accentInk, style = Stroke(PaneSize.focusRing.toPx()))
                    }
                }
            }
            .onKeyEvent { event ->
                val step = when (event.key) {
                    Key.DirectionUp -> -1
                    Key.DirectionDown -> 1
                    else -> 0
                }
                if (step == 0 || !enabled) return@onKeyEvent false
                if (event.type == KeyEventType.KeyDown) {
                    val next = (centred + step).coerceIn(0, count - 1)
                    scope.launch { state.animateScrollToItem(next) }
                }
                true
            }
            .focusable(enabled, keys),
        contentPadding = PaddingValues(vertical = row * (VisibleRows / 2)),
        flingBehavior = rememberSnapFlingBehavior(state, SnapPosition.Center),
        userScrollEnabled = enabled,
    ) {
        items(count) { index ->
            val item = items[index % size]
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(row)
                    .graphicsLayer {
                        // Each row sits on a drum: it tilts away and bunches up as it turns from the middle.
                        val turn = wheelTurn(wheelDistance(state, index, rowPx))
                        rotationX = turn.degrees
                        translationY = turn.shift * rowPx
                        alpha = turn.light
                        cameraDistance = DrumCamera * this.density
                    }
                    // Screen readers pick a row directly; keys turn the whole wheel instead.
                    .focusProperties { canFocus = false }
                    .selectable(
                        selected = index == centred,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = enabled,
                        role = Role.RadioButton,
                    ) { scope.launch { state.animateScrollToItem(index) } },
            ) {
                BasicText(
                    text = item,
                    style = style.copy(color = if (enabled) colors.ink else colors.inkMuted, textAlign = TextAlign.Center),
                    maxLines = 1,
                )
            }
        }
    }
}

/** The item in the middle band: the first row past the top padding, or the next once it is half gone. */
private fun wheelCentre(state: LazyListState, rowPx: Float, count: Int): Int =
    wheelIndex(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset.toFloat(), rowPx, count)

internal fun wheelIndex(first: Int, offset: Float, rowPx: Float, count: Int): Int =
    (first + if (rowPx > 0f) (offset / rowPx).roundToInt() else 0).coerceIn(0, count - 1)

/** The row of a cyclic wheel nearest [centre] that shows item [target] of [size]. */
internal fun nearestLap(centre: Int, target: Int, size: Int): Int {
    val base = centre - centre.mod(size) + target
    return listOf(base - size, base, base + size).minBy { kotlin.math.abs(it - centre) }
}

/** How many times a cyclic wheel repeats its items: enough that nobody turns it to an end. */
private const val WheelLaps: Int = 1000

/** How many rows [index] sits from the middle band, below it positive. */
private fun wheelDistance(state: LazyListState, index: Int, rowPx: Float): Float {
    if (rowPx <= 0f) return 0f
    return index - (state.firstVisibleItemIndex + state.firstVisibleItemScrollOffset / rowPx)
}

/** How a row [rows] from the middle looks on the drum. */
internal class WheelTurn(val degrees: Float, val shift: Float, val light: Float)

/**
 * A row [rows] from the middle turns [RowDegrees] for each row, on a drum whose rows are a row tall
 * at its front. [WheelTurn.shift] is how far, in rows, the drum pulls it toward the middle.
 */
internal fun wheelTurn(rows: Float): WheelTurn {
    val angle = (rows * RowDegrees).coerceIn(-90f, 90f)
    val radians = angle * PI.toFloat() / 180f
    val radius = 180f / (RowDegrees * PI.toFloat())
    return WheelTurn(
        degrees = -angle,
        shift = radius * sin(radians) - rows,
        light = cos(radians).coerceAtLeast(0f),
    )
}

/** How far the drum turns from one row to the next. */
private const val RowDegrees = 24f

/** Far enough that the tilt reads as depth, not as a skew. */
private const val DrumCamera = 12f

/** Solid in the middle, clear at the very top and bottom. */
private val DrumShade = Brush.verticalGradient(
    0f to Color.Transparent,
    0.3f to Color.Black,
    0.7f to Color.Black,
    1f to Color.Transparent,
)

/** Five rows show: the choice and two on each side. */
private const val VisibleRows = 5

/** How tall each row of a wheel is: a touch target, or taller when very large text needs it. */
@Composable
internal fun wheelRow(): Dp = textHeight(PaneSize.touch, PaneTheme.type.headline, room = PaneSpace.xs)
