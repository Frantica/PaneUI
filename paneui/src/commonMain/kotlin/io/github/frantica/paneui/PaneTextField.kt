package io.github.frantica.paneui

import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import kotlin.math.roundToInt
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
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
 * Text the user types, such as a name, a password or a note.
 *
 * A [label] names the field and never goes away: it rests where the text goes, then moves up
 * above it once the field is focused or holds text. The [placeholder] is an example of what to
 * type, such as "name@example.com", shown while the field is empty. It is shown at once when there
 * is no label, and only while typing when there is one.
 *
 * While typed in, the field lifts out of its groove and gets an accent outline. A disabled field
 * is only an outline, with no fill. While the field is focused and holds text, a button at its end
 * clears it.
 *
 * Under the field, [helper] says what to type, and [error] replaces it in red, with a red outline,
 * when what was typed won't do; screen readers announce it. With [maxLength] a count sits at the
 * end of that line and turns red past the limit, without cutting what was typed.
 *
 * A [secure] field hides what is typed behind dots, with a button that shows it. With [maxLines]
 * above 1 the field grows with its text up to that many lines, then scrolls.
 *
 * It fills the width it is given. With a label it is a bar tall, without one a control tall.
 */
@Composable
public fun PaneTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    icon: ImageVector? = null,
    helper: String? = null,
    error: String? = null,
    maxLength: Int? = null,
    secure: Boolean = false,
    maxLines: Int = 1,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = if (secure) SecureKeyboard else KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    require(maxLines >= 1) { "maxLines must be at least 1, but it is $maxLines" }
    val colors = PaneTheme.colors
    val type = PaneTheme.type
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val pressed by interactions.collectPressAsState()
    val scale by animateFloatAsState(if (pressed && enabled) PressScale else 1f, PaneMotion.snap.spec())
    val typing = enabled && focused
    val lift by animateFloatAsState(if (typing) 1f else 0f, PaneMotion.snap.spec())
    val raised by animateFloatAsState(if (focused || value.isNotEmpty()) 1f else 0f, PaneMotion.settle.spec())
    val tooLong = maxLength != null && value.length > maxLength
    val wrong = enabled && (error != null || tooLong)
    // A problem turns the outline and label red, without a bounce.
    val alarm by animateFloatAsState(if (wrong) 1f else 0f, PaneMotion.snap.spec())
    var revealed by remember { mutableStateOf(false) }
    val multiline = maxLines > 1
    // Taller than a bar or a control only when very large text needs it.
    val height = if (label != null) textHeight(PaneSize.bar, type.smallLabel, type.body, room = PaneSpace.xs) else textHeight(PaneSize.control, type.body, room = PaneSpace.xs)
    val radius = PaneRadius.capsule(height)
    // A control-tall field is centred in a full touch target.
    val slack = ((PaneSize.touch - height) / 2).coerceAtLeast(0.dp)
    val fill = lerp(colors.well, colors.field, lift)
    val clearable = typing && value.isNotEmpty() && !secure
    val outline = lerp(colors.accentInk, colors.dangerInk, alarm)
    val selection = remember(colors) { TextSelectionColors(handleColor = colors.accent, backgroundColor = colors.accentSoft) }
    val hint = @Composable {
        BasicText(
            text = placeholder,
            style = type.body.copy(color = colors.inkMuted),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    val labelLine = with(density) { type.smallLabel.lineHeight.toDp() }
    val textLine = with(density) { type.body.lineHeight.toDp() }

    Column(modifier.fillMaxWidth()) {
        CompositionLocalProvider(LocalTextSelectionColors provides selection) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (multiline) Modifier.heightIn(min = height + slack * 2) else Modifier.height(height + slack * 2))
                    // Tab always moves on, even in a field of several lines, so the keyboard is never stuck in it.
                    .then(if (multiline) Modifier.onPreviewKeyEvent { event -> tabAway(event, focusManager) } else Modifier)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .semantics {
                        when {
                            error != null -> error(error)
                            tooLong -> error("Too long: ${value.length} of $maxLength characters")
                        }
                    },
                enabled = enabled,
                singleLine = !multiline,
                maxLines = maxLines,
                textStyle = type.body.copy(color = if (enabled) colors.ink else colors.inkMuted),
                cursorBrush = SolidColor(if (wrong) colors.dangerInk else colors.accent),
                visualTransformation = if (secure && !revealed) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                interactionSource = interactions,
                decorationBox = { field ->
                    Box(if (multiline) Modifier.fillMaxWidth() else Modifier.fillMaxSize()) {
                        Box(
                            Modifier
                                .matchParentSize()
                                .padding(vertical = slack)
                                .then(if (enabled) Modifier.paneSurface(fill, colors, radius, tier) else Modifier)
                                .then(
                                    if (enabled) Modifier.fieldOutline(outline, PaneSize.stroke, radius, maxOf(lift, alarm))
                                    else Modifier.fieldOutline(colors.hairline, PaneSize.hairline, radius),
                                ),
                        )
                        Row(
                            modifier = Modifier
                                .then(if (multiline) Modifier.fillMaxWidth().heightIn(min = height + slack * 2) else Modifier.fillMaxSize())
                                .padding(start = if (icon != null) PaneSpace.m else PaneSpace.l, end = if (clearable || secure) 0.dp else PaneSpace.l),
                            horizontalArrangement = Arrangement.spacedBy(PaneSpace.s),
                            verticalAlignment = if (multiline) Alignment.Top else Alignment.CenterVertically,
                        ) {
                            // On a field of several lines, the icon and buttons stay beside the first line.
                            val besideFirstLine = if (multiline) Modifier.padding(top = slack + (height - PaneSize.touch) / 2) else Modifier
                            icon?.let {
                                Box(
                                    if (multiline) Modifier.padding(top = slack + (height - PaneSize.icon) / 2) else Modifier,
                                ) { ControlIcon(it, colors.inkMuted) }
                            }
                            if (label == null) {
                                val rest = (height - textLine) / 2
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .then(if (multiline) Modifier.padding(vertical = slack + rest) else Modifier),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (value.isEmpty()) hint()
                                    field()
                                }
                            } else {
                                // Raised, the label and the text sit together in the middle of the field.
                                val top = (height - labelLine - textLine) / 2
                                val rest = (height - textLine) / 2
                                val shrink = type.smallLabel.fontSize.value / type.body.fontSize.value
                                val resting = if (enabled) lerp(colors.inkMuted, colors.accentInk, lift) else colors.inkMuted
                                Box(Modifier.weight(1f).then(if (multiline) Modifier.padding(vertical = slack) else Modifier.fillMaxHeight())) {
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
                                    Box(Modifier.padding(top = top + labelLine, bottom = if (multiline) top else 0.dp)) {
                                        if (value.isEmpty() && focused) hint()
                                        field()
                                    }
                                }
                            }
                            when {
                                secure -> Box(besideFirstLine) { RevealButton(revealed, enabled) { revealed = !revealed } }
                                clearable -> Box(besideFirstLine) { ClearButton(onClick = { onValueChange("") }, under = fill) }
                            }
                        }
                    }
                },
            )
        }
        SupportLine(
            message = error ?: helper,
            warn = error != null,
            count = maxLength?.let { "${value.length}/$it" },
            over = tooLong,
            enabled = enabled,
        )
    }
}

