package io.github.frantica.paneui

import androidx.compose.runtime.Composable
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import platform.Foundation.NSCalendar
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale

private fun formatter() = NSDateFormatter().apply { locale = NSLocale.currentLocale }

public actual fun localMonthName(month: Month): String =
    titled(formatter().standaloneMonthSymbols[month.number - 1] as String)

// The symbols start on Sunday.
public actual fun localDayName(day: DayOfWeek): String =
    titled(formatter().shortStandaloneWeekdaySymbols[day.isoDayNumber % 7] as String)

public actual fun localFirstDayOfWeek(): DayOfWeek = dayFromSundayFirst(NSCalendar.currentCalendar.firstWeekday.toInt())

// "j" asks for the hour as the user's locale and settings show it; a 12-hour clock adds "a".
@Composable
public actual fun localUses24HourClock(): Boolean =
    NSDateFormatter.dateFormatFromTemplate("j", 0u, NSLocale.currentLocale)?.contains('a') != true
