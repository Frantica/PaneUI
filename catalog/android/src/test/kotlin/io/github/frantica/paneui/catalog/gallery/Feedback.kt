package io.github.frantica.paneui.catalog.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.PaneAlert
import io.github.frantica.paneui.PaneAvatar
import io.github.frantica.paneui.PaneAvatarSize
import io.github.frantica.paneui.PaneBanner
import io.github.frantica.paneui.PaneBannerKind
import io.github.frantica.paneui.PaneButton
import io.github.frantica.paneui.PaneButtonSize
import io.github.frantica.paneui.PaneButtonStyle
import io.github.frantica.paneui.PaneEmptyState
import io.github.frantica.paneui.PaneIconButton
import io.github.frantica.paneui.PaneListRow
import io.github.frantica.paneui.PaneListSection
import io.github.frantica.paneui.PanePlaceholderLines
import io.github.frantica.paneui.PanePopover
import io.github.frantica.paneui.PaneProgressBar
import io.github.frantica.paneui.PanePullRefresh
import io.github.frantica.paneui.PaneSpinner
import io.github.frantica.paneui.PaneTheme
import io.github.frantica.paneui.PaneToastHost
import io.github.frantica.paneui.PaneTooltipBox
import io.github.frantica.paneui.paneAnchor
import io.github.frantica.paneui.panePlaceholder
import io.github.frantica.paneui.rememberPaneAnchor
import io.github.frantica.paneui.rememberPaneToastState
import io.github.frantica.paneui.tokens.PaneGap
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace

private const val Wide = 360

