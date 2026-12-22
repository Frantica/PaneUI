package io.github.frantica.paneui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScreensTest {
    @Test
    fun barTitleAppearsAsTheLargeTitleGoesUnder() {
        // Large title from 100 to 140; the bar ends at 80, 120 or 160.
        assertEquals(0f, titleCollapse(barBottom = 80f, titleTop = 100f, titleBottom = 140f))
        assertEquals(0.5f, titleCollapse(barBottom = 120f, titleTop = 100f, titleBottom = 140f))
        assertEquals(1f, titleCollapse(barBottom = 160f, titleTop = 100f, titleBottom = 140f))
    }

    @Test
    fun barShowsItsTitleWithoutALargeOne() {
        assertEquals(1f, titleCollapse(barBottom = 80f, titleTop = Float.NaN, titleBottom = Float.NaN))
        assertEquals(1f, titleCollapse(barBottom = Float.NaN, titleTop = 100f, titleBottom = 140f))
        assertEquals(1f, titleCollapse(barBottom = 80f, titleTop = 100f, titleBottom = 100f))
    }

    @Test
    fun sheetFollowsTheFingerDownAndResistsPastOpen() {
        assertEquals(0.75f, sheetDrag(1f, -0.25f), 1e-6f)
        assertEquals(0f, sheetDrag(0.1f, -0.5f))
        assertEquals(0.9f, sheetDrag(0.8f, 0.1f), 1e-6f)
        // Each pull past open moves it less than the one before.
        val first = sheetDrag(1f, 0.05f) - 1f
        val second = sheetDrag(1f + first, 0.05f) - (1f + first)
        assertTrue(second < first && second > 0f)
    }

    @Test
    fun sheetClosesWhenPulledFarOrFlicked() {
        assertFalse(sheetDismisses(progress = 0.9f, velocity = 0f))
        assertTrue(sheetDismisses(progress = 0.5f, velocity = 0f))
        assertTrue(sheetDismisses(progress = 0.95f, velocity = 2f))
        // A strong flick back up keeps it open.
        assertFalse(sheetDismisses(progress = 0.5f, velocity = -2f))
    }

    @Test
    fun toastGivesLittleUpward() {
        assertEquals(30f, toastPull(30f))
        assertEquals(-5f, toastPull(-20f))
    }
}
