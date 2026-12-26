package io.github.frantica.paneui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import io.github.frantica.paneui.PaneButton
import io.github.frantica.paneui.PaneButtonSize
import io.github.frantica.paneui.PaneOption
import io.github.frantica.paneui.PaneProgressBar
import io.github.frantica.paneui.PaneSegmented
import io.github.frantica.paneui.PaneSlider
import io.github.frantica.paneui.PaneSpinner
import io.github.frantica.paneui.PaneStepper
import io.github.frantica.paneui.PaneSwitch
import io.github.frantica.paneui.PaneTextField
import io.github.frantica.paneui.PaneTheme
import io.github.frantica.paneui.tokens.PaneSpace
import kotlin.math.roundToInt

private enum class Input(val label: String) {
    Switch("Switch"), Slider("Slider"), TextField("Text field"), Stepper("Stepper"), Progress("Progress"),
}

/** One page per input, picked with a segmented control. */
@Composable
internal fun InputsPage() {
    var shown by rememberSaveable { mutableIntStateOf(0) }
    BasicText("Inputs", style = PaneTheme.type.largeTitle.copy(color = PaneTheme.colors.ink))
    PaneSegmented(Input.entries.map { PaneOption(it.label) }, shown, { shown = it }, Modifier.fillMaxWidth())
    when (Input.entries[shown]) {
        Input.Switch -> Switches()
        Input.Slider -> Sliders()
        Input.TextField -> TextFields()
        Input.Stepper -> Steppers()
        Input.Progress -> Progresses()
    }
}

@Composable
private fun Switches() {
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

@Composable
private fun Progresses() {
    var done by remember { mutableFloatStateOf(0.35f) }
    Section("Progress")
    Note("Downloading 24 recipes, ${(done * 100).roundToInt()}%")
    PaneProgressBar(done)
    Row(horizontalArrangement = Arrangement.spacedBy(PaneSpace.s)) {
        PaneButton("Add 10%", { done = (done + 0.1f).coerceAtMost(1f) }, size = PaneButtonSize.Small, enabled = done < 1f)
        PaneButton("Start over", { done = 0f }, size = PaneButtonSize.Small, enabled = done > 0f)
    }
    Note("When there's no telling how long")
    PaneProgressBar(null)
    Note("Spinner")
    Row(horizontalArrangement = Arrangement.spacedBy(PaneSpace.m), verticalAlignment = Alignment.CenterVertically) {
        PaneSpinner()
        BasicText("Checking for updates", style = PaneTheme.type.body.copy(color = PaneTheme.colors.ink))
    }
}