internal fun feedback() = listOf(
    Entry(
        id = "alert",
        name = "Alert",
        call = "PaneAlert",
        group = "Feedback",
        summary = "Asks before something that matters, over a dimmed page. Tapping around it does nothing; back cancels. Its buttons sit side by side when both labels fit, otherwise stacked.",
        code = """
            PaneAlert(
                visible = deleting,
                title = "Delete all recipes?",
                message = "This removes 24 saved recipes from this phone. You can't undo it.",
                confirmLabel = "Delete recipes",
                onConfirm = { deleteAll(); deleting = false },
                onDismiss = { deleting = false },
                destructive = true,
                backdrop = backdrop,
            )
        """,
        params = listOf(
            "visible" to "Whether it shows.",
            "title / message" to "The question, and what happens if they say yes.",
            "confirmLabel" to "Says what happens, such as \"Delete recipes\", never \"OK\".",
            "dismissLabel" to "\"Cancel\" by default; null for a single button.",
            "onConfirm / onDismiss" to "The two answers. Back calls onDismiss.",
            "destructive" to "Draws the confirm button red.",
            "backdrop" to "What the glass shows through. Without one the alert is solid.",
        ),
        shots = listOf(
            still("Destructive", width = Wide.dp, height = 380.dp, padded = false) {
                PaneAlert(
                    true, "Delete all recipes?", "Delete recipes", {}, {},
                    message = "This removes 24 saved recipes from this phone. You can't undo it.",
                    destructive = true, backdrop = backdrop,
                )
            },
            still("Long labels stack", width = Wide.dp, height = 380.dp, padded = false) {
                PaneAlert(
                    true, "Download 24 recipes?", "Download over mobile data", {}, {},
                    message = "The photos and videos add up to 180 MB.",
                    dismissLabel = "Wait for Wi-Fi", backdrop = backdrop,
                )
            },
            motion("Open and close", width = Wide.dp, height = 380.dp, padded = false, script = {
                pause(400); step(1); pause(1400); step(0); pause(800)
            }) {
                PaneAlert(
                    step == 1, "Delete all recipes?", "Delete recipes", {}, {},
                    message = "This removes 24 saved recipes from this phone. You can't undo it.",
                    destructive = true, backdrop = backdrop,
                )
            },
        ),
    ),
    Entry(
        id = "toast",
        name = "Toast",
        call = "PaneToastHost",
        group = "Feedback",
        summary = "A brief glass note near the bottom of the screen after something happened, with an optional action. It leaves on its own, or with a swipe down. One shows at a time.",
        code = """
            val toasts = rememberPaneToastState()
            val scope = rememberCoroutineScope()

            PaneButton("Save recipe", {
                scope.launch {
                    if (toasts.show("Recipe saved", action = "Undo")) unsave()
                }
            })

            // Above the tab bar, in the screen's root Box.
            PaneToastHost(toasts, backdrop, Modifier.align(Alignment.BottomCenter))
        """,
        params = listOf(
            "state" to "A PaneToastState. Its suspending show(message, action) returns true if the action was tapped.",
            "backdrop" to "What the glass shows through.",
            "tier" to "The glass; defaults to the theme's tier.",
        ),
        shots = listOf(
            still("With an action", width = Wide.dp, height = 140.dp, padded = false) {
                ToastStage(this, show = true)
            },
            motion("Arrive and swipe away", width = Wide.dp, height = 140.dp, padded = false, script = {
                pause(400); step(1); pause(1500); drag("toast", 0f, 70f, 300, fx = 0.3f); pause(900)
            }) {
                ToastStage(this, show = step == 1)
            },
        ),
    ),
    Entry(
        id = "banner",
        name = "Banner",
        call = "PaneBanner",
        group = "Feedback",
        summary = "A note inside the page about its state: information, success, a warning or an error. The drawn mark and the title carry the kind, never colour alone. It can hold an action and a dismiss button.",
        code = """
            PaneBanner(
                message = "Two recipes need an update to open offline.",
                kind = PaneBannerKind.Warning,
                title = "Offline recipes",
                action = "Update recipes",
                onAction = { update() },
                onDismiss = { hidden = true },
            )
        """,
        params = listOf(
            "message" to "What to know.",
            "kind" to "Info (default), Success, Warning or Error. Errors are announced at once.",
            "title" to "An optional heading in the kind's colour.",
            "action / onAction" to "An optional button under the text.",
            "onDismiss" to "Adds a close button.",
            "visible" to "False shrinks it away.",
        ),
        shots = listOf(
            still("Kinds", width = Wide.dp) {
                Down {
                    PaneBanner("Prices are shown in euros.", Modifier.fillMaxWidth())
                    PaneBanner("Your list is on every device now.", Modifier.fillMaxWidth(), kind = PaneBannerKind.Success)
                    PaneBanner("The oven timer is off.", Modifier.fillMaxWidth(), kind = PaneBannerKind.Warning)
                    PaneBanner("The recipe could not be saved.", Modifier.fillMaxWidth(), kind = PaneBannerKind.Error)
                }
            },
            still("Title, action and dismiss", width = Wide.dp) {
                PaneBanner(
                    "Two recipes need an update to open offline.", Modifier.fillMaxWidth(),
                    kind = PaneBannerKind.Warning, title = "Offline recipes", action = "Update recipes", onAction = {}, onDismiss = {},
                )
            },
            motion("Dismiss", width = Wide.dp, height = 200.dp, script = {
                pause(800); step(1); pause(900); step(0); pause(900)
            }) {
                Down {
                    PaneBanner(
                        "Two recipes need an update to open offline.", Modifier.fillMaxWidth(),
                        kind = PaneBannerKind.Warning, title = "Offline recipes", onDismiss = {}, visible = step == 0,
                    )
                    Note("Recipes")
                }
            },
        ),
    ),
    Entry(
        id = "tooltip",
        name = "Tooltip",
        call = "PaneTooltipBox",
        group = "Feedback",
        summary = "A short line shown while something is held, above it or below when there is no room. It reads on anything, and the hold doesn't click what is under it.",
        code = """
            PaneTooltipBox("Prices update every morning") {
                BasicText("Today's prices")
            }
        """,
        params = listOf(
            "text" to "The line to show.",
            "content" to "What carries the tooltip.",
        ),
        shots = listOf(
            still("Held", width = 300.dp, height = 140.dp, script = { down("t"); pause(900) }) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    PaneTooltipBox("Prices update every morning", Modifier.target("t")) {
                        BasicText("Today's prices", Modifier.padding(PaneSpace.m), style = PaneTheme.type.body.copy(color = PaneTheme.colors.accentInk))
                    }
                }
            },
        ),
    ),
    Entry(
        id = "popover",
        name = "Popover",
        call = "PanePopover",
        group = "Feedback",
        summary = "A small floating panel that explains something, opened from what it explains. It grows out of its anchor, and a tap elsewhere or back closes it.",
        code = """
            val offline = rememberPaneAnchor()

            PaneIconButton(infoIcon, "About offline recipes", { explaining = true }, Modifier.paneAnchor(offline))

            PanePopover(visible = explaining, onDismiss = { explaining = false }, anchor = offline, backdrop = backdrop) {
                BasicText("Downloaded recipes open without a connection, with their photos and timers.")
                PaneButton("Got it", { explaining = false }, size = PaneButtonSize.Small)
            }
        """,
        params = listOf(
            "visible / onDismiss" to "Whether it shows, and the request to close.",
            "anchor" to "The PaneAnchor it opens from.",
            "backdrop" to "What the glass shows through.",
            "content" to "A column of what it says.",
        ),
        shots = listOf(
            still("Open", width = 340.dp, height = 260.dp) {
                val anchor = rememberPaneAnchor()
                Box(Modifier.fillMaxSize()) {
                    PaneIconButton(Icons.info, "About offline recipes", {}, Modifier.paneAnchor(anchor), style = PaneButtonStyle.Plain)
                    PanePopover(true, {}, anchor, backdrop = backdrop) {
                        BasicText(
                            "Downloaded recipes open without a connection, with their photos and timers.",
                            Modifier.padding(bottom = PaneSpace.m),
                            style = PaneTheme.type.body.copy(color = PaneTheme.colors.ink),
                        )
                        PaneButton("Got it", {}, size = PaneButtonSize.Small)
                    }
                }
            },
        ),
    ),
    Entry(
        id = "progress-bar",
        name = "Progress bar",
        call = "PaneProgressBar",
        group = "Feedback",
        summary = "How far along a task is. A change settles without bounce. With no progress known, a piece sweeps across: one of only two endless animations in PaneUI.",
        code = """
            PaneProgressBar(progress = 0.4f, modifier = Modifier.fillMaxWidth())

            // Waiting, with no end known
            PaneProgressBar(progress = null)
        """,
        params = listOf(
            "progress" to "From 0 to 1, or null while the amount isn't known.",
        ),
        shots = listOf(
            still("Progress", width = Wide.dp) {
                Down {
                    PaneProgressBar(0.25f, Modifier.fillMaxWidth())
                    PaneProgressBar(0.7f, Modifier.fillMaxWidth())
                }
            },
            motion("Waiting", width = Wide.dp, script = { pause(2000) }) {
                PaneProgressBar(null, Modifier.fillMaxWidth())
            },
        ),
    ),
    Entry(
        id = "spinner",
        name = "Spinner",
        call = "PaneSpinner",
        group = "Feedback",
        summary = "Turns while something loads in a small space, such as a button or a row. It is the other endless animation, and stays still with reduced motion.",
        code = """
            PaneSpinner()
        """,
        params = listOf(
            "modifier" to "Size and place it; it takes a control's size by default.",
        ),
        shots = listOf(
            motion("Turning", script = { pause(1000) }) {
                Across {
                    PaneSpinner()
                    Note("Downloading recipes")
                }
            },
        ),
    ),
    Entry(
        id = "pull-refresh",
        name = "Pull to refresh",
        call = "PanePullRefresh",
        group = "Feedback",
        summary = "Pull down at the top of a page to refresh it. The indicator slides over the page, which stays put, and turns until refreshing ends. Screen readers get a Refresh action.",
        code = """
            PanePullRefresh(
                refreshing = refreshing,
                onRefresh = { scope.launch { refreshing = true; reload(); refreshing = false } },
            ) {
                Column(Modifier.verticalScroll(rememberScrollState())) { Recipes() }
            }
        """,
        params = listOf(
            "refreshing" to "True while the refresh runs; the indicator turns.",
            "onRefresh" to "Called when the pull passes the threshold and is let go.",
            "enabled" to "False turns the gesture off.",
            "indicatorPadding" to "Moves the indicator down, below a floating top bar.",
            "content" to "The scrolling page.",
        ),
        shots = listOf(
            motion("Pull and refresh", width = Wide.dp, height = 320.dp, padded = false, script = {
                pause(400); drag("page", 0f, 160f, 600, fy = 0.2f); pause(1500); step(1); pause(900); step(0)
            }) {
                var refreshing by remember { mutableStateOf(false) }
                LaunchedEffect(step) { if (step == 1) refreshing = false }
                PanePullRefresh(refreshing, { refreshing = true }, Modifier.fillMaxSize().target("page")) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(PaneSpace.l)) {
                        PaneListSection(Modifier.fillMaxWidth(), title = "Today") {
                            PaneListRow("Lemon tart", detail = "35 minutes")
                            PaneListRow("Mushroom risotto", detail = "50 minutes")
                            PaneListRow("Green curry", detail = "30 minutes")
                        }
                    }
                }
            },
        ),
    ),
    Entry(
        id = "empty-state",
        name = "Empty state",
        call = "PaneEmptyState",
        group = "Feedback",
        summary = "Fills a page or list that has nothing to show yet, says why, and offers the next step. It centres in the width it gets.",
        code = """
            PaneEmptyState(
                title = "No saved recipes",
                message = "Save a recipe to find it here, even offline.",
                icon = heartIcon,
                action = "Browse recipes",
                onAction = { browse() },
            )
        """,
        params = listOf(
            "title" to "What's missing.",
            "message" to "How to fill it.",
            "icon" to "An optional icon above.",
            "action / onAction" to "An optional button for the next step.",
        ),
        shots = listOf(
            still("With an action", width = Wide.dp) {
                PaneEmptyState(
                    "No saved recipes", Modifier.fillMaxWidth(),
                    message = "Save a recipe to find it here, even offline.", icon = Icons.heart, action = "Browse recipes", onAction = {},
                )
            },
        ),
    ),
    Entry(
        id = "placeholder",
        name = "Placeholder",
        call = "Modifier.panePlaceholder",
        group = "Feedback",
        summary = "Holds the shape of content that is still loading, then fades into it. It stays still: no shimmer, because only waiting indicators may loop.",
        code = """
            Row {
                PaneAvatar(name, Modifier.panePlaceholder(visible = loading, radius = PaneRadius.capsule(PaneSize.control)))
                PanePlaceholderLines(visible = loading, lines = 2) {
                    Column { BasicText(name); BasicText(role) }
                }
            }
        """,
        params = listOf(
            "visible" to "True while loading; false fades the shape into the content.",
            "radius" to "The shape's corner; a mark's corner by default.",
            "description" to "What screen readers hear for the group, such as \"Loading recipes\". Give it once per group.",
            "PanePlaceholderLines" to "Bars standing in for lines of text, alone or around the content they hold.",
        ),
        shots = listOf(
            still("Loading", width = Wide.dp) {
                PlaceholderCard(loading = true)
            },
            motion("Content arrives", width = Wide.dp, script = {
                pause(800); step(1); pause(1000); step(0); pause(300)
            }) {
                PlaceholderCard(loading = step == 0)
            },
        ),
    ),
)

@Composable
private fun ToastStage(stage: Stage, show: Boolean) = with(stage) {
    val toasts = rememberPaneToastState()
    LaunchedEffect(show) { if (show) toasts.show("Recipe saved", action = "Undo") }
    Box(Modifier.fillMaxSize()) {
        PaneToastHost(toasts, backdrop, Modifier.align(Alignment.BottomCenter).padding(PaneSpace.l).target("toast"))
    }
}

@Composable
private fun PlaceholderCard(loading: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(PaneGap.item), verticalAlignment = Alignment.CenterVertically) {
        PaneAvatar("Ana Lima", Modifier.panePlaceholder(loading, radius = PaneRadius.capsule(PaneSize.bar)), size = PaneAvatarSize.Large)
        PanePlaceholderLines(loading, Modifier.width(220.dp), lines = 2, description = "Loading cook") {
            Column(verticalArrangement = Arrangement.spacedBy(PaneGap.text)) {
                BasicText("Ana Lima", style = PaneTheme.type.headline.copy(color = PaneTheme.colors.ink))
                BasicText("Shared 12 recipes this week", style = PaneTheme.type.body.copy(color = PaneTheme.colors.inkMuted))
            }
        }
    }
}
