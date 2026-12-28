package io.github.frantica.paneui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneGap
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import io.github.frantica.paneui.tokens.paneCorner

/**
 * A field that opens a menu of choices, such as a diet or a country, and shows the one chosen.
 *
 * It looks like a [PaneTextField], with a chevron at its end instead of typing. A tap calls
 * [onClick]: open a [PaneMenu] from the same [anchor], filled with [PaneMenuChoice]s, and pass
 * [open] while it shows. The menu is as wide as the field. While open, the field lifts with an
 * accent outline and the chevron turns up.
 *
 * A [label] names the field and moves up above the [value] once one is chosen; without a value the
 * [placeholder] shows, such as "Choose a diet". [helper] and [error] sit under it, as on a text field.
 *
 * It fills the width it is given. With a label it is a bar tall, without one a control tall.
 */
@Composable
public fun PaneSelectField(
    value: String?,
    onClick: () -> Unit,
    anchor: PaneAnchor,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    icon: ImageVector? = null,
    open: Boolean = false,
    helper: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    val colors = PaneTheme.colors
    val type = PaneTheme.type
    val density = LocalDensity.current
    SideEffect { anchor.widen = true }
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val focused by interactions.collectIsFocusedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) PressScale else 1f, PaneMotion.snap.spec())
    val lift by animateFloatAsState(if (open && enabled) 1f else 0f, PaneMotion.snap.spec())
    val turn by animateFloatAsState(if (open) 1f else 0f, PaneMotion.snap.spec())
    val alarm by animateFloatAsState(if (error != null && enabled) 1f else 0f, PaneMotion.snap.spec())
    val raised by animateFloatAsState(if (value != null) 1f else 0f, PaneMotion.settle.spec())
    // Taller than a bar or a control only when very large text needs it.
    val height = if (label != null) textHeight(PaneSize.bar, type.smallLabel, type.body, room = PaneSpace.xs) else textHeight(PaneSize.control, type.body, room = PaneSpace.xs)
    val radius = PaneRadius.capsule(height)
    val slack = ((PaneSize.touch - height) / 2).coerceAtLeast(0.dp)
    val fill = lerp(colors.well, colors.field, lift)
    val ink = if (enabled) colors.ink else colors.inkMuted
    val labelLine = with(density) { type.smallLabel.lineHeight.toDp() }
    val textLine = with(density) { type.body.lineHeight.toDp() }

    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(height + slack * 2)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .paneAnchor(anchor)
                .clickable(interactions, indication = null, enabled = enabled, role = Role.DropdownList, onClick = onClick)
                .semantics {
                    stateDescription = if (open) "Open" else "Closed"
                    if (error != null) error(error)
                }
                .padding(vertical = slack),
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .then(if (enabled) Modifier.paneSurface(fill, colors, radius, tier) else Modifier)
                    .then(
                        if (enabled) Modifier.fieldOutline(lerp(colors.accentInk, colors.dangerInk, alarm), PaneSize.stroke, radius, maxOf(lift, alarm))
                        else Modifier.fieldOutline(colors.hairline, PaneSize.hairline, radius),
                    )
                    .focusRing(focused, colors.accentInk, radius),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(height)
                    .padding(start = if (icon != null) PaneSpace.m else PaneSpace.l, end = PaneSpace.m),
                horizontalArrangement = Arrangement.spacedBy(PaneSpace.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                icon?.let { ControlIcon(it, colors.inkMuted) }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    val rest = (height - textLine) / 2
                    if (label == null) {
                        BasicText(
                            text = value ?: placeholder,
                            style = type.body.copy(color = if (value != null) ink else colors.inkMuted),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = rest),
                        )
                    } else {
                        // Raised, the label and the value sit together in the middle of the field.
                        val top = (height - labelLine - textLine) / 2
                        val shrink = type.smallLabel.fontSize.value / type.body.fontSize.value
                        val resting = if (enabled) lerp(colors.inkMuted, colors.accentInk, lift) else colors.inkMuted
                        BasicText(
                            text = label,
                            style = type.body.copy(color = lerp(resting, colors.dangerInk, alarm)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(top = rest)
                                .graphicsLayer {
                                    transformOrigin = TransformOrigin(0f, 0f)
                                    val s = 1f - (1f - shrink) * raised
                                    scaleX = s
                                    scaleY = s
                                    translationY = -(rest - top).toPx() * raised
                                },
                        )
                        if (value != null) {
                            BasicText(
                                text = value,
                                style = type.body.copy(color = ink),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(top = top + labelLine)
                                    .graphicsLayer { alpha = raised.coerceIn(0f, 1f) },
                            )
                        }
                    }
                }
                Canvas(Modifier.size(PaneSize.icon)) {
                    val arm = size.minDimension * 0.18f
                    // Points down while closed and turns up while open.
                    rotate(90f + 180f * turn) {
                        drawChevron(if (enabled) colors.inkMuted else colors.hairline, Offset(center.x + arm / 2, center.y), -arm, arm, size.minDimension / 9)
                    }
                }
            }
        }
        SupportLine(message = error ?: helper, warn = error != null, count = null, over = false, enabled = enabled)
    }
}

/**
 * One choice in a [PaneMenu] opened from a [PaneSelectField]. The [selected] one carries a check
 * at its end. Choosing one runs [onClick] and closes the menu.
 */
@Composable
public fun PaneMenuChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = PaneTheme.colors
    val close = LocalMenuClose.current
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val focused by interactions.collectIsFocusedAsState()
    val shade by animateFloatAsState(if (pressed && enabled) 1f else 0f, PaneMotion.snap.spec())
    // The check is already drawn when the menu opens; it draws in only on a new choice.
    val check = remember { Animatable(if (selected) 1f else 0f) }
    LaunchedEffect(selected) { check.animateTo(if (selected) 1f else 0f, PaneMotion.snap.spec()) }
    val radius = PaneRadius.concentric(PaneRadius.group, PaneSpace.xs)
    val ink = if (enabled) colors.ink else colors.inkMuted
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectable(selected, interactions, indication = null, enabled = enabled, role = Role.RadioButton) {
                onClick()
                close()
            }
            .focusRing(focused, colors.accentInk, radius)
            .drawBehind {
                if (shade > 0f) drawPath(paneCorner(radius.toPx(), size).path(size), colors.well, alpha = shade)
            }
            .defaultMinSize(minHeight = PaneSize.touch)
            // Text sits as far in as it does in a list or a field.
            .padding(horizontal = PaneGap.inset),
        horizontalArrangement = Arrangement.spacedBy(PaneGap.item),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = label,
            style = PaneTheme.type.body.copy(color = ink),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Canvas(Modifier.size(PaneSize.icon)) { drawCheck(check.value, if (enabled) colors.accentInk else colors.inkMuted, size.width / 24f) }
    }
}
