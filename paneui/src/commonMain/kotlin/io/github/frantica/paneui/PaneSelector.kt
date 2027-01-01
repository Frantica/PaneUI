package io.github.frantica.paneui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Density
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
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

/**
 * One choice in a [PaneSegmented] or [PaneTabBar]. A [badge] count, or a [dot] for something new
 * without a count, sits on the [icon], such as unread messages on a tab.
 */
@Immutable
public class PaneOption(
    /** What it is called. Screen readers read it, so give one even when only the icon shows. */
    public val label: String,
    /** Shown above the label in a tab bar, and before it in a segmented control. */
    public val icon: ImageVector? = null,
    /** A count on the icon; 0 shows none. */
    public val badge: Int = 0,
    /** A dot on the icon, for something new with no count. */
    public val dot: Boolean = false,
) {
    // A plain class, not a data class, so a later release can add a field without breaking apps.
    override fun equals(other: Any?): Boolean =
        other is PaneOption && other.label == label && other.icon == icon && other.badge == badge && other.dot == dot

    override fun hashCode(): Int = ((label.hashCode() * 31 + (icon?.hashCode() ?: 0)) * 31 + badge) * 31 + dot.hashCode()

    override fun toString(): String = "PaneOption($label)"
}

/**
 * Picks one of a few short [options], such as list, grid or map. Two to five fit best.
 *
 * It is as wide as its labels. Pass `Modifier.fillMaxWidth()` to stretch it. When more options
 * than fit are given, their padding shrinks a little, then the row scrolls sideways, fading at
 * the edge that has more, and keeps the chosen option in view.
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
    // A control tall, or taller when very large text needs it.
    val height = textHeight(PaneSize.control, PaneTheme.type.label, room = PaneSpace.xs)
    val radius = PaneRadius.capsule(height)
    Selector(
        options = options,
        selected = selected,
        onSelect = onSelect,
        modifier = modifier,
        height = height,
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
        scrolls = true,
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
    // Its labels and badges grow with the phone's text size only up to TabBarTextScale, so the bar
    // stays one row; a name too long for its tab ends in an ellipsis, and screen readers hear it whole.
    val density = LocalDensity.current
    val capped = remember(density) { Density(density.density, minOf(density.fontScale, TabBarTextScale)) }
    CompositionLocalProvider(LocalDensity provides capped) {
        val colors = PaneTheme.colors
        val height = textHeight(PaneSize.bar, PaneTheme.type.smallLabel, plus = PaneSize.icon + PaneSpace.xxs)
        val radius = PaneRadius.capsule(height)
        Selector(
            options = tabs,
            selected = selected,
            onSelect = onSelect,
            modifier = modifier,
            height = height,
        surface = Modifier.paneGlass(backdrop, colors, radius, tier),
        fill = { inner -> paneActiveGlass(backdrop, colors, inner, tier) },
        tier = tier,
        enabled = true,
        role = Role.Tab,
        cellPadding = PaneSpace.xl,
        equal = true,
        stacked = true,
            scrolls = false,
        )
    }
}

/** The most a tab bar's labels grow with the phone's text size. */
private const val TabBarTextScale = 1.2f

