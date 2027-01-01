package io.github.frantica.paneui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import io.github.frantica.paneui.glass.PaneBackdrop
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneActiveGlass
import io.github.frantica.paneui.glass.paneCapsuleShadow
import io.github.frantica.paneui.glass.paneGlass
import io.github.frantica.paneui.glass.paneLens
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneShape
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import kotlinx.coroutines.delay
import kotlin.math.max

/**
 * A slim floating glass bar of icons down the side of a wide screen, switching between the main
 * [items] of an app: the [PaneTabBar] of tablets, foldables and desktops. Three to seven fit best.
 *
 * Only icons show, so every item needs one. Its label is what screen readers hear, and it shows
 * beside the icon while a pointer rests on it, the keyboard focuses it, or it is held. A badge or
 * dot on an item sits on its icon.
 *
 * [header] sits above the items, such as a button that starts something new, and [footer] below
 * them, such as settings or the account. A [PaneIconButton] fits either, and its tooltip shows beside
 * it too. The rail is as tall as what it holds; pass `Modifier.fillMaxHeight()` to run it down the
 * screen, and the footer moves to the bottom.
 */
@Composable
public fun PaneNavRail(
    backdrop: PaneBackdrop,
    items: List<PaneOption>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    require(selected in items.indices) { "selected is $selected but there are ${items.size} items" }
    require(items.all { it.icon != null }) { "every PaneNavRail item needs an icon, since only icons show" }
    val colors = PaneTheme.colors
    // Each item is a square cell as wide as the rail. The thumb sits a hair inside it, so it is
    // round and concentric with the rail's ends.
    val cell = PaneSize.bar
    val radius = PaneRadius.capsule(cell)
    val inner = PaneRadius.concentric(radius, PaneSpace.xs)
    val track = remember { Track(selected) }
    LaunchedEffect(selected) { track.moveTo(selected.toFloat()) }

    val interactions = remember(items.size) { List(items.size) { MutableInteractionSource() } }
    val held by interactions[selected].collectPressAsState()
    val press by animateFloatAsState(if (held) 1f else 0f, PaneMotion.snap.spec())
    val rise = thumbRise(tier)

    val cells = @Composable {
        Column(Modifier.selectableGroup()) {
            items.forEachIndexed { index, item ->
                RailCell(item, index == selected, interactions[index], inner, cell) { onSelect(index) }
            }
        }
    }
    val thumb = @Composable {
        RailThumb(track, cell) {
            Box(
                Modifier
                    .graphicsLayer {
                        val scale = 1f + rise * max(track.stretch, press)
                        scaleX = scale
                        scaleY = scale
                    }
                    .paneCapsuleShadow()
                    .paneActiveGlass(backdrop, colors, inner, tier)
                    .paneLens(inner, tier, track.crossing)
                    .clearAndSetSemantics {},
            ) {
                // The icons again in the thumb's own colour, held still while the thumb slides over
                // them, so an icon changes colour exactly where the thumb's edge crosses it.
                RailThumbIcons(items, colors.onAccent, track, cell)
            }
        }
    }

    CompositionLocalProvider(LocalTooltipBeside provides true) {
        Layout(
            contents = listOf(
                { Box(Modifier.paneGlass(backdrop, colors, radius, tier)) },
                { if (header != null) RailEnd(cell, header) },
                cells,
                thumb,
                { if (footer != null) RailEnd(cell, footer) },
            ),
            // Its own layer, so a moving thumb does not redraw the page around it.
            modifier = modifier.width(cell).graphicsLayer(),
        ) { (glassSlot, headerSlot, cellSlot, thumbSlot, footerSlot), constraints ->
            val width = cell.roundToPx()
            val loose = Constraints(maxWidth = width)
            val head = headerSlot.firstOrNull()?.measure(loose)
            val body = cellSlot.first().measure(loose)
            val foot = footerSlot.firstOrNull()?.measure(loose)
            val spots = railLayout(
                header = head?.height,
                cells = body.height,
                footer = foot?.height,
                edge = PaneSpace.xs.roundToPx(),
                gap = PaneSpace.s.roundToPx(),
                least = constraints.minHeight,
            )
            val height = spots.height.coerceAtMost(max(constraints.minHeight, constraints.maxHeight))
            val edges = List(items.size + 1) { it * cell.roundToPx() }
            if (track.edges != edges) track.edges = edges
            val glass = glassSlot.first().measure(Constraints.fixed(width, height))
            val path = thumbSlot.first().measure(Constraints.fixed(width, body.height))
            layout(width, height) {
                glass.place(0, 0)
                head?.place(0, spots.header)
                body.place(0, spots.cells)
                path.place(0, spots.cells)
                foot?.place(0, spots.footer)
            }
        }
    }
}

