package io.github.frantica.paneui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneActiveGlass
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace

/**
 * A filter that is on or off, such as "Vegetarian" above a list of recipes. Chosen, it fills with
 * the accent and a check draws in before its [label]. Put a set of them in [PaneChipFlow].
 *
 * For one of a few options that exclude each other, use [PaneSegmented] instead.
 */
@Composable
public fun PaneChip(
    label: String,
    selected: Boolean,
    onSelectedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    val colors = PaneTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val on = remember { Animatable(if (selected) 1f else 0f) }
    LaunchedEffect(selected) { on.animateTo(if (selected) 1f else 0f, PaneMotion.snap.spec()) }
    val rest = if (enabled) colors.ink else colors.inkMuted
    val chosen = if (enabled) colors.onAccent else colors.inkMuted
    val ink = { lerp(rest, chosen, on.value.coerceIn(0f, 1f)) }

    val toggle = Modifier.toggleable(selected, interactions, indication = null, enabled = enabled, role = Role.Checkbox) {
        haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
        onSelectedChange(it)
    }
    ChipFrame(
        modifier = modifier,
        surface = toggle,
        interactions = interactions,
        enabled = enabled,
        startPadding = PaneSpace.m,
        endPadding = PaneSpace.m,
        fill = { radius ->
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = on.value.coerceIn(0f, 1f) }
                    .then(
                        if (enabled) Modifier.paneActiveGlass(null, colors, radius, tier)
                        else Modifier.paneSurface(colors.accentSoft, colors, radius, PaneGlassTier.Matte),
                    ),
            )
        },
    ) {
        // The check takes its room as it draws in, so the chip widens smoothly.
        Canvas(
            Modifier
                .clipToBounds()
                .layout { measurable, constraints ->
                    val full = (PaneSize.icon + PaneSpace.xs).roundToPx()
                    val placeable = measurable.measure(constraints)
                    layout((full * on.value.coerceIn(0f, 1f)).roundToInt(), placeable.height) { placeable.place(0, 0) }
                }
                .size(PaneSize.icon),
        ) { drawCheck(on.value, chosen, size.width / 24f) }
        if (icon != null) {
            ControlIcon(icon, if (selected) chosen else rest)
            Spacer(Modifier.width(PaneSpace.xs))
        }
        BasicText(label, style = PaneTheme.type.label, maxLines = 1, color = ink)
    }
}

/**
 * Something the user added and can take away, such as an ingredient typed into a field. The
 * cross at its end shrinks the chip away, then calls [onRemove]: remove the item there. Wrap each
 * chip in `key(item)` inside [PaneChipFlow], so a chip added later grows in where it lands.
 */
@Composable
public fun PaneInputChip(
    label: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    removeLabel: String = "Remove $label",
    enabled: Boolean = true,
) {
    val colors = PaneTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val removeInteractions = remember { MutableInteractionSource() }
    val removePressed by removeInteractions.collectPressAsState()
    val removeFocused by removeInteractions.collectIsFocusedAsState()
    val shade by animateFloatAsState(if (removePressed) 1f else 0f, PaneMotion.snap.spec())
    val reveal = rememberReveal()
    val scope = rememberCoroutineScope()
    val remove by rememberUpdatedState(onRemove)
    var leaving by remember { mutableStateOf(false) }
    val ink = if (enabled) colors.ink else colors.inkMuted

    ChipFrame(
        modifier = modifier,
        surface = Modifier.semantics(mergeDescendants = true) {},
        interactions = interactions,
        enabled = enabled,
        startPadding = PaneSpace.m,
        endPadding = PaneSpace.xs,
        reveal = reveal,
    ) {
        if (icon != null) {
            ControlIcon(icon, ink)
            Spacer(Modifier.width(PaneSpace.xs))
        }
        BasicText(label, style = PaneTheme.type.label.copy(color = ink), maxLines = 1)
        Spacer(Modifier.width(PaneSpace.xs))
        Canvas(
            Modifier
                .size(PaneSize.thumb)
                .focusRing(removeFocused, colors.accentInk, PaneRadius.capsule(PaneSize.thumb))
                .semantics { contentDescription = removeLabel }
                .clickable(removeInteractions, indication = null, enabled = enabled && !leaving, role = Role.Button) {
                    leaving = true
                    scope.launch {
                        reveal.animateTo(0f, PaneMotion.glide.spec())
                        remove()
                        // Still here a frame later: the caller kept it, so it comes back.
                        withFrameNanos {}
                        leaving = false
                        reveal.animateTo(1f, PaneMotion.glide.spec())
                    }
                },
        ) {
            if (shade > 0f) drawCircle(colors.hairline, alpha = shade)
            val arm = size.width * CrossArm
            val c = center
            val stroke = PaneSize.stroke.toPx()
            drawLine(ink, Offset(c.x - arm, c.y - arm), Offset(c.x + arm, c.y + arm), stroke, StrokeCap.Round)
            drawLine(ink, Offset(c.x - arm, c.y + arm), Offset(c.x + arm, c.y - arm), stroke, StrokeCap.Round)
        }
    }
}

