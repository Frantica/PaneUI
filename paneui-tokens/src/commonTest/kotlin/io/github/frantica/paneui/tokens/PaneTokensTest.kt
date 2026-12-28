package io.github.frantica.paneui.tokens

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class PaneTokensTest {
    @Test
    fun everyTextRoleIsReadableForAnyAccent() {
        val steps = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)
        for (r in steps) for (g in steps) for (b in steps) for (dark in listOf(false, true)) {
            val c = paneColors(Color(r, g, b), dark)
            val pairs = mapOf(
                "ink on background" to (c.ink to c.background),
                "ink on surface" to (c.ink to c.surface),
                "inkMuted on background" to (c.inkMuted to c.background),
                "inkMuted on surface" to (c.inkMuted to c.surface),
                "ink on well" to (c.ink to c.well),
                "inkMuted on well" to (c.inkMuted to c.well),
                "ink on raised" to (c.ink to c.raised),
                "ink on field" to (c.ink to c.field),
                "inkMuted on field, a hint while typing" to (c.inkMuted to c.field),
                "accentInk on field, its label" to (c.accentInk to c.field),
                "accentInk on raised" to (c.accentInk to c.raised),
                "ink on floating, a bar or menu" to (c.ink to c.floating),
                "inkMuted on floating, a search hint" to (c.inkMuted to c.floating),
                "accentInk on floating" to (c.accentInk to c.floating),
                "dangerInk on floating, a destructive menu item" to (c.dangerInk to c.floating),
                "onAccent on accent" to (c.onAccent to c.accent),
                "accentInk on accentSoft" to (c.accentInk to c.accentSoft),
                "accentInk on background" to (c.accentInk to c.background),
                "ink on accentSoft, selected text" to (c.ink to c.accentSoft),
                "onDanger on danger" to (c.onDanger to c.danger),
                "dangerInk on background, an error message" to (c.dangerInk to c.background),
                "dangerInk on field, an error label" to (c.dangerInk to c.field),
                "dangerInk on well, an error label at rest" to (c.dangerInk to c.well),
                "dangerInk on surface, a banner title" to (c.dangerInk to c.surface),
                "warningInk on surface, a banner title" to (c.warningInk to c.surface),
                "warningInk on background" to (c.warningInk to c.background),
                "successInk on surface, a banner title" to (c.successInk to c.surface),
                "successInk on background" to (c.successInk to c.background),
                "accentInk on surface, a banner title" to (c.accentInk to c.surface),
                "accentInk on accentSoft over surface, a soft button in a banner" to (c.accentInk to c.accentSoft),
            )
            for ((name, pair) in pairs) {
                val ratio = contrastRatio(pair.first, pair.second)
                assertTrue(ratio >= MinTextContrast, "$name is $ratio for accent ($r, $g, $b), dark=$dark")
            }
        }
    }

    @Test
    fun inkIsReadableOnGlassOverAnyContent() {
        val steps = listOf(0f, 0.5f, 1f)
        for (r in steps) for (g in steps) for (b in steps) for (dark in listOf(false, true)) {
            val c = paneColors(Color(r, g, b), dark)
            val glass = paneGlassColors(c)
            val lit = maxOf(c.ink.luminance(), glass.luminanceLimit) + 0.05f
            val dim = minOf(c.ink.luminance(), glass.luminanceLimit) + 0.05f
            assertTrue(lit / dim >= MinTextContrast, "lens is ${lit / dim} for accent ($r, $g, $b), dark=$dark")
            for (behind in listOf(Color.Black, Color.White, Color.Gray)) for (tint in listOf(glass.frost, glass.veil)) {
                val ratio = contrastRatio(c.ink, tint.compositeOver(behind))
                assertTrue(ratio >= MinTextContrast, "$tint is $ratio for accent ($r, $g, $b), dark=$dark")
            }
        }
    }

    @Test
    fun onAccentIsReadableOnActiveGlassOverAnyContent() {
        val steps = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)
        for (r in steps) for (g in steps) for (b in steps) for (dark in listOf(false, true)) {
            val c = paneColors(Color(r, g, b), dark)
            val glass = paneActiveGlassColors(c)
            val text = c.onAccent.luminance() + 0.05f
            val limit = glass.luminanceLimit + 0.05f
            val lens = if (glass.dims) text / limit else limit / text
            assertTrue(lens >= MinTextContrast, "lens is $lens for accent ($r, $g, $b), dark=$dark")
            for (behind in listOf(Color.Black, Color.White, Color.Gray)) for (tint in listOf(glass.frost, glass.veil)) {
                val ratio = contrastRatio(c.onAccent, tint.compositeOver(behind))
                assertTrue(ratio >= MinTextContrast, "$tint is $ratio for accent ($r, $g, $b), dark=$dark")
            }
        }
    }

    @Test
    fun everyCuratedAccentCarriesWhiteTextAndStandsOutFromThePage() {
        for (accent in PaneAccents.all) for (dark in listOf(false, true)) {
            val c = paneColors(accent.color(dark), dark)
            // Graphite turns light on dark pages, so it carries dark text there.
            if (accent != PaneAccents.Graphite || !dark) assertEquals(Color.White, c.onAccent, "${accent.name}, dark=$dark")
            // A control has to stand 3:1 apart from what it sits on (WCAG 1.4.11).
            val apart = contrastRatio(c.accent, c.background)
            assertTrue(apart >= 3f, "${accent.name} is $apart from the page, dark=$dark")
        }
    }

    @Test
    fun accentNamesAreUnique() {
        assertEquals(PaneAccents.all.size, PaneAccents.all.map { it.name }.toSet().size)
    }

    @Test
    fun contrastOfBlackAndWhiteIsTwentyOne() {
        assertEquals(21f, contrastRatio(Color.Black, Color.White), 0.01f)
    }

    @Test
    fun translucentAccentIsRejected() {
        assertFailsWith<IllegalArgumentException> { paneColors(Color.Red.copy(alpha = 0.5f), isDark = false) }
    }

    @Test
    fun cornersAreSoftUntilTheShapeIsTooSmall() {
        val roomy = paneCorner(radius = 32f, size = Size(200f, 200f))
        assertTrue(roomy.extent > 32f && roomy.power > 2.5f)
        val capsule = paneCorner(radius = 24f, size = Size(200f, 48f))
        assertEquals(24f, capsule.extent, 0.001f)
        assertEquals(2f, capsule.power, 0.001f)
        assertTrue(capsule.isCircular && !roomy.isCircular)
        assertEquals(capsule, paneCorner(radius = 500f, size = Size(200f, 48f)))
    }

    @Test
    fun concentricRadiusNeverGoesNegative() {
        assertEquals(14.dp, PaneRadius.concentric(outer = 20.dp, inset = 6.dp))
        assertEquals(0.dp, PaneRadius.concentric(outer = 4.dp, inset = 6.dp))
    }
}
