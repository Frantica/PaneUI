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
    fun crowdedEqualCellsStayEqual() {
        assertEquals(listOf(50, 50, 50), cellWidths(labels, least = 0, most = 150, equal = true))
    }
}
