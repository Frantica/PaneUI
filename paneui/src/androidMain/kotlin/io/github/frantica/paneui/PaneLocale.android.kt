package io.github.frantica.paneui

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number

// "LLLL" is the month on its own, not inside a date: "styczeń" in Polish, not "stycznia".
public actual fun localMonthName(month: Month): String = titled(format("LLLL") { set(Calendar.MONTH, month.number - 1) })

public actual fun localDayName(day: DayOfWeek): String =
    // 4 January 2026 is a Sunday, so the days that follow it are Monday to Saturday.
    titled(format("EEE") { set(Calendar.DAY_OF_MONTH, 4 + day.isoDayNumber % 7) })

public actual fun localFirstDayOfWeek(): DayOfWeek = dayFromSundayFirst(Calendar.getInstance(Locale.getDefault()).firstDayOfWeek)

@Composable
public actual fun localUses24HourClock(): Boolean = DateFormat.is24HourFormat(LocalContext.current)

private fun format(pattern: String, at: Calendar.() -> Unit): String {
    val locale = Locale.getDefault()
    val calendar = Calendar.getInstance(locale).apply {
        clear()
        set(2026, Calendar.JANUARY, 1)
        at()
    }
    return SimpleDateFormat(pattern, locale).format(calendar.time)
}