/** The keyboard a [PaneTextField] that is secure starts with: a password keyboard that doesn't learn or correct. */
private val SecureKeyboard = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false)

/**
 * The line under a field: its helper or error [message] and its character [count]. It grows in
 * when it gets something to say and keeps its last words while it shrinks away.
 */
@Composable
internal fun SupportLine(message: String?, warn: Boolean, count: String?, over: Boolean, enabled: Boolean) {
    val colors = PaneTheme.colors
    val type = PaneTheme.type
    val speaks = message != null || count != null
    val shown by animateFloatAsState(if (speaks) 1f else 0f, PaneMotion.snap.spec())
    val tint by animateFloatAsState(if (warn && enabled) 1f else 0f, PaneMotion.snap.spec())
    var last by remember { mutableStateOf(message) }
    if (message != null) last = message
    if (shown <= 0f && !speaks) return
    Row(
        Modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val height = (placeable.height * shown).roundToInt()
                layout(placeable.width, height) { placeable.placeWithLayer(0, 0) { alpha = shown } }
            }
            .padding(start = PaneSpace.l, end = PaneSpace.l, top = PaneSpace.xs),
        horizontalArrangement = Arrangement.spacedBy(PaneSpace.m),
    ) {
        BasicText(
            text = (message ?: last).orEmpty(),
            style = type.caption.copy(color = lerp(colors.inkMuted, colors.dangerInk, tint)),
            modifier = Modifier.weight(1f),
        )
        if (count != null) {
            BasicText(
                text = count,
                style = type.caption.copy(color = if (over && enabled) colors.dangerInk else colors.inkMuted, fontFeatureSettings = "tnum"),
                // The field already says how long it is; the count is for the eye.
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

/** A full touch target at the end of a secure field: an eye that shows the text, crossed out to hide it again. */
@Composable
private fun RevealButton(revealed: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = PaneTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val focused by interactions.collectIsFocusedAsState()
    // The line across the eye draws away as the text is shown, and back as it is hidden.
    val crossed by animateFloatAsState(if (revealed) 0f else 1f, PaneMotion.snap.spec())
    val ink = when {
        !enabled -> colors.inkMuted
        pressed -> colors.ink
        else -> colors.inkMuted
    }
    Box(
        modifier = Modifier
            .size(PaneSize.touch)
            .clickable(interactions, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = if (revealed) "Hide password" else "Show password" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(PaneSize.icon).focusRing(focused, colors.accentInk, PaneSize.icon / 2)) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(w / 11, cap = StrokeCap.Round)
            val eye = Path().apply {
                moveTo(w * 0.06f, h * 0.5f)
                quadraticTo(w * 0.5f, h * 0.02f, w * 0.94f, h * 0.5f)
                quadraticTo(w * 0.5f, h * 0.98f, w * 0.06f, h * 0.5f)
                close()
            }
            drawPath(eye, ink, style = stroke)
            drawCircle(ink, radius = w * 0.14f, center = center)
            if (crossed > 0f) {
                val from = Offset(w * 0.14f, h * 0.1f)
                val to = Offset(w * 0.86f, h * 0.9f)
                drawLine(ink, from, from + (to - from) * crossed.coerceIn(0f, 1f), w / 11, StrokeCap.Round)
            }
        }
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

/** Moves focus on for Tab, or back for Shift+Tab, and says whether it did. */
internal fun tabAway(event: KeyEvent, focusManager: FocusManager): Boolean {
    if (event.key != Key.Tab) return false
    // Both the press and the release are used up, so no tab character is typed.
    if (event.type == KeyEventType.KeyDown) {
        focusManager.moveFocus(if (event.isShiftPressed) FocusDirection.Previous else FocusDirection.Next)
    }
    return true
}
