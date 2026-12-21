package io.github.frantica.paneui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.paneCorner

// What every control shares, so they all feel like one family.

/** Grows the space around a small control to a full touch target. Put it after the click handler. */
internal fun Modifier.touchTarget(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val least = PaneSize.touch.roundToPx()
    val width = maxOf(placeable.width, least)
    val height = maxOf(placeable.height, least)
    layout(width, height) { placeable.place((width - placeable.width) / 2, (height - placeable.height) / 2) }
}

/** A ring just outside the control, so it shows on any fill. */
internal fun Modifier.focusRing(focused: Boolean, color: Color, radius: Dp): Modifier =
    if (!focused) this else drawBehind {
        val gap = 3.dp.toPx()
        val ring = Size(size.width + 2 * gap, size.height + 2 * gap)
        translate(-gap, -gap) {
            drawPath(paneCorner(radius.toPx() + gap, ring).path(ring), color, style = Stroke(2.dp.toPx()))
        }
    }

@Composable
internal fun ControlIcon(icon: ImageVector, tint: Color) {
    Image(icon, contentDescription = null, modifier = Modifier.size(PaneSize.icon), colorFilter = ColorFilter.tint(tint))
}
