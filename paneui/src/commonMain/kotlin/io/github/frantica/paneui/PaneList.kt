package io.github.frantica.paneui

import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneShape
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace

/**
 * Rows grouped on one surface, such as the settings for one subject. The [title] above names the
 * group and the [footer] below explains it. Put [PaneListRow]s and [PaneListSwitch]es in it; it
 * draws a hairline between them.
 *
 * It fills the width it is given.
 */
@Composable
public fun PaneListSection(
    modifier: Modifier = Modifier,
    title: String? = null,
    footer: String? = null,
    content: @Composable () -> Unit,
) {
    val colors = PaneTheme.colors
    val type = PaneTheme.type
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(PaneSpace.s)) {
        title?.let {
            BasicText(it, Modifier.padding(horizontal = PaneSpace.l), style = type.label.copy(color = colors.inkMuted))
        }
        Rows(content)
        footer?.let {
            BasicText(it, Modifier.padding(horizontal = PaneSpace.l), style = type.caption.copy(color = colors.inkMuted))
        }
    }
}

/** Stacks the rows on the surface and draws the lines between them, from where the text starts. */
@Composable
private fun Rows(content: @Composable () -> Unit) {
    val colors = PaneTheme.colors
    var lines by remember { mutableStateOf(emptyList<Int>()) }
    Layout(
        content = content,
        modifier = Modifier
            .fillMaxWidth()
            .clip(PaneShape(PaneRadius.group))
            .paneSurface(colors.surface, colors, PaneRadius.group, PaneGlassTier.Matte)
            .drawWithContent {
                drawContent()
                val inset = PaneSpace.l.toPx()
                val start = if (layoutDirection == LayoutDirection.Rtl) 0f else inset
                val end = if (layoutDirection == LayoutDirection.Rtl) size.width - inset else size.width
                for (y in lines) drawLine(colors.hairline, Offset(start, y - 0.5f), Offset(end, y - 0.5f), 1f)
            },
    ) { rows, constraints ->
        val loose = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        val placed = rows.map { it.measure(loose) }
        val tops = placed.runningFold(0) { y, row -> y + row.height }
        val between = tops.drop(1).dropLast(1)
        if (between != lines) lines = between
        layout(constraints.maxWidth, tops.last()) {
            placed.forEachIndexed { i, row -> row.placeRelative(0, tops[i]) }
        }
    }
}

/**
 * One line in a [PaneListSection]: a [label], an optional [detail] under it and an optional
 * [value] at the end, such as "Medium". With [onClick] it is a button and shows a chevron at the
 * end, which says it opens something. [trailing] holds a small control instead.
 */
@Composable
public fun PaneListRow(
    label: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    value: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    ListRow(label, modifier, detail, value, icon, enabled, onClick, trailing, end = if (onClick != null) { { Chevron() } } else null)
}

/** The body of a list row, with [end] in place of the chevron and [described] for more semantics. */
@Composable
internal fun ListRow(
    label: String,
    modifier: Modifier,
    detail: String?,
    value: String?,
    icon: ImageVector?,
    enabled: Boolean,
    onClick: (() -> Unit)?,
    trailing: (@Composable () -> Unit)?,
    end: (@Composable () -> Unit)?,
    described: SemanticsPropertyReceiver.() -> Unit = {},
) {
    val colors = PaneTheme.colors
    val type = PaneTheme.type
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val focused by interactions.collectIsFocusedAsState()
    val shade by animateFloatAsState(if (pressed && enabled) 1f else 0f, PaneMotion.snap.spec())
    val action = if (onClick != null) {
        Modifier.clickable(interactions, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
    } else {
        Modifier.semantics(mergeDescendants = true) {}
    }
    val swipeActions = LocalSwipeActions.current
    val offered = if (swipeActions.isEmpty()) Modifier else Modifier.semantics { customActions = swipeActions }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(action)
            .then(offered)
            .semantics(properties = described)
            .drawBehind {
                if (shade > 0f) drawRect(colors.well, alpha = shade)
                // Rows sit flush in their group, so the focus ring goes inside the row.
                if (focused) {
                    val ring = PaneSize.focusRing.toPx()
                    drawRect(
                        colors.accentInk,
                        topLeft = Offset(ring / 2, ring / 2),
                        size = size.copy(width = size.width - ring, height = size.height - ring),
                        style = Stroke(ring),
                    )
                }
            }
            .defaultMinSize(minHeight = PaneSize.touch)
            .padding(horizontal = PaneSpace.l, vertical = PaneSpace.s),
        horizontalArrangement = Arrangement.spacedBy(PaneSpace.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val ink = if (enabled) colors.ink else colors.inkMuted
        icon?.let { ControlIcon(it, if (enabled) colors.accentInk else colors.inkMuted) }
        Column(Modifier.weight(1f)) {
            BasicText(label, style = type.body.copy(color = ink), maxLines = 2, overflow = TextOverflow.Ellipsis)
            detail?.let { BasicText(it, style = type.caption.copy(color = colors.inkMuted)) }
        }
        value?.let { BasicText(it, style = type.body.copy(color = colors.inkMuted), maxLines = 1) }
        trailing?.invoke()
        end?.invoke()
    }
}

/** A row that turns a setting on or off, such as "Show previews". The whole row toggles it. */
@Composable
public fun PaneListSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    PaneSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier.fillMaxWidth().padding(horizontal = PaneSpace.l),
        label = label,
        enabled = enabled,
        tier = tier,
    )
}

/** Points to the end of the row, mirrored for right-to-left. */
@Composable
private fun Chevron() {
    val color = PaneTheme.colors.inkMuted
    Canvas(Modifier.size(PaneSize.icon)) {
        val w = size.width
        val path = Path().apply {
            moveTo(w * 0.38f, w * 0.2f)
            lineTo(w * 0.66f, w * 0.5f)
            lineTo(w * 0.38f, w * 0.8f)
        }
        val flip = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
        scale(flip, 1f) {
            drawPath(path, color, style = Stroke(w / 9, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
