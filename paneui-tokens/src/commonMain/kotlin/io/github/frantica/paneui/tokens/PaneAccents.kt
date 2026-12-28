package io.github.frantica.paneui.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * A brand colour for both themes. Most accents are one colour in both; one that is nearly black
 * or white, such as [PaneAccents.Graphite], turns over so it still stands out from the page.
 */
@Immutable
public class PaneAccent(
    /** What a person picking it hears and reads, such as "Indigo". */
    public val name: String,
    /** The accent on a light page. */
    public val light: Color,
    /** The accent on a dark page; the same as [light] unless it would vanish there. */
    public val dark: Color = light,
) {
    /** The accent for a dark or a light page. */
    public fun color(isDark: Boolean): Color = if (isDark) dark else light

    override fun equals(other: Any?): Boolean =
        other is PaneAccent && other.name == name && other.light == light && other.dark == dark

    override fun hashCode(): Int = (name.hashCode() * 31 + light.hashCode()) * 31 + dark.hashCode()

    override fun toString(): String = "PaneAccent($name)"
}

/**
 * Accents chosen to sit together, for apps that have no brand colour yet. There is still no default:
 * a theme picks one of these or its own.
 *
 * Each is set in OKLCH, a colour space where equal numbers look equally light. They share one
 * lightness (0.55 to 0.58) and a calm chroma, so none shouts louder than the others, and each is
 * the lightest its hue can be while white text on it still reaches 4.5:1.
 */
public object PaneAccents {
    /** oklch(0.570 0.150 278): a blue-violet; the safest first choice for most people. */
    public val Indigo: PaneAccent = PaneAccent("Indigo", Color(0xFF656ACD))

    /** oklch(0.563 0.140 255). */
    public val Blue: PaneAccent = PaneAccent("Blue", Color(0xFF3476C5))

    /** oklch(0.553 0.092 200): sRGB can't hold more chroma at this lightness. */
    public val Teal: PaneAccent = PaneAccent("Teal", Color(0xFF0B8287))

    /** oklch(0.553 0.085 150): a grey-green. */
    public val Sage: PaneAccent = PaneAccent("Sage", Color(0xFF4C8057))

    /** oklch(0.575 0.130 40): a fired-earth orange. */
    public val Clay: PaneAccent = PaneAccent("Clay", Color(0xFFB75A38))

    /** oklch(0.580 0.140 8). */
    public val Rose: PaneAccent = PaneAccent("Rose", Color(0xFFBD516A))

    /** oklch(0.578 0.130 318). */
    public val Plum: PaneAccent = PaneAccent("Plum", Color(0xFF995EAB))

    /** oklch(0.30 0.012 260) on light pages, oklch(0.93 0.008 260) on dark ones: no hue at all. */
    public val Graphite: PaneAccent = PaneAccent("Graphite", Color(0xFF2A2E34), Color(0xFFE5E8ED))

    /** In the order a picker shows them: cool to warm, then the one without hue. */
    public val all: List<PaneAccent> = listOf(Indigo, Blue, Teal, Sage, Clay, Rose, Plum, Graphite)
}
