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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.glass.PaneBackdrop
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneGlass
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace

/**
 * A search field in a glass bar that floats over the page, for filtering what's on screen. It
 * shows [placeholder] until something is typed, and a clear button while there is text.
 *
 * With [onClose], a round glass button beside it ends the search, and so does the back button
 * once the keyboard is down. [focusOnShow] puts the cursor in the field as it appears.
 */
@Composable
public fun PaneSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    backdrop: PaneBackdrop,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
    onClose: (() -> Unit)? = null,
    focusOnShow: Boolean = false,
    enabled: Boolean = true,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    val colors = PaneTheme.colors
    val type = PaneTheme.type
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val focus = remember { FocusRequester() }
    val close by rememberUpdatedState(onClose)
    // The field is a control tall in a bar-tall row, so the page keeps its place when search opens.
    // Both grow when very large text needs it.
    val slack = (PaneSize.topBar - PaneSize.control) / 2
    val row = textHeight(PaneSize.topBar, PaneTheme.type.body, room = slack + PaneSpace.xs)
    val radius = PaneRadius.capsule(row - slack * 2)
    val lift by animateFloatAsState(if (focused && enabled) 1f else 0f, PaneMotion.snap.spec())
    val clearable = enabled && query.isNotEmpty()
    val selection = remember(colors) { TextSelectionColors(handleColor = colors.accent, backgroundColor = colors.accentSoft) }
    LaunchedEffect(Unit) { if (focusOnShow && enabled) focus.requestFocus() }
    PaneBackHandler(onClose != null) { close?.invoke() }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PaneSpace.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalTextSelectionColors provides selection) {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .height(row)
                    .focusRequester(focus),
                enabled = enabled,
                singleLine = true,
                textStyle = type.body.copy(color = if (enabled) colors.ink else colors.inkMuted),
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = keyboardActions,
                interactionSource = interactions,
                decorationBox = { field ->
                    Box(Modifier.fillMaxSize()) {
                        Box(
                            Modifier
                                .matchParentSize()
                                .padding(vertical = slack)
                                .paneGlass(backdrop, colors, radius, if (enabled) tier else PaneGlassTier.Matte)
                                .fieldOutline(colors.accentInk, PaneSize.stroke, radius, lift),
                        )
                        // The row keeps the full height, so the clear button keeps a full touch target.
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = PaneSpace.m, end = if (clearable) 0.dp else PaneSpace.l),
                            horizontalArrangement = Arrangement.spacedBy(PaneSpace.s),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SearchGlyph(colors.inkMuted)
                            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (query.isEmpty()) {
                                    BasicText(
                                        text = placeholder,
                                        style = type.body.copy(color = colors.inkMuted),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                field()
                            }
                            if (clearable) ClearButton(onClick = { onQueryChange("") }, under = colors.surface)
                        }
                    }
                },
            )
        }
        if (onClose != null) CloseButton(backdrop, tier) { close?.invoke() }
    }
}

/** A round glass button, a control wide in a bar-tall touch area, with a cross; it shades while pressed. */
@Composable
private fun CloseButton(backdrop: PaneBackdrop, tier: PaneGlassTier, onClick: () -> Unit) {
    val colors = PaneTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val focused by interactions.collectIsFocusedAsState()
    val shade by animateFloatAsState(if (pressed) 1f else 0f, PaneMotion.snap.spec())
    val radius = PaneRadius.capsule(PaneSize.control)
    Box(
        modifier = Modifier
            .size(PaneSize.topBar)
            .clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Close search" }
            .padding((PaneSize.topBar - PaneSize.control) / 2)
            .focusRing(focused, colors.accentInk, radius)
            .paneGlass(backdrop, colors, radius, tier)
            .drawWithContent {
                drawContent()
                // The press shows as a shade, so the glass never has to move.
                if (shade > 0f) drawCircle(colors.well, alpha = shade)
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(PaneSize.icon)) {
            val arm = size.minDimension * 0.3f
            val stroke = size.minDimension / 9
            val c = center
            drawLine(colors.ink, Offset(c.x - arm, c.y - arm), Offset(c.x + arm, c.y + arm), stroke, StrokeCap.Round)
            drawLine(colors.ink, Offset(c.x - arm, c.y + arm), Offset(c.x + arm, c.y - arm), stroke, StrokeCap.Round)
        }
    }
}

/** A magnifying glass, drawn so the library needs no icon set. */
@Composable
private fun SearchGlyph(color: Color) {
    Canvas(Modifier.size(PaneSize.icon)) {
        val w = size.width
        val stroke = w / 9
        drawCircle(color, radius = w * 0.3f, center = Offset(w * 0.44f, w * 0.44f), style = Stroke(stroke))
        drawLine(color, Offset(w * 0.66f, w * 0.66f), Offset(w * 0.88f, w * 0.88f), stroke, StrokeCap.Round)
    }
}
