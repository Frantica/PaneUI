package io.github.frantica.paneui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import io.github.frantica.paneui.glass.PaneBackdrop
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneGlass
import io.github.frantica.paneui.glass.rememberPaneGlassTier
import io.github.frantica.paneui.tokens.PaneRadius

/**
 * A sheet of glass for controls that float above content. Use three at most on one screen, and
 * draw text on it in `PaneTheme.colors.ink`.
 */
@Composable
public fun PaneGlass(
    backdrop: PaneBackdrop,
    modifier: Modifier = Modifier,
    radius: Dp = PaneRadius.container,
    tier: PaneGlassTier = rememberPaneGlassTier(),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.paneGlass(backdrop, PaneTheme.colors, radius, tier),
        contentAlignment = Alignment.Center,
        content = content,
    )
}
