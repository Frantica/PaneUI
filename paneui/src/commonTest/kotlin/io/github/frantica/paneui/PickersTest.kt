package io.github.frantica.paneui

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

class PickersTest {
    @Test
    fun twelveHourLabelsStartAtTwelve() {
        assertEquals(listOf("12", "1", "2"), hourLabels(use24Hour = false).take(3))
        assertEquals(12, hourLabels(use24Hour = false).size)
        assertEquals("00", hourLabels(use24Hour = true).first())
        assertEquals("23", hourLabels(use24Hour = true).last())
    }

    @Test
    fun theHourWheelKeepsTheHalfOfTheDay() {
        assertEquals(15, wheelHour(3, current = 14, use24Hour = false))
        assertEquals(3, wheelHour(3, current = 9, use24Hour = false))
        assertEquals(12, wheelHour(0, current = 13, use24Hour = false))
        assertEquals(7, wheelHour(7, current = 20, use24Hour = true))
    }

    @Test
    fun theWheelRestsOnTheNearestRow() {
        assertEquals(4, wheelIndex(first = 4, offset = 10f, rowPx = 48f, count = 10))
        assertEquals(5, wheelIndex(first = 4, offset = 30f, rowPx = 48f, count = 10))
        assertEquals(9, wheelIndex(first = 9, offset = 40f, rowPx = 48f, count = 10))
    }

    @Test
    fun theMiddleRowFacesStraightOut() {
        val turn = wheelTurn(0f)
        assertTrue(kotlin.math.abs(turn.degrees) < 1e-4f)
        assertTrue(kotlin.math.abs(turn.shift) < 1e-4f)
        assertEquals(1f, turn.light)
    }

    @Test
    fun rowsAwayFromTheMiddleTiltBunchUpAndDim() {
        val below = wheelTurn(2f)
        val above = wheelTurn(-2f)
        assertTrue(below.degrees < 0f && above.degrees > 0f)
        assertTrue(below.shift < 0f && above.shift > 0f, "rows are pulled toward the middle")
        assertTrue(below.light < 1f && below.light == above.light)
    }

    @Test
    fun monthsCountAcrossYears() {
        val december = LocalDate(2026, 12, 26)
        assertEquals(LocalDate(2027, 1, 1), monthStart(monthIndex(december) + 1))
        assertEquals(LocalDate(2026, 11, 1), monthStart(monthIndex(december) - 1))
    }

    @Test
    fun weeksStartWhereAsked() {
        assertEquals(DayOfWeek.MONDAY, weekDays(DayOfWeek.MONDAY).first())
        assertEquals(listOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY), weekDays(DayOfWeek.SUNDAY).take(2))
        assertEquals(DayOfWeek.SATURDAY, weekDays(DayOfWeek.SUNDAY).last())
    }

    @Test
    fun aMonthFillsSixWeeksWithBlanksAroundIt() {
        // 1 December 2026 is a Tuesday.
        val cells = monthCells(LocalDate(2026, 12, 1), DayOfWeek.MONDAY)
        assertEquals(42, cells.size)
        assertNull(cells[0])
        assertEquals(LocalDate(2026, 12, 1), cells[1])
        assertEquals(LocalDate(2026, 12, 31), cells[31])
        assertNull(cells[32])
        assertEquals(31, cells.count { it != null })
    }

    @Test
    fun aLeapFebruaryHasTwentyNineDays() {
        assertEquals(29, monthCells(LocalDate(2028, 2, 1), DayOfWeek.SUNDAY).count { it != null })
        assertEquals(28, monthCells(LocalDate(2027, 2, 1), DayOfWeek.SUNDAY).count { it != null })
    }

    @Test
    fun englishNamesAreCapitalised() {
        assertEquals("December", englishMonth(Month.DECEMBER))
        assertEquals("Wed", englishDay(DayOfWeek.WEDNESDAY))
    }

    @Test
    fun aTooltipSitsAboveAndInsideTheWindow() {
        val window = IntSize(1000, 2000)
        val size = IntSize(200, 60)
        assertEquals(IntOffset(400, 920), tooltipPlace(IntRect(450, 1000, 550, 1100), window, size, gap = 20, margin = 16))
        // No room above, so below; at the right edge, kept inside.
        assertEquals(IntOffset(784, 80), tooltipPlace(IntRect(900, 10, 1000, 60), window, size, gap = 20, margin = 16))
    }

    @Test
    fun badgesCapTheirCount() {
        assertEquals("7", badgeText(7, 99))
        assertEquals("99", badgeText(99, 99))
        assertEquals("99+", badgeText(100, 99))
    }

    @Test
    fun aPullSlowsDownAndNeverPassesTwiceTheThreshold() {
        val t = 100f
        assertEquals(0f, pullDistance(0f, t))
        assertTrue(pullDistance(10f, t) in 9f..10f)
        assertTrue(pullDistance(139f, t) in 99f..101f)
        assertTrue(pullDistance(10_000f, t) <= 2 * t)
    }
}

class DateRangeTest {
    private val d10 = kotlinx.datetime.LocalDate(2027, 1, 10)
    private val d13 = kotlinx.datetime.LocalDate(2027, 1, 13)
    private val d8 = kotlinx.datetime.LocalDate(2027, 1, 8)

    @kotlin.test.Test
    fun tapsBuildARange() {
        kotlin.test.assertEquals(d10 to null, rangeTap(null, null, d10))
        kotlin.test.assertEquals(d10 to d13, rangeTap(d10, null, d13))
        kotlin.test.assertEquals(d10 to d10, rangeTap(d10, null, d10))
        kotlin.test.assertEquals(d8 to null, rangeTap(d10, null, d8))
        kotlin.test.assertEquals(d8 to null, rangeTap(d10, d13, d8))
    }

    @kotlin.test.Test
    fun theBandCoversOnlyTheRangeDaysOfAWeek() {
        val week = listOf(null, null) + (1..5).map { kotlinx.datetime.LocalDate(2027, 1, it) }
        kotlin.test.assertEquals(2..4, bandSpan(week, kotlinx.datetime.LocalDate(2026, 12, 20), kotlinx.datetime.LocalDate(2027, 1, 3)))
        kotlin.test.assertEquals(5..6, bandSpan(week, kotlinx.datetime.LocalDate(2027, 1, 4), kotlinx.datetime.LocalDate(2027, 1, 9)))
        kotlin.test.assertEquals(null, bandSpan(week, kotlinx.datetime.LocalDate(2027, 2, 1), kotlinx.datetime.LocalDate(2027, 2, 9)))
    }
}
