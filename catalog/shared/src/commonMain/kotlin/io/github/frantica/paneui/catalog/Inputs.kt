package io.github.frantica.paneui.catalog

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import io.github.frantica.paneui.PaneChip
import io.github.frantica.paneui.PaneChipFlow
import io.github.frantica.paneui.PaneInputChip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import io.github.frantica.paneui.PaneButton
import io.github.frantica.paneui.PaneButtonSize
import io.github.frantica.paneui.PaneOption
import io.github.frantica.paneui.PaneSegmented
import io.github.frantica.paneui.PaneSlider
import io.github.frantica.paneui.PaneStepper
import io.github.frantica.paneui.PaneDatePicker
import io.github.frantica.paneui.PaneSwitch
import io.github.frantica.paneui.PaneCheckbox
import io.github.frantica.paneui.PaneRadioButton
import io.github.frantica.paneui.PaneRadioGroup
import androidx.compose.ui.state.ToggleableState
import io.github.frantica.paneui.PaneTimePicker
import io.github.frantica.paneui.PaneWheel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import io.github.frantica.paneui.PaneTextField
import io.github.frantica.paneui.PaneTheme
import io.github.frantica.paneui.tokens.PaneSpace
import kotlin.math.roundToInt

private enum class Input(val label: String) {
    Toggles("Toggles"), Slider("Slider"), TextField("Text field"), Stepper("Stepper"), Pickers("Pickers"),
}

/** One page per input, picked with a segmented control. */
@Composable
internal fun InputsPage() {
    var shown by rememberSaveable { mutableIntStateOf(0) }
    BasicText("Inputs", style = PaneTheme.type.largeTitle.copy(color = PaneTheme.colors.ink))
    PaneSegmented(Input.entries.map { PaneOption(it.label) }, shown, { shown = it }, Modifier.fillMaxWidth())
    when (Input.entries[shown]) {
        Input.Toggles -> Toggles()
        Input.Slider -> Sliders()
        Input.TextField -> TextFields()
        Input.Stepper -> Steppers()
        Input.Pickers -> Pickers()
    }
}

@Composable
private fun Toggles() {
    var previews by remember { mutableStateOf(true) }
    var mobileData by remember { mutableStateOf(false) }
    var dark by remember { mutableStateOf(false) }
    Section("Switch")
    Note("Tap the row or drag the thumb")
    PaneSwitch(previews, { previews = it }, Modifier.fillMaxWidth(), label = "Show previews")
    PaneSwitch(mobileData, { mobileData = it }, Modifier.fillMaxWidth(), label = "Sync over mobile data")
    Note("As wide as its label")
    PaneSwitch(dark, { dark = it }, label = "Dark map")
    Note("Without a label")
    PaneSwitch(dark, { dark = it }, Modifier.semantics { contentDescription = "Dark map" })
    Note("Disabled")
    PaneSwitch(true, {}, Modifier.fillMaxWidth(), label = "Backups, managed by your organisation", enabled = false)
    PaneSwitch(false, {}, Modifier.fillMaxWidth(), label = "Location history", enabled = false)
    Checkboxes()
    Radios()
    Chips()
}

@Composable
private fun Checkboxes() {
    val toppings = listOf("Basil", "Chilli flakes", "Parmesan")
    var chosen by remember { mutableStateOf(setOf("Basil")) }
    var reminders by remember { mutableStateOf(true) }
    Section("Checkbox")
    Note("Choose any number. The first row picks all of them.")
    val all = when (chosen.size) {
        0 -> ToggleableState.Off
        toppings.size -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }
    PaneCheckbox(all, { chosen = if (all == ToggleableState.On) emptySet() else toppings.toSet() }, Modifier.fillMaxWidth(), label = "All toppings")
    toppings.forEach { topping ->
        PaneCheckbox(topping in chosen, { chosen = if (it) chosen + topping else chosen - topping }, Modifier.fillMaxWidth(), label = topping)
    }
    Note("Without a label")
    PaneCheckbox(reminders, { reminders = it }, Modifier.semantics { contentDescription = "Reminders" })
    Note("Disabled")
    PaneCheckbox(true, {}, Modifier.fillMaxWidth(), label = "Salt, always added", enabled = false)
    PaneCheckbox(false, {}, Modifier.fillMaxWidth(), label = "Truffle, out of stock", enabled = false)
}

@Composable
private fun Radios() {
    var crust by remember { mutableIntStateOf(0) }
    var oven by remember { mutableStateOf(true) }
    Section("Radio")
    Note("Choose one. Each row is as wide as the widest.")
    PaneRadioGroup(listOf("Thin crust", "Deep pan", "Stuffed crust"), crust, { crust = it })
    Note("On their own, and disabled")
    PaneRadioButton(oven, { oven = true }, Modifier.fillMaxWidth(), label = "Bake in the oven")
    PaneRadioButton(!oven, { oven = false }, Modifier.fillMaxWidth(), label = "Cook on the grill")
    PaneRadioButton(false, {}, Modifier.fillMaxWidth(), label = "Wood fire, coming soon", enabled = false)
}

