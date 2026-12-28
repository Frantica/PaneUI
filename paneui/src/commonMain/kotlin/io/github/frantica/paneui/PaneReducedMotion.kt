package io.github.frantica.paneui

import androidx.compose.runtime.Composable

/**
 * True while the system asks for less motion: "Remove animations" on Android, "Reduce motion" on
 * iOS. It changes while the app runs, so a theme that reads it updates on its own.
 */
@Composable
public expect fun rememberPaneReducedMotion(): Boolean