/** Where a rail's parts start, from the top, and how tall the rail is. */
internal class RailSpots(val header: Int, val cells: Int, val footer: Int, val height: Int)

/**
 * Lays out a rail: the [header] and [footer] (heights, or null when absent) sit [edge] in from its
 * ends and [gap] from the [cells]. A rail stretched past its natural height to [least] keeps the
 * footer at the bottom.
 */
internal fun railLayout(header: Int?, cells: Int, footer: Int?, edge: Int, gap: Int, least: Int): RailSpots {
    val top = header?.let { edge + it + gap } ?: 0
    val natural = top + cells + (footer?.let { gap + it + edge } ?: 0)
    val height = max(natural, least)
    val bottom = footer?.let { height - edge - it } ?: height
    return RailSpots(header = edge, cells = top, footer = bottom, height = height)
}

/** One item: a square cell holding the icon, named beside it on hover, keyboard focus or a hold. */
@Composable
private fun RailCell(
    item: PaneOption,
    selected: Boolean,
    source: MutableInteractionSource,
    inner: Dp,
    size: Dp,
    onClick: () -> Unit,
) {
    val colors = PaneTheme.colors
    val focused by source.collectIsFocusedAsState()
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectPressAsState()
    // A pointer passing over does nothing; one that rests a moment names the item.
    var rested by remember { mutableStateOf(false) }
    LaunchedEffect(hovered) {
        if (hovered) delay(PaneMotion.tooltipDelayMillis)
        rested = hovered
    }
    val scale by animateFloatAsState(if (pressed && !selected) 0.94f else 1f, PaneMotion.snap.spec())
    val shade by animateColorAsState(
        if (hovered && !selected) colors.well else colors.well.copy(alpha = 0f),
        PaneMotion.snap.spec(),
    )
    TooltipBox(item.label, Modifier, also = rested || focused) {
        Box(
            Modifier
                .size(size)
                .selectable(selected, source, indication = null, role = Role.Tab, onClick = onClick)
                .semantics { contentDescription = item.label }
                .padding(PaneSpace.xs)
                .focusRing(focused, colors.accentInk, inner)
                .background(shade, PaneShape(inner))
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            contentAlignment = Alignment.Center,
        ) {
            OptionIcon(item, item.icon!!, colors.ink)
        }
    }
}

/** Moves the [thumb] down the [track], a hair inside each cell. */
@Composable
private fun RailThumb(track: Track, cell: Dp, thumb: @Composable () -> Unit) {
    Layout(thumb) { (slot), constraints ->
        val inset = PaneSpace.xs.roundToPx()
        val top = track.left + inset
        val height = (track.right - inset - top).coerceAtLeast(0)
        val pill = slot.measure(Constraints.fixed(cell.roundToPx() - 2 * inset, height))
        layout(constraints.maxWidth, constraints.maxHeight) { pill.place(inset, top) }
    }
}

/** The column of icons again, placed so each sits over its own cell inside the moving thumb. */
@Composable
private fun RailThumbIcons(items: List<PaneOption>, color: Color, track: Track, cell: Dp) {
    Layout(content = {
        items.forEach { item ->
            Box(contentAlignment = Alignment.Center) { OptionIcon(item, item.icon!!, color) }
        }
    }) { icons, constraints ->
        val side = cell.roundToPx()
        val inset = PaneSpace.xs.roundToPx()
        val placed = icons.map { it.measure(Constraints.fixed(side, side)) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            val top = track.left + inset
            placed.forEachIndexed { i, icon -> icon.place(-inset, track.edges[i] - top) }
        }
    }
}

/** A header or footer, centred across the rail. */
@Composable
private fun RailEnd(width: Dp, content: @Composable () -> Unit) {
    Box(Modifier.width(width), contentAlignment = Alignment.Center) { content() }
}
