package io.github.frantica.paneui.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The shape of the glass itself: how thick its edge is and how far it bends light. */
public object PaneOptics {
    /** Blur behind lens glass. Low, so the bent edge stays legible as a lens. */
    public val lensBlur: Dp = 5.dp

    /** Blur behind frosted glass, which has no bent edge to define it. */
    public val frostBlur: Dp = 20.dp

    /** Width of the curved band around the edge. The middle of the glass is flat. */
    public val edge: Dp = 22.dp

    /** How far inward the outermost pixel looks. */
    public val bend: Dp = 34.dp

    /** Width of the lit rim. */
    public val rim: Dp = 1.25.dp

    /** Softness of the shadow under floating glass, and how far it falls. */
    public val shadowBlur: Dp = 24.dp
    public val shadowDrop: Dp = 8.dp

    /** How much further blue bends than red at the edge, as a fraction of [bend]. */
    public const val dispersion: Float = 0.08f

    /** Colour boost for what shows through, where 1 leaves it alone. */
    public const val vibrancy: Float = 1.35f

    /** Direction the light comes from, in degrees clockwise from the top. */
    public const val lightAngle: Float = -35f
}

/** Glass colours for one palette. Each keeps `ink` readable over any content. */
@Immutable
public data class PaneGlassColors(
    /** Mixed lightly into lens glass so it reads as a material. */
    val wash: Color,
    /** The darkest (light theme) or brightest (dark theme) luminance lens glass may show. */
    val luminanceLimit: Float,
    /** Laid over blurred content. */
    val frost: Color,
    /** Laid over sharp content, so it is nearly solid. */
    val veil: Color,
    val rim: Color,
    val shadow: Color,
)

public fun paneGlassColors(colors: PaneColors): PaneGlassColors {
    val ink = colors.ink.luminance() + 0.05f
    // Aim a little past the minimum to cover rounding to 8-bit colour.
    val target = MinTextContrast * 1.04f
    return PaneGlassColors(
        wash = colors.surface.copy(alpha = if (colors.isDark) 0.30f else 0.22f),
        luminanceLimit = if (colors.isDark) ink / target - 0.05f else ink * target - 0.05f,
        frost = colors.surface.untilReadable(colors, from = 0.45f),
        veil = colors.surface.untilReadable(colors, from = 0.90f),
        rim = Color.White.copy(alpha = if (colors.isDark) 0.45f else 0.85f),
        shadow = Color.Black.copy(alpha = if (colors.isDark) 0.40f else 0.16f),
    )
}

/** The most see-through version of this colour that keeps ink readable over the worst backdrop. */
private fun Color.untilReadable(colors: PaneColors, from: Float): Color {
    val worst = if (colors.isDark) Color.White else Color.Black
    var alpha = from
    while (alpha < 1f && contrastRatio(colors.ink, copy(alpha = alpha).compositeOver(worst)) < MinTextContrast * 1.04f) {
        alpha += 0.02f
    }
    return copy(alpha = alpha.coerceAtMost(1f))
}
