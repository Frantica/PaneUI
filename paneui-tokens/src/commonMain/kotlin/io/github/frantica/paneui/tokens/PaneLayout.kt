package io.github.frantica.paneui.tokens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

/** The 4-point spacing scale. Spacing that is not on this scale is a bug. */
public object PaneSpace {
    /** Only between an icon and the label stacked under it, as in a tab bar. */
    public val xxs: Dp = 2.dp
    /** 4 dp. */
    public val xs: Dp = 4.dp

    /** 8 dp. */
    public val s: Dp = 8.dp

    /** 12 dp. */
    public val m: Dp = 12.dp

    /** 16 dp. */
    public val l: Dp = 16.dp

    /** 24 dp. */
    public val xl: Dp = 24.dp

    /** 32 dp. */
    public val xxl: Dp = 32.dp

    /** 48 dp: one touch target. */
    public val xxxl: Dp = 48.dp
}

/**
 * Spacing by the job it does. Each role is one step of [PaneSpace], and each role out is at least
 * half again as wide as the one inside it, so things that belong together always sit closer than
 * things that don't: a title hugs its own line, items in a group sit nearer each other than the
 * next group does.
 */
public object PaneGap {
    /** A title and the line under it. */
    public val text: Dp = PaneSpace.xs
    /** Controls side by side, and an icon beside a label inside a control. */
    public val inline: Dp = PaneSpace.s
    /** Items stacked in a group, and an icon beside the text of a row. */
    public val item: Dp = PaneSpace.m
    /** A container's edge and the text inside it, so text in lists, menus and fields lines up. */
    public val inset: Dp = PaneSpace.l
    /** The screen's edge and the content on it. */
    public val page: Dp = PaneSpace.xl
    /** One group of content and the next, measured to the next group's title. */
    public val section: Dp = PaneSpace.xxl
}

/** Heights shared by controls. */
public object PaneSize {
    /** The smallest area a finger has to hit. Smaller controls keep empty space around them. */
    public val touch: Dp = 48.dp

    /** Compact controls inside rows and toolbars. */
    public val small: Dp = 32.dp

    /** The usual height of a one-line control. */
    public val control: Dp = 40.dp

    /** The main action on a screen. */
    public val large: Dp = 44.dp

    /** Bars that float above content. */
    public val bar: Dp = 56.dp

    /** A top bar or search bar: one touch target tall, so its control-sized buttons sit [PaneSpace.xs] in all round. */
    public val topBar: Dp = 48.dp

    /** An icon inside a control or a row. */
    public val icon: Dp = 18.dp

    /** The knob of a switch or slider at rest. A switch track is this plus [PaneSpace.xs] on each side. */
    public val thumb: Dp = 24.dp

    /** A checkbox or radio button mark. Its row stays a full touch target tall. */
    public val check: Dp = 24.dp

    /** The line of a check or dash inside a [check]. */
    public val checkStroke: Dp = 2.5.dp

    /** One action revealed beside a swiped row, before the row is pulled further. */
    public val swipeAction: Dp = 72.dp

    /** The current page's dot in a page indicator, stretched into a capsule; the others are [dot]. */
    public val pageDot: Dp = 20.dp

    /** The width of a switch track. */
    public val switchWidth: Dp = 52.dp

    /** The groove a slider thumb runs along. */
    public val track: Dp = 6.dp

    /** The outline of a field being typed in. */
    public val stroke: Dp = 2.dp

    /** The ring round whatever has keyboard focus, as wide as a field's [stroke]. */
    public val focusRing: Dp = 2.dp
    /** The space between a control and its focus ring, so the ring shows on any fill. */
    public val focusGap: Dp = 3.dp
    /** The outline of a field that can't be used. */
    public val hairline: Dp = 1.dp

    /** The handle at the top of a sheet; it is [PaneSpace.xs] tall. */
    public val grabber: Dp = 36.dp
    /** A spinning ring that says something is on its way. */
    public val spinner: Dp = 24.dp

    /** A badge with a count in it; one with nothing to count is a [dot]. */
    public val badge: Dp = 18.dp

    /** A badge that only says something is new, with no count. */
    public val dot: Dp = 8.dp
    /** A colour to pick, such as an accent. With its ring it still sits inside a [touch] target. */
    public val swatch: Dp = 32.dp

    /** How far a page is pulled down before letting go refreshes it. */
    public val pull: Dp = 72.dp

    /** The picture at the top of an empty state. */
    public val emptyArt: Dp = 64.dp
    /** The narrowest a menu gets, so short items still read as a list. */
    public val menu: Dp = 240.dp
    /** The widest an alert or popover gets. */
    public val alert: Dp = 300.dp
}

/**
 * Corner radii by role, drawn with [PaneShape]. Nested shapes use [concentric] instead of picking
 * another role.
 */
public object PaneRadius {
    /** A card, a group of rows or a floating panel such as a menu. */
    public val container: Dp = 32.dp

    /** The top corners of a sheet that rises from the bottom of the screen. */
    public val sheet: Dp = 40.dp

    /** A checkbox: a small square softened like a pane, a third of [PaneSize.check]. */
    public val mark: Dp = 8.dp

    /** A grouped list: rows on one surface. */
    public val group: Dp = 24.dp

    /** One-line controls are capsules, so their radius follows their [height]. */
    public fun capsule(height: Dp): Dp = height / 2

    /** A pressed capsule relaxes into a pane with this radius. */
    public fun pressed(height: Dp): Dp = height / 3.5f

    /** The radius that keeps an inner corner parallel to [outer] when inset by [inset]. */
    public fun concentric(outer: Dp, inset: Dp): Dp = (outer - inset).coerceAtLeast(0.dp)
}

/**
 * How content fades into the page where it scrolls under a floating bar, so the bar reads as a
 * layer above it rather than a shape lost in the words behind.
 */
@PaneInternalApi
public object PaneScrollEdge {
    /** How much of the page colour covers content at the very edge of the screen. */
    public const val strength: Float = 0.9f
    /** How far the fade reaches past the bar it sits behind. */
    public val reach: Dp = 24.dp
}

/**
 * The glint that crosses waiting placeholders, as light crosses a sheet of glass you tilt. It is
 * measured on the screen, not on each shape, so a group of placeholders lights up as one pane.
 */
@PaneInternalApi
public object PaneGlint {
    /** How wide the band of light is. */
    public val band: Dp = 96.dp
    /** How far the band leans: it moves this much down for every step across. */
    public const val slope: Float = 0.35f
    /** How soft the edge of the frost is as it clears from the middle of a placeholder. */
    public val clearEdge: Dp = 24.dp
}

/** The shadow under a small raised part, such as the thumb of a selector. */
@PaneInternalApi
public object PaneLift {
    /** How soft the shadow is. */
    public val blur: Dp = 10.dp

    /** How far it falls. */
    public val drop: Dp = 2.dp

    /** Its colour. */
    public val color: Color = Color.Black.copy(alpha = 0.22f)
}
