package io.github.frantica.paneui.glass

import androidx.compose.runtime.Composable
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.graphics.RenderEffect
import platform.UIKit.UIAccessibilityIsReduceTransparencyEnabled

// The lens is not wired to Skia on iOS yet, so iOS stays on the tint until it can be checked on a Mac.
internal actual val bestGlassTier: PaneGlassTier = PaneGlassTier.Veil

@Composable
public actual fun rememberPaneGlassTier(): PaneGlassTier =
    if (UIAccessibilityIsReduceTransparencyEnabled()) PaneGlassTier.Matte else bestGlassTier

internal actual fun glassEffect(spec: GlassSpec): RenderEffect = error("iOS has no ${spec.tier} glass yet")

internal actual fun DelegatableNode.beforeEachFrame(onFrame: () -> Unit): (() -> Unit)? = null
