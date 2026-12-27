package io.github.frantica.paneui.catalog

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.paneClearOfBars
import io.github.frantica.paneui.PaneButton
import io.github.frantica.paneui.PaneButtonSize
import io.github.frantica.paneui.PaneButtonStyle
import io.github.frantica.paneui.PaneIconButton
import io.github.frantica.paneui.PaneOption
import io.github.frantica.paneui.PanePullRefresh
import io.github.frantica.paneui.PaneSegmented
import io.github.frantica.paneui.PaneTabBar
import io.github.frantica.paneui.PaneTheme
import io.github.frantica.paneui.PaneToastHost
import io.github.frantica.paneui.rememberPaneToastState
import io.github.frantica.paneui.rememberPaneTopBarState
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneBackdrop
import io.github.frantica.paneui.glass.rememberPaneBackdrop
import io.github.frantica.paneui.glass.rememberPaneGlassTier
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.motion.PaneSpring
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import kotlin.math.roundToInt

private val springs = listOf(
    "snap" to PaneMotion.snap,
    "glide" to PaneMotion.glide,
    "emerge" to PaneMotion.emerge,
    "liquid" to PaneMotion.liquid,
    "settle" to PaneMotion.settle,
)

private enum class Page(val option: PaneOption) {
    Components(PaneOption("Components", Icons.components)),
    Inputs(PaneOption("Inputs", Icons.inputs)),
    Screens(PaneOption("Screens", Icons.screens, badge = 3)),
    Glass(PaneOption("Glass", Icons.glass)),
}

/** The demo app, shared by Android and iOS. */
@Composable
public fun Catalog() {
    var tier by rememberSaveable { mutableStateOf<PaneGlassTier?>(null) }
    val best = rememberPaneGlassTier()
    PaneTheme(accent = Color(0xFFFF5A1F), tier = tier ?: best) {
        var page by rememberSaveable { mutableStateOf(Page.Components) }
        val backdrop = rememberPaneBackdrop()
        val scrolls = Page.entries.map { rememberScrollState() }
        val bar = rememberPaneTopBarState()
        val toasts = rememberPaneToastState()
        val scope = rememberCoroutineScope()
        var sorting by rememberSaveable { mutableStateOf(false) }
        val screens = rememberScreensState()
        val inputs = rememberInputsState()
        // The tab bar and toasts stay at the bottom of the screen when the keyboard opens, behind it.
        val bottom = WindowInsets.safeDrawing.exclude(WindowInsets.ime)
        val top = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
        LaunchedEffect(screens.refreshing) {
            if (screens.refreshing) {
                delay(1500)
                // Shown apart, since turning refreshing off restarts this effect.
                scope.launch { toasts.show("Settings are up to date") }
                screens.refreshing = false
            }
        }
        Box(Modifier.fillMaxSize()) {
            PanePullRefresh(
                refreshing = screens.refreshing,
                onRefresh = { screens.refreshing = true },
                enabled = page == Page.Screens,
                // Below the floating top bar of the Screens page.
                indicatorPadding = top + PaneSize.topBar + PaneSpace.l,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .paneBackdrop(backdrop)
                        .background(PaneTheme.colors.background)
                        .verticalScroll(scrolls[page.ordinal])
                        // Focus and text fields scroll clear of the status bar, the top bar and the tab bar.
                        .paneClearOfBars(
                            top = top + if (page == Page.Screens) PaneSize.topBar + PaneSpace.l else PaneSpace.l,
                            bottom = bottom.asPaddingValues().calculateBottomPadding() + PaneSize.bar + PaneSpace.l,
                        )
                        .safeDrawingPadding()
                        .padding(PaneSpace.xl)
                        .padding(bottom = PaneSize.bar + PaneSpace.xl),
                    verticalArrangement = Arrangement.spacedBy(PaneSpace.m),
                ) {
                    when (page) {
                        Page.Components -> {
                            BasicText("PaneUI", style = PaneTheme.type.largeTitle.copy(color = PaneTheme.colors.ink))
                            Buttons()
                            Selectors()
                            Badges()
                            Pages()
                            Banners()
                            Avatars()
                            Placeholders()
                            Progresses()
                            EmptyStates()
                            Springs()
                        }
                        Page.Inputs -> InputsPage(inputs)
                        Page.Screens -> ScreensPage(bar, toasts, screens, onOpenSheet = { sorting = true })
                        Page.Glass -> GlassPage(best, tier, onTier = { tier = it })
                    }
                }
            }
            if (page == Page.Glass) DraggableGlass(backdrop)
            if (page == Page.Screens) {
                ScreensTopBar(
                    backdrop, bar, screens,
                    onBack = { page = Page.Components },
                    modifier = Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(horizontal = PaneSpace.l, vertical = PaneSpace.s),
                )
            }
            PaneToastHost(
                state = toasts,
                backdrop = backdrop,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(bottom)
                    .padding(horizontal = PaneSpace.l)
                    .padding(bottom = PaneSize.bar + PaneSpace.l + PaneSpace.s),
            )
            PaneTabBar(
                backdrop = backdrop,
                tabs = Page.entries.map { it.option },
                selected = page.ordinal,
                onSelect = { page = Page.entries[it] },
                modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(bottom).padding(PaneSpace.l),
            )
            SortSheet(
                visible = sorting,
                backdrop = backdrop,
                onDismiss = { sorting = false },
                onApply = {
                    sorting = false
                    scope.launch { toasts.show("Showing quickest recipes first") }
                },
            )
            if (page == Page.Inputs) InputsOverlays(backdrop, inputs)
            if (page == Page.Screens) ScreensOverlays(backdrop, screens, toasts, onSort = { sorting = true })
        }
    }
}