@Composable
private fun Sliders() {
    var volume by remember { mutableFloatStateOf(0.6f) }
    var size by remember { mutableFloatStateOf(2f) }
    Section("Slider")
    Note("Volume, ${(volume * 100).roundToInt()}%")
    PaneSlider(volume, { volume = it })
    Note("Text size ${size.roundToInt() + 1} of 5, in steps")
    PaneSlider(size, { size = it }, valueRange = 0f..4f, steps = 3)
    Note("Disabled")
    PaneSlider(0.3f, {}, enabled = false)
}

@Composable
private fun TextFields() {
    var query by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    Section("Text field")
    Note("With a label that moves up as you type")
    PaneTextField(
        value = name,
        onValueChange = { name = it },
        label = "Your name",
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
    )
    Note("A label and an example")
    PaneTextField(
        value = email,
        onValueChange = { email = it },
        label = "Email",
        placeholder = "name@example.com",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
    )
    Note("With an icon, no label")
    PaneTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = "Search recipes",
        icon = Icons.search,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    )
    Note("Disabled: an outline, no fill")
    PaneTextField("hello@example.com", {}, label = "Account email", enabled = false)
}

@Composable
private fun Steppers() {
    var servings by remember { mutableIntStateOf(4) }
    var copies by remember { mutableIntStateOf(1) }
    var minutes by remember { mutableIntStateOf(15) }
    Section("Stepper")
    Note("Servings, from 1 to 12")
    PaneStepper(servings, { servings = it }, 1..12, Modifier.fillMaxWidth(), label = "Servings")
    Note("At the lowest value, minus is off")
    PaneStepper(copies, { copies = it }, 1..99, Modifier.fillMaxWidth(), label = "Copies")
    Note("In steps of 5, as wide as its label")
    PaneStepper(minutes, { minutes = it }, 0..60, label = "Timer, minutes", step = 5)
    Note("Disabled")
    PaneStepper(2, {}, 1..12, Modifier.fillMaxWidth(), label = "Guests, set by the host", enabled = false)
}

private val Portions = listOf("Bite", "Small", "Regular", "Large", "Sharing", "Party tray")

@Composable
private fun Pickers() {
    var portion by remember { mutableIntStateOf(2) }
    var time by remember { mutableStateOf(LocalTime(18, 30)) }
    var twelveHour by remember { mutableStateOf(false) }
    var day by remember { mutableStateOf<LocalDate?>(null) }
    Section("Wheel")
    Note("Portion: ${Portions[portion]}")
    PaneWheel(Portions, portion, { portion = it }, label = "Portion")
    Section("Time")
    Note("Dinner at ${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}, in steps of 5 minutes")
    PaneTimePicker(time, { time = it }, use24Hour = !twelveHour, minuteStep = 5)
    PaneSwitch(twelveHour, { twelveHour = it }, Modifier.fillMaxWidth(), label = "12-hour clock")
    Section("Date")
    Note(day?.let { "Cooking on ${it.day} ${it.month.name.lowercase().replaceFirstChar(Char::uppercase)}" } ?: "Pick a day to cook. Swipe for other months.")
    PaneDatePicker(day, { day = it })
}

@Composable
private fun Chips() {
    val filters = listOf("Vegetarian", "Gluten free", "Under 30 minutes", "Spicy", "Kid friendly")
    var on by remember { mutableStateOf(setOf("Vegetarian")) }
    val ingredients = remember { mutableStateListOf("Tomato", "Garlic", "Basil") }
    var typed by remember { mutableStateOf("") }
    val add = {
        val item = typed.trim().replaceFirstChar { it.uppercase() }
        if (item.isNotEmpty() && item !in ingredients) ingredients += item
        typed = ""
    }
    Section("Chips")
    Note(if (on.isEmpty()) "Filters: none, showing every recipe" else "Filters: ${on.joinToString()}")
    PaneChipFlow(Modifier.fillMaxWidth()) {
        filters.forEach { filter -> PaneChip(filter, filter in on, { on = if (it) on + filter else on - filter }) }
        PaneChip("Dairy free", false, {}, enabled = false)
    }
    Note("Ingredients. Add one below, or tap a cross to remove it.")
    PaneChipFlow(Modifier.fillMaxWidth()) {
        ingredients.forEach { item -> key(item) { PaneInputChip(item, { ingredients.remove(item) }) } }
    }
    PaneTextField(
        typed,
        { typed = it },
        Modifier.fillMaxWidth(),
        label = "Add an ingredient",
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { add() }),
    )
}
