package io.github.frantica.paneui

import kotlin.test.Test
import kotlin.test.assertEquals

class SwipeTest {
    private val open = 144f // two actions of 72
    private val width = 1000f

    @Test
    fun aShortPullClosesAgain() = assertEquals(SwipeRest.Closed, swipeRest(-60f, 0f, 0f, open, width))

    @Test
    fun pastHalfStaysOpen() = assertEquals(SwipeRest.OpenEnd, swipeRest(-80f, 0f, 0f, open, width))

    @Test
    fun aQuickFlickOpensFromLittle() = assertEquals(SwipeRest.OpenEnd, swipeRest(-20f, -2000f, 0f, open, width))

    @Test
    fun aFlickBackClosesAnOpenRow() = assertEquals(SwipeRest.Closed, swipeRest(-144f, 2000f, 0f, open, width))

    @Test
    fun farEnoughRunsTheFirstAction() = assertEquals(SwipeRest.FullEnd, swipeRest(-700f, 0f, 0f, open, width))

    @Test
    fun aSideWithoutActionsNeverOpens() = assertEquals(SwipeRest.Closed, swipeRest(400f, 3000f, 0f, open, width))

    @Test
    fun panelsShareTheRevealedSpace() {
        assertEquals(listOf(50, 50), panelWidths(100, 2, 0f))
        assertEquals(listOf(100, 0), panelWidths(100, 2, 1f))
        assertEquals(listOf(34, 33, 33).sum(), panelWidths(100, 3, 0f).sum())
        assertEquals(listOf(77), panelWidths(77, 1, 0f))
        assertEquals(emptyList(), panelWidths(50, 0, 0f))
    }
}
