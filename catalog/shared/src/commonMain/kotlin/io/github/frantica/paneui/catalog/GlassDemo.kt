package io.github.frantica.paneui.catalog

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.PaneGlass
import io.github.frantica.paneui.PaneOption
import io.github.frantica.paneui.PaneSegmented
import io.github.frantica.paneui.PaneTheme
import io.github.frantica.paneui.glass.PaneBackdrop
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneShape
import kotlin.math.roundToInt

private val tiers = PaneGlassTier.entries.reversed()

/** Busy, high-contrast artwork, because glass is only interesting over something. */
@Composable
internal fun GlassPage(best: PaneGlassTier, chosen: PaneGlassTier?, onTier: (PaneGlassTier?) -> Unit) {
    BasicText("Glass", style = PaneTheme.type.largeTitle.copy(color = PaneTheme.colors.ink))
    Note("This device draws ${best.name}. Choose a tier to compare them.")
    PaneSegmented(
        options = tiers.map { PaneOption(it.name) },
        selected = tiers.indexOf(chosen ?: best),
        onSelect = { onTier(tiers[it].takeIf { tier -> tier != best }) },
        modifier = Modifier.fillMaxWidth(),
    )
    Art(Color(0xFF14213D), Color(0xFFFCA311)) { stripes(it) }
    Art(Color(0xFFE9E4D8), Color(0xFFD62246)) { rings(it) }
    Art(Color(0xFF0B6E4F), Color(0xFFF4E285)) { checks(it) }
    BasicText(
        "Read this line through the glass. The middle stays flat and the edge bends, so letters stretch as they reach the rim.",
        style = PaneTheme.type.body.copy(color = PaneTheme.colors.ink),
    )
    Art(Color.Black, Color.Black) {}
    Art(Color.White, Color.White) {}
    Art(Color(0xFF3A0CA3), Color(0xFF4CC9F0)) { stripes(it) }
    Art(Color(0xFFFFB5A7), Color(0xFF2B2D42)) { rings(it) }
}

@Composable
private fun Art(ground: Color, mark: Color, draw: DrawScope.(Color) -> Unit) {
    Canvas(Modifier.fillMaxWidth().height(180.dp).clip(PaneShape(PaneRadius.container)).background(ground)) {
        draw(mark)
    }
}

private fun DrawScope.stripes(color: Color) {
    val step = 28.dp.toPx()
    var x = -size.height
    while (x < size.width) {
        drawLine(color, Offset(x, size.height), Offset(x + size.height, 0f), step * 0.36f)
        x += step
    }
}

private fun DrawScope.rings(color: Color) {
    val step = 22.dp.toPx()
    for (i in 1..9) drawCircle(color, i * step, style = Stroke(step * 0.4f))
}

private fun DrawScope.checks(color: Color) {
    val cell = size.height / 6
    for (row in 0 until 6) for (column in 0..(size.width / cell).toInt()) {
        if ((row + column) % 2 == 0) drawRect(color, Offset(column * cell, row * cell), Size(cell, cell))
    }
}

/** Follows the finger exactly and swells a little while held. */
@Composable
internal fun DraggableGlass(backdrop: PaneBackdrop) {
    var place by remember { mutableStateOf(Offset(300f, 1100f)) }
    var held by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (held) 1.06f else 1f, PaneMotion.liquid.spec())
    PaneGlass(
        backdrop = backdrop,
        radius = PaneRadius.container,
        modifier = Modifier
            .offset { IntOffset(place.x.roundToInt(), place.y.roundToInt()) }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { held = true },
                    onDragEnd = { held = false },
                    onDragCancel = { held = false },
                ) { change, drag ->
                    change.consume()
                    place += drag
                }
            }
            .size(width = 200.dp, height = 132.dp),
    ) {
        BasicText("Drag me", style = PaneTheme.type.headline.copy(color = PaneTheme.colors.ink))
    }
}
