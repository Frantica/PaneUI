package io.github.frantica.paneui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import io.github.frantica.paneui.glass.PaneBackdrop
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneGlass
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import kotlin.math.max

/**
 * Links a [PaneTopBar] to a [PaneLargeTitle] in the content. The bar's own title fades in as the
 * large title slides under the bar, so the screen always names itself exactly once.
 */
@Stable
public class PaneTopBarState {
    internal var barBottom by mutableFloatStateOf(Float.NaN)
    internal var titleTop by mutableFloatStateOf(Float.NaN)
    internal var titleBottom by mutableFloatStateOf(Float.NaN)

    /** 0 while the large title shows in full, 1 once it has gone under the bar or there is none. */
    public val collapse: Float get() = titleCollapse(barBottom, titleTop, titleBottom)
}

/** Creates a [PaneTopBarState]. Share it between a [PaneTopBar] and its [PaneLargeTitle]. */
@Composable
public fun rememberPaneTopBarState(): PaneTopBarState = remember { PaneTopBarState() }

/** How much of a title between [titleTop] and [titleBottom] has gone under a bar ending at [barBottom]. */
internal fun titleCollapse(barBottom: Float, titleTop: Float, titleBottom: Float): Float {
    val height = titleBottom - titleTop
    if (barBottom.isNaN() || titleTop.isNaN() || !(height > 0f)) return 1f
    return ((barBottom - titleTop) / height).coerceIn(0f, 1f)
}

/** The big title at the top of a screen's content. It scrolls with the content and hands over to the [PaneTopBar]. */
@Composable
public fun PaneLargeTitle(text: String, state: PaneTopBarState, modifier: Modifier = Modifier) {
    DisposableEffect(state) {
        onDispose {
            state.titleTop = Float.NaN
            state.titleBottom = Float.NaN
        }
    }
    BasicText(
        text = text,
        style = PaneTheme.type.largeTitle.copy(color = PaneTheme.colors.ink),
        modifier = modifier
            .semantics { heading() }
            .onGloballyPositioned {
                val bounds = it.boundsInRoot()
                state.titleTop = bounds.top
                state.titleBottom = bounds.bottom
            },
    )
}

/**
 * A glass bar floating at the top of a screen, with [navigation] at the start, [actions] at the
 * end and the [title] centred between them. Give it a [state] shared with a [PaneLargeTitle] and
 * the title appears only once the large one has scrolled under the bar.
 *
 * It fills the width it is given. Keep it clear of the status bar, for example with
 * `Modifier.safeDrawingPadding()`. Use [PaneIconButton]s in the [PaneButtonStyle.Plain] style
 * for its buttons; the bar is their glass.
 */
@Composable
public fun PaneTopBar(
    title: String,
    backdrop: PaneBackdrop,
    modifier: Modifier = Modifier,
    state: PaneTopBarState? = null,
    navigation: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    tier: PaneGlassTier = PaneTheme.tier,
) {
    val colors = PaneTheme.colors
    val type = PaneTheme.type
    // A bar tall, or taller when very large text needs it.
    val barHeight = textHeight(PaneSize.topBar, PaneTheme.type.headline, room = PaneSpace.xs)
    val radius = PaneRadius.capsule(barHeight)
    Layout(
        contents = listOf(
            navigation,
            {
                BasicText(
                    text = title,
                    style = type.headline.copy(color = colors.ink),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer { alpha = state?.collapse ?: 1f },
                )
            },
            { Row(verticalAlignment = Alignment.CenterVertically, content = actions) },
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .onGloballyPositioned { state?.barBottom = it.boundsInRoot().bottom }
            .paneGlass(backdrop, colors, radius, tier)
            // A 40 dp button fills its 48 dp touch area, so it sits 4 dp in all round, concentric with the bar.
    ) { (navSlot, titleSlot, actionSlot), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val nav = navSlot.map { it.measure(loose) }
        val navWidth = nav.maxOfOrNull { it.width } ?: 0
        val actions = actionSlot.first().measure(loose.copy(maxWidth = (width - navWidth).coerceAtLeast(0)))
        // The title stays centred on the bar, so it keeps the same room from both sides.
        val gap = PaneSpace.s.roundToPx()
        val side = max(navWidth, actions.width) + gap
        val text = titleSlot.first().measure(Constraints(maxWidth = (width - 2 * side).coerceAtLeast(0)))
        layout(width, height) {
            nav.forEach { it.placeRelative(0, (height - it.height) / 2) }
            text.placeRelative((width - text.width) / 2, (height - text.height) / 2)
            actions.placeRelative(width - actions.width, (height - actions.height) / 2)
        }
    }
}
