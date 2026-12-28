package io.github.frantica.paneui

import java.util.Locale
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LocaleAndroidTest {
    private val before = Locale.getDefault()

    @AfterTest
    fun restore() = Locale.setDefault(before)

    @Test
    fun namesFollowTheLanguage() {
        Locale.setDefault(Locale.US)
        assertEquals("March", paneMonthName(Month.MARCH))
        assertEquals("Mon", paneDayName(DayOfWeek.MONDAY))
        assertEquals("Sun", paneDayName(DayOfWeek.SUNDAY))
        assertEquals(7, DayOfWeek.entries.map(::paneDayName).toSet().size)
        Locale.setDefault(Locale.GERMANY)
        assertEquals("März", paneMonthName(Month.MARCH))
    }

    @Test
    fun weeksStartWhereTheRegionStartsThem() {
        Locale.setDefault(Locale.US)
        assertEquals(DayOfWeek.SUNDAY, paneFirstDayOfWeek())
        Locale.setDefault(Locale.GERMANY)
        assertEquals(DayOfWeek.MONDAY, paneFirstDayOfWeek())
    }
}
