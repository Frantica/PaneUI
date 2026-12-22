package io.github.frantica.paneui.catalog

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.frantica.paneui.PaneButton
import io.github.frantica.paneui.PaneButtonSize
import io.github.frantica.paneui.PaneButtonStyle
import io.github.frantica.paneui.PaneIconButton
import io.github.frantica.paneui.PaneLargeTitle
import io.github.frantica.paneui.PaneListRow
import io.github.frantica.paneui.PaneListSection
import io.github.frantica.paneui.PaneListSwitch
import io.github.frantica.paneui.PaneOption
import io.github.frantica.paneui.PaneSegmented
import io.github.frantica.paneui.PaneSheet
import io.github.frantica.paneui.PaneSwitch
import io.github.frantica.paneui.PaneTheme
import io.github.frantica.paneui.PaneToastState
import io.github.frantica.paneui.PaneTopBar
import io.github.frantica.paneui.PaneTopBarState
import io.github.frantica.paneui.glass.PaneBackdrop
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import kotlinx.coroutines.launch

/** A settings screen made of the batch 2 pieces: large title, top bar, grouped rows, sheet and toast. */
@Composable
internal fun ScreensPage(bar: PaneTopBarState, toasts: PaneToastState, onOpenSheet: () -> Unit) {
    val scope = rememberCoroutineScope()
    var previews by remember { mutableStateOf(true) }
    var mobileData by remember { mutableStateOf(false) }
    // Room for the floating bar above the large title.
    Spacer(Modifier.height(PaneSize.bar))
    PaneLargeTitle("Settings", bar)
    PaneListSection(title = "Account") {
        PaneListRow("Name", value = "Alex Rivera")
        PaneListRow("Notifications", icon = Icons.bell, onClick = { scope.launch { toasts.show("Notifications opened") } })
    }
    PaneListSection(title = "Reading", footer = "Photos download in full only on Wi-Fi unless you allow mobile data.") {
        PaneListSwitch("Show previews", previews, { previews = it })
        PaneListSwitch("Download over mobile data", mobileData, { mobileData = it })
        PaneListRow("Text size", value = "Medium", onClick = { scope.launch { toasts.show("Text size opened") } })
    }
    PaneListSection(title = "Try it") {
        PaneListRow("Sort recipes", detail = "Opens a sheet", onClick = onOpenSheet)
        PaneListRow(
            label = "Save recipe",
            detail = "Shows a toast you can undo",
            onClick = { scope.launch { if (toasts.show("Recipe saved", action = "Undo")) toasts.show("Save undone") } },
        )
        PaneListRow("Export recipes", detail = "Needs an account", enabled = false, onClick = {})
    }
    PaneListSection(title = "About") {
        PaneListRow("Version", value = "1.0")
        PaneListRow("Licences", onClick = { scope.launch { toasts.show("Licences opened") } })
        PaneListRow("Privacy", onClick = { scope.launch { toasts.show("Privacy opened") } })
    }
}

/** The bar that floats over the Screens page. */
@Composable
internal fun ScreensTopBar(backdrop: PaneBackdrop, bar: PaneTopBarState, toasts: PaneToastState, onBack: () -> Unit, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    PaneTopBar(
        title = "Settings",
        backdrop = backdrop,
        state = bar,
        modifier = modifier,
        navigation = { PaneIconButton(Icons.back, "Back to components", onBack, style = PaneButtonStyle.Plain) },
        actions = {
            PaneIconButton(Icons.search, "Search settings", { scope.launch { toasts.show("Search isn't part of this demo") } }, style = PaneButtonStyle.Plain)
        },
    )
}

/** A short task in a sheet: pick an order, filter, then apply. */
@Composable
internal fun SortSheet(visible: Boolean, backdrop: PaneBackdrop, onDismiss: () -> Unit, onApply: () -> Unit) {
    var order by remember { mutableIntStateOf(0) }
    var vegetarian by remember { mutableStateOf(false) }
    PaneSheet(visible = visible, onDismiss = onDismiss, backdrop = backdrop) {
        BasicText(
            text = "Sort recipes",
            style = PaneTheme.type.title.copy(color = PaneTheme.colors.ink),
            modifier = Modifier.padding(bottom = PaneSpace.m),
        )
        PaneSegmented(
            options = listOf("Newest", "Quickest", "Popular").map { PaneOption(it) },
            selected = order,
            onSelect = { order = it },
            modifier = Modifier.fillMaxWidth(),
        )
        PaneSwitch(vegetarian, { vegetarian = it }, Modifier.fillMaxWidth().padding(vertical = PaneSpace.s), label = "Vegetarian only")
        PaneButton(
            label = "Show recipes",
            onClick = onApply,
            modifier = Modifier.fillMaxWidth(),
            style = PaneButtonStyle.Prominent,
            size = PaneButtonSize.Large,
        )
    }
}
