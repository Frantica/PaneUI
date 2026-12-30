package io.github.frantica.paneui

import androidx.compose.runtime.Composable
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number

public actual fun paneMonthName(month: Month): String = titled(monthName(month.number - 1))

public actual fun paneDayName(day: DayOfWeek): String = titled(dayName(day.isoDayNumber % 7))

public actual fun paneFirstDayOfWeek(): DayOfWeek = DayOfWeek(firstDay())

@Composable
public actual fun paneUses24HourClock(): Boolean = hourCycle().let { it == "h23" || it == "h24" }

// 2024 started on a Monday, so 7 January was a Sunday.
private fun monthName(index: Int): String =
    js("new Intl.DateTimeFormat(undefined, { month: 'long' }).format(new Date(2024, index, 1))")

private fun dayName(fromSunday: Int): String =
    js("new Intl.DateTimeFormat(undefined, { weekday: 'short' }).format(new Date(2024, 0, 7 + fromSunday))")

// Week info is 1 for Monday to 7 for Sunday, as ISO counts. Browsers without it start on Monday.
private fun firstDay(): Int =
    js("((l) => (l.getWeekInfo ? l.getWeekInfo() : l.weekInfo)?.firstDay ?? 1)(new Intl.Locale(navigator.language))")

private fun hourCycle(): String =
    js("new Intl.DateTimeFormat(undefined, { hour: 'numeric' }).resolvedOptions().hourCycle ?? 'h12'")
