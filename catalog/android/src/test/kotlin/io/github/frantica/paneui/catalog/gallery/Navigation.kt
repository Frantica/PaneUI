package io.github.frantica.paneui.catalog.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.PaneButton
import io.github.frantica.paneui.PaneButtonStyle
import io.github.frantica.paneui.PaneIconButton
import io.github.frantica.paneui.PaneNavRail
import io.github.frantica.paneui.PaneLargeTitle
import io.github.frantica.paneui.PaneListRow
import io.github.frantica.paneui.PaneListSection
import io.github.frantica.paneui.PaneListSwitch
import io.github.frantica.paneui.PaneOption
import io.github.frantica.paneui.PanePageIndicator
import io.github.frantica.paneui.PaneSegmented
import io.github.frantica.paneui.PaneSheet
import io.github.frantica.paneui.PaneTabBar
import io.github.frantica.paneui.PaneTheme
import io.github.frantica.paneui.PaneTopBar
import io.github.frantica.paneui.glass.paneBackdrop
import io.github.frantica.paneui.glass.PaneBackdrop
import io.github.frantica.paneui.glass.rememberPaneBackdrop
import io.github.frantica.paneui.paneScrollEdge
import io.github.frantica.paneui.rememberPaneTopBarState
import io.github.frantica.paneui.tokens.PaneGap
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace

private val Rail = listOf(
    PaneOption("Library", Icons.grid),
    PaneOption("Places", Icons.map),
    PaneOption("Search", Icons.search),
    PaneOption("Messages", Icons.chat, badge = 2),
)

/** Where each rail item sits, as a share of the rail with a header and footer: 344 dp tall. */
private fun railItem(index: Int): Float = (60f + 28f + 56f * index) / 344f

@Composable
private fun StageRail(backdrop: PaneBackdrop, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) = PaneNavRail(
    backdrop = backdrop,
    items = Rail,
    selected = selected,
    onSelect = onSelect,
    header = { PaneIconButton(Icons.plus, "New album", {}) },
    footer = { PaneIconButton(Icons.settings, "Settings", {}, style = PaneButtonStyle.Plain) },
    modifier = modifier,
)

private val Tabs = listOf(
    PaneOption("Home", Icons.home),
    PaneOption("Search", Icons.search),
    PaneOption("Saved", Icons.heart, badge = 3),
    PaneOption("Profile", Icons.user),
)

