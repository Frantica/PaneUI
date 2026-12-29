package io.github.frantica.paneui.catalog.gallery

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.PaneDatePicker
import io.github.frantica.paneui.PaneDateRangePicker
import io.github.frantica.paneui.PaneMenu
import io.github.frantica.paneui.PaneMenuChoice
import io.github.frantica.paneui.PaneSearchBar
import io.github.frantica.paneui.PaneSelectField
import io.github.frantica.paneui.PaneTextField
import io.github.frantica.paneui.PaneTimePicker
import io.github.frantica.paneui.PaneWheel
import io.github.frantica.paneui.rememberPaneAnchor
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

private const val FieldWidth = 340

internal fun textAndPickers() = listOf(
    Entry(
        id = "text-field",
        name = "Text field",
        call = "PaneTextField",
        group = "Text and pickers",
        summary = "One line or several of typed text. The label rests where the text goes and moves up once the field is focused or filled. Typing lifts the fill and draws an accent line inside the edge.",
        code = """
            var name by remember { mutableStateOf("") }

            PaneTextField(
                value = name,
                onValueChange = { name = it },
                label = "Recipe name",
                helper = "Shown on the recipe card",
                maxLength = 40,
            )
        """,
        params = listOf(
            "value / onValueChange" to "The text, and each edit.",
            "label" to "Names the field. It never goes away: it rests in the field, then moves up.",
            "placeholder" to "An example, shown while the field is empty.",
            "icon" to "An optional icon at the start.",
            "helper / error" to "A line under the field. An error turns the outline, label and cursor red.",
            "maxLength" to "Shows a count, and an error past it. It never cuts what was typed.",
            "secure" to "Hides the text, with an eye button to show it.",
            "maxLines" to "More than 1 lets the field grow with its text.",
            "enabled" to "False shows only an outline and ignores touches.",
        ),
        shots = listOf(
            still("Label at rest and filled", width = FieldWidth.dp) {
                Down {
                    PaneTextField("", {}, Modifier.fillMaxWidth(), label = "Recipe name")
                    PaneTextField("Lemon tart", {}, Modifier.fillMaxWidth(), label = "Recipe name")
                }
            },
            still("Focused", width = FieldWidth.dp, script = { tap("f") }) {
                PaneTextField("Lemon tart", {}, Modifier.fillMaxWidth().target("f"), label = "Recipe name")
            },
            still("Helper, count and error", width = FieldWidth.dp) {
                Down {
                    PaneTextField("Lemon tart", {}, Modifier.fillMaxWidth(), label = "Recipe name", helper = "Shown on the recipe card", maxLength = 40)
                    PaneTextField("lemon", {}, Modifier.fillMaxWidth(), label = "Email", error = "Enter an email address, such as ana@example.com")
                }
            },
            still("Password, icon and disabled", width = FieldWidth.dp) {
                Down {
                    PaneTextField("lemon tart", {}, Modifier.fillMaxWidth(), label = "Password", secure = true)
                    PaneTextField("", {}, Modifier.fillMaxWidth(), placeholder = "Search recipes", icon = Icons.search)
                    PaneTextField("Ana", {}, Modifier.fillMaxWidth(), label = "Shared by", enabled = false)
                }
            },
            still("Several lines", width = FieldWidth.dp) {
                PaneTextField(
                    "Bake until the edges are golden and the middle barely wobbles. Leave it to cool before slicing.",
                    {}, Modifier.fillMaxWidth(), label = "Notes", maxLines = 4,
                )
            },
            motion("Focus and type", width = FieldWidth.dp, script = {
                pause(500); tap("f"); pause(700)
                for (i in 1.."Lemon tart".length) { step(i); pause(120) }
                pause(1200)
            }) {
                PaneTextField("Lemon tart".take(step), {}, Modifier.fillMaxWidth().target("f"), label = "Recipe name")
            },
        ),
    ),
    Entry(
        id = "search-bar",
        name = "Search bar",
        call = "PaneSearchBar",
        group = "Text and pickers",
        summary = "A glass capsule for searching, meant to float over content in place of the top bar. A clear button appears with text; a round close button ends the search.",
        code = """
            var query by remember { mutableStateOf("") }

            PaneSearchBar(
                query = query,
                onQueryChange = { query = it },
                backdrop = backdrop,
                placeholder = "Search recipes",
                onClose = { searching = false },
            )
        """,
        params = listOf(
            "query / onQueryChange" to "The text, and each edit.",
            "backdrop" to "What the glass shows through: the PaneBackdrop recorded from the content below.",
            "placeholder" to "Shown while empty, \"Search\" by default.",
            "onClose" to "Adds a close button beside the bar. Back also ends the search once the keyboard is down.",
            "focusOnShow" to "Focus the field as soon as it appears.",
            "keyboardActions" to "What the keyboard's search key does.",
        ),
        shots = listOf(
            still("Empty", width = 360.dp) {
                PaneSearchBar("", {}, backdrop, Modifier.fillMaxWidth(), placeholder = "Search recipes")
            },
            still("With a query and close", width = 360.dp) {
                PaneSearchBar("lemon", {}, backdrop, Modifier.fillMaxWidth(), placeholder = "Search recipes", onClose = {})
            },
        ),
    ),
    Entry(
        id = "select-field",
        name = "Select field",
        call = "PaneSelectField",
        group = "Text and pickers",
        summary = "A field that opens a menu of choices. It looks like a text field, with a chevron that turns up while open. The menu is at least as wide as the field.",
        code = """
            val diet = rememberPaneAnchor()
            var open by remember { mutableStateOf(false) }

            PaneSelectField(value = choice, onClick = { open = true }, anchor = diet, label = "Diet", open = open)

            PaneMenu(visible = open, onDismiss = { open = false }, anchor = diet) {
                diets.forEach { d ->
                    PaneMenuChoice(d, selected = d == choice, onClick = { choice = d; open = false })
                }
            }
        """,
        params = listOf(
            "value" to "The chosen value, or null to show the placeholder.",
            "onClick" to "Open your PaneMenu here.",
            "anchor" to "The PaneAnchor the menu opens from.",
            "label / placeholder / icon" to "As in a text field.",
            "open" to "Turns the chevron up and lifts the field while the menu shows.",
            "helper / error" to "A line under the field.",
            "enabled" to "False dims it and ignores taps.",
        ),
        shots = listOf(
            still("Closed", width = FieldWidth.dp) {
                Down {
                    PaneSelectField(null, {}, rememberPaneAnchor(), Modifier.fillMaxWidth(), label = "Diet")
                    PaneSelectField("Vegetarian", {}, rememberPaneAnchor(), Modifier.fillMaxWidth(), label = "Diet", helper = "Recipes are filtered by this")
                    PaneSelectField(null, {}, rememberPaneAnchor(), Modifier.fillMaxWidth(), label = "Oven", error = "Choose an oven type")
                }
            },
            still("Open", width = FieldWidth.dp, height = 340.dp) {
                SelectStage(this, open = true)
            },
            motion("Choose", width = FieldWidth.dp, height = 340.dp, script = {
                pause(400); tap("field"); pause(900); tap("vegan"); pause(1000)
            }) {
                SelectStage(this, open = false)
            },
        ),
    ),
    Entry(
        id = "date-picker",
        name = "Date picker",
        call = "PaneDatePicker",
        group = "Text and pickers",
        summary = "A month of days to pick one from. Swipe or use the chevrons for another month; tap the title to jump with month and year wheels. Always six weeks tall, so it never jumps.",
        code = """
            var day by remember { mutableStateOf<LocalDate?>(null) }

            PaneDatePicker(selected = day, onSelect = { day = it })
        """,
        params = listOf(
            "selected / onSelect" to "The chosen kotlinx-datetime LocalDate, or null, and the change.",
            "min / max" to "The earliest and latest day that can be picked.",
            "firstDayOfWeek" to "Defaults to the person's locale.",
            "monthName / dayName" to "Names in the person's language by default.",
            "tier" to "The glass of the chosen day.",
        ),
        shots = listOf(
            still("A chosen day", width = 360.dp) {
                PaneDatePicker(LocalDate(2025, 4, 14), {}, Modifier.fillMaxWidth())
            },
            motion("Next month", width = 360.dp, script = {
                pause(500); drag("p", -180f, 0f, 400, fx = 0.7f, fy = 0.6f); pause(1000); drag("p", 180f, 0f, 400, fx = 0.3f, fy = 0.6f); pause(800)
            }) {
                var day by remember { mutableStateOf<LocalDate?>(LocalDate(2025, 4, 14)) }
                PaneDatePicker(day, { day = it }, Modifier.fillMaxWidth().target("p"))
            },
        ),
    ),
    Entry(
        id = "date-range-picker",
        name = "Date range picker",
        call = "PaneDateRangePicker",
        group = "Text and pickers",
        summary = "The same calendar, for a first and last day. The first tap starts a range, the next ends it, and a soft band joins the days between.",
        code = """
            var start by remember { mutableStateOf<LocalDate?>(null) }
            var end by remember { mutableStateOf<LocalDate?>(null) }

            PaneDateRangePicker(start = start, end = end, onRangeChange = { s, e -> start = s; end = e })
        """,
        params = listOf(
            "start / end" to "The range's ends, either null while unset.",
            "onRangeChange" to "Called with the new start and end after each tap.",
            "min / max, firstDayOfWeek, monthName, dayName, tier" to "As in the date picker.",
        ),
        shots = listOf(
            still("A trip", width = 360.dp) {
                PaneDateRangePicker(LocalDate(2025, 4, 10), LocalDate(2025, 4, 16), { _, _ -> }, Modifier.fillMaxWidth())
            },
        ),
    ),
    Entry(
        id = "time-picker",
        name = "Time picker",
        call = "PaneTimePicker",
        group = "Text and pickers",
        summary = "Hour, minute and, on a 12-hour clock, AM/PM wheels sharing one band. Hours and minutes go round; a haptic tick marks each row.",
        code = """
            var time by remember { mutableStateOf(LocalTime(7, 30)) }

            PaneTimePicker(time = time, onTimeChange = { time = it }, minuteStep = 5)
        """,
        params = listOf(
            "time / onTimeChange" to "The kotlinx-datetime LocalTime, and the change once a wheel rests.",
            "use24Hour" to "Follows the device's setting by default.",
            "minuteStep" to "Minutes between rows; it must divide 60.",
            "enabled" to "False dims it and ignores touches.",
        ),
        shots = listOf(
            still("12-hour clock") {
                PaneTimePicker(LocalTime(7, 30), {}, use24Hour = false, minuteStep = 5)
            },
            still("24-hour clock") {
                PaneTimePicker(LocalTime(19, 45), {}, use24Hour = true, minuteStep = 5)
            },
        ),
    ),
    Entry(
        id = "wheel",
        name = "Wheel",
        call = "PaneWheel",
        group = "Text and pickers",
        summary = "One drum of choices that turns as it scrolls and snaps to the middle row. Rows tilt and fade away from the middle. It can go round.",
        code = """
            var servings by remember { mutableIntStateOf(3) }

            PaneWheel(
                items = (1..12).map { "${'$'}it" },
                selected = servings,
                onSelect = { servings = it },
                label = "Servings",
            )
        """,
        params = listOf(
            "items" to "The rows, as text.",
            "selected / onSelect" to "The middle row's index, and the change once the wheel rests.",
            "label" to "What screen readers call it.",
            "cyclic" to "True lets it go round.",
            "enabled" to "False dims it and ignores touches.",
        ),
        shots = listOf(
            still("At rest") {
                PaneWheel(listOf("1 cup", "2 cups", "3 cups", "4 cups", "5 cups", "6 cups", "7 cups"), 3, {})
            },
            motion("Turn", script = {
                pause(400); drag("w", 0f, -96f, 500); pause(1000); drag("w", 0f, 96f, 500); pause(1000)
            }) {
                var chosen by remember { mutableIntStateOf(3) }
                PaneWheel(listOf("1 cup", "2 cups", "3 cups", "4 cups", "5 cups", "6 cups", "7 cups", "8 cups"), chosen, { chosen = it }, Modifier.target("w"))
            },
        ),
    ),
)

@Composable
private fun SelectStage(stage: Stage, open: Boolean) = with(stage) {
    val anchor = rememberPaneAnchor()
    var shown by remember { mutableStateOf(open) }
    var diet by remember { mutableStateOf("Vegetarian") }
    Box(Modifier.fillMaxSize()) {
        PaneSelectField(diet, { shown = true }, anchor, Modifier.fillMaxWidth().target("field"), label = "Diet", open = shown)
        PaneMenu(visible = shown, onDismiss = { shown = false }, anchor = anchor, backdrop = backdrop) {
            listOf("No preference", "Vegetarian", "Vegan", "Pescatarian").forEach { d ->
                PaneMenuChoice(d, d == diet, { diet = d; shown = false }, if (d == "Vegan") Modifier.target("vegan") else Modifier)
            }
        }
    }
}
