package io.github.frantica.paneui.catalog

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.PaneButton
import io.github.frantica.paneui.PaneButtonStyle
import io.github.frantica.paneui.PaneSegmented
import io.github.frantica.paneui.PaneTabBar
import io.github.frantica.paneui.PaneTheme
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

private enum class Page(val label: String) { Components("Components"), Glass("Glass") }

/** The demo app, shared by Android and iOS. */
@Composable
public fun Catalog() {
    PaneTheme(accent = Color(0xFFFF5A1F)) {
        var page by rememberSaveable { mutableStateOf(Page.Components) }
        var tier by rememberSaveable { mutableStateOf<PaneGlassTier?>(null) }
        val best = rememberPaneGlassTier()
        val backdrop = rememberPaneBackdrop()
        val scrolls = Page.entries.map { rememberScrollState() }
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .paneBackdrop(backdrop)
                    .background(PaneTheme.colors.background)
                    .verticalScroll(scrolls[page.ordinal])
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
                        Springs()
                    }
                    Page.Glass -> GlassPage(best, tier, onTier = { tier = it })
                }
            }
            if (page == Page.Glass) DraggableGlass(backdrop, tier ?: best)
            PaneTabBar(
                backdrop = backdrop,
                tabs = Page.entries.map { it.label },
                selected = page.ordinal,
                onSelect = { page = Page.entries[it] },
                tier = tier ?: best,
                modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(PaneSpace.l),
            )
        }
    }
}

@Composable
private fun Buttons() {
    var saves by remember { mutableIntStateOf(0) }
    Section("Button")
    PaneButton("Save changes", { saves++ }, Modifier.fillMaxWidth(), PaneButtonStyle.Prominent)
    PaneButton("Add a photo", {}, Modifier.fillMaxWidth())
    PaneButton("Skip for now", {}, Modifier.fillMaxWidth(), PaneButtonStyle.Plain)
    PaneButton("Upload unavailable", {}, Modifier.fillMaxWidth(), enabled = false)
    Note("Saved $saves times")
}

@Composable
private fun Selectors() {
    var range by remember { mutableIntStateOf(1) }
    Section("Segmented control")
    PaneSegmented(listOf("Day", "Week", "Month"), range, { range = it }, Modifier.fillMaxWidth())
    PaneSegmented(listOf("List", "Map"), 0, {}, Modifier.fillMaxWidth(), enabled = false)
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
        val dot = 24.dp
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
