package io.github.frantica.paneui.tokens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

/** The 4-point spacing scale. Spacing that is not on this scale is a bug. */
public object PaneSpace {
    public val xs: Dp = 4.dp
    public val s: Dp = 8.dp
    public val m: Dp = 12.dp
    public val l: Dp = 16.dp
    public val xl: Dp = 24.dp
    public val xxl: Dp = 32.dp
    public val xxxl: Dp = 48.dp
}

/** Heights shared by controls. */
public object PaneSize {
    /** The smallest touch target, and the height of a one-line control. */
    public val control: Dp = 48.dp

    /** Bars that float above content. */
    public val bar: Dp = 60.dp
}

/**
 * Corner radii by role, drawn with [PaneShape]. Nested shapes use [concentric] instead of picking
 * another role.
 */
public object PaneRadius {
    /** Half of [PaneSize.control], so one-line controls are capsules. */
    public val control: Dp = 24.dp
    public val container: Dp = 32.dp
    public val sheet: Dp = 40.dp

    /** The radius that keeps an inner corner parallel to [outer] when inset by [inset]. */
    public fun concentric(outer: Dp, inset: Dp): Dp = (outer - inset).coerceAtLeast(0.dp)
}

/** The shadow under a small raised part, such as the thumb of a selector. */
public object PaneLift {
    public val blur: Dp = 10.dp
    public val drop: Dp = 2.dp
    public val color: Color = Color.Black.copy(alpha = 0.22f)
}
