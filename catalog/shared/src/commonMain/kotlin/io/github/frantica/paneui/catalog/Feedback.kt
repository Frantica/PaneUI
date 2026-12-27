package io.github.frantica.paneui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.frantica.paneui.PaneBadge
import io.github.frantica.paneui.PanePageIndicator
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.tokens.PaneRadius
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import io.github.frantica.paneui.PaneBadgeBox
import io.github.frantica.paneui.PaneButton
import io.github.frantica.paneui.PaneButtonSize
import io.github.frantica.paneui.PaneEmptyState
import io.github.frantica.paneui.PaneIconButton
import io.github.frantica.paneui.PaneProgressBar
import io.github.frantica.paneui.PaneSpinner
import io.github.frantica.paneui.PaneTheme
import io.github.frantica.paneui.PaneTooltipBox
import io.github.frantica.paneui.tokens.PaneSpace
import kotlin.math.roundToInt

@Composable
internal fun Progresses() {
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

@Composable
internal fun Badges() {
    var unread by remember { mutableIntStateOf(3) }
    Section("Badge and tooltip")
    Note("Hold an icon button to see its name")
    Row(horizontalArrangement = Arrangement.spacedBy(PaneSpace.s), verticalAlignment = Alignment.CenterVertically) {
        PaneBadgeBox(unread) { PaneIconButton(Icons.bell, "Notifications, $unread unread", { unread = 0 }) }
        PaneBadgeBox(0, dot = true) { PaneIconButton(Icons.heart, "Favourites, something new", {}) }
        PaneBadgeBox(120) { PaneIconButton(Icons.list, "Shopping list, 120 items", {}) }
        PaneButton("Add one", { unread++ }, size = PaneButtonSize.Small)
    }
    Note("On its own: a count, more than 99, and a dot")
    Row(horizontalArrangement = Arrangement.spacedBy(PaneSpace.m), verticalAlignment = Alignment.CenterVertically) {
        PaneBadge(7)
        PaneBadge(250)
        PaneBadge()
    }
    Note("Any content can carry a tooltip")
    PaneTooltipBox("Prices update every morning") {
        BasicText("Hold here", style = PaneTheme.type.body.copy(color = PaneTheme.colors.accentInk))
    }
}

@Composable
internal fun EmptyStates() {
    var saved by remember { mutableIntStateOf(0) }
    Section("Empty state")
    if (saved == 0) {
        PaneEmptyState(
            title = "No saved recipes",
            message = "Save a recipe to find it here, even offline.",
            icon = Icons.heart,
            action = "Save a recipe",
            onAction = { saved++ },
        )
    } else {
        Note("$saved saved")
        PaneButton("Clear saved recipes", { saved = 0 }, size = PaneButtonSize.Small)
    }
}

private val Tips = listOf(
    "Swipe a recipe" to "Delete or share it without opening it.",
    "Hold a recipe" to "Rename, share or delete it from a menu.",
    "Pull to refresh" to "Settings check for updates when you pull the page down.",
    "Pick a day" to "Tap the month to jump to any month and year.",
)

@Composable
internal fun ColumnScope.Pages() {
    val colors = PaneTheme.colors
    val pager = rememberPagerState { Tips.size }
    var step by remember { mutableIntStateOf(0) }
    Section("Page indicator")
    Note("Swipe the tips, or tap either side of the dots")
    HorizontalPager(pager, Modifier.fillMaxWidth(), pageSpacing = PaneSpace.m) { page ->
        val (title, body) = Tips[page]
        Column(
            Modifier
                .fillMaxWidth()
                .paneSurface(colors.raised, colors, PaneRadius.container, PaneGlassTier.Matte)
                .padding(PaneSpace.xl),
            verticalArrangement = Arrangement.spacedBy(PaneSpace.xs),
        ) {
            BasicText(title, style = PaneTheme.type.headline.copy(color = colors.ink))
            BasicText(body, style = PaneTheme.type.body.copy(color = colors.inkMuted), minLines = 2)
        }
    }
    PanePageIndicator(pager, Modifier.align(Alignment.CenterHorizontally))
    Note("Steps you move yourself: step ${step + 1} of 5")
    Row(horizontalArrangement = Arrangement.spacedBy(PaneSpace.s), verticalAlignment = Alignment.CenterVertically) {
        PaneButton("Back", { step-- }, size = PaneButtonSize.Small, enabled = step > 0)
        PanePageIndicator(5, step, onPageChange = { step = it })
        PaneButton("Next", { step++ }, size = PaneButtonSize.Small, enabled = step < 4)
    }
}
