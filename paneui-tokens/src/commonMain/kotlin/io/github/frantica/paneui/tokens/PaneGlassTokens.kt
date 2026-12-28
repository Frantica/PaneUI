package io.github.frantica.paneui.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How one kind of lens bends what is behind it. */
@Immutable
@PaneInternalApi
public data class PaneOptic(
    val blur: Dp,
    /** Width of the curved band around the edge. The middle of the glass is flat. */
    val edge: Dp,
    /** How far inward the outermost pixel looks. */
    val bend: Dp,
    /** Magnification across the whole lens, where 1 is none. */
    val zoom: Float,
)

/** The shape of the glass itself: how thick its edge is and how far it bends light. */
@PaneInternalApi
public object PaneOptics {
    /**
     * Floating panes and bars: a thick lens that magnifies a little and bends hard at the edge, so
     * what is behind reads as shapes and colour. Low blur, so it still looks like glass.
     */
    public val pane: PaneOptic = PaneOptic(blur = 7.dp, edge = 34.dp, bend = 56.dp, zoom = 1.15f)

    /** The active item: a thicker lens that is curved nearly to its middle and magnifies. */
    public val active: PaneOptic = PaneOptic(blur = 2.dp, edge = 30.dp, bend = 44.dp, zoom = 1.3f)

    /** Labels inside the active lens. Only the outer edge bends, so text at rest is untouched. */
    public val label: PaneOptic = PaneOptic(blur = 0.dp, edge = 10.dp, bend = 6.dp, zoom = 1f)

    /** Blur behind frosted glass, which has no bent edge to define it. */
    public val frostBlur: Dp = 20.dp

    /** Width of the lit rim. */
    public val rim: Dp = 1.25.dp

    /**
     * Floating glass casts two shadows, as things do in daylight: a tight one where it nearly
     * touches the page, which draws its outline, and a soft one that says how high it floats.
     * This is the tight one's softness; [contactDrop] is how far it falls.
     */
    public val contactBlur: Dp = 3.dp
    /** How far the tight shadow under floating glass falls. */
    public val contactDrop: Dp = 1.dp

    /** Softness of the soft shadow under floating glass; [shadowDrop] is how far it falls. */
    public val shadowBlur: Dp = 24.dp

    /** How far the soft shadow under floating glass falls, which says how high it floats. */
    public val shadowDrop: Dp = 8.dp

    /** How much further blue bends than red at the edge, as a fraction of the bend. */
    public const val dispersion: Float = 0.10f

    /** Colour boost for what shows through, where 1 leaves it alone. */
    public const val vibrancy: Float = 1.35f

    /** Direction the light comes from, in degrees clockwise from the top. */
    public const val lightAngle: Float = -35f
}

/** Glass colours for one palette. Each keeps the text drawn on it readable over any content. */
@Immutable
@PaneInternalApi
public data class PaneGlassColors(
    /** Mixed into lens glass, so shapes behind it soften and it reads as a material. */
    val wash: Color,
    /** True for coloured glass, which filters what shows through it as well as covering it. */
    val filters: Boolean,
    /** The luminance lens glass may not cross: a ceiling when it [dims], otherwise a floor. */
    val luminanceLimit: Float,
    /** True when the text is light, so bright content has to be dimmed behind it. */
    val dims: Boolean,
    /** Laid over blurred content. */
    val frost: Color,
    /** Laid over sharp content, so it is nearly solid. */
    val veil: Color,
    val rim: Color,
    val shadow: Color,
    /** The tight shadow under floating glass; see [PaneOptics.contactBlur]. */
    val contact: Color,
    /**
     * A hairline round the edge, for light themes, where a white rim vanishes on a white page.
     * Clear in dark themes, where the rim already shows.
     */
    val edge: Color,
)

// Aim a little past the minimum to cover rounding to 8-bit colour.
private const val GlassTextContrast = MinTextContrast * 1.04f

// Veil lies over sharp, unblurred content, so even faint text behind it competes with the text on
// it. Seen on an Android 10 phone: at 90% the page's words read through a tab bar. At 96% only a
// hint of colour shows.
private const val VeilOpacity = 0.96f

/** Neutral glass, for text in `ink`. */
@PaneInternalApi
public fun paneGlassColors(colors: PaneColors): PaneGlassColors {
    return PaneGlassColors(
        wash = colors.floating.copy(alpha = if (colors.isDark) 0.58f else 0.52f),
        filters = false,
        luminanceLimit = luminanceLimit(colors.ink, colors.isDark),
        dims = colors.isDark,
        frost = colors.floating.untilReadable(colors.ink, colors.isDark, from = 0.45f),
        veil = colors.floating.untilReadable(colors.ink, colors.isDark, from = VeilOpacity),
        rim = Color.White.copy(alpha = if (colors.isDark) 0.45f else 0.85f),
        shadow = Color.Black.copy(alpha = if (colors.isDark) 0.48f else 0.14f),
        contact = Color.Black.copy(alpha = if (colors.isDark) 0.60f else 0.10f),
        edge = if (colors.isDark) Color.Transparent else colors.ink.copy(alpha = 0.10f),
    )
}

/** Glass tinted with the accent for whatever is active, for text in `onAccent`. */
@PaneInternalApi
public fun paneActiveGlassColors(colors: PaneColors): PaneGlassColors {
    val dims = colors.onAccent == Color.White
    return PaneGlassColors(
        wash = colors.accent.copy(alpha = 0.72f),
        filters = true,
        luminanceLimit = luminanceLimit(colors.onAccent, dims),
        dims = dims,
        frost = colors.accent.untilReadable(colors.onAccent, dims, from = 0.80f),
        veil = colors.accent.untilReadable(colors.onAccent, dims, from = VeilOpacity),
        rim = Color.White.copy(alpha = if (colors.isDark) 0.65f else 0.90f),
        shadow = PaneLift.color,
        contact = Color.Transparent,
        edge = Color.Transparent,
    )
}

private fun luminanceLimit(text: Color, dims: Boolean): Float {
    val light = text.luminance() + 0.05f
    return (if (dims) light / GlassTextContrast else light * GlassTextContrast) - 0.05f
}

/** The most see-through version of this colour that keeps [text] readable over the worst backdrop. */
private fun Color.untilReadable(text: Color, dims: Boolean, from: Float): Color {
    val worst = if (dims) Color.White else Color.Black
    var alpha = from
    while (alpha < 1f && contrastRatio(text, copy(alpha = alpha).compositeOver(worst)) < GlassTextContrast) {
        alpha += 0.02f
    }
    return copy(alpha = alpha.coerceAtMost(1f))
}
