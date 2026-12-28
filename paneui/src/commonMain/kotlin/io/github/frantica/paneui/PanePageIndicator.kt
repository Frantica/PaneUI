package io.github.frantica.paneui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.roundToInt
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneActiveGlass
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import io.github.frantica.paneui.tokens.paneCorner

/**
 * A row of dots under a [androidx.compose.foundation.pager.HorizontalPager], one per page. The
 * current page's dot is a stretched capsule in the accent that follows the finger as the pages
 * move. Tap the start or end half to go back or on a page.
 *
 * Use it for a few pages, up to about eight; for more, show "3 of 12" instead.
 */
@Composable
public fun PanePageIndicator(
    state: PagerState,
    modifier: Modifier = Modifier,
    description: (page: Int, count: Int) -> String = ::englishPageOf,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    val scope = rememberCoroutineScope()
    PageDots(
        count = state.pageCount,
        position = { state.currentPage + state.currentPageOffsetFraction },
        current = state.currentPage,
        onPage = { scope.launch { state.animateScrollToPage(it, animationSpec = PaneMotion.glide.spec()) } },
        description = description,
        modifier = modifier,
        tier = tier,
    )
}

/**
 * Page dots for pages you move yourself: [page] of [pageCount], from 0. The capsule slides to a
 * new page on [PaneMotion.snap]. With [onPageChange], a tap on the start or end half asks for the
 * page before or after.
 */
@Composable
public fun PanePageIndicator(
    pageCount: Int,
    page: Int,
    modifier: Modifier = Modifier,
    onPageChange: ((Int) -> Unit)? = null,
    description: (page: Int, count: Int) -> String = ::englishPageOf,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    val position = remember { Animatable(page.toFloat()) }
    LaunchedEffect(page) { position.animateTo(page.toFloat(), PaneMotion.snap.spec()) }
    PageDots(pageCount, { position.value }, page, onPageChange, description, modifier, tier)
}

/** "Page 2 of 5", for screen readers. [page] counts from 1. */
internal fun englishPageOf(page: Int, count: Int): String = "Page $page of $count"

@Composable
private fun PageDots(
    count: Int,
    position: () -> Float,
    current: Int,
    onPage: ((Int) -> Unit)?,
    description: (page: Int, count: Int) -> String,
    modifier: Modifier,
    tier: PaneGlassTier,
) {
    val colors = PaneTheme.colors
    val haptics = LocalHapticFeedback.current
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val shade by animateFloatAsState(if (pressed) 1f else 0f, PaneMotion.snap.spec())
    val latest by rememberUpdatedState(current)
    val go by rememberUpdatedState(onPage)
    val step = { by: Int ->
        val next = (latest + by).coerceIn(0, count - 1)
        if (next != latest) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            go?.invoke(next)
        }
    }
    val radius = PaneRadius.capsule(PaneSize.dot)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    Layout(
        content = { Box(Modifier.paneActiveGlass(null, colors, radius, tier)) },
        modifier = modifier
            .semantics(mergeDescendants = true) {
                stateDescription = description(current + 1, count)
                if (onPage != null) {
                    customActions = listOf(
                        CustomAccessibilityAction("Next page") { step(1); true },
                        CustomAccessibilityAction("Previous page") { step(-1); true },
                    )
                }
            }
            .then(
                if (onPage == null) Modifier else Modifier.pointerInput(count) {
                    detectTapGestures(
                        onPress = {
                            val press = PressInteraction.Press(it)
                            interactions.emit(press)
                            val released = tryAwaitRelease()
                            interactions.emit(if (released) PressInteraction.Release(press) else PressInteraction.Cancel(press))
                        },
                        onTap = {
                            val onStart = it.x < size.width / 2
                            val back = if (rtl) !onStart else onStart
                            step(if (back) -1 else 1)
                        },
                    )
                },
            )
            .drawBehind {
                // Touched, a track appears around the dots, which says the row responds.
                if (shade > 0f) {
                    val h = PaneSize.dot.toPx() + 2 * PaneSpace.s.toPx()
                    val track = Size(size.width, h)
                    translate(0f, (size.height - h) / 2) {
                        drawPath(paneCorner(h / 2, track).path(track), colors.well, alpha = shade)
                    }
                }
                val dots = dotLayout(count, position(), PaneSize.dot.toPx(), PaneSize.pageDot.toPx(), PaneSpace.s.toPx())
                val top = (size.height - PaneSize.dot.toPx()) / 2
                val inset = (size.width - dots.width) / 2
                dots.dots.forEach { (x, w) ->
                    val left = if (layoutDirection == LayoutDirection.Rtl) size.width - inset - x - w else inset + x
                    drawRoundRect(
                        colors.inkMuted,
                        Offset(left, top),
                        Size(w, PaneSize.dot.toPx()),
                        CornerRadius(PaneSize.dot.toPx() / 2),
                    )
                }
            },
    ) { measurables, constraints ->
        val dot = PaneSize.dot.toPx()
        val pad = PaneSpace.l.roundToPx()
        val dots = dotLayout(count, position(), dot, PaneSize.pageDot.toPx(), PaneSpace.s.toPx())
        val width = maxOf(dots.width.roundToInt() + 2 * pad, PaneSize.touch.roundToPx())
            .coerceIn(constraints.minWidth, maxOf(constraints.minWidth, constraints.maxWidth))
        val height = maxOf(PaneSize.touch.roundToPx(), constraints.minHeight)
        val active = measurables.first().measure(Constraints.fixed(dots.activeWidth.roundToInt(), dot.roundToInt()))
        layout(width, height) {
            val inset = (width - dots.width) / 2
            active.placeRelative((inset + dots.activeLeft).roundToInt(), ((height - dot) / 2).roundToInt())
        }
    }
}

/** Where page dots sit: each dot's start and width, the capsule's start and width, and the row's width. */
internal class DotLayout(val dots: List<Pair<Float, Float>>, val activeLeft: Float, val activeWidth: Float, val width: Float)

/**
 * Lays [count] dots out [gap] apart for a pager at [position], such as 1.5 halfway from the second
 * page to the third. The dot of the page being left shrinks from [wide] to [dot] as the next one
 * grows, so the row's width never changes. The capsule stretches over both, then lets go of the first.
 */
internal fun dotLayout(count: Int, position: Float, dot: Float, wide: Float, gap: Float): DotLayout {
    if (count <= 0) return DotLayout(emptyList(), 0f, 0f, 0f)
    val p = position.coerceIn(0f, (count - 1).toFloat())
    val from = floor(p).toInt().coerceAtMost(count - 1)
    val t = p - from
    val widths = List(count) { k ->
        when (k) {
            from -> dot + (wide - dot) * (1f - t)
            from + 1 -> dot + (wide - dot) * t
            else -> dot
        }
    }
    val starts = widths.runningFold(0f) { x, w -> x + w + gap }.dropLast(1)
    val to = (from + 1).coerceAtMost(count - 1)
    // Its leading edge reaches the next dot by halfway, then its trailing edge follows, so the
    // capsule always covers the dots it is passing.
    val left = starts[from] + (starts[to] - starts[from]) * (2 * t - 1).coerceIn(0f, 1f)
    val fromEnd = starts[from] + widths[from]
    val right = fromEnd + (starts[to] + widths[to] - fromEnd) * (2 * t).coerceIn(0f, 1f)
    val width = right - left
    val total = widths.sum() + gap * (count - 1)
    return DotLayout(starts.zip(widths), left, width, total)
}
