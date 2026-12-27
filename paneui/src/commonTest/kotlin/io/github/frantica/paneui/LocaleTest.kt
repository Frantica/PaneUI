package io.github.frantica.paneui

import kotlinx.datetime.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals

class LocaleTest {
    @Test
    fun sundayFirstWeekdaysBecomeDays() {
        assertEquals(DayOfWeek.SUNDAY, dayFromSundayFirst(1))
        assertEquals(DayOfWeek.MONDAY, dayFromSundayFirst(2))
        assertEquals(DayOfWeek.SATURDAY, dayFromSundayFirst(7))
    }

    @Test
    fun namesAsTitlesStartWithACapital() {
        assertEquals("Styczeń", titled("styczeń"))
        assertEquals("März", titled("März"))
    }

    @Test
    fun aCyclicWheelTurnsTheShortWayRound() {
        // From 23 on the wheel's lap that starts at row 240, 00 is one row on, not 23 back.
        assertEquals(264, nearestLap(centre = 263, target = 0, size = 24))
        assertEquals(239, nearestLap(centre = 241, target = 23, size = 24))
        assertEquals(250, nearestLap(centre = 250, target = 10, size = 24))
    }
}
