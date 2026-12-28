package io.github.frantica.paneui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneAccent
import io.github.frantica.paneui.tokens.PaneAccents
import io.github.frantica.paneui.tokens.PaneDisabledAlpha
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import io.github.frantica.paneui.tokens.contrastRatio
import kotlin.math.ceil

/**
 * A row of colours to pick one from, such as an app's accent. The chosen one gets a ring in its own
 * colour and a check, so it doesn't rely on colour alone. Screen readers hear each of [names].
 *
 * Swatches wrap onto even rows when they don't fit, so eight on a phone become two rows of four.
 */
@Composable
public fun PaneSwatches(
    colors: List<Color>,
    names: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    require(colors.size == names.size) { "Every colour needs a name, but there are ${colors.size} colours and ${names.size} names" }
    Layout(
        content = {
            colors.forEachIndexed { index, color ->
                Swatch(color, names[index], index == selected, enabled) { onSelect(index) }
            }
        },
        modifier = modifier.selectableGroup(),
    ) { measurables, constraints ->
        val cell = PaneSize.touch.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(loose) }
        val n = placeables.size
        if (n == 0) return@Layout layout(constraints.minWidth, constraints.minHeight) {}
        val fit = if (constraints.hasBoundedWidth) (constraints.maxWidth / cell).coerceAtLeast(1) else n
        val rows = ceil(n / fit.toFloat()).toInt()
        // Even rows: eight swatches that fit six to a row become four and four, not six and two.
        val perRow = ceil(n / rows.toFloat()).toInt()
        val width = (perRow * cell).coerceIn(constraints.minWidth, constraints.maxWidth)
        layout(width, rows * cell) {
            placeables.forEachIndexed { index, placeable ->
                placeable.placeRelative((index % perRow) * cell, (index / perRow) * cell)
            }
        }
    }
}

/**
 * [PaneSwatches] for accents, such as [PaneAccents.all]: each shows the colour it has in the current
 * theme, so Graphite reads as light on a dark page.
 */
@Composable
public fun PaneAccentPicker(
    selected: PaneAccent,
    onSelect: (PaneAccent) -> Unit,
    modifier: Modifier = Modifier,
    accents: List<PaneAccent> = PaneAccents.all,
    enabled: Boolean = true,
) {
    val dark = PaneTheme.colors.isDark
    PaneSwatches(
        colors = accents.map { it.color(dark) },
        names = accents.map { it.name },
        selected = accents.indexOf(selected),
        onSelect = { onSelect(accents[it]) },
        modifier = modifier,
        enabled = enabled,
    )
}

/**
 * One disc in a full touch target. Choosing it draws a ring around it on [PaneMotion.snap], with a
 * gap in the page's colour, and draws its check in. A press shrinks the disc.
 */
@Composable
private fun Swatch(color: Color, name: String, chosen: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val page = PaneTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val pressed by interactions.collectPressAsState()
    val focused by interactions.collectIsFocusedAsState()
    val scale by animateFloatAsState(if (enabled && pressed) MarkPressScale else 1f, PaneMotion.snap.spec())
    val ring by animateFloatAsState(if (chosen) 1f else 0f, PaneMotion.snap.spec())
    // The check is whichever of black and white reads better on this colour.
    val glyph = if (contrastRatio(Color.White, color) >= contrastRatio(Color.Black, color)) Color.White else Color.Black
    val alpha = if (enabled) 1f else PaneDisabledAlpha
    Box(
        Modifier
            .selectable(chosen, interactions, indication = null, enabled = enabled, role = Role.RadioButton) {
                if (!chosen) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onClick()
            }
            .semantics { contentDescription = name }
            // Around the whole target, so it clears the ring of a chosen swatch.
            .focusRing(focused, page.accentInk, PaneRadius.capsule(PaneSize.touch))
            .touchTarget(),
    ) {
        Box(
            Modifier
                .size(PaneSize.swatch)
                .drawBehind {
                    if (ring > 0f) {
                        // Outside the disc: a gap of PaneSpace.xs, then a ring as wide as a field's outline.
                        val w = PaneSize.stroke.toPx()
                        val r = size.minDimension / 2 + PaneSpace.xs.toPx() + w / 2
                        drawCircle(color, r, alpha = ring * alpha, style = Stroke(w))
                    }
                }
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .drawBehind {
                    drawCircle(color, size.minDimension / 2, alpha = alpha)
                    // A light colour on a light page, or a dark one on a dark page, still needs an edge.
                    if (contrastRatio(color, page.background) < 3f) {
                        drawCircle(page.hairline, size.minDimension / 2 - PaneSize.hairline.toPx() / 2, style = Stroke(PaneSize.hairline.toPx()))
                    }
                    drawCheck(ring, glyph.copy(alpha = alpha), size.width / 24f)
                },
        )
    }
}
