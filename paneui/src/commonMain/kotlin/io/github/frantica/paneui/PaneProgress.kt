package io.github.frantica.paneui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.paneCorner

/**
 * A bar that fills as work gets done, such as a download. [progress] runs from 0 to 1. Pass null
 * when there's no telling how far along it is: a short piece then sweeps across, over and over.
 *
 * It fills its width. A change of [progress] glides there and settles without bouncing.
 */
@Composable
public fun PaneProgressBar(progress: Float?, modifier: Modifier = Modifier) {
    val colors = PaneTheme.colors
    val shown = remember { Animatable(progressFraction(progress ?: 0f)) }
    LaunchedEffect(progress) {
        if (progress != null) shown.animateTo(progressFraction(progress), PaneMotion.settle.spec())
    }
    val sweep = if (progress == null) rememberSpin(FastOutSlowInEasing) else null
    Canvas(
        modifier
            .fillMaxWidth()
            .height(PaneSize.track)
            .semantics {
                progressBarRangeInfo =
                    if (progress == null) ProgressBarRangeInfo.Indeterminate
                    else ProgressBarRangeInfo(progressFraction(progress), 0f..1f)
            },
    ) {
        val groove = paneCorner(size.height / 2, size).path(size)
        drawPath(groove, colors.well)
        val (start, width) = if (sweep != null) {
            val piece = size.width * SweepPiece
            sweepStart(sweep.value, size.width, piece) to piece
        } else {
            0f to size.width * shown.value
        }
        if (width <= 0f) return@Canvas
        val fill = Size(width, size.height)
        val x = if (layoutDirection == LayoutDirection.Rtl) size.width - start - width else start
        clipPath(groove) {
            translate(x, 0f) { drawPath(paneCorner(size.height / 2, fill).path(fill), colors.accent) }
        }
    }
}

/** A small ring that turns while something it can't measure is on its way, such as a refresh. */
@Composable
public fun PaneSpinner(modifier: Modifier = Modifier) {
    val colors = PaneTheme.colors
    val turn = rememberSpin(LinearEasing)
    Canvas(
        modifier
            .size(PaneSize.spinner)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
    ) {
        val stroke = PaneSize.track.toPx() / 2
        val inset = stroke / 2
        val ring = Size(size.width - stroke, size.height - stroke)
        drawCircle(colors.well, radius = ring.width / 2, style = Stroke(stroke))
        rotate(turn.value * 360f) {
            drawArc(
                color = colors.accentInk,
                startAngle = -90f,
                sweepAngle = SpinnerArc,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = ring,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
    }
}

/** Runs from 0 to 1 once every [PaneMotion.spinMillis], for as long as it is shown. */
@Composable
private fun rememberSpin(easing: Easing): State<Float> =
    rememberInfiniteTransition(label = "spin").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(PaneMotion.spinMillis, easing = easing), RepeatMode.Restart),
        label = "spin",
    )

/** The share of a bar to fill for [progress]: from 0 to 1, and nothing for a value that isn't a number. */
internal fun progressFraction(progress: Float): Float = if (progress.isNaN()) 0f else progress.coerceIn(0f, 1f)

/**
 * Where the sweeping [piece] of a bar [width] wide starts at [time], from 0 to 1: just off the
 * start of the bar at 0, and just off its end at 1.
 */
internal fun sweepStart(time: Float, width: Float, piece: Float): Float = -piece + time * (width + piece)

private const val SweepPiece = 0.3f
private const val SpinnerArc = 100f