/**
 * Lays chips out in rows that wrap, [PaneSpace.s] apart. A chip that arrives after the first
 * frame grows in where it lands; the chips there from the start simply appear.
 */
@Composable
public fun PaneChipFlow(modifier: Modifier = Modifier, content: @Composable FlowRowScope.() -> Unit) {
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { settled = true }
    CompositionLocalProvider(LocalChipsSettled provides settled) {
        FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(PaneSpace.s), content = content)
    }
}

/** Whether a [PaneChipFlow] has drawn its first frame, so chips composed now are newcomers. */
private val LocalChipsSettled = compositionLocalOf { false }

/** How much of a chip shows, from 0 to 1. A chip that arrives late starts at 0 and grows in. */
@Composable
private fun rememberReveal(): Animatable<Float, *> {
    val late = LocalChipsSettled.current
    val reveal = remember { Animatable(if (late) 0f else 1f) }
    LaunchedEffect(Unit) { if (reveal.value < 1f) reveal.animateTo(1f, PaneMotion.glide.spec()) }
    return reveal
}

/**
 * The capsule all chips share: [PaneSize.small] tall inside a full touch target, `well` under
 * any [fill], shrinking and relaxing its corners under the finger like a button.
 */
@Composable
private fun ChipFrame(
    modifier: Modifier,
    surface: Modifier,
    interactions: MutableInteractionSource,
    enabled: Boolean,
    startPadding: Dp,
    endPadding: Dp,
    reveal: Animatable<Float, *> = rememberReveal(),
    fill: @Composable BoxScope.(radius: Dp) -> Unit = {},
    content: @Composable RowScope.() -> Unit,
) {
    val colors = PaneTheme.colors
    val pressed by interactions.collectPressAsState()
    val focused by interactions.collectIsFocusedAsState()
    val held = enabled && pressed
    val scale by animateFloatAsState(if (held) PressScale else 1f, PaneMotion.snap.spec())
    // A small capsule, or taller when very large text needs it.
    val tall = textHeight(PaneSize.small, PaneTheme.type.label, room = PaneSpace.xs)
    val radius by animateDpAsState(
        if (held) PaneRadius.pressed(tall) else PaneRadius.capsule(tall),
        PaneMotion.snap.spec(),
    )
    Box(
        modifier
            .layout { measurable, constraints ->
                // Leaving or arriving, the chip's room in the row follows how much of it shows.
                val placeable = measurable.measure(constraints)
                val t = reveal.value.coerceIn(0f, 1f)
                val width = (placeable.width * t).roundToInt()
                layout(width, placeable.height) {
                    placeable.placeWithLayer((width - placeable.width) / 2, 0) {
                        alpha = t
                        scaleX = RevealScale + (1f - RevealScale) * t
                        scaleY = scaleX
                    }
                }
            }
            .then(surface)
            .touchTarget()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .focusRing(focused, colors.accentInk, radius),
    ) {
        Box(Modifier.matchParentSize().paneSurface(colors.well, colors, radius, PaneGlassTier.Matte))
        fill(radius)
        Row(
            Modifier.height(tall).padding(start = startPadding, end = endPadding),

            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/** How small a chip is as it starts to grow in, or ends shrinking away. */
private const val RevealScale: Float = 0.6f

/** Half the cross of a remove button, as a share of the button. */
private const val CrossArm: Float = 0.18f
