package io.github.frantica.paneui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PageIndicatorTest {
    private fun at(p: Float) = dotLayout(4, p, dot = 8f, wide = 20f, gap = 8f)

    @Test
    fun atRestTheCapsuleIsTheCurrentDot() {
        val l = at(1f)
        assertEquals(l.dots[1].first, l.activeLeft)
        assertEquals(20f, l.activeWidth)
    }

    @Test
    fun theRowKeepsItsWidthWhileMoving() {
        listOf(0f, 0.3f, 0.5f, 1.7f, 3f).forEach { assertEquals(at(0f).width, at(it).width, 0.001f) }
    }

    @Test
    fun halfwayTheCapsuleCoversBothDots() {
        val l = at(0.5f)
        val (startA, _) = l.dots[0]
        val (startB, widthB) = l.dots[1]
        assertEquals(startA, l.activeLeft, 0.001f)
        assertEquals(startB + widthB, l.activeLeft + l.activeWidth, 0.001f)
    }

    @Test
    fun positionsPastTheEndsStayOnTheEnds() {
        assertEquals(at(0f).activeLeft, at(-2f).activeLeft)
        assertEquals(at(3f).activeLeft, at(9f).activeLeft)
        assertTrue(dotLayout(0, 0f, 8f, 20f, 8f).dots.isEmpty())
    }
}