/** Where the cells are along a row or column, and how far the thumb has travelled between them. */
@Stable
internal class Track(selected: Int) {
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
    scrolls: Boolean,
) {
    require(selected in options.indices) { "selected is $selected but there are ${options.size} options" }
    val colors = PaneTheme.colors
    val inner = PaneRadius.concentric(PaneRadius.capsule(height), PaneSpace.xs)
    val slack = (PaneSize.touch - height).coerceAtLeast(0.dp) / 2
    val track = remember { Track(selected) }
    LaunchedEffect(selected) { track.moveTo(selected.toFloat()) }

    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val fadePx = with(LocalDensity.current) { PaneSpace.xl.toPx() }
    val scroll = remember { StripScroll() }
    val scrollable = rememberScrollableState { delta ->
        val old = scroll.offset
        scroll.offset = (old - delta).coerceIn(0f, scroll.overflow.toFloat())
        old - scroll.offset
    }
    val bringIntoView: suspend (Int) -> Unit = { index ->
        val edges = track.edges
        if (scroll.overflow > 0 && scroll.placed && index + 1 <= edges.lastIndex) {
            val target = revealOffset(scroll.offset, edges[index], edges[index + 1], scroll.viewport, fadePx, scroll.overflow)
            scrollable.animateScrollBy(scroll.offset - target, PaneMotion.glide.spec())
        }
    }
    LaunchedEffect(selected) { bringIntoView(selected) }

    val interactions = remember(options.size) { List(options.size) { MutableInteractionSource() } }
    val held by interactions[selected].collectPressAsState()
    val press by animateFloatAsState(if (held) 1f else 0f, PaneMotion.snap.spec())
    val rise = thumbRise(tier)

    val cells = @Composable {
        options.forEachIndexed { index, option ->
            val source = interactions[index]
            val focused by source.collectIsFocusedAsState()
            // A cell reached with the keyboard scrolls into view.
            LaunchedEffect(focused) { if (focused) bringIntoView(index) }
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

    // The cells and thumb slide together inside the still track when they need more room than it has.
    val strip = @Composable {
        Layout(
            contents = listOf(cells, { ThumbPath(track, thumb) }),
            modifier = Modifier
                .scrollable(scrollable, Orientation.Horizontal, enabled = scrolls, reverseDirection = rtl)
                .graphicsLayer {
                    val over = scroll.overflow > 0
                    clip = over
                    compositingStrategy = if (over) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                }
                .drawWithContent {
                    drawContent()
                    val over = scroll.overflow
                    if (over > 0) {
                        // Each edge fades as far as there is more to see past it.
                        val behind = (scroll.offset / fadePx).coerceIn(0f, 1f)
                        val ahead = ((over - scroll.offset) / fadePx).coerceIn(0f, 1f)
                        val (left, right) = if (rtl) ahead to behind else behind to ahead
                        val f = (fadePx / size.width).coerceAtMost(0.5f)
                        drawRect(
                            Brush.horizontalGradient(
                                0f to Color.Black.copy(alpha = 1f - left),
                                f to Color.Black,
                                1f - f to Color.Black,
                                1f to Color.Black.copy(alpha = 1f - right),
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                },
        ) { (cellSlots, thumbSlot), constraints ->
            val fullHeight = constraints.maxHeight
            val top = slack.roundToPx()
            val visible = fullHeight - 2 * top
            val widths = cellWidths(
                natural = cellSlots.map { max(it.maxIntrinsicWidth(fullHeight), PaneSize.touch.roundToPx()) },
                least = constraints.minWidth,
                most = constraints.maxWidth,
                equal = equal,
                give = if (scrolls) ((cellPadding - PaneSpace.s) * 2).roundToPx() else null,
            )
            val edges = widths.runningFold(0, Int::plus)
            if (track.edges != edges) track.edges = edges
            val content = edges.last()
            val viewport = content.coerceIn(constraints.minWidth, max(constraints.minWidth, constraints.maxWidth))
            val over = content - viewport
            if (scroll.overflow != over) scroll.overflow = over
            scroll.viewport = viewport
            if (!scroll.placed) {
                // The chosen option starts in view, without a scroll on the first frame.
                scroll.offset = revealOffset(0f, edges[selected], edges[selected + 1], viewport, fadePx, over)
                scroll.placed = true
            }
            val placed = cellSlots.mapIndexed { i, cell -> cell.measure(Constraints.fixed(widths[i], fullHeight)) }
            val path = thumbSlot.first().measure(Constraints.fixed(content, visible))
            layout(viewport, fullHeight) {
                val x = scroll.offset.coerceIn(0f, over.toFloat()).roundToInt()
                placed.forEachIndexed { i, cell -> cell.placeRelative(edges[i] - x, 0) }
                path.placeRelative(-x, top)
            }
        }
    }

    Layout(
        contents = listOf({ Box(surface) }, strip),
        // Its own layer, so a moving thumb does not redraw the page around it.
        modifier = modifier.height(height + slack * 2).graphicsLayer().selectableGroup(),
    ) { (surfaceSlot, stripSlot), constraints ->
        val top = slack.roundToPx()
        val row = stripSlot.first().measure(constraints)
        val base = surfaceSlot.first().measure(Constraints.fixed(row.width, constraints.maxHeight - 2 * top))
        layout(row.width, constraints.maxHeight) {
            base.placeRelative(0, top)
            row.placeRelative(0, 0)
        }
    }
}

/** How much a moving or held thumb grows: thicker glass lifts further off the track. */
internal fun thumbRise(tier: PaneGlassTier): Float = when (tier) {
    PaneGlassTier.Lens -> 0.14f
    PaneGlassTier.Frost -> 0.08f
    PaneGlassTier.Veil -> 0.05f
    PaneGlassTier.Matte -> 0.03f
}

/** How far a crowded row is scrolled, and how much wider its cells are than the track. */
@Stable
private class StripScroll {
    var offset by mutableFloatStateOf(0f)
    var overflow by mutableIntStateOf(0)
    var viewport = 0
    var placed = false
}

/**
 * The scroll that shows the cell from [left] to [right] inside a [viewport] at [offset], with
 * [margin] to spare so it is clear of the fading edge, and no further than [overflow] allows.
 */
internal fun revealOffset(offset: Float, left: Int, right: Int, viewport: Int, margin: Float, overflow: Int): Float {
    val target = when {
        left - margin < offset -> left - margin
        right + margin > offset + viewport -> right + margin - viewport
        else -> offset
    }
    return target.coerceIn(0f, overflow.toFloat())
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
        Column(modifier, Arrangement.spacedBy(PaneSpace.xxs, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            OptionIcon(option, icon, color)
            label()
        }
    } else {
        Row(modifier, Arrangement.spacedBy(PaneSpace.s, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            icon?.let { OptionIcon(option, it, color) }
            label()
        }
    }
}

/**
 * The option's icon, with its badge centred on the icon's top end corner when it has one, so the
 * icon still shows. The badge takes no room, so a badge never moves the label.
 */
@Composable
internal fun OptionIcon(option: PaneOption, icon: ImageVector, color: Color) {
    Box {
        ControlIcon(icon, color)
        if (option.badge > 0 || option.dot) {
            PaneBadge(
                count = option.badge.takeIf { it > 0 },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .layout { measurable, constraints ->
                        val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                        // Centred a hair outside the corner, so most of the icon still shows.
                        val out = PaneSpace.xxs.roundToPx()
                        layout(0, 0) { p.placeRelative(-p.width / 2 + out, -p.height / 2 - out) }
                    },
            )
        }
    }
}

/**
 * How wide each cell is, for a row between [least] and [most] wide. Cells keep their [natural]
 * width unless [equal] is set, and share spare room so that they are equal when every label fits.
 * Crowded, equal or not, every cell gives up the same padding, so each label keeps the same room
 * on its sides: four tabs with one long label don't squeeze that one against the thumb.
 * With [give], a crowded cell loses no more than that, and the row grows wider than [most] to scroll.
 */
internal fun cellWidths(natural: List<Int>, least: Int, most: Int, equal: Boolean, give: Int? = null): List<Int> {
    val total = natural.sum()
    val even = natural.max() * natural.size
    val room = (if (equal) even else total).coerceIn(least, max(least, most))
    return when {
        room in total until even -> natural.zip(share(room - total, natural.size), Int::plus)
        // Crowded: every cell gives up the same amount of padding, so a long label keeps the same
        // room on its sides as a short one instead of touching the thumb.
        room < total -> {
            val cuts = share(total - room, natural.size)
            val cut = natural.zip(cuts, Int::minus)
            when {
                // A row that may scroll gives up at most [give] a cell, then runs past the track.
                give != null && cuts.any { it > give } -> natural.map { it - give }
                cut.all { it > 0 } -> cut
                else -> share(room, natural.size)
            }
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
