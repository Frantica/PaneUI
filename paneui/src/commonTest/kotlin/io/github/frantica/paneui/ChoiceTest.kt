package io.github.frantica.paneui

import kotlin.test.Test
import kotlin.test.assertTrue

class ChoiceTest {
    @Test
    fun checkStaysInsideItsBoxWithRoomForTheRoundEnds() {
        val (a, b, c) = CheckPoints
        val margin = 2.5f / 2 + 1f // half the stroke, plus a unit of air
        listOf(a, b, c).forEach {
            assertTrue(it.x in margin..24f - margin && it.y in margin..24f - margin, "$it is too near the edge")
        }
    }

    @Test
    fun checkGoesDownThenUp() {
        val (a, b, c) = CheckPoints
        assertTrue(b.y > a.y && c.y < b.y && a.x < b.x && b.x < c.x)
    }
}