internal fun navigation() = listOf(
    Entry(
        id = "tab-bar",
        name = "Tab bar",
        call = "PaneTabBar",
        group = "Navigation",
        summary = "The app's top-level places, in a glass capsule floating over the bottom of the screen. The chosen tab wears the accent in glass. Up to five tabs fit without cutting labels.",
        code = """
            PaneTabBar(
                backdrop = backdrop,
                tabs = listOf(
                    PaneOption("Home", homeIcon),
                    PaneOption("Search", searchIcon),
                    PaneOption("Saved", heartIcon, badge = 3),
                    PaneOption("Profile", userIcon),
                ),
                selected = tab,
                onSelect = { tab = it },
            )
        """,
        params = listOf(
            "backdrop" to "What the glass shows through: the PaneBackdrop recorded from the page.",
            "tabs" to "PaneOption labels with icons, and an optional badge or dot.",
            "selected / onSelect" to "The chosen tab's index, and the change.",
            "tier" to "The glass; defaults to the theme's tier.",
        ),
        shots = listOf(
            still("Four tabs", width = 380.dp) {
                PaneTabBar(backdrop, Tabs, 0, {}, Modifier.fillMaxWidth())
            },
            motion("Choose", width = 380.dp, script = {
                pause(400); tap("t", fx = 0.37f); pause(800); tap("t", fx = 0.88f); pause(800); tap("t", fx = 0.12f); pause(800)
            }) {
                var tab by remember { mutableIntStateOf(0) }
                PaneTabBar(backdrop, Tabs, tab, { tab = it }, Modifier.fillMaxWidth().target("t"))
            },
        ),
    ),
    Entry(
        id = "nav-rail",
        name = "Navigation rail",
        call = "PaneNavRail",
        group = "Navigation",
        summary = "The tab bar of wide screens: a slim glass capsule of icons down the side. The chosen item wears the accent in glass, and an item names itself beside its icon on hover, keyboard focus or a hold.",
        code = """
            PaneNavRail(
                backdrop = backdrop,
                items = listOf(
                    PaneOption("Library", gridIcon),
                    PaneOption("Places", mapIcon),
                    PaneOption("Search", searchIcon),
                    PaneOption("Messages", chatIcon, badge = 2),
                ),
                selected = place,
                onSelect = { place = it },
                header = { PaneIconButton(plusIcon, "New album", { create() }) },
                footer = { PaneIconButton(settingsIcon, "Settings", { openSettings() }, style = PaneButtonStyle.Plain) },
                modifier = Modifier.fillMaxHeight().padding(16.dp),
            )
        """,
        params = listOf(
            "items" to "PaneOption labels with icons, and an optional badge or dot. Only the icons show; the labels are for screen readers and tooltips.",
            "selected / onSelect" to "The chosen item's index, and the change.",
            "header" to "Above the items, such as a button that starts something new.",
            "footer" to "Below the items, at the bottom once the rail is stretched, such as settings or the account.",
        ),
        shots = listOf(
            still("Header, items and footer", width = 120.dp, height = 400.dp) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { StageRail(backdrop, 0, {}) }
            },
            motion("Choose", width = 120.dp, height = 400.dp, script = {
                pause(400); tap("r", fy = railItem(1)); pause(800); tap("r", fy = railItem(3)); pause(800); tap("r", fy = railItem(0)); pause(800)
            }) {
                var place by remember { mutableIntStateOf(0) }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { StageRail(backdrop, place, { place = it }, Modifier.target("r")) }
            },
            still("Stretched: the footer moves to the bottom", width = 120.dp, height = 520.dp) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { StageRail(backdrop, 2, {}, Modifier.fillMaxHeight().padding(vertical = PaneSpace.l)) }
            },
        ),
    ),
    Entry(
        id = "top-bar",
        name = "Top bar",
        call = "PaneTopBar",
        group = "Navigation",
        summary = "A glass capsule at the top of a screen with a centred title, a way back and a few actions. With a PaneTopBarState, its title fades in as the large title slides under it.",
        code = """
            PaneTopBar(
                title = "Settings",
                backdrop = backdrop,
                navigation = { PaneIconButton(backIcon, "Back", { goBack() }, style = PaneButtonStyle.Plain) },
                actions = {
                    PaneIconButton(searchIcon, "Search settings", { search() }, style = PaneButtonStyle.Plain)
                    PaneIconButton(moreIcon, "More", { openMenu() }, style = PaneButtonStyle.Plain)
                },
            )
        """,
        params = listOf(
            "title" to "The screen's name.",
            "backdrop" to "What the glass shows through.",
            "state" to "Shared with PaneLargeTitle, so the bar's title shows only once the large one is under the bar.",
            "navigation" to "Usually a Plain back button.",
            "actions" to "Plain icon buttons at the end.",
            "tier" to "The glass; defaults to the theme's tier.",
        ),
        shots = listOf(
            still("Title and actions", width = 380.dp) {
                PaneTopBar(
                    "Settings", backdrop, Modifier.fillMaxWidth(),
                    navigation = { PaneIconButton(Icons.back, "Back", {}, style = PaneButtonStyle.Plain) },
                    actions = {
                        PaneIconButton(Icons.search, "Search settings", {}, style = PaneButtonStyle.Plain)
                        PaneIconButton(Icons.more, "More", {}, style = PaneButtonStyle.Plain)
                    },
                )
            },
            still("Title only", width = 380.dp) {
                PaneTopBar("Saved recipes", backdrop, Modifier.fillMaxWidth())
            },
        ),
    ),
    Entry(
        id = "large-title",
        name = "Large title",
        call = "PaneLargeTitle",
        group = "Navigation",
        summary = "The screen's name in large type at the top of its content. As it scrolls under the top bar, the bar's own title fades in.",
        code = """
            val bar = rememberPaneTopBarState()

            Column(Modifier.verticalScroll(rememberScrollState())) {
                PaneLargeTitle("Settings", bar)
                // The rest of the page
            }
            PaneTopBar(title = "Settings", backdrop = backdrop, state = bar)
        """,
        params = listOf(
            "text" to "The screen's name, the same as the top bar's title.",
            "state" to "The PaneTopBarState shared with the top bar.",
        ),
        shots = listOf(
            motion("Scroll under the bar", width = 360.dp, height = 360.dp, padded = false, script = {
                pause(500); drag("page", 0f, -110f, 700, fy = 0.8f); pause(1100); drag("page", 0f, 110f, 700, fy = 0.3f); pause(900)
            }) {
                TitleStage(this)
            },
        ),
    ),
    Entry(
        id = "page-indicator",
        name = "Page indicator",
        call = "PanePageIndicator",
        group = "Navigation",
        summary = "Dots for the pages of a pager. The current dot stretches and wears the accent in glass, and the capsule slides between dots as the pager moves. A tap on either half steps one page.",
        code = """
            val pager = rememberPagerState { tips.size }

            HorizontalPager(pager) { page -> Tip(tips[page]) }
            PanePageIndicator(pager)
        """,
        params = listOf(
            "state" to "A PagerState to follow. The other overload takes pageCount, page and onPageChange.",
            "description" to "What screen readers hear, \"Page 2 of 5\" by default.",
            "tier" to "The glass of the current dot.",
        ),
        shots = listOf(
            still("Five pages") {
                PanePageIndicator(5, 1)
            },
            motion("Step through", script = {
                pause(400)
                for (i in 1..4) { step(i); pause(600) }
                step(0); pause(900)
            }) {
                PanePageIndicator(5, step)
            },
        ),
    ),
    Entry(
        id = "sheet",
        name = "Sheet",
        call = "PaneSheet",
        group = "Navigation",
        summary = "A panel that rises from the bottom over a dimmed page, for a short task. Drag it down or tap outside to close it; a list inside scrolls first.",
        code = """
            // Last in the screen's root Box, so it draws over everything.
            PaneSheet(visible = sorting, onDismiss = { sorting = false }, backdrop = backdrop) {
                BasicText("Sort recipes", style = PaneTheme.type.title)
                PaneSegmented(listOf("Newest", "Quickest", "Popular").map { PaneOption(it) }, order, { order = it })
                PaneButton("Show recipes", { sorting = false }, Modifier.fillMaxWidth(), style = PaneButtonStyle.Prominent)
            }
        """,
        params = listOf(
            "visible" to "Whether it is open.",
            "onDismiss" to "Called when a drag, a tap outside or back asks it to close.",
            "backdrop" to "What the glass shows through. Without one the sheet is solid.",
            "content" to "A column of the sheet's content.",
        ),
        shots = listOf(
            still("Open", width = 360.dp, height = 400.dp, padded = false) {
                SheetStage(this, open = true)
            },
            motion("Open and close", width = 360.dp, height = 400.dp, padded = false, script = {
                pause(400); step(1); pause(1300); step(0); pause(900)
            }) {
                SheetStage(this, open = step == 1)
            },
        ),
    ),
)

