package io.github.frantica.paneui.catalog.gallery

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.PaneAccentPicker
import io.github.frantica.paneui.PaneCheckbox
import io.github.frantica.paneui.PaneChip
import io.github.frantica.paneui.PaneChipFlow
import io.github.frantica.paneui.PaneInputChip
import io.github.frantica.paneui.PaneOption
import io.github.frantica.paneui.PaneRadioGroup
import io.github.frantica.paneui.PaneRangeSlider
import io.github.frantica.paneui.PaneSegmented
import io.github.frantica.paneui.PaneSlider
import io.github.frantica.paneui.PaneStepper
import io.github.frantica.paneui.PaneSwatches
import io.github.frantica.paneui.PaneSwitch
import io.github.frantica.paneui.tokens.PaneAccents

internal fun choices() = listOf(
    Entry(
        id = "segmented",
        name = "Segmented control",
        call = "PaneSegmented",
        group = "Choices",
        summary = "Picks one of a few views or values. The chosen cell wears the accent in glass, which slides to a new choice. Crowded rows scroll, with faded edges.",
        code = """
            var view by remember { mutableIntStateOf(0) }

            PaneSegmented(
                options = listOf(PaneOption("List", listIcon), PaneOption("Grid", gridIcon), PaneOption("Map", mapIcon)),
                selected = view,
                onSelect = { view = it },
            )
        """,
        params = listOf(
            "options" to "PaneOption labels, each with an optional icon, badge or dot.",
            "selected" to "The index of the chosen option.",
            "onSelect" to "Called with the index the person picks.",
            "enabled" to "False dims the control and ignores taps.",
            "tier" to "The glass of the chosen cell. Defaults to the theme's tier.",
        ),
        shots = listOf(
            still("Labels") {
                PaneSegmented(listOf("Day", "Week", "Month").map { PaneOption(it) }, 1, {})
            },
            still("Icons and a badge") {
                PaneSegmented(listOf(PaneOption("List", Icons.list), PaneOption("Grid", Icons.grid), PaneOption("Map", Icons.map, badge = 2)), 0, {})
            },
            still("Disabled") {
                PaneSegmented(listOf(PaneOption("Public"), PaneOption("Private")), 0, {}, enabled = false)
            },
            motion("Choose", script = {
                pause(400); tap("s", fx = 0.83f); pause(900); tap("s", fx = 0.5f); pause(900); tap("s", fx = 0.17f); pause(900)
            }) {
                var chosen by remember { mutableIntStateOf(0) }
                PaneSegmented(listOf("Day", "Week", "Month").map { PaneOption(it) }, chosen, { chosen = it }, Modifier.target("s"))
            },
        ),
    ),
    Entry(
        id = "switch",
        name = "Switch",
        call = "PaneSwitch",
        group = "Choices",
        summary = "Turns one setting on or off at once. With a label, the whole row toggles. The thumb rises into a lens while held and lands with a little overshoot when thrown.",
        code = """
            var wifi by remember { mutableStateOf(true) }

            PaneSwitch(checked = wifi, onCheckedChange = { wifi = it }, label = "Wi-Fi")
        """,
        params = listOf(
            "checked" to "Whether it is on.",
            "onCheckedChange" to "Called with the new value when tapped or dragged.",
            "label" to "Text before the switch. The whole row then toggles.",
            "enabled" to "False dims it and ignores touches.",
            "tier" to "The glass of the held thumb.",
        ),
        shots = listOf(
            still("On and off") {
                Down {
                    PaneSwitch(true, {}, label = "Wi-Fi")
                    PaneSwitch(false, {}, label = "Bluetooth")
                }
            },
            still("Disabled") {
                Down {
                    PaneSwitch(true, {}, label = "Location", enabled = false)
                    PaneSwitch(false, {}, label = "Hotspot", enabled = false)
                }
            },
            motion("Tap", script = {
                pause(400); tap("s"); pause(900); tap("s"); pause(900)
            }) {
                var on by remember { mutableStateOf(false) }
                PaneSwitch(on, { on = it }, Modifier.target("s"))
            },
            motion("Drag", script = {
                pause(400); drag("s", 26f, 0f, 360, fx = 0.3f); pause(900); drag("s", -26f, 0f, 360, fx = 0.7f); pause(900)
            }) {
                var on by remember { mutableStateOf(false) }
                PaneSwitch(on, { on = it }, Modifier.target("s"))
            },
        ),
    ),
    Entry(
        id = "checkbox",
        name = "Checkbox",
        call = "PaneCheckbox",
        group = "Choices",
        summary = "Picks any number of items. The check draws itself in; a mixed state shows a dash for a group that is partly chosen.",
        code = """
            var onions by remember { mutableStateOf(true) }

            PaneCheckbox(checked = onions, onCheckedChange = { onions = it }, label = "Onions")

            // A parent of several boxes
            PaneCheckbox(state = ToggleableState.Indeterminate, onClick = { toggleAll() }, label = "All toppings")
        """,
        params = listOf(
            "checked" to "Whether it is ticked. The other overload takes a ToggleableState for a mixed state.",
            "onCheckedChange" to "Called with the new value.",
            "label" to "Text after the box. The whole row then toggles.",
            "enabled" to "False dims it and ignores touches.",
            "tier" to "The glass of the ticked box.",
        ),
        shots = listOf(
            still("States") {
                Down {
                    PaneCheckbox(ToggleableState.Indeterminate, {}, label = "All toppings")
                    PaneCheckbox(true, {}, label = "Onions")
                    PaneCheckbox(false, {}, label = "Peppers")
                    PaneCheckbox(true, {}, label = "Olives", enabled = false)
                }
            },
            motion("Tick", script = {
                pause(400); tap("c"); pause(900); tap("c"); pause(900)
            }) {
                var on by remember { mutableStateOf(false) }
                PaneCheckbox(on, { on = it }, Modifier.target("c"), label = "Onions")
            },
        ),
    ),
    Entry(
        id = "radio-group",
        name = "Radio group",
        call = "PaneRadioGroup",
        group = "Choices",
        summary = "Picks one of a short list, with every option in view. Rows share the widest width, and the dot moves to the new choice.",
        code = """
            var size by remember { mutableIntStateOf(1) }

            PaneRadioGroup(
                options = listOf("Small", "Medium", "Large"),
                selected = size,
                onSelect = { size = it },
            )
        """,
        params = listOf(
            "options" to "The labels, in order.",
            "selected" to "The index of the chosen option.",
            "onSelect" to "Called with the index picked.",
            "enabled" to "False dims every option.",
            "tier" to "The glass of the chosen mark.",
        ),
        shots = listOf(
            still("Choices") {
                PaneRadioGroup(listOf("Small", "Medium", "Large"), 1, {})
            },
            still("Disabled") {
                PaneRadioGroup(listOf("Pick up", "Delivery"), 0, {}, enabled = false)
            },
            motion("Choose", script = {
                pause(400); tap("g", fy = 0.83f); pause(900); tap("g", fy = 0.17f); pause(900)
            }) {
                var chosen by remember { mutableIntStateOf(0) }
                PaneRadioGroup(listOf("Small", "Medium", "Large"), chosen, { chosen = it }, Modifier.target("g"))
            },
        ),
    ),
    Entry(
        id = "chip",
        name = "Chip",
        call = "PaneChip",
        group = "Choices",
        summary = "Filter chips narrow what is shown; a chosen chip wears the accent and grows a check. Input chips stand for something entered and shrink away when removed.",
        code = """
            PaneChipFlow {
                PaneChip("Vegetarian", selected = veg, onSelectedChange = { veg = it })
                PaneChip("Under 30 minutes", selected = quick, onSelectedChange = { quick = it })
                PaneInputChip("Basil", onRemove = { herbs -= "Basil" })
            }
        """,
        params = listOf(
            "label" to "What the chip filters by, or what it stands for.",
            "selected / onSelectedChange" to "PaneChip only: whether it is chosen, and the change.",
            "onRemove" to "PaneInputChip only: called after the chip shrinks away.",
            "icon" to "An optional icon before the label.",
            "enabled" to "False dims it and ignores taps.",
        ),
        shots = listOf(
            still("Filter chips", width = 380.dp) {
                PaneChipFlow {
                    PaneChip("Vegetarian", true, {})
                    PaneChip("Under 30 minutes", false, {})
                    PaneChip("Spicy", true, {})
                    PaneChip("Dairy free", false, {}, enabled = false)
                }
            },
            still("Input chips", width = 380.dp) {
                PaneChipFlow {
                    PaneInputChip("Basil", {})
                    PaneInputChip("Lemon", {})
                    PaneInputChip("Garlic", {}, enabled = false)
                }
            },
            motion("Choose and remove", width = 380.dp, script = {
                pause(400); tap("veg"); pause(800); tap("veg"); pause(600); tap("basil", fx = 0.85f); pause(1200)
            }) {
                var veg by remember { mutableStateOf(false) }
                val herbs = remember { mutableStateListOf("Basil", "Lemon") }
                PaneChipFlow {
                    PaneChip("Vegetarian", veg, { veg = it }, Modifier.target("veg"))
                    herbs.forEach { herb ->
                        PaneInputChip(herb, { herbs.remove(herb) }, if (herb == "Basil") Modifier.target("basil") else Modifier)
                    }
                }
            },
        ),
    ),
    Entry(
        id = "slider",
        name = "Slider",
        call = "PaneSlider",
        group = "Choices",
        summary = "Picks a value from a range by dragging, or with arrow keys. It fills its width. Steps snap the thumb; a held thumb rises into a lens.",
        code = """
            var volume by remember { mutableFloatStateOf(0.4f) }

            PaneSlider(
                value = volume,
                onValueChange = { volume = it },
                description = "Volume",
            )
        """,
        params = listOf(
            "value / onValueChange" to "The value, and each change while dragging.",
            "valueRange" to "The range, 0 to 1 by default.",
            "steps" to "How many stops between the ends; 0 for a smooth slider.",
            "onValueChangeFinished" to "Called when the thumb is let go.",
            "description" to "What screen readers call it.",
            "enabled" to "False dims it and ignores touches.",
        ),
        shots = listOf(
            still("Values", width = 340.dp) {
                Down {
                    PaneSlider(0.4f, {}, Modifier.fillMaxWidth())
                    PaneSlider(0.6f, {}, Modifier.fillMaxWidth(), steps = 4)
                    PaneSlider(0.3f, {}, Modifier.fillMaxWidth(), enabled = false)
                }
            },
            motion("Drag", width = 340.dp, script = {
                pause(400); drag("s", 150f, 0f, 700, fx = 0.2f); pause(900); drag("s", -150f, 0f, 700, fx = 0.7f); pause(700)
            }) {
                var value by remember { mutableFloatStateOf(0.2f) }
                PaneSlider(value, { value = it }, Modifier.fillMaxWidth().target("s"))
            },
        ),
    ),
    Entry(
        id = "range-slider",
        name = "Range slider",
        call = "PaneRangeSlider",
        group = "Choices",
        summary = "Picks a low and a high value. A press takes the nearer thumb; the thumbs can meet but never pass. Each thumb is its own stop for keys and screen readers.",
        code = """
            var price by remember { mutableStateOf(10f..30f) }

            PaneRangeSlider(
                value = price,
                onValueChange = { price = it },
                valueRange = 0f..40f,
                steps = 7,
                startDescription = "Lowest price",
                endDescription = "Highest price",
            )
        """,
        params = listOf(
            "value / onValueChange" to "The chosen range, and each change.",
            "valueRange" to "The whole range, 0 to 1 by default.",
            "steps" to "Stops between the ends; 0 for smooth.",
            "startDescription / endDescription" to "What screen readers call each thumb.",
            "enabled" to "False dims it and ignores touches.",
        ),
        shots = listOf(
            still("A range", width = 340.dp) {
                Down {
                    PaneRangeSlider(10f..30f, {}, Modifier.fillMaxWidth(), valueRange = 0f..40f, steps = 7)
                    PaneRangeSlider(0.2f..0.6f, {}, Modifier.fillMaxWidth(), enabled = false)
                }
            },
            motion("Drag both ends", width = 340.dp, script = {
                pause(400); drag("s", 70f, 0f, 500, fx = 0.2f); pause(600); drag("s", -70f, 0f, 500, fx = 0.8f); pause(600)
                drag("s", 70f, 0f, 500, fx = 0.6f); pause(600); drag("s", -70f, 0f, 500, fx = 0.4f); pause(600)
            }) {
                var value by remember { mutableStateOf(0.2f..0.8f) }
                PaneRangeSlider(value, { value = it }, Modifier.fillMaxWidth().target("s"))
            },
        ),
    ),
    Entry(
        id = "stepper",
        name = "Stepper",
        call = "PaneStepper",
        group = "Choices",
        summary = "Counts up or down in steps. A button that would leave the range is disabled; holding a button repeats.",
        code = """
            var servings by remember { mutableIntStateOf(2) }

            PaneStepper(value = servings, onValueChange = { servings = it }, range = 1..12, label = "Servings")
        """,
        params = listOf(
            "value / onValueChange" to "The count, and each change.",
            "range" to "The lowest and highest value.",
            "label" to "Text before the stepper.",
            "step" to "How much one press adds, 1 by default.",
            "enabled" to "False dims it and ignores taps.",
        ),
        shots = listOf(
            still("With a label", width = 320.dp) {
                Down {
                    PaneStepper(2, {}, 1..12, Modifier.fillMaxWidth(), label = "Servings")
                    PaneStepper(1, {}, 1..12, Modifier.fillMaxWidth(), label = "At the lowest")
                    PaneStepper(4, {}, 1..12, Modifier.fillMaxWidth(), label = "Disabled", enabled = false)
                }
            },
            motion("Count", script = {
                pause(400); tap("s", fx = 0.85f); pause(500); tap("s", fx = 0.85f); pause(500); tap("s", fx = 0.15f); pause(500); tap("s", fx = 0.15f); pause(700)
            }) {
                var value by remember { mutableIntStateOf(1) }
                PaneStepper(value, { value = it }, 1..12, Modifier.target("s"))
            },
        ),
    ),
    Entry(
        id = "swatches",
        name = "Swatches",
        call = "PaneSwatches",
        group = "Choices",
        summary = "Picks one colour from a row of round swatches. Each swatch has a name for screen readers; the chosen one gets a ring.",
        code = """
            PaneSwatches(
                colors = listOf(Color(0xFF2F6F4E), Color(0xFFB75A38), Color(0xFF3476C5)),
                names = listOf("Forest", "Clay", "Blue"),
                selected = colour,
                onSelect = { colour = it },
            )
        """,
        params = listOf(
            "colors" to "The colours to offer.",
            "names" to "A name for each colour, read by screen readers.",
            "selected / onSelect" to "The chosen index, and the change.",
            "enabled" to "False dims it and ignores taps.",
        ),
        shots = listOf(
            still("Colours", width = 380.dp) {
                PaneSwatches(PaneAccents.all.take(5).map { it.light }, PaneAccents.all.take(5).map { it.name }, 1, {})
            },
            motion("Choose", width = 380.dp, script = {
                pause(400); tap("s", fx = 0.5f); pause(800); tap("s", fx = 0.9f); pause(800); tap("s", fx = 0.1f); pause(800)
            }) {
                var chosen by remember { mutableIntStateOf(0) }
                PaneSwatches(PaneAccents.all.take(5).map { it.light }, PaneAccents.all.take(5).map { it.name }, chosen, { chosen = it }, Modifier.target("s"))
            },
        ),
    ),
    Entry(
        id = "accent-picker",
        name = "Accent picker",
        call = "PaneAccentPicker",
        group = "Choices",
        summary = "Swatches for the curated PaneAccents, in the colour each takes in the current theme. Use it to let people pick the app's accent.",
        code = """
            var accent by remember { mutableStateOf(PaneAccents.Indigo) }

            PaneTheme(accent) {
                PaneAccentPicker(selected = accent, onSelect = { accent = it })
            }
        """,
        params = listOf(
            "selected / onSelect" to "The chosen PaneAccent, and the change.",
            "accents" to "Which accents to offer; all of PaneAccents by default.",
            "enabled" to "False dims it and ignores taps.",
        ),
        shots = listOf(
            still("Every accent", width = 400.dp) {
                PaneAccentPicker(PaneAccents.Indigo, {})
            },
        ),
    ),
)
