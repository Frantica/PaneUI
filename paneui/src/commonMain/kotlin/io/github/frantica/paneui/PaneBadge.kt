package io.github.frantica.paneui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneShape
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import io.github.frantica.paneui.tokens.paneCorner


/**
 * A small accent mark that says how many new things are waiting, such as unread messages. With no
 * [count] it is a dot that only says something is new. Counts past [max] read "99+".
 *
 * It has a ring in the page's colour, so it stays apart from whatever it sits on, even the accent.
 * [description] is what screen readers hear, such as "3 unread".
 */
@Composable
public fun PaneBadge(
    modifier: Modifier = Modifier,
    count: Int? = null,
    max: Int = 99,
    description: String = if (count == null) "New" else "$count new",
) {
    val colors = PaneTheme.colors
    val ring = PaneSize.stroke
    val base = modifier
        .drawBehind {
            // The ring is drawn outside the badge, so it never shrinks the badge.
            val r = ring.toPx()
            val outer = size.copy(width = size.width + 2 * r, height = size.height + 2 * r)
            translate(-r, -r) { drawPath(paneCorner(outer.height / 2, outer).path(outer), colors.background) }
        }
        .clearAndSetSemantics { contentDescription = description }
    if (count == null) {
        Box(base.size(PaneSize.dot).background(colors.accent, PaneShape(PaneRadius.capsule(PaneSize.dot))))
        return
    }
    Box(
        base
            .defaultMinSize(minWidth = PaneSize.badge, minHeight = PaneSize.badge)
            .background(colors.accent, PaneShape(PaneRadius.capsule(PaneSize.badge)))
            .padding(horizontal = PaneSpace.xs),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = badgeText(count, max),
            style = PaneTheme.type.smallLabel.copy(color = colors.onAccent, textAlign = TextAlign.Center, fontFeatureSettings = "tnum"),
            maxLines = 1,
        )
    }
}

/**
 * Puts a [PaneBadge] on the top end corner of [content], such as an icon button. Nothing shows
 * while [count] is 0. With [dot] and no count it shows a dot.
 */
@Composable
public fun PaneBadgeBox(
    count: Int,
    modifier: Modifier = Modifier,
    dot: Boolean = false,
    content: @Composable () -> Unit,
) {
    Box(modifier) {
        content()
        if (count > 0 || dot) {
            PaneBadge(
                count = count.takeIf { it > 0 },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    // Centred on the corner of a round control inside its touch target.
                    .layout { measurable, constraints ->
                        val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                        val inset = PaneSpace.xs.roundToPx()
                        layout(p.width, p.height) { p.place(p.width / 2 - inset * 2, -p.height / 2 + inset * 2) }
                    },
            )
        }
    }
}

internal fun badgeText(count: Int, max: Int): String = if (count > max) "$max+" else count.toString()
