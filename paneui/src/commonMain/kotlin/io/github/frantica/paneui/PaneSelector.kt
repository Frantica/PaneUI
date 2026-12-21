package io.github.frantica.paneui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.glass.PaneBackdrop
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.rememberPaneGlassTier
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneLift
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneShape
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Picks one of a few short [options], such as "Day", "Week" and "Month". Use two to five. */
@Composable
public fun PaneSegmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val radius = PaneRadius.control
    Box(modifier.height(PaneSize.control).background(PaneTheme.colors.well, PaneShape(radius))) {
        Selector(options, selected, onSelect, enabled, Role.RadioButton, radius, cellPadding = PaneSpace.s)
    }
}

/** A floating glass bar that switches between the main [tabs] of an app. */
@Composable
public fun PaneTabBar(
    backdrop: PaneBackdrop,
    tabs: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tier: PaneGlassTier = rememberPaneGlassTier(),
) {
    val radius = PaneSize.bar / 2
    PaneGlass(backdrop, modifier.height(PaneSize.bar).width(IntrinsicSize.Max), radius, tier) {
        Selector(tabs, selected, onSelect, enabled = true, Role.Tab, radius, cellPadding = PaneSpace.xl)
    }
}

/** A row of equal cells with a raised thumb that slides to the selected one. */
@Composable
private fun Selector(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    enabled: Boolean,
    role: Role,
    radius: Dp,
    cellPadding: Dp,
) {
    require(selected in labels.indices) { "selected is $selected but there are ${labels.size} labels" }
    val inset = PaneSpace.xs
    val shape = PaneShape(PaneRadius.concentric(radius, inset))
    // The edge in front arrives first and the one behind catches up, so the thumb stretches as it
    // travels. Neither spring visibly overshoots.
    val start = remember { Animatable(selected.toFloat()) }
    val end = remember { Animatable(selected.toFloat()) }
    LaunchedEffect(selected) {
        val target = selected.toFloat()
        val forward = target > start.value
        launch { start.animateTo(target, (if (forward) PaneMotion.glide else PaneMotion.snap).spec()) }
        launch { end.animateTo(target, (if (forward) PaneMotion.snap else PaneMotion.glide).spec()) }
    }
    val interactions = remember(labels.size) { List(labels.size) { MutableInteractionSource() } }
    val held by interactions[selected].collectIsPressedAsState()
    val lift by animateFloatAsState(if (held) 1.05f else 1f, PaneMotion.snap.spec())

    Box {
        if (enabled) {
            Box(
                Modifier
                    .matchParentSize()
                    .layout { measurable, constraints ->
                        // The labels decide the width, so the thumb adds nothing when asked for its own.
                        if (!constraints.hasBoundedWidth || !constraints.hasBoundedHeight) return@layout layout(0, 0) {}
                        val pad = inset.roundToPx()
                        val cell = constraints.maxWidth.toFloat() / labels.size
                        val from = (min(start.value, end.value) * cell).roundToInt() + pad
                        val to = ((max(start.value, end.value) + 1) * cell).roundToInt() - pad
                        val thumb = measurable.measure(
                            Constraints.fixed((to - from).coerceAtLeast(0), (constraints.maxHeight - 2 * pad).coerceAtLeast(0)),
                        )
                        layout(constraints.maxWidth, constraints.maxHeight) { thumb.placeRelative(from, pad) }
                    }
                    .graphicsLayer {
                        scaleX = lift
                        scaleY = lift
                    }
                    .dropShadow(shape, Shadow(radius = PaneLift.blur, color = PaneLift.color, offset = DpOffset(0.dp, PaneLift.drop)))
                    .background(PaneTheme.colors.raised, shape),
            )
        }
        Row(Modifier.selectableGroup()) {
            labels.forEachIndexed { index, label ->
                Cell(
                    label = label,
                    selected = index == selected,
                    // How much of this cell the thumb covers, so the colour changes as it passes.
                    cover = { (1 - abs((start.value + end.value) / 2 - index)).coerceIn(0f, 1f) },
                    enabled = enabled,
                    role = role,
                    shape = shape,
                    inset = inset,
                    padding = cellPadding,
                    interactions = interactions[index],
                    onClick = { onSelect(index) },
                )
            }
        }
    }
}

@Composable
private fun RowScope.Cell(
    label: String,
    selected: Boolean,
    cover: () -> Float,
    enabled: Boolean,
    role: Role,
    shape: PaneShape,
    inset: Dp,
    padding: Dp,
    interactions: MutableInteractionSource,
    onClick: () -> Unit,
) {
    val colors = PaneTheme.colors
    val focused by interactions.collectIsFocusedAsState()
    val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && !selected) 0.94f else 1f, PaneMotion.snap.spec())
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .selectable(selected, interactions, indication = null, enabled = enabled, role = role, onClick = onClick)
            .padding(inset)
            .then(if (focused) Modifier.border(2.dp, colors.accentInk, shape) else Modifier)
            .padding(horizontal = padding - inset)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = label,
            style = PaneTheme.type.label,
            color = { if (enabled) lerp(colors.ink, colors.accentInk, cover()) else colors.inkMuted },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
