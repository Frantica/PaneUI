package io.github.frantica.paneui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.glass.PaneBackdrop
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneActiveGlass
import io.github.frantica.paneui.glass.paneGlass
import io.github.frantica.paneui.glass.paneLens
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.glass.paneCapsuleShadow
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** One choice in a [PaneSegmented] or [PaneTabBar]. */
@Immutable
public data class PaneOption(val label: String, val icon: ImageVector? = null)

/**
 * Picks one of a few short [options], such as list, grid or map. Use two to five.
 *
 * It is as wide as its labels. Pass `Modifier.fillMaxWidth()` to stretch it.
 */
@Composable
public fun PaneSegmented(
    options: List<PaneOption>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    val colors = PaneTheme.colors
    val radius = PaneRadius.capsule(PaneSize.control)
    Selector(
        options = options,
        selected = selected,
        onSelect = onSelect,
        modifier = modifier,
        height = PaneSize.control,
        surface = Modifier.paneSurface(colors.well, colors, radius, PaneGlassTier.Matte),
        fill = { inner ->
            if (enabled) paneActiveGlass(backdrop = null, colors, inner, tier)
            else paneSurface(colors.raised, colors, inner, PaneGlassTier.Matte)
        },
        tier = tier,
        enabled = enabled,
        role = Role.RadioButton,
        cellPadding = PaneSpace.l,
        equal = false,
        stacked = false,
    )
}

/** A floating glass bar that switches between the main [tabs] of an app. Icons sit above labels. */
@Composable
public fun PaneTabBar(
    backdrop: PaneBackdrop,
    tabs: List<PaneOption>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    val colors = PaneTheme.colors
    val radius = PaneRadius.capsule(PaneSize.bar)
    Selector(
        options = tabs,
        selected = selected,
        onSelect = onSelect,
        modifier = modifier,
        height = PaneSize.bar,
        surface = Modifier.paneGlass(backdrop, colors, radius, tier),
        fill = { inner -> paneActiveGlass(backdrop, colors, inner, tier) },
        tier = tier,
        enabled = true,
        role = Role.Tab,
        cellPadding = PaneSpace.xl,
        equal = true,
        stacked = true,
    )
}

/** Where the cells are, and how far the thumb has travelled between them. */
@Stable
private class Track(selected: Int) {
    /** The left edge of every cell, then the right edge of the last one. */
    var edges by mutableStateOf(listOf(0))

    // The edge in front arrives first and the one behind catches up, so the thumb stretches as it
    // travels. Neither spring visibly overshoots.
    private val start = Animatable(selected.toFloat())
    private val end = Animatable(selected.toFloat())

    val left: Int get() = edgeAt(min(start.value, end.value))
    val right: Int get() = edgeAt(max(start.value, end.value) + 1)

    /** 0 at rest and 1 when well stretched. */
    val stretch: Float get() = (abs(start.value - end.value) * 2.5f).coerceAtMost(1f)

    /** True while labels slide under the edge of the thumb. At rest they are clear of it. */
    val crossing: () -> Boolean = { start.value != end.value }

    private fun edgeAt(index: Float): Int {
        val from = index.toInt().coerceIn(0, edges.lastIndex)
        val to = (from + 1).coerceAtMost(edges.lastIndex)
        return (edges[from] + (edges[to] - edges[from]) * (index - from)).roundToInt()
    }

    suspend fun moveTo(target: Float) = coroutineScope {
        val forward = target > start.value
        launch { start.animateTo(target, (if (forward) PaneMotion.glide else PaneMotion.snap).spec()) }
        launch { end.animateTo(target, (if (forward) PaneMotion.snap else PaneMotion.glide).spec()) }
    }
}

/**
 * A row of cells with a thumb that slides to the selected one.
 *
 * The labels are drawn twice: once on the track, and once in the thumb's own colour, showing only
 * inside the thumb. A label changes colour exactly where the edge of the thumb crosses it.
 *
 * The [surface] is [height] tall. A short one sits in the middle of cells that fill a touch target.
 */
