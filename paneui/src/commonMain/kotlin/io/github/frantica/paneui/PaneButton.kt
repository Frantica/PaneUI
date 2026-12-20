package io.github.frantica.paneui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSpace

/** How much attention a button asks for. Use [Prominent] once per screen. */
public enum class PaneButtonStyle { Prominent, Soft, Plain }

/** A button labelled with what it does, such as "Save changes" rather than "OK". */
@Composable
public fun PaneButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PaneButtonStyle = PaneButtonStyle.Soft,
    enabled: Boolean = true,
) {
    val colors = PaneTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val focused by interactions.collectIsFocusedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, PaneMotion.snap.spec())

    val container = when {
        style == PaneButtonStyle.Plain -> Color.Transparent
        !enabled -> colors.surface
        style == PaneButtonStyle.Prominent -> colors.accent
        else -> colors.accentSoft
    }
    val ink = when {
        !enabled -> colors.inkMuted
        style == PaneButtonStyle.Prominent -> colors.onAccent
        else -> colors.accentInk
    }
    val shape = RoundedCornerShape(PaneRadius.control)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .then(if (focused) Modifier.border(2.dp, colors.accentInk, shape) else Modifier)
            .clip(shape)
            .background(container)
            .clickable(
                interactionSource = interactions,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = PaneSpace.l, vertical = PaneSpace.m),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text = label, style = PaneTheme.type.label.copy(color = ink, textAlign = TextAlign.Center))
    }
}
