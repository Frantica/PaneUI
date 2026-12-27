package io.github.frantica.paneui

import kotlin.test.Test
import kotlin.test.assertEquals

class RangeSliderTest {
    @Test
    fun thumbsMeetButNeverPass() {
        assertEquals(0.3f, rangeMove(0, 0.3f, 0.6f))
        assertEquals(0.6f, rangeMove(0, 0.9f, 0.6f))
        assertEquals(0.4f, rangeMove(1, 0.1f, 0.4f))
        assertEquals(1f, rangeMove(1, 1.4f, 0.4f))
        assertEquals(0f, rangeMove(0, -0.2f, 0.4f))
    }

    @Test
    fun theNearerThumbIsTaken() {
        assertEquals(0, nearestThumb(10f, 20f, 80f))
        assertEquals(1, nearestThumb(70f, 20f, 80f))
        // Halfway between: the end, since the finger is past the start.
        assertEquals(1, nearestThumb(50f, 20f, 80f))
        // Together: the side of the finger decides.
        assertEquals(0, nearestThumb(45f, 50f, 50f))
        assertEquals(1, nearestThumb(55f, 50f, 50f))
    }
}
