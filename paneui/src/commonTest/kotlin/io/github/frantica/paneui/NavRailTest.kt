package io.github.frantica.paneui

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertEquals

class NavRailTest {
    @Test
    fun aRailOfOnlyItemsIsAsTallAsThem() {
        val spots = railLayout(header = null, cells = 280, footer = null, edge = 4, gap = 8, least = 0)
        assertEquals(0, spots.cells)
        assertEquals(280, spots.height)
    }

    @Test
    fun theHeaderSitsAboveTheItems() {
        val spots = railLayout(header = 48, cells = 280, footer = null, edge = 4, gap = 8, least = 0)
        assertEquals(4, spots.header)
        assertEquals(60, spots.cells)
        assertEquals(340, spots.height)
    }

    @Test
    fun theFooterFollowsTheItemsUntilTheRailIsStretched() {
        val natural = railLayout(header = 48, cells = 280, footer = 48, edge = 4, gap = 8, least = 0)
        assertEquals(348, natural.footer)
        assertEquals(400, natural.height)

        val stretched = railLayout(header = 48, cells = 280, footer = 48, edge = 4, gap = 8, least = 900)
        assertEquals(848, stretched.footer)
        assertEquals(900, stretched.height)
        assertEquals(60, stretched.cells)
    }

    private val window = IntSize(1000, 800)
    private val size = IntSize(120, 40)

    @Test
    fun aTooltipBesideSitsAtTheEndSideLevelWithItsMiddle() {
        val anchor = IntRect(10, 100, 66, 156)
        assertEquals(IntOffset(74, 108), tooltipBeside(anchor, window, size, gap = 8, margin = 8, rtl = false))
    }

    @Test
    fun aTooltipBesideGoesToTheOtherSideWhenTheEndHasNoRoom() {
        val anchor = IntRect(934, 100, 990, 156)
        assertEquals(IntOffset(806, 108), tooltipBeside(anchor, window, size, gap = 8, margin = 8, rtl = false))
    }

    @Test
    fun rightToLeftTheEndSideIsTheLeft() {
        val anchor = IntRect(934, 100, 990, 156)
        assertEquals(IntOffset(806, 108), tooltipBeside(anchor, window, size, gap = 8, margin = 8, rtl = true))
        val nearLeft = IntRect(10, 100, 66, 156)
        assertEquals(IntOffset(74, 108), tooltipBeside(nearLeft, window, size, gap = 8, margin = 8, rtl = true))
    }

    @Test
    fun aTooltipBesideStaysInsideTheWindow() {
        val anchor = IntRect(10, 0, 66, 20)
        assertEquals(8, tooltipBeside(anchor, window, size, gap = 8, margin = 8, rtl = false).y)
    }
}
