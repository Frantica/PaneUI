package io.github.frantica.paneui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneCapsuleShadow
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace

/**
 * How much attention a button asks for. Use [Prominent] once per screen, and [Destructive] only to
 * confirm something that can't be undone.
 */
public enum class PaneButtonStyle { Prominent, Soft, Plain, Destructive }

/** How tall a button is. Every size still takes a full touch target. */
public enum class PaneButtonSize(internal val height: Dp, internal val padding: Dp) {
    /** Inside rows and toolbars. It still takes a full touch target. */
    Small(PaneSize.small, PaneSpace.m),
    Medium(PaneSize.control, PaneSpace.l),

    /** The main action on a screen. */
    Large(PaneSize.large, PaneSpace.xxl),
}

/**
 * A button labelled with what it does, such as "Save changes" rather than "OK". It is as wide as
 * its label; pass `Modifier.fillMaxWidth()` to stretch it.
 */
@Composable
public fun PaneButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PaneButtonStyle = PaneButtonStyle.Soft,
    size: PaneButtonSize = PaneButtonSize.Medium,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val text = when (size) {
        PaneButtonSize.Small -> PaneTheme.type.smallLabel
        PaneButtonSize.Medium -> PaneTheme.type.label
        PaneButtonSize.Large -> PaneTheme.type.largeLabel
    }
    ButtonFrame(onClick, modifier, style, size, enabled, size.padding) { ink ->
        icon?.let { ControlIcon(it, ink) }
        BasicText(label, style = text.copy(color = ink, textAlign = TextAlign.Center))
    }
}

/**
 * A round button with only an icon. [description] says what it does: screen readers read it, and
 * holding the button shows it as a tooltip.
 */
@Composable
public fun PaneIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PaneButtonStyle = PaneButtonStyle.Soft,
    size: PaneButtonSize = PaneButtonSize.Medium,
    enabled: Boolean = true,
) {
    // Holding the button names it, since it has no words of its own.
    PaneTooltipBox(description, modifier) {
        ButtonFrame(
            onClick = onClick,
            modifier = Modifier.semantics { contentDescription = description },
            style = style,
            size = size,
            enabled = enabled,
            padding = 0.dp,
            // Stays round when a row runs out of room.
            shape = Modifier.requiredSize(size.height),
        ) { ink ->
            ControlIcon(icon, ink)
        }
    }
}

@Composable
private fun ButtonFrame(
    onClick: () -> Unit,
    modifier: Modifier,
    style: PaneButtonStyle,
    size: PaneButtonSize,
    enabled: Boolean,
    padding: Dp,
    shape: Modifier = Modifier,
    content: @Composable (ink: Color) -> Unit,
) {
    val colors = PaneTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val focused by interactions.collectIsFocusedAsState()
    val scale by animateFloatAsState(if (pressed) PressScale else 1f, PaneMotion.snap.spec())
    // The capsule relaxes into a pane under the finger.
    // Read only while drawing, so pressing redraws the button without recomposing it.
    val radius = animateDpAsState(
        if (pressed) PaneRadius.pressed(size.height) else PaneRadius.capsule(size.height),
        PaneMotion.snap.spec(),
    )
    val fill = when {
        style == PaneButtonStyle.Plain -> if (pressed) colors.well else null
        style == PaneButtonStyle.Prominent && enabled -> colors.accent
        style == PaneButtonStyle.Destructive && enabled -> colors.danger
        else -> colors.well
    }
    val ink = when {
        !enabled -> colors.inkMuted
        style == PaneButtonStyle.Prominent -> colors.onAccent
        style == PaneButtonStyle.Destructive -> colors.onDanger
        style == PaneButtonStyle.Plain -> colors.accentInk
        else -> colors.ink
    }
    val tier = if (enabled && style != PaneButtonStyle.Plain) PaneTheme.tier else PaneGlassTier.Matte
    // The main action floats a little, and sinks to the page under the finger.
    val raised = enabled && (style == PaneButtonStyle.Prominent || style == PaneButtonStyle.Destructive)
    val lift by animateFloatAsState(if (pressed) 0f else 1f, PaneMotion.snap.spec())

    Row(
        modifier = modifier
            .clickable(interactions, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .touchTarget()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(shape)
            .then(if (raised) Modifier.paneCapsuleShadow { lift } else Modifier)
            .focusRing(focused, colors.accentInk) { radius.value }
            .then(if (fill != null) Modifier.paneSurface(fill, colors, { radius.value }, tier) else Modifier)
            .defaultMinSize(minWidth = size.height, minHeight = size.height)
            .padding(horizontal = padding),
        horizontalArrangement = Arrangement.spacedBy(PaneSpace.s, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) { content(ink) }
}
