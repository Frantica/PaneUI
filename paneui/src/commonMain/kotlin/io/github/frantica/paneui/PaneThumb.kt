package io.github.frantica.paneui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneCapsuleShadow
import io.github.frantica.paneui.glass.paneLens
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.motion.PaneSpring
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize

// The knob shared by the switch and the slider.

/** How much a held thumb grows. Thicker glass grows more, so the lens has room to magnify. */
internal fun heldRise(tier: PaneGlassTier): Float = when (tier) {
    PaneGlassTier.Lens -> 0.32f
    PaneGlassTier.Frost -> 0.2f
    PaneGlassTier.Veil -> 0.14f
    PaneGlassTier.Matte -> 0.1f
}

/** How far a held thumb clears in Lens. The rest stays as a faint sheet, so the lens keeps a body. */
private const val LensClear = 0.85f

/**
 * The spring a thumb settles with. Only a thumb the finger has [thrown] overshoots; everything
 * else settles without bounce.
 */
internal fun settleSpring(thrown: Boolean, reduced: Boolean = false): PaneSpring =
    if (thrown) PaneMotion.liquid.paced(reduced) else PaneMotion.snap

/** True from the start of a drag until the next press, so a released thumb knows it was thrown. */
@Composable
internal fun InteractionSource.collectThrownAsState(): State<Boolean> {
    val thrown = remember(this) { mutableStateOf(false) }
    LaunchedEffect(this) {
        interactions.collect {
            when (it) {
                is DragInteraction.Start -> thrown.value = true
                is PressInteraction.Press -> thrown.value = false
            }
        }
    }
    return thrown
}

/** 0 at rest and 1 while [held]. Nothing moves on first render. */
@Composable
internal fun rememberGrow(held: Boolean, thrown: State<Boolean>): Animatable<Float, AnimationVector1D> {
    val grow = remember { Animatable(0f) }
    val reduced by rememberUpdatedState(PaneTheme.reducedMotion)
    LaunchedEffect(held) { grow.animateTo(if (held) 1f else 0f, settleSpring(thrown.value && !held, reduced).spec()) }
    return grow
}

/**
 * The knob of a switch or slider, [PaneSize.thumb] tall. While held ([grow] above 0) it rises, and
 * in Lens it clears into a lens over [under], which paints what lies beneath the thumb in the
 * thumb's own coordinates. The lens magnifies it as the thumb grows.
 */
@Composable
internal fun Thumb(
    grow: () -> Float,
    tier: PaneGlassTier,
    enabled: Boolean,
    modifier: Modifier,
    under: DrawScope.() -> Unit,
) {
    val colors = PaneTheme.colors
    val radius = PaneRadius.capsule(PaneSize.thumb)
    val rise = heldRise(tier)
    val lens = enabled && tier == PaneGlassTier.Lens
    val clear = { if (lens) LensClear * grow().coerceIn(0f, 1f) else 0f }
    Box(
        modifier
            .graphicsLayer {
                val scale = 1f + rise * grow()
                scaleX = scale
                scaleY = scale
            }
            // A clear lens casts no shadow, and the page shows through around the track.
            .paneCapsuleShadow { 1f - clear() }
            .paneLens(radius, tier) { clear() > 0f },
    ) {
        if (lens) Canvas(Modifier.matchParentSize()) { if (clear() > 0f) under() }
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { alpha = 1f - clear() }
                .paneSurface(if (enabled) colors.knob else colors.raised, colors, radius, if (enabled && !lens) tier else PaneGlassTier.Matte),
        )
        // The rim and sheen stay while the body clears, so a held lens keeps its edge.
        if (lens) Box(Modifier.matchParentSize().paneSurface(Color.Transparent, colors, radius, tier))
    }
}

/**
 * Where the left edge of a thumb [width] wide sits, [inset] from the ends of a track whose inner
 * part is [room] wide, at [position] from 0 to 1. A thumb wider than at rest grows toward the middle.
 */
internal fun knobLeft(position: Float, inset: Float, room: Float, width: Float): Float =
    inset + (room - width).coerceAtLeast(0f) * position
