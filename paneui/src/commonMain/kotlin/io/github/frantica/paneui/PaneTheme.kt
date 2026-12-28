package io.github.frantica.paneui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.rememberPaneGlassTier
import io.github.frantica.paneui.tokens.PaneAccent
import io.github.frantica.paneui.tokens.PaneColors
import io.github.frantica.paneui.tokens.PaneType
import io.github.frantica.paneui.tokens.paneColors
import io.github.frantica.paneui.tokens.paneType

internal val LocalPaneColors = staticCompositionLocalOf<PaneColors> { error("Wrap your app in PaneTheme { }") }
private val LocalPaneType = staticCompositionLocalOf<PaneType> { error("Wrap your app in PaneTheme { }") }

private val LocalPaneTier = staticCompositionLocalOf { PaneGlassTier.Matte }

/**
 * Gives every PaneUI component its colours, type and material. [accent] is your brand colour and
 * has no default. Components use the best glass the device can draw. Pass [PaneGlassTier.Matte]
 * as the [tier] for an app without glass.
 */
@Composable
public fun PaneTheme(
    accent: Color,
    darkTheme: Boolean = isSystemInDarkTheme(),
    type: PaneType = remember { paneType() },
    tier: PaneGlassTier = rememberPaneGlassTier(),
    content: @Composable () -> Unit,
) {
    val colors = remember(accent, darkTheme) { paneColors(accent, darkTheme) }
    CompositionLocalProvider(
        LocalPaneColors provides colors,
        LocalPaneType provides type,
        LocalPaneTier provides tier,
        content = content,
    )
}

/**
 * The same, with one of [io.github.frantica.paneui.tokens.PaneAccents] or another [PaneAccent] that
 * has a colour for each theme.
 */
@Composable
public fun PaneTheme(
    accent: PaneAccent,
    darkTheme: Boolean = isSystemInDarkTheme(),
    type: PaneType = remember { paneType() },
    tier: PaneGlassTier = rememberPaneGlassTier(),
    content: @Composable () -> Unit,
) {
    PaneTheme(accent.color(darkTheme), darkTheme, type, tier, content)
}

/** The current theme values. */
public object PaneTheme {
    public val colors: PaneColors
        @Composable @ReadOnlyComposable get() = LocalPaneColors.current

    public val type: PaneType
        @Composable @ReadOnlyComposable get() = LocalPaneType.current

    /** What components are made of right now. */
    public val tier: PaneGlassTier
        @Composable @ReadOnlyComposable get() = LocalPaneTier.current
}
