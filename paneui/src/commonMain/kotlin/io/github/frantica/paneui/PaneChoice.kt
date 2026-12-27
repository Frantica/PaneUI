package io.github.frantica.paneui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import kotlinx.coroutines.launch
import kotlin.math.hypot
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneActiveGlass
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.paneCorner

/**
 * Marks one item of a list as chosen or not, where any number may be chosen. Give it a [label]:
 * the whole row toggles it, with the box at the start. Without a label, describe the box for
 * screen readers through [modifier].
 *
 * For a single setting that takes effect at once, use [PaneSwitch] instead.
 */
@Composable
public fun PaneCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    PaneCheckbox(ToggleableState(checked), { onCheckedChange(!checked) }, modifier, label, enabled, tier)
}

/**
 * A checkbox that can also show a dash, for a parent whose items are only partly chosen, such as
 * "Select all" over a list. [onClick] decides what a tap does: usually choose every item when
 * [state] is off or mixed, and clear them all when it is on.
 */
@Composable
public fun PaneCheckbox(
    state: ToggleableState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    val interactions = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val toggle = Modifier.triStateToggleable(state, interactions, indication = null, enabled = enabled, role = Role.Checkbox) {
        haptics.performHapticFeedback(if (state == ToggleableState.On) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
        onClick()
    }
    ChoiceRow(label, enabled, modifier.then(toggle)) {
        ChoiceMark(round = false, state, interactions, enabled, tier)
    }
}

/**
 * One of a set of options where exactly one is chosen. Give it a [label]: the whole row selects
 * it, with the button at the start. Put the set in [PaneRadioGroup], or in your own container
 * with `Modifier.selectableGroup()`, so screen readers read them as one group.
 *
 * Two to five short options read better as a [PaneSegmented] control.
 */
@Composable
public fun PaneRadioButton(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    val interactions = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val select = Modifier.selectable(selected, interactions, indication = null, enabled = enabled, role = Role.RadioButton) {
        if (!selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onClick()
    }
    ChoiceRow(label, enabled, modifier.then(select)) {
        ChoiceMark(round = true, ToggleableState(selected), interactions, enabled, tier)
    }
}

/**
 * A column of [options], one row each, with the one at [selected] chosen. Every row is as wide as
 * the widest, so a tap anywhere on a row picks it.
 */
@Composable
public fun PaneRadioGroup(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    Column(modifier.width(IntrinsicSize.Max).selectableGroup()) {
        options.forEachIndexed { index, option ->
            PaneRadioButton(index == selected, { onSelect(index) }, Modifier.fillMaxWidth(), option, enabled, tier)
        }
    }
}

@Composable
private fun ChoiceRow(label: String?, enabled: Boolean, modifier: Modifier, mark: @Composable () -> Unit) {
    if (label == null) {
        Box(modifier.touchTarget()) { mark() }
    } else {
        LabelRow(label, enabled, modifier, leading = true, control = mark)
    }
}

/**
 * The box or circle. Its outline fades as the accent fills it, then the check draws itself in, the
 * dash grows from the middle or the dot swells, all on [PaneMotion.snap]. A press shrinks the mark
 * and shades a disc behind it.
 */
@Composable
private fun ChoiceMark(
    round: Boolean,
    state: ToggleableState,
    interactions: InteractionSource,
    enabled: Boolean,
    tier: PaneGlassTier,
) {
    val colors = PaneTheme.colors
    val pressed by interactions.collectPressAsState()
    val focused by interactions.collectIsFocusedAsState()
    val held = enabled && pressed
    val scale by animateFloatAsState(if (held) MarkPressScale else 1f, PaneMotion.snap.spec())
    val shade by animateFloatAsState(if (held) 1f else 0f, PaneMotion.snap.spec())

    val fill = remember { Animatable(if (state == ToggleableState.Off) 0f else 1f) }
    val check = remember { Animatable(if (state == ToggleableState.On) 1f else 0f) }
    val dash = remember { Animatable(if (state == ToggleableState.Indeterminate) 1f else 0f) }
    LaunchedEffect(state) {
        launch { fill.animateTo(if (state == ToggleableState.Off) 0f else 1f, PaneMotion.snap.spec()) }
        launch { check.animateTo(if (state == ToggleableState.On) 1f else 0f, PaneMotion.snap.spec()) }
        dash.animateTo(if (state == ToggleableState.Indeterminate) 1f else 0f, PaneMotion.snap.spec())
    }

    val radius = if (round) PaneRadius.capsule(PaneSize.check) else PaneRadius.mark
    val outline = if (enabled) colors.inkMuted else colors.hairline
    val glyph = if (enabled) colors.onAccent else colors.inkMuted
    Box(
        Modifier
            .size(PaneSize.check)
            .focusRing(focused, colors.accentInk, radius)
            .drawBehind {
                // Drawn before the scale, so the shade stays put while the mark shrinks inside it.
                if (shade > 0f) drawCircle(colors.well, PaneSize.control.toPx() / 2, alpha = shade)
            }
            .graphicsLayer { scaleX = scale; scaleY = scale },
    ) {
        Box(
            Modifier.fillMaxSize().drawBehind {
                val shown = 1f - fill.value.coerceIn(0f, 1f)
                if (shown > 0f) {
                    val w = (if (enabled) PaneSize.stroke else PaneSize.hairline).toPx()
                    val inner = Size(size.width - w, size.height - w)
                    translate(w / 2, w / 2) {
                        drawPath(paneCorner(radius.toPx() - w / 2, inner).path(inner), outline, shown, Stroke(w))
                    }
                }
            },
        )
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = fill.value.coerceIn(0f, 1f) }
                .then(
                    if (enabled) Modifier.paneActiveGlass(null, colors, radius, tier)
                    else Modifier.paneSurface(colors.accentSoft, colors, radius, PaneGlassTier.Matte),
                ),
        )
        Box(
            Modifier.fillMaxSize().drawBehind {
                val unit = size.width / 24f
                when {
                    round -> {
                        val r = PaneSize.dot.toPx() / 2 * check.value.coerceAtLeast(0f)
                        if (r > 0f) drawCircle(glyph, r)
                    }
                    else -> {
                        drawCheck(check.value, glyph, unit)
                        drawDash(dash.value, glyph, unit)
                    }
                }
            },
        )
    }
}

