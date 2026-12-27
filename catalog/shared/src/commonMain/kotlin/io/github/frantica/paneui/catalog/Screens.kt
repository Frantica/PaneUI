package io.github.frantica.paneui.catalog

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.ColorFilter
import io.github.frantica.paneui.PaneBadge
import io.github.frantica.paneui.PaneEmptyState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.frantica.paneui.PaneAlert
import io.github.frantica.paneui.PaneAnchor
import io.github.frantica.paneui.PaneButton
import io.github.frantica.paneui.PaneButtonSize
import io.github.frantica.paneui.PaneButtonStyle
import io.github.frantica.paneui.PaneIconButton
import io.github.frantica.paneui.PaneLargeTitle
import io.github.frantica.paneui.PaneListRow
import io.github.frantica.paneui.PaneListExpandable
import io.github.frantica.paneui.PaneListSection
import io.github.frantica.paneui.PaneListSwitch
import io.github.frantica.paneui.PaneMenu
import io.github.frantica.paneui.PaneMenuItem
import io.github.frantica.paneui.PaneOption
import io.github.frantica.paneui.PanePopover
import io.github.frantica.paneui.PaneProgressBar
import io.github.frantica.paneui.PaneSearchBar
import io.github.frantica.paneui.PaneSegmented
import io.github.frantica.paneui.PaneSheet
import io.github.frantica.paneui.PaneSpinner
import io.github.frantica.paneui.PaneStepper
import io.github.frantica.paneui.PaneSwitch
import io.github.frantica.paneui.PaneTheme
import io.github.frantica.paneui.PaneToastState
import io.github.frantica.paneui.PaneTopBar
import io.github.frantica.paneui.PaneTopBarState
import io.github.frantica.paneui.glass.PaneBackdrop
import io.github.frantica.paneui.paneAnchor
import io.github.frantica.paneui.paneContextMenu
import io.github.frantica.paneui.PaneSwipeAction
import io.github.frantica.paneui.PaneSwipeBox
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import io.github.frantica.paneui.rememberPaneAnchor
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** What is open on the Screens page: search, the More menu, the delete alert, the offline popover. */
@Stable
internal class ScreensState(val more: PaneAnchor, val offline: PaneAnchor, val recipe: PaneAnchor) {
    val saved = mutableStateListOf("Margherita", "Tomato soup", "Lemon tart")
    var holding by mutableStateOf(false)
    var held by mutableStateOf("")
    var searching by mutableStateOf(false)
    var query by mutableStateOf("")
    var menu by mutableStateOf(false)
    var deleting by mutableStateOf(false)
    var explaining by mutableStateOf(false)
    var choosingCuisine by mutableStateOf(false)
    var cuisine by mutableStateOf("Italian")
    var refreshing by mutableStateOf(false)

    fun closeSearch() {
        searching = false
        query = ""
    }
}

@Composable
internal fun rememberScreensState(): ScreensState {
    val more = rememberPaneAnchor()
    val offline = rememberPaneAnchor()
    val recipe = rememberPaneAnchor()
    return remember { ScreensState(more, offline, recipe) }
}

/** Every setting by name, for search. */
private val Settings = listOf(
    "Name", "Notifications", "Show previews", "Download over mobile data", "Text size", "Servings",
    "Offline recipes", "Check for updates", "Sort recipes", "Save recipe", "Export recipes", "Version",
    "Licences", "Privacy", "Cuisine",
)