@Composable
private fun Selector(
    options: List<PaneOption>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
    height: Dp,
    surface: Modifier,
    fill: Modifier.(radius: Dp) -> Modifier,
    tier: PaneGlassTier,
    enabled: Boolean,
    role: Role,
    cellPadding: Dp,
    equal: Boolean,
    stacked: Boolean,
) {
    require(selected in options.indices) { "selected is $selected but there are ${options.size} options" }
    val colors = PaneTheme.colors
    val inner = PaneRadius.concentric(PaneRadius.capsule(height), PaneSpace.xs)
    val slack = (PaneSize.touch - height).coerceAtLeast(0.dp) / 2
    val track = remember { Track(selected) }
    LaunchedEffect(selected) { track.moveTo(selected.toFloat()) }

    val interactions = remember(options.size) { List(options.size) { MutableInteractionSource() } }
    val held by interactions[selected].collectPressAsState()
    val press by animateFloatAsState(if (held) 1f else 0f, PaneMotion.snap.spec())
    // Thicker glass lifts further off the track while it moves.
    val rise = when (tier) {
        PaneGlassTier.Lens -> 0.14f
        PaneGlassTier.Frost -> 0.08f
        PaneGlassTier.Veil -> 0.05f
        PaneGlassTier.Matte -> 0.03f
    }

    val cells = @Composable {
        options.forEachIndexed { index, option ->
            val source = interactions[index]
            val focused by source.collectIsFocusedAsState()
            val pressed by source.collectPressAsState()
            val scale by animateFloatAsState(if (pressed && index != selected) 0.94f else 1f, PaneMotion.snap.spec())
            CellContent(
                option = option,
                color = if (enabled) colors.ink else colors.inkMuted,
                stacked = stacked,
                modifier = Modifier
                    .selectable(index == selected, source, indication = null, enabled = enabled, role = role) { onSelect(index) }
                    .padding(horizontal = PaneSpace.xs, vertical = PaneSpace.xs + slack)
                    .focusRing(focused, colors.accentInk, inner)
                    .yieldingPadding(cellPadding - PaneSpace.xs)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }
    }
    val thumb = @Composable {
        Box(
            Modifier
                .graphicsLayer {
                    val scale = 1f + rise * max(track.stretch, press)
                    scaleX = scale
                    scaleY = scale
                }
                .paneCapsuleShadow()
                .fill(inner)
                .paneLens(inner, tier, track.crossing)
                .clearAndSetSemantics {},
        ) {
            ThumbLabels(options, if (enabled) colors.onAccent else colors.inkMuted, stacked, cellPadding, track)
        }
    }

    Layout(
        contents = listOf({ Box(surface) }, cells, { ThumbPath(track, thumb) }),
        // Its own layer, so a moving thumb does not redraw the page around it.
        modifier = modifier.height(height + slack * 2).graphicsLayer().selectableGroup(),
    ) { (surfaceSlot, cellSlots, thumbSlot), constraints ->
        val fullHeight = constraints.maxHeight
        val top = slack.roundToPx()
        val visible = fullHeight - 2 * top
        val widths = cellWidths(
            natural = cellSlots.map { max(it.maxIntrinsicWidth(fullHeight), PaneSize.touch.roundToPx()) },
            least = constraints.minWidth,
            most = constraints.maxWidth,
            equal = equal,
        )
        val edges = widths.runningFold(0, Int::plus)
        if (track.edges != edges) track.edges = edges
        val placed = cellSlots.mapIndexed { i, cell -> cell.measure(Constraints.fixed(widths[i], fullHeight)) }
        val base = surfaceSlot.first().measure(Constraints.fixed(edges.last(), visible))
        val path = thumbSlot.first().measure(Constraints.fixed(edges.last(), visible))
        layout(edges.last(), fullHeight) {
            base.placeRelative(0, top)
            placed.forEachIndexed { i, cell -> cell.placeRelative(edges[i], 0) }
            path.placeRelative(0, top)
        }
    }
}

/** Moves the [thumb] along the [track]. Only this is measured while it slides, not the labels below. */
@Composable
private fun ThumbPath(track: Track, thumb: @Composable () -> Unit) {
    Layout(thumb) { (slot), constraints ->
        val inset = PaneSpace.xs.roundToPx()
        val left = track.left + inset
        val width = (track.right - inset - left).coerceAtLeast(0)
        val pill = slot.measure(Constraints.fixed(width, (constraints.maxHeight - 2 * inset).coerceAtLeast(0)))
        layout(constraints.maxWidth, constraints.maxHeight) { pill.placeRelative(left, inset) }
    }
}

/** The whole row of labels again, held still while the thumb slides over it. */
@Composable
private fun ThumbLabels(options: List<PaneOption>, color: Color, stacked: Boolean, cellPadding: Dp, track: Track) {
    Layout(content = {
        options.forEach { CellContent(it, color, stacked, Modifier.yieldingPadding(cellPadding)) }
    }) { labels, constraints ->
        val edges = track.edges
        val inset = PaneSpace.xs.roundToPx()
        val placed = labels.mapIndexed { i, label ->
            label.measure(Constraints.fixed(edges[i + 1] - edges[i], constraints.maxHeight + 2 * inset))
        }
        layout(constraints.maxWidth, constraints.maxHeight) {
            val left = track.left + inset
            placed.forEachIndexed { i, label -> label.placeRelative(edges[i] - left, -inset) }
        }
    }
}

@Composable
private fun CellContent(option: PaneOption, color: Color, stacked: Boolean, modifier: Modifier) {
    val type = PaneTheme.type
    val icon = option.icon
    val above = stacked && icon != null
    val label = @Composable {
        BasicText(
            text = option.label,
            style = (if (above) type.smallLabel else type.label).copy(color = color),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    if (above) {
        Column(modifier, Arrangement.spacedBy(2.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            ControlIcon(icon, color)
            label()
        }
    } else {
        Row(modifier, Arrangement.spacedBy(PaneSpace.s, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            icon?.let { ControlIcon(it, color) }
            label()
        }
    }
}

/**
 * How wide each cell is, for a row between [least] and [most] wide. Cells keep their [natural]
 * width unless [equal] is set, and share spare room so that they are equal when every label fits.
 */
internal fun cellWidths(natural: List<Int>, least: Int, most: Int, equal: Boolean): List<Int> {
    val total = natural.sum()
    val even = natural.max() * natural.size
    val room = (if (equal) even else total).coerceIn(least, max(least, most))
    return when {
        room in total until even -> natural.zip(share(room - total, natural.size), Int::plus)
        // Crowded: every cell gives up the same amount of padding, so a long label keeps the same
        // room on its sides as a short one instead of touching the thumb.
        room < total && !equal -> {
            val cut = natural.zip(share(total - room, natural.size), Int::minus)
            if (cut.all { it > 0 }) cut else share(room, natural.size)
        }
        else -> share(room, natural.size)
    }
}

private fun share(room: Int, count: Int): List<Int> = List(count) { room / count + if (it < room % count) 1 else 0 }

/**
 * Side padding that counts toward a cell's natural width but gives way first when the row is
 * crowded, so four or five tabs squeeze their padding before cutting a label short.
 */
private fun Modifier.yieldingPadding(padding: Dp): Modifier = layout { measurable, constraints ->
    val side = padding.roundToPx()
    val content = measurable.measure(constraints.copy(minWidth = 0))
    val width = (content.width + 2 * side).coerceIn(constraints.minWidth, constraints.maxWidth)
    layout(width, content.height) { content.place((width - content.width) / 2, 0) }
}
