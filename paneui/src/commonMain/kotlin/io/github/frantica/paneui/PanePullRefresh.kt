package io.github.frantica.paneui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneCapsuleShadow
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import kotlin.math.exp
import kotlinx.coroutines.launch

/**
 * Lets the user pull a scrolling page down from its top to refresh it. Pulled far enough and let
 * go, it calls [onRefresh]; a spinner then shows until [refreshing] turns false.
 *
 * Put the page's scrolling content inside. The spinner comes down over the page, [indicatorPadding]
 * below the top of this box, such as under a top bar. Screen readers get a "Refresh" action instead
 * of the pull.
 */
@Composable
public fun PanePullRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    indicatorPadding: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val threshold = with(density) { PaneSize.pull.toPx() }
    // Where the spinner rests while the page refreshes, measured like the pull.
    val hold = with(density) { (PaneSize.control + PaneSpace.l).toPx() }
    val scope = rememberCoroutineScope()
    val refresh by rememberUpdatedState(onRefresh)
    val busy by rememberUpdatedState(refreshing)
    val allowed by rememberUpdatedState(enabled)
    // The finger's travel while pulling, and the spinner's place once let go.
    var raw by remember { mutableFloatStateOf(0f) }
    var pulling by remember { mutableStateOf(false) }
    val settled = remember { Animatable(if (refreshing) hold else 0f) }
    val shown = { if (pulling) pullDistance(raw, threshold) else settled.value }

    val reduced by rememberUpdatedState(PaneTheme.reducedMotion)
    LaunchedEffect(refreshing) {
        if (!pulling) settled.animateTo(if (refreshing) hold else 0f, (if (refreshing) PaneMotion.liquid.paced(reduced) else PaneMotion.snap).spec())
    }

    val connection = remember(threshold, hold) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // Pushing back up shrinks the pull before the page scrolls.
                if (!pulling || available.y >= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                val before = raw
                raw = (raw + available.y).coerceAtLeast(0f)
                return Offset(0f, raw - before)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // Only what's left once the page is at its top becomes a pull.
                if (!allowed || busy || available.y <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                if (!pulling) {
                    pulling = true
                    raw = 0f
                }
                raw += available.y
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!pulling) return Velocity.Zero
                val at = pullDistance(raw, threshold)
                val fire = at >= threshold
                settled.snapTo(at)
                pulling = false
                raw = 0f
                if (fire) refresh()
                // A let-go pull springs to its rest with a little overshoot, since the user dragged it.
                scope.launch { settled.animateTo(if (fire || busy) hold else 0f, PaneMotion.liquid.paced(reduced).spec()) }
                return available
            }
        }
    }

    Box(
        modifier
            .nestedScroll(connection)
            .semantics {
                if (enabled && !refreshing) customActions = listOf(CustomAccessibilityAction("Refresh") { refresh(); true })
            },
    ) {
        content()
        Indicator(shown, threshold, refreshing, indicatorPadding, Modifier.align(Alignment.TopCenter))
    }
}

/**
 * How far the spinner has come for a finger that has pulled [raw]: one for one at first, then
 * slower, never past twice [threshold].
 */
internal fun pullDistance(raw: Float, threshold: Float): Float {
    if (threshold <= 0f || raw <= 0f) return 0f
    val most = threshold * 2
    return most * (1f - exp(-raw / most))
}

@Composable
private fun Indicator(shown: () -> Float, threshold: Float, refreshing: Boolean, padding: Dp, modifier: Modifier) {
    val colors = PaneTheme.colors
    val size = PaneSize.control
    Box(
        modifier
            .graphicsLayer {
                val at = shown()
                // It comes down from above the box and fades in over its own height.
                translationY = padding.toPx() + at - size.toPx()
                alpha = (at / size.toPx()).coerceIn(0f, 1f)
            }
            .size(size)
            .paneCapsuleShadow { (shown() / threshold).coerceIn(0f, 1f) }
            .paneSurface(colors.raised, colors, PaneRadius.capsule(size), PaneGlassTier.Matte),
        contentAlignment = Alignment.Center,
    ) {
        if (refreshing) {
            PaneSpinner()
        } else {
            // While pulling, the ring fills toward the point where letting go refreshes.
            Canvas(Modifier.size(PaneSize.spinner)) {
                val stroke = PaneSize.track.toPx() / 2
                val inset = stroke / 2
                val ring = Size(this.size.width - stroke, this.size.height - stroke)
                val fill = (shown() / threshold).coerceIn(0f, 1f)
                drawArc(colors.well, 0f, 360f, false, Offset(inset, inset), ring, style = Stroke(stroke))
                rotate(-90f + 120f * fill) {
                    drawArc(colors.accentInk, 0f, 300f * fill, false, Offset(inset, inset), ring, style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
        }
    }
}
