package io.github.frantica.paneui

import kotlin.test.Test
import kotlin.test.assertEquals

class CellWidthsTest {
    private val labels = listOf(60, 100, 80)

    @Test
    fun cellsWrapTheirLabels() {
        assertEquals(labels, cellWidths(labels, least = 0, most = 1000, equal = false))
    }

    @Test
    fun equalCellsMatchTheWidestLabel() {
        assertEquals(listOf(100, 100, 100), cellWidths(labels, least = 0, most = 1000, equal = true))
    }

    @Test
    fun aStretchedRowFillsExactlyAndEvenly() {
        assertEquals(listOf(134, 133, 133), cellWidths(labels, least = 400, most = 400, equal = false))
    }

    @Test
    fun longLabelsKeepTheirRoomWhenEqualCellsWouldCutThem() {
        assertEquals(listOf(70, 110, 90), cellWidths(labels, least = 270, most = 270, equal = false))
    }

    @Test
    fun aCrowdedRowTakesTheSamePaddingFromEveryCell() {
        assertEquals(listOf(40, 80, 60), cellWidths(labels, least = 0, most = 180, equal = false))
    }

    @Test
    fun aRowThatIsFarTooNarrowIsSharedEvenly() {
        assertEquals(listOf(20, 20, 20), cellWidths(labels, least = 0, most = 60, equal = false))
    }

    @Test
    fun crowdedEqualCellsGiveUpTheSamePadding() {
        // Equal widths would leave the long label 50 of its 100; each cell gives up 30 instead.
        assertEquals(listOf(30, 70, 50), cellWidths(labels, least = 0, most = 150, equal = true))
    }

    @Test
    fun equalCellsTooCrowdedForAnyPaddingShareTheRow() {
        assertEquals(listOf(20, 20, 20), cellWidths(labels, least = 0, most = 60, equal = true))
    }

    @Test
    fun aRowThatMayScrollGivesUpOnlySomePaddingThenRunsPast() {
        val widths = cellWidths(List(8) { 100 }, 600, 600, equal = false, give = 20)
        assertEquals(List(8) { 80 }, widths)
    }

    @Test
    fun aRowThatMayScrollStillSqueezesWhenALittleIsEnough() {
        assertEquals(List(4) { 95 }, cellWidths(List(4) { 100 }, 380, 380, equal = false, give = 20))
    }

    @Test
    fun revealingACellPastTheEndScrollsJustEnough() {
        assertEquals(330f, revealOffset(0f, left = 500, right = 600, viewport = 300, margin = 30f, overflow = 500))
        assertEquals(70f, revealOffset(330f, left = 100, right = 200, viewport = 300, margin = 30f, overflow = 500))
        assertEquals(330f, revealOffset(330f, left = 400, right = 500, viewport = 300, margin = 30f, overflow = 500))
        assertEquals(0f, revealOffset(100f, left = 0, right = 100, viewport = 300, margin = 30f, overflow = 500))
    }
}
