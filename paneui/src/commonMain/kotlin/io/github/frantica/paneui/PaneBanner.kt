package io.github.frantica.paneui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneSurface
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneColors
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import kotlin.math.roundToInt
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity

/** What a [PaneBanner] tells the user about, which picks its mark and colour. */
public enum class PaneBannerKind {
    /** Something worth knowing, such as "Prices are shown in euros". */
    Info,

    /** Something that worked, such as "Your recipes are backed up". */
    Success,

    /** Something to deal with soon, such as "Storage is nearly full". */
    Warning,

    /** Something that failed, such as "Recipes couldn't sync". */
    Error,
}

/**
 * A message that stays in the page, above the content it is about, until it is dealt with: unlike
 * a toast, it doesn't go away by itself. Its [kind] gives it a mark and a colour; the words say
 * the rest, so they are never left to the colour alone.
 *
 * An optional [title] leads, in the kind's colour. An [action] such as "Try again" adds a button
 * under the [message], and [onDismiss] adds a close button. While [visible] turns false it shrinks
 * away, and grows back in when it turns true; it doesn't animate on first render. Screen readers
 * announce it when it appears, an error at once.
 *
 * It fills the width it is given.
 */
@Composable
public fun PaneBanner(
    message: String,
    modifier: Modifier = Modifier,
    kind: PaneBannerKind = PaneBannerKind.Info,
    title: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    visible: Boolean = true,
) {
    val colors = PaneTheme.colors
    val type = PaneTheme.type
    val shown = remember { Animatable(if (visible) 1f else 0f) }
    LaunchedEffect(visible) { shown.animateTo(if (visible) 1f else 0f, PaneMotion.snap.spec()) }
    if (!visible && shown.value <= 0f) return
    val tint = kind.ink(colors)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val p = shown.value.coerceIn(0f, 1f)
                layout(placeable.width, (placeable.height * p).roundToInt()) {
                    placeable.placeRelativeWithLayer(0, 0) { alpha = p }
                }
            }
            .paneSurface(colors.surface, colors, PaneRadius.group, PaneGlassTier.Matte)
            .padding(start = PaneSpace.l, end = if (onDismiss != null) 0.dp else PaneSpace.l),
        horizontalArrangement = Arrangement.spacedBy(PaneSpace.m),
    ) {
        // A small button takes a full touch target; its spare height stands in for some of the padding.
        val buttonSlack = if (action != null && onAction != null) (PaneSize.touch - PaneSize.small) / 2 else 0.dp
        Column(
            Modifier.weight(1f).padding(top = PaneSpace.m, bottom = (PaneSpace.m - buttonSlack).coerceAtLeast(0.dp)),
            verticalArrangement = Arrangement.spacedBy(PaneSpace.s - buttonSlack / 2),
        ) {
            Row(
                Modifier.semantics(mergeDescendants = true) {
                    liveRegion = if (kind == PaneBannerKind.Error) LiveRegionMode.Assertive else LiveRegionMode.Polite
                },
                horizontalArrangement = Arrangement.spacedBy(PaneSpace.m),
            ) {
                // The mark sits beside the first line of text.
                val firstLine = with(LocalDensity.current) { (title?.let { type.label } ?: type.body).lineHeight.toDp() }
                Box(Modifier.padding(top = ((firstLine - PaneSize.icon) / 2).coerceAtLeast(0.dp)), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(PaneSize.icon).semantics { contentDescription = kind.word }) { drawMark(kind, tint, colors.surface) }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PaneSpace.xs)) {
                    title?.let { BasicText(it, style = type.label.copy(color = tint)) }
                    BasicText(message, style = type.body.copy(color = if (title != null) colors.inkMuted else colors.ink))
                }
            }
            if (action != null && onAction != null) {
                Box(Modifier.padding(start = PaneSize.icon + PaneSpace.m)) {
                    PaneButton(action, onAction, size = PaneButtonSize.Small)
                }
            }
        }
        if (onDismiss != null) DismissButton(onDismiss)
    }
}

private fun PaneBannerKind.ink(colors: PaneColors): Color = when (this) {
    PaneBannerKind.Info -> colors.accentInk
    PaneBannerKind.Success -> colors.successInk
    PaneBannerKind.Warning -> colors.warningInk
    PaneBannerKind.Error -> colors.dangerInk
}

private val PaneBannerKind.word: String
    get() = when (this) {
        PaneBannerKind.Info -> "Information"
        PaneBannerKind.Success -> "Done"
        PaneBannerKind.Warning -> "Warning"
        PaneBannerKind.Error -> "Error"
    }

/** A disc, or a triangle for a warning, in [tint], with its sign cut out in [cut]. */
private fun DrawScope.drawMark(kind: PaneBannerKind, tint: Color, cut: Color) {
    val w = size.width
    val stroke = w / 9
    when (kind) {
        PaneBannerKind.Warning -> {
            val triangle = Path().apply {
                moveTo(w * 0.5f, w * 0.1f)
                lineTo(w * 0.94f, w * 0.88f)
                lineTo(w * 0.06f, w * 0.88f)
                close()
            }
            drawPath(triangle, tint)
            drawPath(triangle, tint, style = Stroke(stroke, join = StrokeJoin.Round))
        }
        else -> drawCircle(tint)
    }
    when (kind) {
        PaneBannerKind.Info -> {
            drawCircle(cut, radius = stroke * 0.6f, center = Offset(w * 0.5f, w * 0.3f))
            drawLine(cut, Offset(w * 0.5f, w * 0.47f), Offset(w * 0.5f, w * 0.74f), stroke, StrokeCap.Round)
        }
        PaneBannerKind.Success -> translate(w * 0.18f, w * 0.18f) { drawCheck(1f, cut, w * 0.64f / 24f) }
        PaneBannerKind.Warning -> {
            drawLine(cut, Offset(w * 0.5f, w * 0.4f), Offset(w * 0.5f, w * 0.6f), stroke, StrokeCap.Round)
            drawCircle(cut, radius = stroke * 0.6f, center = Offset(w * 0.5f, w * 0.75f))
        }
        PaneBannerKind.Error -> {
            drawLine(cut, Offset(w * 0.5f, w * 0.26f), Offset(w * 0.5f, w * 0.56f), stroke, StrokeCap.Round)
            drawCircle(cut, radius = stroke * 0.6f, center = Offset(w * 0.5f, w * 0.73f))
        }
    }
}

/** A full touch target with a cross, at the top end of the banner. */
@Composable
private fun DismissButton(onClick: () -> Unit) {
    val colors = PaneTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val focused by interactions.collectIsFocusedAsState()
    Box(
        Modifier
            .size(PaneSize.touch)
            .clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Dismiss" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(PaneSize.icon).focusRing(focused, colors.accentInk, PaneSize.icon / 2)) {
            val arm = size.minDimension * 0.22f
            val c = center
            val ink = if (pressed) colors.ink else colors.inkMuted
            val stroke = size.minDimension / 11
            drawLine(ink, Offset(c.x - arm, c.y - arm), Offset(c.x + arm, c.y + arm), stroke, StrokeCap.Round)
            drawLine(ink, Offset(c.x - arm, c.y + arm), Offset(c.x + arm, c.y - arm), stroke, StrokeCap.Round)
        }
    }
}
