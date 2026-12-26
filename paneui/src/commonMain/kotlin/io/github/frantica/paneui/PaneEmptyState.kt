package io.github.frantica.paneui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneShape
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace

/**
 * Fills a page or list that has nothing to show yet, and says why and what to do. The [title]
 * says what's missing, such as "No saved recipes", and the [message] how to fill it. With an
 * [action] and [onAction] a button does the next step, such as "Browse recipes".
 *
 * It is centred in the width it is given.
 */
@Composable
public fun PaneEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    icon: ImageVector? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = PaneTheme.colors
    val type = PaneTheme.type
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = PaneSpace.xxl, horizontal = PaneSpace.l),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PaneSpace.s),
    ) {
        if (icon != null) {
            Box(
                Modifier
                    .padding(bottom = PaneSpace.s)
                    .size(PaneSize.emptyArt)
                    .background(colors.well, PaneShape(PaneRadius.capsule(PaneSize.emptyArt))),
                contentAlignment = Alignment.Center,
            ) {
                Image(icon, contentDescription = null, modifier = Modifier.size(PaneSpace.xxl), colorFilter = ColorFilter.tint(colors.inkMuted))
            }
        }
        BasicText(
            text = title,
            style = type.title.copy(color = colors.ink, textAlign = TextAlign.Center),
            modifier = Modifier.semantics { heading() },
        )
        message?.let {
            BasicText(it, style = type.body.copy(color = colors.inkMuted, textAlign = TextAlign.Center))
        }
        if (action != null && onAction != null) {
            PaneButton(action, onAction, Modifier.padding(top = PaneSpace.s))
        }
    }
}
