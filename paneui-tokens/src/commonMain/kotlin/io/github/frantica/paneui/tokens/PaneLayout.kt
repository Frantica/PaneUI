package io.github.frantica.paneui.tokens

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

/** Corner radii by role. Nested shapes use [concentric] instead of picking another role. */
public object PaneRadius {
    public val control: Dp = 12.dp
    public val container: Dp = 20.dp
    public val sheet: Dp = 32.dp

    /** The radius that keeps an inner corner parallel to [outer] when inset by [inset]. */
    public fun concentric(outer: Dp, inset: Dp): Dp = (outer - inset).coerceAtLeast(0.dp)
}
