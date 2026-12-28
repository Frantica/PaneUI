package io.github.frantica.paneui.glass

import androidx.compose.ui.node.DelegatableNode

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RenderEffect
import io.github.frantica.paneui.tokens.PaneCorner
import io.github.frantica.paneui.tokens.PaneGlassColors
import io.github.frantica.paneui.tokens.PaneOptic

/** Everything that changes how one glass surface is drawn, in pixels. */
internal data class GlassSpec(
    val tier: PaneGlassTier,
    val size: Size,
    /** Extra backdrop around the glass, so blur has something to read past the edge. */
    val margin: Float,
    val corner: PaneCorner,
    val density: Float,
    val optic: PaneOptic,
    /** Null for clear glass, which bends its content and adds nothing. */
    val colors: PaneGlassColors?,
    /** True when the lens is drawn at low resolution and the caller draws its edge and rim. */
    val drawnEdge: Boolean = false,
)

/** Builds the platform effect for the Frost and Lens tiers. Never called for lower ones. */
internal expect fun glassEffect(spec: GlassSpec): RenderEffect

/**
 * Runs [onFrame] just before each frame the window draws, where glass has to be nudged to show
 * what is behind it now. Returns how to stop, or null where the platform needs no nudge.
 */
internal expect fun DelegatableNode.beforeEachFrame(onFrame: () -> Unit): (() -> Unit)?
