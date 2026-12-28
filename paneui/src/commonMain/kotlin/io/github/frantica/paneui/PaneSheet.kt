package io.github.frantica.paneui

import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import io.github.frantica.paneui.glass.PaneBackdrop
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneGlass
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneShape
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace

/**
 * A sheet that rises from the bottom of the screen over a dimmed page, for a short task such as
 * sorting or sharing. Drag it down, tap the page or use the back button to close it; each calls [onDismiss], and the
 * sheet leaves once [visible] turns false.
 *
 * It is never taller than the screen. For a long list, give a scrolling column inside it
 * `Modifier.weight(1f, fill = false)`: the list scrolls, and pulling down at its top drags the sheet.
 *
 * Put it last in a box that fills the screen, so it covers everything. With a [backdrop] it is
 * glass; without one it is a solid surface.
 */
@Composable
public fun PaneSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: PaneBackdrop? = null,
    tier: PaneGlassTier = PaneTheme.tier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PaneTheme.colors
    // 1 is open, 0 is below the screen, and above 1 the sheet is pulled up past open.
    val progress = remember { Animatable(if (visible) 1f else 0f) }
    var dragAt by remember { mutableStateOf<Float?>(null) }
    var releases by remember { mutableIntStateOf(0) }
    var height by remember { mutableIntStateOf(0) }
    // From fully open to just below the screen: the sheet plus the space under it.
    var travel by remember { mutableFloatStateOf(0f) }
    val shown = { dragAt ?: progress.value }
    val dismiss by rememberUpdatedState(onDismiss)

    val reduced by rememberUpdatedState(PaneTheme.reducedMotion)
    LaunchedEffect(visible, releases) {
        val target = if (visible) 1f else 0f
        // Opening and a let-go drag overshoot; closing settles.
        val spring = when {
            !visible -> PaneMotion.glide
            releases > 0 -> PaneMotion.liquid.paced(reduced)
            else -> PaneMotion.emerge.paced(reduced)
        }
        if (progress.value != target) progress.animateTo(target, spring.spec())
    }
    PaneBackHandler(visible) { dismiss() }
    val present by remember { derivedStateOf { dragAt != null || progress.value > 0f } }
    if (!visible && !present) return

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = shown().coerceIn(0f, 1f) }
                .background(colors.scrim)
                .clickable(interactionSource = null, indication = null, onClickLabel = "Close", role = Role.Button) { dismiss() }
                // Screen readers reach it last, after the sheet, as a button that closes it.
                .semantics { contentDescription = "Close sheet"; traversalIndex = 1f },
        )
        val drag = rememberDraggableState { delta ->
            if (travel > 0f) dragAt = sheetDrag(shown(), -delta / travel)
        }
        val release: suspend (Float) -> Unit = { velocity ->
            val at = dragAt ?: progress.value
            progress.snapTo(at)
            dragAt = null
            releases++
            if (travel > 0f && sheetDismisses(at, velocity / travel)) dismiss()
        }
        // A list inside scrolls first. Pulled down at its top, the sheet follows the finger instead.
        val nested = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val before = dragAt ?: return Offset.Zero
                    if (available.y >= 0f || travel <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                    val after = sheetDrag(before, -available.y / travel).coerceAtMost(1f)
                    dragAt = after
                    return Offset(0f, -(after - before) * travel)
                }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (available.y <= 0f || travel <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                    dragAt = sheetDrag(shown(), -available.y / travel)
                    return Offset(0f, available.y)
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (dragAt == null) return Velocity.Zero
                    release(available.y)
                    return available
                }
            }
        }
        Column(
            modifier = modifier
                .align(Alignment.BottomCenter)
                // Never taller than the screen below the status bar, with a gap that shows the page.
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                .padding(top = PaneSpace.xxxl)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(PaneSpace.s)
                .fillMaxWidth()
                .onGloballyPositioned {
                    height = it.size.height
                    travel = it.findRootCoordinates().size.height - it.boundsInRoot().top
                }
                .graphicsLayer {
                    // Hidden until measured, so the first frame never shows it open.
                    alpha = if (height == 0) 0f else 1f
                    translationY = (1f - shown()) * travel
                }
                .draggable(
                    state = drag,
                    orientation = Orientation.Vertical,
                    onDragStarted = {
                        progress.stop()
                        dragAt = progress.value
                    },
                    onDragStopped = { velocity -> release(velocity) },
                )
                .nestedScroll(nested)
                .semantics { isTraversalGroup = true }
                .focusOnOpen(visible) { dismiss() }
                .then(
                    if (backdrop != null) Modifier.paneGlass(backdrop, colors, PaneRadius.sheet, tier)
                    else Modifier.paneSurface(colors.surface, colors, PaneRadius.sheet, PaneGlassTier.Matte),
                )
                .padding(horizontal = PaneSpace.l)
                .padding(bottom = PaneSpace.l),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .padding(vertical = PaneSpace.s)
                    .size(PaneSize.grabber, PaneSpace.xs)
                    .background(colors.inkMuted, PaneShape(PaneRadius.capsule(PaneSpace.xs))),
            )
            content()
        }
    }
}

/**
 * Moves a sheet at [progress] by [delta] sheet heights, upward positive. Past fully open it
 * resists more the further it goes, like pulling on something elastic.
 */
internal fun sheetDrag(progress: Float, delta: Float): Float {
    if (delta <= 0f || progress < 1f) return (progress + delta).coerceAtLeast(0f)
    return progress + delta / (1f + (progress - 1f) * PullResistance)
}

private const val PullResistance = 12f

/**
 * Whether a sheet let go at [progress] with [velocity] in sheet heights per second, downward
 * positive, should close: when it was pulled more than a third of the way down or flicked down.
 */
internal fun sheetDismisses(progress: Float, velocity: Float): Boolean =
    velocity > FlickHeightsPerSecond || (progress < 2f / 3f && velocity >= -FlickHeightsPerSecond)

private const val FlickHeightsPerSecond = 1.5f
