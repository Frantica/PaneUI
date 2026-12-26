package io.github.frantica.paneui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace

/**
 * One line of text the user types, such as a name or a search. The [placeholder] says what to
 * type, such as "Search recipes", and hides once there is text. While the field is focused and
 * holds text, a button at its end clears it.
 *
 * It fills the width it is given.
 */
@Composable
public fun PaneTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    icon: ImageVector? = null,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    val colors = PaneTheme.colors
    val type = PaneTheme.type
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val pressed by interactions.collectPressAsState()
    val scale by animateFloatAsState(if (pressed && enabled) PressScale else 1f, PaneMotion.snap.spec())
    val radius = PaneRadius.capsule(PaneSize.control)
    // The field is drawn a control tall, centred in a full touch target.
    val slack = (PaneSize.touch - PaneSize.control) / 2
    val clearable = enabled && focused && value.isNotEmpty()
    val selection = remember(colors) { TextSelectionColors(handleColor = colors.accent, backgroundColor = colors.accentSoft) }

    CompositionLocalProvider(LocalTextSelectionColors provides selection) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier
                .fillMaxWidth()
                .height(PaneSize.touch)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            enabled = enabled,
            singleLine = true,
            textStyle = type.body.copy(color = if (enabled) colors.ink else colors.inkMuted),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            interactionSource = interactions,
            decorationBox = { field ->
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .padding(vertical = slack)
                            .focusRing(focused, colors.accentInk, radius)
                            .paneSurface(colors.well, colors, radius, if (enabled) tier else PaneGlassTier.Matte),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = if (icon != null) PaneSpace.m else PaneSpace.l, end = if (clearable) 0.dp else PaneSpace.l),
                        horizontalArrangement = Arrangement.spacedBy(PaneSpace.s),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        icon?.let { ControlIcon(it, colors.inkMuted) }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (value.isEmpty()) {
                                BasicText(
                                    text = placeholder,
                                    style = type.body.copy(color = colors.inkMuted),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            field()
                        }
                        if (clearable) ClearButton(onClick = { onValueChange("") })
                    }
                }
            },
        )
    }
}

/** A full touch target at the end of the field, with a small filled mark in its middle. */
@Composable
internal fun ClearButton(onClick: () -> Unit, under: Color = PaneTheme.colors.well) {
    val colors = PaneTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val focused by interactions.collectIsFocusedAsState()
    Box(
        modifier = Modifier
            .size(PaneSize.touch)
            .clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Clear text" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(PaneSize.icon).focusRing(focused, colors.accentInk, PaneSize.icon / 2)) {
            drawCircle(if (pressed) colors.ink else colors.inkMuted)
            // A cross cut out of the disc, in the colour of the field.
            val arm = size.minDimension * 0.17f
            val stroke = size.minDimension / 9
            val c = center
            drawLine(under, Offset(c.x - arm, c.y - arm), Offset(c.x + arm, c.y + arm), stroke, StrokeCap.Round)
            drawLine(under, Offset(c.x - arm, c.y + arm), Offset(c.x + arm, c.y - arm), stroke, StrokeCap.Round)
        }
    }
}
