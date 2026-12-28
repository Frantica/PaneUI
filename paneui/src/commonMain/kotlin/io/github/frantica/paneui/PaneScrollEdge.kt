package io.github.frantica.paneui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.tokens.PaneScrollEdge

/**
 * Fades scrolling content into [color], usually the page's, over the [top] and [bottom] of this
 * area, where floating bars sit. Put it before `verticalScroll`, so the fade stays on the screen's
 * edges instead of scrolling away, and after `paneBackdrop`, so glass bars see the faded content.
 *
 * Each fade covers its bar and [PaneScrollEdge.reach] past it, from nothing to
 * [PaneScrollEdge.strength] at the edge of the screen. Pass 0.dp for an edge without a bar.
 */
public fun Modifier.paneScrollEdge(color: Color, top: Dp = 0.dp, bottom: Dp = 0.dp): Modifier = drawWithContent {
    drawContent()
    val edge = color.copy(alpha = color.alpha * PaneScrollEdge.strength)
    // Eased, so the fade has no visible start line.
    val stops = arrayOf(0f to Color.Transparent, 0.45f to edge.copy(alpha = edge.alpha * 0.45f), 1f to edge)
    if (top > 0.dp) {
        val h = (top + PaneScrollEdge.reach).toPx().coerceAtMost(size.height)
        drawRect(Brush.verticalGradient(*stops, startY = h, endY = 0f), Offset.Zero, Size(size.width, h))
    }
    if (bottom > 0.dp) {
        val h = (bottom + PaneScrollEdge.reach).toPx().coerceAtMost(size.height)
        val y = size.height - h
        drawRect(Brush.verticalGradient(*stops, startY = y, endY = size.height), Offset(0f, y), Size(size.width, h))
    }
}
