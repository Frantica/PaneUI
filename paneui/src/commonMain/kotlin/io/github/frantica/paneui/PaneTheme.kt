package io.github.frantica.paneui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.frantica.paneui.tokens.PaneColors
import io.github.frantica.paneui.tokens.PaneType
import io.github.frantica.paneui.tokens.paneColors
import io.github.frantica.paneui.tokens.paneType

private val LocalPaneColors = staticCompositionLocalOf<PaneColors> { error("Wrap your app in PaneTheme { }") }
private val LocalPaneType = staticCompositionLocalOf<PaneType> { error("Wrap your app in PaneTheme { }") }

/** Gives every PaneUI component its colours and type. [accent] is your brand colour and has no default. */
@Composable
public fun PaneTheme(
    accent: Color,
    darkTheme: Boolean = isSystemInDarkTheme(),
    type: PaneType = remember { paneType() },
    content: @Composable () -> Unit,
) {
    val colors = remember(accent, darkTheme) { paneColors(accent, darkTheme) }
    CompositionLocalProvider(LocalPaneColors provides colors, LocalPaneType provides type, content = content)
}

/** The current theme values. */
public object PaneTheme {
    public val colors: PaneColors
        @Composable @ReadOnlyComposable get() = LocalPaneColors.current

    public val type: PaneType
        @Composable @ReadOnlyComposable get() = LocalPaneType.current
}
