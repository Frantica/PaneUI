package io.github.frantica.paneui

import androidx.compose.runtime.Composable
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month

// The words and habits of the phone's language and region, for the date and time pickers.

/** The month's name on its own, as a title, such as "March", or "März" in German. */
public expect fun localMonthName(month: Month): String

/** The day's short name, as a calendar heading, such as "Mon", or "Mo." in German. */
public expect fun localDayName(day: DayOfWeek): String

/** The day weeks start on in the phone's region: Monday in most of Europe, Sunday in the US. */
public expect fun localFirstDayOfWeek(): DayOfWeek

/** Whether the phone shows a 24-hour clock, by the user's setting where there is one. */
@Composable
public expect fun localUses24HourClock(): Boolean

/** The day of the week for a weekday counted from 1 for Sunday to 7 for Saturday, as Android and iOS count. */
internal fun dayFromSundayFirst(weekday: Int): DayOfWeek = DayOfWeek((weekday + 5) % 7 + 1)

/** A name as a title starts with a capital, even in languages that write month names in lower case. */
internal fun titled(name: String): String = name.replaceFirstChar { it.uppercaseChar() }