/** The check, drawn from its short stroke on, [shown] of the way. Points are in a 24-unit box. */
internal fun DrawScope.drawCheck(shown: Float, color: Color, unit: Float) {
    val t = shown.coerceIn(0f, 1f)
    if (t <= 0f) return
    val (a, b, c) = CheckPoints
    val first = hypot(b.x - a.x, b.y - a.y)
    val second = hypot(c.x - b.x, c.y - b.y)
    val reach = t * (first + second)
    val stroke = PaneSize.checkStroke.toPx()
    fun at(p: Offset) = Offset(p.x * unit, p.y * unit)
    val firstEnd = if (reach >= first) b else a + (b - a) * (reach / first)
    drawLine(color, at(a), at(firstEnd), stroke, StrokeCap.Round)
    if (reach > first) {
        val end = b + (c - b) * ((reach - first) / second)
        drawLine(color, at(b), at(end), stroke, StrokeCap.Round)
    }
}

/** The dash of a mixed checkbox, grown from the middle out, [shown] of the way. */
private fun DrawScope.drawDash(shown: Float, color: Color, unit: Float) {
    val t = shown.coerceIn(0f, 1f)
    if (t <= 0f) return
    val half = DashHalf * t * unit
    val y = 12f * unit
    drawLine(color, Offset(12f * unit - half, y), Offset(12f * unit + half, y), PaneSize.checkStroke.toPx(), StrokeCap.Round)
}

/** The check's start, corner and end in a 24-unit box: a short stroke down, a long one up. */
internal val CheckPoints: Triple<Offset, Offset, Offset> = Triple(Offset(6.5f, 12.5f), Offset(10.5f, 16.5f), Offset(17.5f, 8f))

/** Half the dash's length in a 24-unit box. */
private const val DashHalf: Float = 5.5f
