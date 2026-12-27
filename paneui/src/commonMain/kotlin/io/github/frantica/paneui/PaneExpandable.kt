package io.github.frantica.paneui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.stateDescription
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import kotlin.math.roundToInt

/**
 * A row that shows more under it when tapped, such as the steps of a recipe or the answer to a
 * question. It looks like a [PaneListRow], with a chevron that points down while closed and up
 * while [expanded]; put it in a [PaneListSection] or use it on its own.
 *
 * The [content] opens by growing down from the row and fading in, and closes the same way, without
 * a bounce. A row that starts expanded shows its content at once. Screen readers hear "Expanded" or
 * "Collapsed" and get expand and collapse actions.
 *
 * It fills the width it is given.
 */
@Composable
public fun PaneListExpandable(
    label: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PaneTheme.colors
    val open = remember { Animatable(if (expanded) 1f else 0f) }
    LaunchedEffect(expanded) { open.animateTo(if (expanded) 1f else 0f, PaneMotion.snap.spec()) }
    val change by rememberUpdatedState(onExpandedChange)
    val now by rememberUpdatedState(expanded)

    Column(modifier.fillMaxWidth()) {
        ListRow(
            label = label,
            modifier = Modifier,
            detail = detail,
            value = null,
            icon = icon,
            enabled = enabled,
            onClick = { change(!now) },
            trailing = null,
            end = {
                Canvas(Modifier.size(PaneSize.icon)) {
                    val arm = size.minDimension * 0.18f
                    rotate(90f + 180f * open.value) {
                        drawChevron(colors.inkMuted, Offset(center.x + arm / 2, center.y), -arm, arm, size.minDimension / 9)
                    }
                }
            },
            described = {
                stateDescription = if (expanded) "Expanded" else "Collapsed"
                if (enabled) {
                    if (expanded) collapse { change(false); true } else expand { change(true); true }
                }
            },
        )
        if (open.value > 0f || expanded) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(minHeight = 0))
                        val shown = open.value.coerceIn(0f, 1f)
                        layout(placeable.width, (placeable.height * shown).roundToInt()) {
                            placeable.placeRelativeWithLayer(0, 0) { alpha = shown }
                        }
                    }
                    .padding(start = PaneSpace.l, end = PaneSpace.l, bottom = PaneSpace.m),
                content = content,
            )
        }
    }
}
