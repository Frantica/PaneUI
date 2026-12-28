package io.github.frantica.paneui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.rememberPaneGlassTier
import io.github.frantica.paneui.motion.PaneSpring
import io.github.frantica.paneui.tokens.PaneAccent
import io.github.frantica.paneui.tokens.PaneColors
import io.github.frantica.paneui.tokens.PaneType
import io.github.frantica.paneui.tokens.paneColors
import io.github.frantica.paneui.tokens.paneType

internal val LocalPaneColors = staticCompositionLocalOf<PaneColors> { error("Wrap your app in PaneTheme { }") }
private val LocalPaneType = staticCompositionLocalOf<PaneType> { error("Wrap your app in PaneTheme { }") }

private val LocalPaneTier = staticCompositionLocalOf { PaneGlassTier.Matte }

internal val LocalPaneReducedMotion = staticCompositionLocalOf { false }

/** [this] spring, or the same without overshoot when the person asked for less motion. */
internal fun PaneSpring.paced(reduced: Boolean): PaneSpring = if (reduced) calm() else this

/**
 * Gives every PaneUI component its colours, type and material. [accent] is your brand colour and
 * has no default. Components use the best glass the device can draw. Pass [PaneGlassTier.Matte]
 * as the [tier] for an app without glass.
 *
 * [reducedMotion] follows the system's setting for less motion: nothing bounces, and a waiting
 * placeholder stays still.
 */
@Composable
public fun PaneTheme(
    accent: Color,
    darkTheme: Boolean = isSystemInDarkTheme(),
    type: PaneType = remember { paneType() },
    tier: PaneGlassTier = rememberPaneGlassTier(),
    reducedMotion: Boolean = rememberPaneReducedMotion(),
    content: @Composable () -> Unit,
) {
    val colors = remember(accent, darkTheme) { paneColors(accent, darkTheme) }
    CompositionLocalProvider(
        LocalPaneColors provides colors,
        LocalPaneType provides type,
        LocalPaneTier provides tier,
        LocalPaneReducedMotion provides reducedMotion,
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
    reducedMotion: Boolean = rememberPaneReducedMotion(),
    content: @Composable () -> Unit,
) {
    PaneTheme(accent.color(darkTheme), darkTheme, type, tier, reducedMotion, content)
}

/** The current theme values. */
public object PaneTheme {
    /** True when the person asked for less motion; see [PaneTheme]'s reducedMotion. */
    public val reducedMotion: Boolean
        @Composable @ReadOnlyComposable get() = LocalPaneReducedMotion.current

    /** The colour roles for the current accent and theme. */
    public val colors: PaneColors
        @Composable @ReadOnlyComposable get() = LocalPaneColors.current

    /** The text styles, scaled with the system font size. */
    public val type: PaneType
        @Composable @ReadOnlyComposable get() = LocalPaneType.current

    /** What components are made of right now. */
    public val tier: PaneGlassTier
        @Composable @ReadOnlyComposable get() = LocalPaneTier.current
}