@Composable
private fun TitleStage(stage: Stage) = with(stage) {
    val bar = rememberPaneTopBarState()
    val page = rememberPaneBackdrop()
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .paneBackdrop(page)
                .background(PaneTheme.colors.background)
                .paneScrollEdge(PaneTheme.colors.background, top = PaneSize.topBar + PaneSpace.s)
                .target("page")
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PaneSpace.l)
                .padding(top = PaneSize.topBar + PaneSpace.l, bottom = PaneGap.page),
            verticalArrangement = Arrangement.spacedBy(PaneGap.item),
        ) {
            PaneLargeTitle("Settings", bar)
            PaneListSection(title = "Kitchen") {
                PaneListSwitch("Keep the screen on", true, {})
                PaneListRow("Units", value = "Metric", onClick = {})
                PaneListRow("Oven", value = "Fan", onClick = {})
            }
            PaneListSection(title = "Account") {
                PaneListRow("Name", value = "Ana")
                PaneListRow("Saved recipes", value = "24", onClick = {})
                PaneListRow("Sign out", onClick = {})
            }
        }
        PaneTopBar(
            "Settings", page, Modifier.align(Alignment.TopCenter).padding(horizontal = PaneSpace.l, vertical = PaneSpace.s), state = bar,
            navigation = { PaneIconButton(Icons.back, "Back", {}, style = PaneButtonStyle.Plain) },
        )
    }
}

@Composable
private fun SheetStage(stage: Stage, open: Boolean) = with(stage) {
    var order by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize()) {
        PaneSheet(visible = open, onDismiss = {}, backdrop = backdrop) {
            BasicText(
                "Sort recipes",
                Modifier.padding(bottom = PaneSpace.m),
                style = PaneTheme.type.title.copy(color = PaneTheme.colors.ink),
            )
            PaneSegmented(listOf("Newest", "Quickest", "Popular").map { PaneOption(it) }, order, { order = it }, Modifier.fillMaxWidth())
            Box(Modifier.padding(top = PaneGap.section)) {
                PaneButton("Show recipes", {}, Modifier.fillMaxWidth(), style = PaneButtonStyle.Prominent)
            }
        }
    }
}
