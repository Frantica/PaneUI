package io.github.frantica.paneui

import io.github.frantica.paneui.tokens.PaneSpace
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/**
 * Picks a whole number within [range], one [step] at a time, such as servings or copies: a minus
 * and a plus button around the value. A button that would leave [range] is disabled.
 *
 * With a [label] the name sits at the start. It is as wide as its content; pass
 * `Modifier.fillMaxWidth()` to push the buttons to the end.
 */
@Composable
public fun PaneStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    modifier: Modifier = Modifier,
    label: String? = null,
    step: Int = 1,
    enabled: Boolean = true,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    require(step > 0) { "A stepper moves by a positive step" }
    val body = @Composable { mod: Modifier -> StepperBody(value, onValueChange, range, step, label, enabled, tier, mod) }
    if (label == null) body(modifier) else LabelRow(label, enabled, modifier) { body(Modifier) }
}

@Composable
private fun StepperBody(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    step: Int,
    label: String?,
    enabled: Boolean,
    tier: PaneGlassTier,
    modifier: Modifier,
) {
    val colors = PaneTheme.colors
    // The capsule is a control tall, centred in a full touch target, both taller with very large text.
    val tall = textHeight(PaneSize.touch, PaneTheme.type.label, room = PaneSpace.xs)
    val slack = (PaneSize.touch - PaneSize.control) / 2
    val name = label?.let { " $it" } ?: ""
    Box(modifier.height(tall)) {
        Box(
            Modifier
                .matchParentSize()
                .padding(vertical = slack)
                .paneSurface(colors.well, colors, PaneRadius.capsule(tall - slack * 2), if (enabled) tier else PaneGlassTier.Matte),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton(
                plus = false,
                enabled = enabled && canStep(value, -step, range),
                description = "Decrease$name",
                onClick = { onValueChange(stepperNext(value, -step, range)) },
            )
            BasicText(
                text = value.toString(),
                style = PaneTheme.type.label.copy(
                    color = if (enabled) colors.ink else colors.inkMuted,
                    textAlign = TextAlign.Center,
                    fontFeatureSettings = "tnum",
                ),
                maxLines = 1,
                modifier = Modifier
                    .widthIn(min = PaneSize.small)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
            StepButton(
                plus = true,
                enabled = enabled && canStep(value, step, range),
                description = "Increase$name",
                onClick = { onValueChange(stepperNext(value, step, range)) },
            )
        }
    }
}

/** A full touch target with a minus or plus in a small circle that shades while pressed. Held, it repeats. */
@Composable
private fun StepButton(plus: Boolean, enabled: Boolean, description: String, onClick: () -> Unit) {
    val colors = PaneTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val focused by interactions.collectIsFocusedAsState()
    val shade by animateFloatAsState(if (pressed && enabled) 1f else 0f, PaneMotion.snap.spec())
    val scale by animateFloatAsState(if (pressed && enabled) PressScale else 1f, PaneMotion.snap.spec())
    val ink = if (enabled) colors.ink else colors.inkMuted
    val step by rememberUpdatedState(onClick)
    val can by rememberUpdatedState(enabled)
    // Held, it waits a moment and then keeps stepping until let go or the end of the range.
    var repeated by remember { mutableStateOf(false) }
    LaunchedEffect(interactions) {
        interactions.interactions.collectLatest { interaction ->
            if (interaction is PressInteraction.Press) {
                repeated = false
                delay(PaneMotion.repeatDelayMillis)
                while (can) {
                    repeated = true
                    step()
                    delay(PaneMotion.repeatMillis)
                }
            }
        }
    }
    Box(
        modifier = Modifier
            .size(PaneSize.touch)
            .clickable(interactions, indication = null, enabled = enabled, role = Role.Button) {
                // Letting go after a repeat shouldn't add one more step.
                if (repeated) repeated = false else onClick()
            }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        // The circle sits 4 dp inside the capsule, so its radius is concentric with the capsule's.
        Canvas(
            Modifier
                .size(PaneSize.small)
                .focusRing(focused, colors.accentInk, PaneSize.small / 2)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
        ) {
            if (shade > 0f) drawCircle(colors.well, alpha = shade)
            val arm = PaneSize.icon.toPx() * 0.36f
            val stroke = PaneSize.icon.toPx() / 9
            drawLine(ink, Offset(center.x - arm, center.y), Offset(center.x + arm, center.y), stroke, StrokeCap.Round)
            if (plus) drawLine(ink, Offset(center.x, center.y - arm), Offset(center.x, center.y + arm), stroke, StrokeCap.Round)
        }
    }
}

/** The value one [delta] on from [value], kept inside [range] and never overflowing. */
internal fun stepperNext(value: Int, delta: Int, range: IntRange): Int =
    (value.toLong() + delta).coerceIn(range.first.toLong(), range.last.toLong()).toInt()

/** Whether a step of [delta] from [value] still changes it inside [range]. */
internal fun canStep(value: Int, delta: Int, range: IntRange): Boolean = stepperNext(value, delta, range) != value
