package io.github.frantica.paneui.glass

import androidx.compose.runtime.Composable

/** How much glass a device draws, from none to full. Every tier keeps text readable. */
public enum class PaneGlassTier {
    /** A solid surface. */
    Matte,

    /** A nearly solid tint with no blur. */
    Veil,

    /** Blurred content under a tint. */
    Frost,

    /** Content bends at the edge like a lens. */
    Lens,
}

/**
 * The best tier for this device right now. It steps down while the device is hot or saving
 * power, and comes back afterwards.
 */
@Composable
public expect fun rememberPaneGlassTier(): PaneGlassTier

/** The best tier the platform can draw at all. */
internal expect val bestGlassTier: PaneGlassTier
