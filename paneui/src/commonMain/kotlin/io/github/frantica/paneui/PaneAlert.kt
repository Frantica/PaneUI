package io.github.frantica.paneui

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import io.github.frantica.paneui.glass.PaneBackdrop
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneGlass
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace

/**
 * Asks before something that matters, such as deleting. The [title] names it as a question, an
 * optional [message] says what follows, and [confirmLabel] says what the confirm button does, such
 * as "Delete recipes". [dismissLabel] backs out; pass null for an alert with one button. With
 * [destructive] the confirm button is red.
 *
 * Tapping the page around it does nothing, so the choice is deliberate; the back button calls
 * [onDismiss]. Put it last in a box that fills the screen. With a [backdrop] it is glass.
 */
@Composable
public fun PaneAlert(
    visible: Boolean,
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    dismissLabel: String? = "Cancel",
    destructive: Boolean = false,
    backdrop: PaneBackdrop? = null,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    val colors = PaneTheme.colors
    val type = PaneTheme.type
    val progress = remember { Animatable(if (visible) 1f else 0f) }
    val dismiss by rememberUpdatedState(onDismiss)
    val reduced by rememberUpdatedState(PaneTheme.reducedMotion)
    LaunchedEffect(visible) {
        val target = if (visible) 1f else 0f
        val spring = if (visible) PaneMotion.emerge.paced(reduced) else PaneMotion.snap
        if (progress.value != target) progress.animateTo(target, spring.spec())
    }
    val present by remember { derivedStateOf { progress.value > 0f } }
    PaneBackHandler(visible) { dismiss() }
    if (!visible && !present) return

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                .background(colors.scrim)
                // Holds every tap, so nothing behind the alert reacts.
                .then(if (visible) Modifier.pointerInput(Unit) { detectTapGestures { } } else Modifier)
                // Covers the page for screen readers too, so they stay in the alert. The empty description is
                // what makes it count as covering, and it gives them nothing to stop on.
                .semantics { contentDescription = "" },
        )
        // The buttons sit 12 dp in, so the corner is concentric with theirs.
        val radius = PaneRadius.capsule(PaneSize.control) + PaneSpace.m
        Column(
            modifier = modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(PaneSpace.xl)
                .widthIn(max = PaneSize.alert)
                .fillMaxWidth()
                .graphicsLayer {
                    // Fading reaches each part on its own, so growing and fading redraw nothing. An offscreen
                    // layer would clip the shadow to a rectangle, square past the rounded corners.
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    val p = progress.value
                    alpha = p.coerceIn(0f, 1f)
                    scaleX = AlertFrom + (1f - AlertFrom) * p
                    scaleY = scaleX
                }
                .semantics {
                    paneTitle = title
                    isTraversalGroup = true
                }
                .focusOnOpen(visible) { dismiss() }
                .then(
                    if (backdrop != null) Modifier.paneGlass(backdrop, colors, radius, tier)
                    else Modifier.paneSurface(colors.surface, colors, radius, PaneGlassTier.Matte),
                )
                .padding(PaneSpace.m),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = PaneSpace.s, end = PaneSpace.s, top = PaneSpace.m, bottom = PaneSpace.l),
                verticalArrangement = Arrangement.spacedBy(PaneSpace.s),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BasicText(
                    text = title,
                    style = type.title.copy(color = colors.ink, textAlign = TextAlign.Center),
                    modifier = Modifier.semantics { heading() },
                )
                message?.let { BasicText(it, style = type.body.copy(color = colors.inkMuted, textAlign = TextAlign.Center)) }
            }
            AlertButtons(
                confirm = {
                    PaneButton(
                        label = confirmLabel,
                        onClick = onConfirm,
                        style = if (destructive) PaneButtonStyle.Destructive else PaneButtonStyle.Prominent,
                    )
                },
                dismiss = dismissLabel?.let { label -> { PaneButton(label, onClick = { dismiss() }) } },
            )
        }
    }
}

/** How large an alert starts as it opens. */
private const val AlertFrom = 0.9f

/**
 * Two buttons side by side, backing out at the start, when both labels fit in half the width;
 * otherwise stacked, confirm first. One button takes the full width.
 */
@Composable
private fun AlertButtons(confirm: @Composable () -> Unit, dismiss: (@Composable () -> Unit)?) {
    Layout(
        contents = listOf(confirm, dismiss ?: {}),
        modifier = Modifier.fillMaxWidth(),
    ) { (confirmSlot, dismissSlot), constraints ->
        val width = constraints.maxWidth
        val gap = PaneSpace.s.roundToPx()
        val yes = confirmSlot.first()
        val no = dismissSlot.firstOrNull()
        val half = (width - gap) / 2
        val side = no != null && alertButtonsFit(yes.maxIntrinsicWidth(Constraints.Infinity), no.maxIntrinsicWidth(Constraints.Infinity), half)
        if (side) {
            val a = yes.measure(Constraints.fixedWidth(half))
            val b = no.measure(Constraints.fixedWidth(half))
            val height = maxOf(a.height, b.height)
            layout(width, height) {
                b.placeRelative(0, (height - b.height) / 2)
                a.placeRelative(width - half, (height - a.height) / 2)
            }
        } else {
            val a = yes.measure(Constraints.fixedWidth(width))
            val b = no?.measure(Constraints.fixedWidth(width))
            layout(width, a.height + (b?.height ?: 0)) {
                a.placeRelative(0, 0)
                b?.placeRelative(0, a.height)
            }
        }
    }
}

/** Whether buttons whose labels need [confirm] and [dismiss] pixels fit side by side in halves of [half]. */
internal fun alertButtonsFit(confirm: Int, dismiss: Int, half: Int): Boolean = confirm <= half && dismiss <= half
