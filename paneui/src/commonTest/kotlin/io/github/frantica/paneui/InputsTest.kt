package io.github.frantica.paneui

import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.motion.PaneMotion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InputsTest {
    @Test
    fun switchSettlesOnTheNearerSide() {
        assertFalse(switchSettlesOn(0f))
        assertFalse(switchSettlesOn(0.49f))
        assertTrue(switchSettlesOn(0.5f))
        assertTrue(switchSettlesOn(1f))
    }

    @Test
    fun heldThumbGrowsTowardTheMiddle() {
        // A 52-wide track, 4 in from each end, with a 24-wide thumb that stretches to 32.
        assertEquals(4f, knobLeft(0f, inset = 4f, room = 44f, width = 24f))
        assertEquals(24f, knobLeft(1f, inset = 4f, room = 44f, width = 24f))
        assertEquals(4f, knobLeft(0f, inset = 4f, room = 44f, width = 32f))
        // On, the right edge stays put while the thumb stretches left.
        assertEquals(48f, knobLeft(1f, inset = 4f, room = 44f, width = 32f) + 32f)
        assertEquals(4f, knobLeft(1f, inset = 4f, room = 44f, width = 60f))
    }

    @Test
    fun onlyAThrownThumbOvershoots() {
        assertTrue(settleSpring(thrown = true).damping < 1f && settleSpring(thrown = true) != PaneMotion.snap)
        assertEquals(PaneMotion.snap, settleSpring(thrown = false))
    }

    @Test
    fun thickerGlassLiftsTheThumbFurther() {
        val rises = PaneGlassTier.entries.map(::heldRise)
        assertEquals(rises.sorted(), rises)
        assertTrue(rises.all { it > 0f })
    }

    @Test
    fun sliderFractionIsClampedToTheRange() {
        assertEquals(0.25f, sliderFraction(15f, 10f..30f))
        assertEquals(0f, sliderFraction(-5f, 0f..1f))
        assertEquals(1f, sliderFraction(5f, 0f..1f))
        assertEquals(0f, sliderFraction(3f, 3f..3f))
    }

    @Test
    fun sliderSnapsToTheNearestStop() {
        assertEquals(0.37f, sliderValue(0.37f, 0f..1f, steps = 0), 1e-6f)
        // Three stops between the ends give quarters.
        assertEquals(0.25f, sliderValue(0.3f, 0f..1f, steps = 3), 1e-6f)
        assertEquals(0.5f, sliderValue(0.45f, 0f..1f, steps = 3), 1e-6f)
        assertEquals(60f, sliderValue(0.62f, 0f..100f, steps = 4), 1e-4f)
        assertEquals(100f, sliderValue(2f, 0f..100f, steps = 4))
    }

    @Test
    fun keysMoveOneStopOrATwentieth() {
        assertEquals(0.55f, sliderNudge(0.5f, 0f..1f, steps = 0, direction = 1), 1e-6f)
        assertEquals(60f, sliderNudge(80f, 0f..100f, steps = 4, direction = -1), 1e-4f)
        assertEquals(1f, sliderNudge(1f, 0f..1f, steps = 0, direction = 1))
        assertEquals(0f, sliderNudge(0f, 0f..1f, steps = 0, direction = -1))
    }
}