/** A settings screen made of the library's screen pieces: bars, grouped rows, overlays and feedback. */
@Composable
internal fun ScreensPage(bar: PaneTopBarState, toasts: PaneToastState, state: ScreensState, onOpenSheet: () -> Unit) {
    val scope = rememberCoroutineScope()
    var previews by remember { mutableStateOf(true) }
    var mobileData by remember { mutableStateOf(false) }
    var servings by remember { mutableIntStateOf(4) }
    // Room for the floating bar above the large title.
    Spacer(Modifier.height(PaneSize.topBar))
    PaneLargeTitle("Settings", bar)
    if (state.query.isNotBlank()) {
        val found = Settings.filter { it.contains(state.query.trim(), ignoreCase = true) }
        if (found.isEmpty()) {
            PaneEmptyState(
                title = "No settings match “${state.query.trim()}”",
                message = "Try a shorter word, or check the spelling.",
                icon = Icons.search,
                action = "Clear search",
                onAction = { state.query = "" },
            )
        } else {
            PaneListSection(title = "Results") {
                found.forEach { name -> PaneListRow(name, onClick = { scope.launch { toasts.show("$name opened") } }) }
            }
        }
        return
    }
    PaneListSection(title = "Saved recipes", footer = "Swipe a recipe for quick actions, or hold it for more.") {
        state.saved.forEach { name ->
            key(name) {
                PaneSwipeBox(
                    endActions = listOf(
                        PaneSwipeAction("Delete", { state.saved.remove(name); scope.launch { toasts.show("$name deleted") } }, Icons.trash, destructive = true),
                        PaneSwipeAction("Share", { scope.launch { toasts.show("Sharing isn't part of this demo") } }, Icons.share),
                    ),
                    startActions = listOf(
                        PaneSwipeAction("Favourite", { scope.launch { toasts.show("$name is a favourite") } }, Icons.heart),
                    ),
                ) {
                    PaneListRow(
                        name,
                        Modifier.paneContextMenu(state.recipe, { state.held = name; state.holding = true }),
                        onClick = { scope.launch { toasts.show("$name opened") } },
                    )
                }
            }
        }
    }
    PaneListSection(title = "Account") {
        PaneListRow("Name", value = "Alex Rivera")
        PaneListRow(
            label = "Notifications",
            icon = Icons.bell,
            onClick = { scope.launch { toasts.show("Notifications opened") } },
            trailing = { PaneBadge(count = 3, description = "3 unread") },
        )
    }
    PaneListSection(title = "Reading", footer = "Photos download in full only on Wi-Fi unless you allow mobile data.") {
        PaneListSwitch("Show previews", previews, { previews = it })
        PaneListSwitch("Download over mobile data", mobileData, { mobileData = it })
        PaneListRow("Text size", value = "Medium", onClick = { scope.launch { toasts.show("Text size opened") } })
        PaneStepper(servings, { servings = it }, 1..12, Modifier.fillMaxWidth().padding(horizontal = PaneSpace.l), label = "Servings")
    }
    Offline(toasts, state)
    Help()
    PaneListSection(title = "Try it") {
        PaneListRow("Sort recipes", detail = "Opens a sheet", onClick = onOpenSheet)
        PaneListRow("Cuisine", detail = "A long list in a sheet", value = state.cuisine, onClick = { state.choosingCuisine = true })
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

/** A download with a progress bar, a check that shows a spinner, and a row that explains in a popover. */
@Composable
private fun Offline(toasts: PaneToastState, state: ScreensState) {
    var downloaded by remember { mutableFloatStateOf(0f) }
    var downloading by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    LaunchedEffect(downloading) {
        while (downloading && downloaded < 1f) {
            delay(120)
            downloaded = (downloaded + 0.04f).coerceAtMost(1f)
        }
        if (downloading) {
            downloading = false
            toasts.show("24 recipes ready offline")
        }
    }
    LaunchedEffect(checking) {
        if (!checking) return@LaunchedEffect
        delay(2000)
        checking = false
        toasts.show("Recipes are up to date")
    }
    val stored = downloaded >= 1f
    PaneListSection(title = "Offline") {
        PaneListRow(
            label = "Offline recipes",
            detail = when {
                downloading -> "Downloading, ${(downloaded * 100).roundToInt()}%"
                stored -> "24 recipes on this phone"
                else -> "24 recipes, 18 MB"
            },
            trailing = {
                when {
                    downloading -> PaneButton("Stop", { downloading = false }, size = PaneButtonSize.Small)
                    stored -> PaneButton("Remove", { downloaded = 0f }, size = PaneButtonSize.Small)
                    else -> PaneButton("Download", { downloading = true }, size = PaneButtonSize.Small)
                }
            },
        )
        if (downloading || (downloaded > 0f && !stored)) {
            Box(Modifier.padding(horizontal = PaneSpace.l, vertical = PaneSpace.l)) { PaneProgressBar(downloaded) }
        }
        PaneListRow(
            label = "Check for updates",
            enabled = !checking,
            onClick = { checking = true },
            trailing = if (checking) ({ PaneSpinner() }) else null,
        )
        PaneListRow("What offline keeps", Modifier.paneAnchor(state.offline), onClick = { state.explaining = true })
    }
}

/** The bar that floats over the Screens page: a title bar, or a search bar while searching. */
@Composable
internal fun ScreensTopBar(backdrop: PaneBackdrop, bar: PaneTopBarState, state: ScreensState, onBack: () -> Unit, modifier: Modifier) {
    if (state.searching) {
        PaneSearchBar(
            query = state.query,
            onQueryChange = { state.query = it },
            backdrop = backdrop,
            modifier = modifier,
            placeholder = "Search settings",
            onClose = state::closeSearch,
            focusOnShow = true,
        )
        return
    }
    PaneTopBar(
        title = "Settings",
        backdrop = backdrop,
        state = bar,
        modifier = modifier,
        navigation = { PaneIconButton(Icons.back, "Back to components", onBack, style = PaneButtonStyle.Plain) },
        actions = {
            PaneIconButton(Icons.search, "Search settings", { state.searching = true }, style = PaneButtonStyle.Plain)
            PaneIconButton(
                Icons.more, "More", { state.menu = true },
                modifier = Modifier.paneAnchor(state.more),
                style = PaneButtonStyle.Plain,
            )
        },
    )
}

/** The menu, alert and popover of the Screens page, drawn over everything else. */
@Composable
internal fun ScreensOverlays(backdrop: PaneBackdrop, state: ScreensState, toasts: PaneToastState, onSort: () -> Unit) {
    val scope = rememberCoroutineScope()
    PaneMenu(visible = state.menu, onDismiss = { state.menu = false }, anchor = state.more, backdrop = backdrop) {
        PaneMenuItem("Sort recipes", onSort, icon = Icons.sort)
        PaneMenuItem("Share list", { scope.launch { toasts.show("Sharing isn't part of this demo") } }, icon = Icons.share)
        PaneMenuItem("Export as PDF", {}, enabled = false)
        PaneMenuItem("Delete all recipes", { state.deleting = true }, icon = Icons.trash)
    }
    PaneMenu(visible = state.holding, onDismiss = { state.holding = false }, anchor = state.recipe, backdrop = backdrop) {
        val name = state.held
        PaneMenuItem("Rename", { scope.launch { toasts.show("Renaming isn't part of this demo") } })
        PaneMenuItem("Share recipe", { scope.launch { toasts.show("Sharing isn't part of this demo") } }, icon = Icons.share)
        PaneMenuItem("Delete recipe", { state.saved.remove(name); scope.launch { toasts.show("$name deleted") } }, icon = Icons.trash)
    }
    PanePopover(visible = state.explaining, onDismiss = { state.explaining = false }, anchor = state.offline, backdrop = backdrop) {
        BasicText(
            text = "Downloaded recipes open without a connection, with their photos and timers.",
            style = PaneTheme.type.body.copy(color = PaneTheme.colors.ink),
            modifier = Modifier.padding(bottom = PaneSpace.m),
        )
        PaneButton("Got it", { state.explaining = false }, size = PaneButtonSize.Small)
    }
    PaneAlert(
        visible = state.deleting,
        title = "Delete all recipes?",
        message = "This removes 24 saved recipes from this phone. You can't undo it.",
        confirmLabel = "Delete recipes",
        onConfirm = {
            state.deleting = false
            scope.launch { toasts.show("Recipes deleted") }
        },
        onDismiss = { state.deleting = false },
        dismissLabel = "Keep recipes",
        destructive = true,
        backdrop = backdrop,
    )
    CuisineSheet(state, backdrop)
}

private val Cuisines = listOf(
    "Chinese", "Ethiopian", "French", "Greek", "Indian", "Indonesian", "Italian", "Japanese", "Korean", "Lebanese",
    "Mexican", "Moroccan", "Peruvian", "Persian", "Spanish", "Thai", "Turkish", "Vietnamese",
)

/** A sheet longer than the screen: the list scrolls, and pulling down at its top drags the sheet. */
@Composable
private fun CuisineSheet(state: ScreensState, backdrop: PaneBackdrop) {
    PaneSheet(visible = state.choosingCuisine, onDismiss = { state.choosingCuisine = false }, backdrop = backdrop) {
        BasicText(
            text = "Cuisine",
            style = PaneTheme.type.title.copy(color = PaneTheme.colors.ink),
            modifier = Modifier.padding(bottom = PaneSpace.m),
        )
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            PaneListSection {
                Cuisines.forEach { name ->
                    val chosen = name == state.cuisine
                    PaneListRow(
                        label = name,
                        onClick = {
                            state.cuisine = name
                            state.choosingCuisine = false
                        },
                        trailing = if (chosen) {
                            { Image(Icons.check, "Chosen", colorFilter = ColorFilter.tint(PaneTheme.colors.accentInk)) }
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }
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

private val Questions = listOf(
    "How do I scale a recipe?" to "Open the recipe and change the servings. Every amount changes to match, and the cooking times stay the same.",
    "Can I cook without a connection?" to "Yes. Recipes you open are kept for a week, and anything you save stays until you remove it. Timers and steps work offline.",
    "Where do my notes go?" to "Notes for the cook stay with the recipe on this phone. They are not shared when you send the recipe to someone.",
)

/** Questions that open to show their answers, one at a time. */
@Composable
private fun Help() {
    var open by remember { mutableStateOf<Int?>(null) }
    PaneListSection(title = "Help") {
        Questions.forEachIndexed { i, (question, answer) ->
            PaneListExpandable(question, open == i, { open = if (it) i else null }) {
                BasicText(answer, style = PaneTheme.type.body.copy(color = PaneTheme.colors.inkMuted))
            }
        }
    }
}
