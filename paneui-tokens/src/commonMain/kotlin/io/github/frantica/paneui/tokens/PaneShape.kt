package io.github.frantica.paneui.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The corner every PaneUI surface uses. The edge eases into the curve instead of switching
 * abruptly from straight to round, so large corners look soft.
 *
 * A [radius] past half the height gives a capsule.
 */
@Immutable
public data class PaneShape(val radius: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val corner = paneCorner(with(density) { radius.toPx() }, size)
        // Rounded rectangles draw much faster than paths, so use one when it is the same shape.
        return if (corner.isCircular) {
            Outline.Rounded(RoundRect(size.toRect(), CornerRadius(corner.extent)))
        } else {
            Outline.Generic(corner.path(size))
        }
    }
}

/**
 * One corner as the curve `x^power + y^power = extent^power`. It starts [extent] away from the
 * point where the straight edges would meet.
 */
@Immutable
@PaneInternalApi
public data class PaneCorner(val extent: Float, val power: Float) {
    /** True when the curve is a plain circle, as on a capsule. */
    public val isCircular: Boolean get() = abs(power - 2f) < 0.01f

    /** The outline of one corner, drawn in a box of [size] with the corner at its origin. */
    public fun path(size: Size): Path = Path().apply {
        if (extent <= 0f) {
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
            return@apply
        }
        if (isCircular) {
            // The renderer recognises this and draws it without cutting the curve into lines.
            addRoundRect(RoundRect(size.toRect(), CornerRadius(extent)))
            return@apply
        }
        // Clockwise from the start of the top-right corner.
        for (corner in 0 until 4) for (step in 0..Steps) {
            val angle = (step.toFloat() / Steps) * PI.toFloat() / 2
            val a = extent * (1 - sin(angle).coerceAtLeast(0f).pow(2 / power))
            val b = extent * (1 - cos(angle).coerceAtLeast(0f).pow(2 / power))
            val x = if (corner % 2 == 0) a else b
            val y = if (corner % 2 == 0) b else a
            val px = if (corner < 2) size.width - x else x
            val py = if (corner == 0 || corner == 3) y else size.height - y
            if (corner == 0 && step == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }

    private companion object {
        const val Steps = 28
    }
}

/**
 * Finds the corner that cuts as deep as a circle of [radius] but starts earlier. When the shape
 * is too small for the longer curve it turns into a plain circle, so capsules have round ends.
 */
@PaneInternalApi
public fun paneCorner(radius: Float, size: Size): PaneCorner {
    val half = size.minDimension / 2
    val fitted = min(radius, half)
    if (fitted <= 0f) return PaneCorner(extent = 0f, power = 2f)
    val extent = min(fitted * 1.42f, half)
    val depth = (1 - 1 / sqrt(2f)) * fitted / extent
    return PaneCorner(extent, power = -ln(2f) / ln(1 - depth))
}