@Composable
private fun Buttons() {
    var saved by remember { mutableStateOf(false) }
    var liked by remember { mutableStateOf(false) }
    Section("Buttons")
    PaneButton(
        label = if (saved) "Changes saved" else "Save changes",
        onClick = { saved = !saved },
        style = PaneButtonStyle.Prominent,
        size = PaneButtonSize.Large,
        icon = Icons.check.takeIf { saved },
    )
    Line {
        PaneButton("Add photo", {}, icon = Icons.plus)
        PaneButton("Skip", {}, style = PaneButtonStyle.Plain)
        PaneIconButton(
            icon = Icons.heart,
            description = if (liked) "Remove from favourites" else "Add to favourites",
            onClick = { liked = !liked },
            style = if (liked) PaneButtonStyle.Prominent else PaneButtonStyle.Soft,
        )
        PaneIconButton(Icons.share, "Share", {})
    }
    Line {
        PaneButton("Follow", {}, style = PaneButtonStyle.Prominent, size = PaneButtonSize.Small)
        PaneButton("Message", {}, size = PaneButtonSize.Small)
        PaneButton("Unavailable", {}, size = PaneButtonSize.Small, enabled = false)
    }
}

@Composable
private fun Selectors() {
    var view by remember { mutableIntStateOf(0) }
    var range by remember { mutableIntStateOf(1) }
    var cuisine by remember { mutableIntStateOf(5) }
    Section("Segmented control")
    Note("As wide as its labels")
    PaneSegmented(
        options = listOf(PaneOption("List", Icons.list), PaneOption("Grid", Icons.grid), PaneOption("Map", Icons.map)),
        selected = view,
        onSelect = { view = it },
    )
    Note("Stretched to fill")
    PaneSegmented(listOf("Day", "Week", "Month").map { PaneOption(it) }, range, { range = it }, Modifier.fillMaxWidth())
    Note("Too many to fit: it scrolls and keeps the choice in view")
    PaneSegmented(
        listOf("Italian", "Mexican", "Japanese", "Indian", "Thai", "French", "Greek", "Korean").map { PaneOption(it) },
        cuisine,
        { cuisine = it },
        Modifier.fillMaxWidth(),
    )
    Note("Disabled")
    PaneSegmented(listOf(PaneOption("Public"), PaneOption("Private")), 0, {}, enabled = false)
}

@Composable
private fun Line(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PaneSpace.s),
        verticalArrangement = Arrangement.spacedBy(PaneSpace.s),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun Springs() {
    var atEnd by remember { mutableStateOf(false) }
    Section("Springs")
    springs.forEach { (name, spring) -> SpringLane(name, spring, atEnd) }
    PaneButton("Play all springs", { atEnd = !atEnd }, Modifier.fillMaxWidth())
}

@Composable
private fun SpringLane(name: String, spring: PaneSpring, atEnd: Boolean) {
    val progress by animateFloatAsState(if (atEnd) 1f else 0f, spring.spec())
    Note("$name, ${spring.response} s, damping ${spring.damping}")
    // The end inset leaves room for overshoot.
    BoxWithConstraints(Modifier.fillMaxWidth().padding(end = PaneSpace.xl)) {
        val travel = constraints.maxWidth
        val dot = 20.dp
        Box(
            Modifier
                .offset { IntOffset((progress * (travel - dot.roundToPx())).roundToInt(), 0) }
                .size(dot)
                .background(PaneTheme.colors.accent, CircleShape),
        )
    }
}

@Composable
internal fun Section(title: String) {
    BasicText(
        text = title,
        modifier = Modifier.padding(top = PaneSpace.l),
        style = PaneTheme.type.title.copy(color = PaneTheme.colors.ink),
    )
}

@Composable
internal fun Note(text: String) {
    BasicText(text, style = PaneTheme.type.caption.copy(color = PaneTheme.colors.inkMuted))
}
