package io.github.frantica.paneui.catalog

import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.PanePlaceholderLines
import io.github.frantica.paneui.panePlaceholder
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.Color
import io.github.frantica.paneui.PaneAvatarStack
import io.github.frantica.paneui.PaneAvatarSize
import io.github.frantica.paneui.PaneAvatar
import androidx.compose.runtime.mutableStateOf
import io.github.frantica.paneui.PaneButtonStyle
import io.github.frantica.paneui.PaneBannerKind
import io.github.frantica.paneui.PaneBanner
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
        PaneBadge(count = 7)
        PaneBadge(count = 250)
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

/** One banner of each kind: a sync that fails until you try again, and a warning you can close. */
@Composable
internal fun Banners() {
    var synced by remember { mutableStateOf(false) }
    var warned by remember { mutableStateOf(true) }
    Section("Banner")
    Note("Stays in the page until it is dealt with")
    PaneBanner(
        message = "Prices are shown per serving, in your currency.",
    )
    if (synced) {
        PaneBanner(
            message = "Your 12 recipes are on all your devices.",
            kind = PaneBannerKind.Success,
            title = "Recipes synced",
            onDismiss = { synced = false },
        )
    } else {
        PaneBanner(
            message = "Check your connection, then try again. Your changes are kept on this phone.",
            kind = PaneBannerKind.Error,
            title = "Recipes couldn't sync",
            action = "Try again",
            onAction = { synced = true },
        )
    }
    PaneBanner(
        message = "Remove old photos or videos to keep saving recipes offline.",
        kind = PaneBannerKind.Warning,
        title = "Storage is nearly full",
        onDismiss = { warned = false },
        visible = warned,
    )
    if (!warned) PaneButton("Show the warning again", { warned = true }, style = PaneButtonStyle.Plain)
}

/** A made-up photo, a sun over a hill, so the catalog needs no image files. */
private class HillPhoto(private val sky: Color, private val sun: Color, private val hill: Color) : Painter() {
    override val intrinsicSize: Size = Size(120f, 80f)
    override fun DrawScope.onDraw() {
        drawRect(sky)
        drawCircle(sun, radius = size.minDimension * 0.2f, center = Offset(size.width * 0.62f, size.height * 0.38f))
        drawOval(hill, topLeft = Offset(-size.width * 0.2f, size.height * 0.6f), size = Size(size.width * 1.4f, size.height * 0.9f))
    }
}

/** People as initials or a picture, in three sizes, and a stack of who a recipe is shared with. */
@Composable
internal fun Avatars() {
    val photo = remember { HillPhoto(Color(0xFF7FA7C9), Color(0xFFF4D58D), Color(0xFF4E7A4A)) }
    val cooks = listOf("Ana Ruiz", "Ben Ode", "Chloe Park", "Dev Shah", "Eli Moss", "Femi Bello")
    Section("Avatar")
    Note("Initials, a picture, and someone with no name yet")
    Row(horizontalArrangement = Arrangement.spacedBy(PaneSpace.m), verticalAlignment = Alignment.CenterVertically) {
        PaneAvatar("Alex Rivera", size = PaneAvatarSize.Large)
        PaneAvatar("Sam Lee", size = PaneAvatarSize.Large, picture = photo)
        PaneAvatar("", size = PaneAvatarSize.Large, description = "Guest")
        PaneAvatar("Mia Chen")
        PaneAvatar("jo", size = PaneAvatarSize.Small)
    }
    Note("Shared with ${cooks.size} cooks")
    PaneAvatarStack(cooks, pictures = mapOf("Ben Ode" to photo), max = 4)
}

/** A recipe that loads: still shapes where its cook, title and words will be, then the real thing. */
@Composable
internal fun Placeholders() {
    var loading by remember { mutableStateOf(true) }
    Section("Placeholder")
    Note(if (loading) "Loading, in the shape of what comes" else "Loaded")
    Row(horizontalArrangement = Arrangement.spacedBy(PaneSpace.m), verticalAlignment = Alignment.CenterVertically) {
        PaneAvatar(
            "Ana Ruiz",
            Modifier.panePlaceholder(loading, PaneRadius.capsule(PaneSize.control), description = "Loading recipe"),
        )
        Column(verticalArrangement = Arrangement.spacedBy(PaneSpace.xs)) {
            BasicText("Tomato soup", Modifier.panePlaceholder(loading), style = PaneTheme.type.headline.copy(color = PaneTheme.colors.ink))
            BasicText("By Ana Ruiz, 25 minutes", Modifier.panePlaceholder(loading), style = PaneTheme.type.caption.copy(color = PaneTheme.colors.inkMuted))
        }
    }
    if (loading) {
        PanePlaceholderLines(lines = 3)
    } else {
        BasicText(
            "Roast the tomatoes with garlic until they collapse, then blend with stock and a little cream. Finish with basil.",
            style = PaneTheme.type.body.copy(color = PaneTheme.colors.ink),
        )
    }
    PaneButton(if (loading) "Finish loading" else "Load again", { loading = !loading })
}
