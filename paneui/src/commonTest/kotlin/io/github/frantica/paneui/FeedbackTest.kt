package io.github.frantica.paneui

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FeedbackTest {
    private val screen = IntRect(0, 0, 1000, 2000)

    @Test
    fun aMenuOpensBelowAndLinesUpWithItsAnchor() {
        val start = popoverPlace(IntRect(100, 200, 200, 300), IntSize(400, 500), screen, gap = 10)
        assertEquals(IntOffset(100, 310), start.offset)
        assertEquals(0f, start.pivotY)
        // In the end half it lines up with the anchor's end edge instead.
        val end = popoverPlace(IntRect(800, 200, 900, 300), IntSize(400, 500), screen, gap = 10)
        assertEquals(IntOffset(500, 310), end.offset)
        assertEquals(0.875f, end.pivotX, 0.001f)
    }

    @Test
    fun aMenuOpensAboveWhenThereIsNoRoomBelow() {
        val place = popoverPlace(IntRect(100, 1800, 200, 1900), IntSize(400, 500), screen, gap = 10)
        assertEquals(IntOffset(100, 1290), place.offset)
        assertEquals(1f, place.pivotY)
    }

    @Test
    fun aMenuStaysOnScreen() {
        // Too tall for either side: it stays inside the area rather than running off.
        val tall = popoverPlace(IntRect(100, 900, 200, 1000), IntSize(400, 1900), screen, gap = 10)
        assertEquals(100, tall.offset.y)
        // Wider than the room left of the anchor's end edge: pushed back inside.
        val wide = popoverPlace(IntRect(600, 200, 700, 300), IntSize(900, 100), screen, gap = 10)
        assertEquals(0, wide.offset.x)
    }

    @Test
    fun aStepperStaysInItsRange() {
        assertEquals(5, stepperNext(4, 1, 1..5))
        assertEquals(5, stepperNext(5, 1, 1..5))
        assertEquals(1, stepperNext(3, -5, 1..5))
        assertEquals(Int.MAX_VALUE, stepperNext(Int.MAX_VALUE, 1, 0..Int.MAX_VALUE))
        assertFalse(canStep(5, 1, 1..5))
        assertTrue(canStep(5, -1, 1..5))
    }

    @Test
    fun progressIsAShareOfTheBar() {
        assertEquals(0f, progressFraction(-0.5f))
        assertEquals(0.4f, progressFraction(0.4f))
        assertEquals(1f, progressFraction(3f))
        assertEquals(0f, progressFraction(Float.NaN))
    }

    @Test
    fun theSweepEntersAndLeavesTheBar() {
        assertEquals(-30f, sweepStart(0f, 100f, 30f))
        assertEquals(100f, sweepStart(1f, 100f, 30f))
    }

    @Test
    fun alertButtonsStackWhenALabelIsLong() {
        assertTrue(alertButtonsFit(confirm = 120, dismiss = 100, half = 130))
        assertFalse(alertButtonsFit(confirm = 160, dismiss = 100, half = 130))
    }
}
