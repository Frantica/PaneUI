package io.github.frantica.paneui.motion

import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class PaneSpringTest {
    private fun peak(spring: PaneSpring): Float {
        val animation = TargetBasedAnimation<Float, AnimationVector1D>(spring.spec(), Float.VectorConverter, 0f, 1f)
        return (0L..animation.durationNanos step 1_000_000L).maxOf { animation.getValueFromNanos(it) }
    }

    @Test
    fun responseMapsToStiffness() {
        assertEquals(631.65f, PaneMotion.snap.stiffness, 0.1f)
        assertEquals(109.66f, PaneMotion.settle.stiffness, 0.1f)
    }

    @Test
    fun onlyExpressiveSpringsVisiblyOvershoot() {
        assertTrue(peak(PaneMotion.settle) <= 1f)
        assertTrue(peak(PaneMotion.snap) < 1.005f)
        assertTrue(peak(PaneMotion.liquid) > 1.03f)
    }

    @Test
    fun impossibleSpringsAreRejected() {
        assertFailsWith<IllegalArgumentException> { PaneSpring(response = 0f, damping = 1f) }
        assertFailsWith<IllegalArgumentException> { PaneSpring(response = 0.3f, damping = 0f) }
    }
}
