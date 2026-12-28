package io.github.frantica.paneui.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** Colours named by the job they do, never by how they look. */
/**
 * Built by [paneColors]. The constructor and `copy` are internal, so adding a role in a later
 * release never breaks an app.
 */
@Immutable
@ConsistentCopyVisibility
public data class PaneColors internal constructor(
    val background: Color,
    val surface: Color,
    /**
     * Bars, menus and sheets that float above the page. Lighter than the page in both themes: white
     * on a light page, and a lifted grey on a dark one, where a shadow can't show.
     */
    val floating: Color,
    /** A groove that something slides in, such as the track of a selector. */
    val well: Color,
    /** Something lifted off a [surface] or out of a [well], such as the selected tab. */
    val raised: Color,
    /** A field being typed in, lifted out of its [well]. Dark themes keep it low so muted text still reads. */
    val field: Color,
    /** The knob of a switch or slider. Light in both themes, so it reads on the accent and on a [well]. */
    val knob: Color,
    /**
     * Light caught by a pane, such as the lit top edge of a placeholder and the glint that crosses
     * it while it waits. Bright on light pages, a faint sheen on dark ones.
     */
    val glint: Color,
    /** Dims the page behind a sheet. */
    val scrim: Color,
    val ink: Color,
    val inkMuted: Color,
    val hairline: Color,
    val accent: Color,
    val onAccent: Color,
    val accentInk: Color,
    val accentSoft: Color,
    /** Fills the button that confirms something that can't be undone, such as "Delete recipes". */
    val danger: Color,
    val onDanger: Color,
    /** Error text and outlines, such as a field's message: [danger] made readable on the page and on fields. */
    val dangerInk: Color,
    /** A warning's mark and title, such as "Low on storage": amber made readable on the page and on surfaces. */
    val warningInk: Color,
    /** A success's mark and title, such as "Recipe shared": green made readable on the page and on surfaces. */
    val successInk: Color,
    val isDark: Boolean,
)

/**
 * Builds a full palette from one brand colour. There is no default accent on purpose:
 * a theme has to choose one.
 *
 * Neutrals lean slightly toward [accent], and every text role is adjusted until it
 * reaches [MinTextContrast] on the surface it is drawn on.
 */
public fun paneColors(accent: Color, isDark: Boolean): PaneColors {
    require(accent.alpha == 1f) { "The accent colour must be opaque" }
    val paper = if (isDark) Color(0xFF0C0D0E) else Color(0xFFFFFFFF)
    val pole = if (isDark) Color.White else Color.Black
    val background = lerp(paper, accent, if (isDark) 0.03f else 0.015f)
    val surface = lerp(if (isDark) Color(0xFF17191B) else Color(0xFFF3F4F4), accent, 0.03f)
    val accentSoft = accent.copy(alpha = if (isDark) 0.22f else 0.12f).compositeOver(background)
    val ink = lerp(if (isDark) Color(0xFFF1F2F2) else Color(0xFF131415), accent, 0.03f)
    val well = ink.copy(alpha = if (isDark) 0.10f else 0.07f).compositeOver(background)
    val raised = lerp(if (isDark) Color(0xFF3A3D40) else Color(0xFFFFFFFF), accent, if (isDark) 0.05f else 0f)
    val field = if (isDark) ink.copy(alpha = 0.16f).compositeOver(background) else raised
    // Dark: 12% toward ink, so a bar still parts from a grouped list it crosses, not only from the page.
    val floating = if (isDark) lerp(surface, ink, 0.12f) else raised
    val inkMuted = lerp(ink, background, 0.35f)
        .towards(pole, background)
        .towards(pole, surface)
        .towards(pole, well)
        .towards(pole, field)
        .towards(pole, floating)
    return PaneColors(
        background = background,
        surface = surface,
        floating = floating,
        well = well,
        raised = raised,
        field = field,
        glint = if (isDark) ink.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.75f),
        knob = if (isDark) Color(0xFFE8E9EA) else Color.White,
        scrim = Color.Black.copy(alpha = if (isDark) 0.48f else 0.28f),
        ink = ink,
        inkMuted = inkMuted,
        hairline = ink.copy(alpha = 0.12f),
        accent = accent,
        onAccent = if (contrastRatio(Color.White, accent) >= MinTextContrast) Color.White else Color.Black,
        accentInk = accent.towards(pole, accentSoft).towards(pole, surface).towards(pole, background).towards(pole, raised).towards(pole, field).towards(pole, floating),
        accentSoft = accentSoft,
        danger = Danger,
        onDanger = if (contrastRatio(Color.White, Danger) >= MinTextContrast) Color.White else Color.Black,
        dangerInk = Danger.towards(pole, surface).towards(pole, background).towards(pole, raised).towards(pole, field).towards(pole, well).towards(pole, floating),
        warningInk = Warning.towards(pole, surface).towards(pole, background).towards(pole, raised),
        successInk = Success.towards(pole, surface).towards(pole, background).towards(pole, raised),
        isDark = isDark,
    )
}

/** One red for both themes, dark enough to carry white text. */
private val Danger = Color(0xFFD7372B)

/** One amber and one green for both themes, before they are made readable. */
private val Warning = Color(0xFFB86E00)
private val Success = Color(0xFF1F8A4C)

/**
 * How much of its own colour a control that can't be used keeps, when that colour is the point of
 * it, such as a swatch. Controls with a label dim to [PaneColors.inkMuted] instead.
 */
public const val PaneDisabledAlpha: Float = 0.38f

/** WCAG AA contrast for body text. */
public const val MinTextContrast: Float = 4.5f

/** WCAG contrast ratio of two opaque colours, from 1 to 21. */
public fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance() + 0.05f
    val lb = b.luminance() + 0.05f
    return if (la > lb) la / lb else lb / la
}

/** Moves this colour toward [pole] in small steps until it is readable on [on]. */
private fun Color.towards(pole: Color, on: Color): Color {
    var step = 0
    var result = this
    while (contrastRatio(result, on) < MinTextContrast && step < 20) {
        step++
        result = lerp(this, pole, step / 20f)
    }
    return result
}
