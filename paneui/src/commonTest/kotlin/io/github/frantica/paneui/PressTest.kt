package io.github.frantica.paneui

import io.github.frantica.paneui.motion.PaneMotion
import kotlin.test.Test
import kotlin.test.assertEquals

class PressTest {
    @Test
    fun quickTapStillShowsForTheLeastTime() {
        assertEquals(PaneMotion.pressHoldMillis - 20, releaseDelay(heldMillis = 20))
    }

    @Test
    fun longPressEndsAsSoonAsItIsReleased() {
        assertEquals(0, releaseDelay(heldMillis = 400))
    }
}
