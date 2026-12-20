package io.github.frantica.paneui.tokens

import androidx.compose.ui.graphics.Color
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
                "onAccent on accent" to (c.onAccent to c.accent),
                "accentInk on accentSoft" to (c.accentInk to c.accentSoft),
                "accentInk on background" to (c.accentInk to c.background),
            )
            for ((name, pair) in pairs) {
                val ratio = contrastRatio(pair.first, pair.second)
                assertTrue(ratio >= MinTextContrast, "$name is $ratio for accent ($r, $g, $b), dark=$dark")
            }
        }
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
    fun concentricRadiusNeverGoesNegative() {
        assertEquals(14.dp, PaneRadius.concentric(outer = 20.dp, inset = 6.dp))
        assertEquals(0.dp, PaneRadius.concentric(outer = 4.dp, inset = 6.dp))
    }
}
