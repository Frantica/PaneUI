@file:OptIn(PaneInternalApi::class)

package io.github.frantica.paneui.catalog.gallery

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.motion.PaneSpring
import io.github.frantica.paneui.tokens.PaneAccents
import io.github.frantica.paneui.tokens.PaneColors
import io.github.frantica.paneui.tokens.PaneGap
import io.github.frantica.paneui.tokens.PaneInternalApi
import io.github.frantica.paneui.tokens.PaneOptics
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.paneColors
import io.github.frantica.paneui.tokens.paneCorner
import io.github.frantica.paneui.tokens.paneType
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The website's tokens.css, written from PaneUI's own tokens: every accent's colours in both
 * themes, the spacing roles, corners, sizes, type roles and springs. The site's CSS uses only these.
 */
internal object Tokens {
    fun write(file: File) = file.writeText(css())

    private fun css(): String = buildString {
        appendLine("/* Written by ./gradlew gallery from PaneUI's tokens. Don't edit by hand. */")
        appendLine(":root {")
        listOf(
            "text" to PaneGap.text, "inline" to PaneGap.inline, "item" to PaneGap.item,
            "inset" to PaneGap.inset, "page" to PaneGap.page, "section" to PaneGap.section,
        ).forEach { (name, dp) -> appendLine("  --gap-$name: ${dp.value.css()}px;") }
        listOf(
            "touch" to PaneSize.touch, "small" to PaneSize.small, "control" to PaneSize.control,
            "large" to PaneSize.large, "bar" to PaneSize.bar, "top-bar" to PaneSize.topBar, "icon" to PaneSize.icon,
        ).forEach { (name, dp) -> appendLine("  --size-$name: ${dp.value.css()}px;") }
        Radii.forEach { (name, dp) -> appendLine("  --radius-$name: ${dp.css()}px;") }
        appendLine("  --frost-blur: ${PaneOptics.frostBlur.value.css()}px;")
        appendLine("  --vibrancy: ${PaneOptics.vibrancy.css()};")
        Springs.forEach { (name, spring) ->
            val (easing, millis) = easing(spring)
            appendLine("  --spring-$name: $easing;")
            appendLine("  --spring-$name-time: ${millis}ms;")
        }
        appendLine("}")
        // PaneShape's corner is a continuous curve. Where the browser can draw one, each radius
        // becomes the curve's extent and the corner takes its exponent.
        val corner = paneCorner(100f, Size(1000f, 1000f))
        appendLine("@supports (corner-shape: superellipse(2)) {")
        appendLine("  :root {")
        appendLine("    --corner: superellipse(${(ln(corner.power) / ln(2f)).css()});")
        Radii.forEach { (name, dp) -> appendLine("    --radius-$name: ${(dp * corner.extent / 100f).css()}px;") }
        appendLine("  }")
        appendLine("}")
        val type = paneType()
        listOf(
            "large-title" to type.largeTitle, "title" to type.title, "headline" to type.headline,
            "body" to type.body, "label" to type.label, "large-label" to type.largeLabel,
            "small-label" to type.smallLabel, "caption" to type.caption,
        ).forEach { (name, style) -> appendLine(".t-$name { ${font(style)} }") }
        for (accent in PaneAccents.all) {
            appendLine(":root[data-accent=\"${accent.name}\"] { ${colors(paneColors(accent.light, false))} }")
            appendLine(":root[data-accent=\"${accent.name}\"][data-theme=\"dark\"] { ${colors(paneColors(accent.dark, true))} }")
            appendLine("@media (prefers-color-scheme: dark) { :root[data-accent=\"${accent.name}\"]:not([data-theme=\"light\"]) { ${colors(paneColors(accent.dark, true))} } }")
        }
    }

    private val Radii = listOf(
        "mark" to PaneRadius.mark.value, "group" to PaneRadius.group.value,
        "container" to PaneRadius.container.value, "sheet" to PaneRadius.sheet.value,
    )

    private val Springs = listOf(
        "snap" to PaneMotion.snap, "glide" to PaneMotion.glide, "emerge" to PaneMotion.emerge,
        "liquid" to PaneMotion.liquid, "settle" to PaneMotion.settle,
    )

    private fun colors(c: PaneColors): String = listOf(
        "background" to c.background, "surface" to c.surface, "floating" to c.floating, "well" to c.well,
        "raised" to c.raised, "field" to c.field, "scrim" to c.scrim, "ink" to c.ink, "ink-muted" to c.inkMuted,
        "hairline" to c.hairline, "accent" to c.accent, "on-accent" to c.onAccent, "accent-ink" to c.accentInk,
        "accent-soft" to c.accentSoft,
    ).joinToString(" ") { (name, color) -> "--$name: ${hex(color)};" } + " color-scheme: ${if (c.isDark) "dark" else "light"};"

    private fun hex(color: Color): String {
        val argb = color.toArgb()
        val rgb = String.format("#%06X", argb and 0xFFFFFF)
        val alpha = (argb ushr 24) and 255
        return if (alpha == 255) rgb else rgb + String.format("%02X", alpha)
    }

    private fun font(style: TextStyle): String =
        "font-size: ${style.fontSize.value.css()}px; line-height: ${style.lineHeight.value.css()}px; " +
            "font-weight: ${style.fontWeight?.weight ?: 400}; letter-spacing: ${
                if (style.letterSpacing.isSp) "${style.letterSpacing.value.css()}px" else "0"
            };"

    /** A spring's step response as a CSS linear() easing, and how long it takes to settle. */
    private fun easing(spring: PaneSpring): Pair<String, Int> {
        val omega = 2 * PI / spring.response
        val zeta = spring.damping.toDouble()
        fun at(t: Double): Double = if (zeta >= 1) {
            1 - exp(-omega * t) * (1 + omega * t)
        } else {
            val wd = omega * sqrt(1 - zeta * zeta)
            1 - exp(-zeta * omega * t) * (cos(wd * t) + zeta * omega / wd * sin(wd * t))
        }
        // Settled once it stays within 0.1% of the end.
        var end = 2.0
        while (end > 0.05 && kotlin.math.abs(1 - at(end - 0.01)) < 0.001) end -= 0.01
        val points = (0..40).joinToString(", ") { (at(end * it / 40)).css(3) }
        return "linear($points)" to (end * 1000).toInt()
    }

    private fun Float.css(): String = toDouble().css(2)
    private fun Double.css(places: Int = 2): String =
        String.format("%.${places}f", this).trimEnd('0').trimEnd('.').ifEmpty { "0" }
}
