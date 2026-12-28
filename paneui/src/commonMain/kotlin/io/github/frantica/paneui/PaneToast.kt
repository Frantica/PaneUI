package io.github.frantica.paneui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.frantica.paneui.glass.PaneBackdrop
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneGlass
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/** What a [PaneToastHost] shows. One toast at a time; later ones wait their turn. */
@Stable
public class PaneToastState {
    internal var current by mutableStateOf<PaneToast?>(null)
        private set
    private val queue = Mutex()

    /**
     * Shows [message], such as "Recipe saved", for [PaneMotion.toastMillis] or until it is
     * swiped away. An [action] such as "Undo" adds a button. Returns true if it was pressed.
     */
    public suspend fun show(message: String, action: String? = null): Boolean = queue.withLock {
        val toast = PaneToast(message, action)
        current = toast
        try {
            withTimeoutOrNull(PaneMotion.toastMillis) { toast.result.await() } ?: false
        } finally {
            current = null
        }
    }
}

internal class PaneToast(val message: String, val action: String?) {
    val result = CompletableDeferred<Boolean>()
}

/** Creates a [PaneToastState]. Pass it to a [PaneToastHost] and call `show` from a coroutine. */
@Composable
public fun rememberPaneToastState(): PaneToastState = remember { PaneToastState() }

/**
 * Shows the toasts of [state] as a small glass capsule. Place it where toasts should appear,
 * such as just above a tab bar. It arrives and leaves without bounce; swiping it down sends it
 * away early.
 */
@Composable
public fun PaneToastHost(
    state: PaneToastState,
    backdrop: PaneBackdrop,
    modifier: Modifier = Modifier,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    val reduced by rememberUpdatedState(PaneTheme.reducedMotion)
    val colors = PaneTheme.colors
    val scope = rememberCoroutineScope()
    // The toast on screen, kept while it leaves.
    var shown by remember { mutableStateOf<PaneToast?>(null) }
    val appear = remember { Animatable(0f) }
    val pull = remember { Animatable(0f) }
    var dragged by remember { mutableFloatStateOf(0f) }
    // Pulled this far down, it goes away.
    val away = with(LocalDensity.current) { PaneSpace.xl.toPx() }
    val next = state.current
    LaunchedEffect(next) {
        if (next != null) {
            if (shown != null && shown !== next) appear.animateTo(0f, PaneMotion.snap.spec())
            shown = next
            pull.snapTo(0f)
            appear.animateTo(1f, PaneMotion.snap.spec())
        } else {
            appear.animateTo(0f, PaneMotion.snap.spec())
            shown = null
        }
    }
    val toast = shown ?: return

    val drag = rememberDraggableState { delta ->
        dragged += delta
        scope.launch { pull.snapTo(toastPull(dragged)) }
    }
    Row(
        modifier = modifier
            .graphicsLayer {
                val rise = PaneSpace.xl.toPx()
                alpha = appear.value.coerceIn(0f, 1f)
                translationY = (1f - appear.value) * rise + pull.value
                val scale = 0.92f + 0.08f * appear.value
                scaleX = scale
                scaleY = scale
            }
            .draggable(
                state = drag,
                orientation = Orientation.Vertical,
                onDragStarted = { dragged = pull.value },
                onDragStopped = {
                    if (pull.value > away) {
                        toast.result.complete(false)
                    } else {
                        // Let go after a drag, so it springs back with a little give.
                        pull.animateTo(0f, PaneMotion.liquid.paced(reduced).spec())
                    }
                },
            )
            .paneGlass(backdrop, colors, PaneRadius.capsule(PaneSize.touch), tier)
            .heightIn(min = PaneSize.touch)
            .padding(start = PaneSpace.l, end = if (toast.action != null) PaneSpace.s else PaneSpace.l),
        horizontalArrangement = Arrangement.spacedBy(PaneSpace.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = toast.message,
            style = PaneTheme.type.label.copy(color = colors.ink),
            maxLines = 2,
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(vertical = PaneSpace.s)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        toast.action?.let { action ->
            PaneButton(action, { toast.result.complete(true) }, size = PaneButtonSize.Small)
        }
    }
}

/** How far a toast moves for a finger [dragged] that far: all the way down, but upward it barely gives. */
internal fun toastPull(dragged: Float): Float =
    if (dragged >= 0f) dragged else dragged / ToastUpResistance

private const val ToastUpResistance = 4f
