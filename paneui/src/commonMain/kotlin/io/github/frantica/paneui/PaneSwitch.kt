package io.github.frantica.paneui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.max
import kotlin.math.roundToInt
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneActiveGlass
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import io.github.frantica.paneui.tokens.paneCorner

/**
 * Turns a setting on or off at once. Give it a [label] that names the setting, such as
 * "Show previews": the whole row then toggles it, and the switch sits at its end. Without a
 * label, describe the switch for screen readers through [modifier].
 *
 * Tap it or drag the thumb. It is as wide as its label; pass `Modifier.fillMaxWidth()` to push
 * the switch to the end of the row.
 */
@Composable
public fun PaneSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    val colors = PaneTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val dragged by interactions.collectIsDraggedAsState()
    val focused by interactions.collectIsFocusedAsState()
    val thrown = interactions.collectThrownAsState()
    val grow = rememberGrow(enabled && (pressed || dragged), thrown)

    val position = remember { Animatable(if (checked) 1f else 0f) }
    var dragAt by remember { mutableStateOf<Float?>(null) }
    var flung by remember { mutableStateOf(false) }
    var releases by remember { mutableIntStateOf(0) }
    // A release restarts this too, so a thumb let go halfway returns even if the value is unchanged.
    LaunchedEffect(checked, releases) {
        val target = if (checked) 1f else 0f
        val spring = settleSpring(flung)
        flung = false
        if (position.value != target || position.isRunning) position.animateTo(target, spring.spec())
    }

    val current by rememberUpdatedState(checked)
    val change by rememberUpdatedState(onCheckedChange)
    val travel = with(LocalDensity.current) { (PaneSize.switchWidth - PaneSize.thumb - PaneSpace.xs * 2).toPx() }
    val drag = rememberDraggableState { delta ->
        dragAt = ((dragAt ?: position.value) + delta / travel).coerceIn(0f, 1f)
    }
    val dragging = Modifier.draggable(
        state = drag,
        orientation = Orientation.Horizontal,
        enabled = enabled,
        interactionSource = interactions,
        reverseDirection = LocalLayoutDirection.current == LayoutDirection.Rtl,
        onDragStarted = {
            position.stop()
            dragAt = position.value
        },
        onDragStopped = {
            val at = dragAt ?: position.value
            position.snapTo(at)
            dragAt = null
            flung = true
            releases++
            val next = switchSettlesOn(at)
            if (next != current) change(next)
        },
    )
    val toggle = Modifier.toggleable(checked, interactions, indication = null, enabled = enabled, role = Role.Switch) {
        onCheckedChange(it)
    }
    val body = @Composable { extra: Modifier ->
        SwitchBody(
            shown = { dragAt ?: position.value },
            grow = { grow.value },
            tier = tier,
            enabled = enabled,
            focused = focused,
            modifier = extra.then(dragging),
        )
    }

    if (label == null) {
        body(modifier.then(toggle).touchTarget())
        return
    }
    Layout(
        contents = listOf(
            { BasicText(label, style = PaneTheme.type.body.copy(color = if (enabled) colors.ink else colors.inkMuted)) },
            { body(Modifier) },
        ),
        modifier = modifier.then(toggle),
    ) { (textSlot, bodySlot), constraints ->
        val gap = PaneSpace.m.roundToPx()
        val switch = bodySlot.first().measure(Constraints())
        val room = if (constraints.hasBoundedWidth) constraints.maxWidth - switch.width - gap else Constraints.Infinity
        val text = textSlot.first().measure(Constraints(maxWidth = room.coerceAtLeast(0)))
        val natural = text.width + gap + switch.width
        val width = natural.coerceIn(constraints.minWidth, max(constraints.minWidth, constraints.maxWidth))
        val height = maxOf(text.height, switch.height, PaneSize.touch.roundToPx(), constraints.minHeight)
        layout(width, height) {
            text.placeRelative(0, (height - text.height) / 2)
            switch.placeRelative(width - switch.width, (height - switch.height) / 2)
        }
    }
}

/** A thumb let go at [position], from 0 for off to 1 for on, settles on the nearer side. */
internal fun switchSettlesOn(position: Float): Boolean = position >= 0.5f

/**
 * The track and thumb. [shown] is how far on the switch looks, from 0 to 1: the accent fades in
 * across the track as the thumb travels. A held thumb stretches toward the middle.
 */
@Composable
private fun SwitchBody(
    shown: () -> Float,
    grow: () -> Float,
    tier: PaneGlassTier,
    enabled: Boolean,
    focused: Boolean,
    modifier: Modifier,
) {
    val colors = PaneTheme.colors
    val density = LocalDensity.current
    val height = PaneSize.thumb + PaneSpace.xs * 2
    val radius = PaneRadius.capsule(height)
    val (track, inset, stretch) = with(density) {
        Triple(Size(PaneSize.switchWidth.toPx(), height.toPx()), PaneSpace.xs.toPx(), PaneSpace.s.toPx())
    }
    val outline = remember(track) { paneCorner(track.height / 2, track).path(track) }
    val thumbWidth = { thumb: Float -> thumb + stretch * grow().coerceAtLeast(0f) }

    Layout(
        contents = listOf(
            { Box(Modifier.paneSurface(colors.well, colors, radius, PaneGlassTier.Matte)) },
            {
                Box(
                    Modifier
                        .graphicsLayer { alpha = shown() }
                        .then(
                            if (enabled) Modifier.paneActiveGlass(null, colors, radius, tier)
                            else Modifier.paneSurface(colors.accentSoft, colors, radius, PaneGlassTier.Matte),
                        ),
                )
            },
            {
                Thumb(grow, tier, enabled, Modifier) {
                    // The track again, in the thumb's coordinates, for the lens to magnify.
                    val start = knobLeft(shown(), inset, track.width - 2 * inset, size.width)
                    val left = if (layoutDirection == LayoutDirection.Rtl) track.width - start - size.width else start
                    translate(-left, -inset) {
                        drawPath(outline, colors.well)
                        drawPath(outline, colors.accent, alpha = shown())
                    }
                }
            },
        ),
        modifier = modifier
            .size(PaneSize.switchWidth, height)
            .focusRing(focused, colors.accentInk, radius),
    ) { (offSlot, onSlot, thumbSlot), constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val i = PaneSpace.xs.roundToPx()
        val t = PaneSize.thumb.roundToPx()
        val off = offSlot.first().measure(Constraints.fixed(w, h))
        val on = onSlot.first().measure(Constraints.fixed(w, h))
        val width = thumbWidth(t.toFloat()).roundToInt()
        val thumb = thumbSlot.first().measure(Constraints.fixed(width, t))
        val left = knobLeft(shown(), i.toFloat(), (w - 2 * i).toFloat(), width.toFloat()).roundToInt()
        layout(w, h) {
            off.placeRelative(0, 0)
            on.placeRelative(0, 0)
            thumb.placeRelative(left, i)
        }
    }
}
