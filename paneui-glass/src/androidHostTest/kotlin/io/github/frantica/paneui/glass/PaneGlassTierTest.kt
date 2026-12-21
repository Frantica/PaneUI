package io.github.frantica.paneui.glass

import kotlin.test.Test
import kotlin.test.assertEquals

class PaneGlassTierTest {
    @Test
    fun eachAndroidVersionGetsTheBestTierItCanDraw() {
        assertEquals(PaneGlassTier.Veil, bestGlassTier(sdk = 24))
        assertEquals(PaneGlassTier.Veil, bestGlassTier(sdk = 30))
        assertEquals(PaneGlassTier.Frost, bestGlassTier(sdk = 31))
        assertEquals(PaneGlassTier.Frost, bestGlassTier(sdk = 32))
        assertEquals(PaneGlassTier.Lens, bestGlassTier(sdk = 33))
    }

    @Test
    fun powerSaverAndHeatStepGlassDown() {
        val best = PaneGlassTier.Lens
        assertEquals(best, glassTier(best, powerSaver = false, thermalStatus = 1))
        assertEquals(PaneGlassTier.Veil, glassTier(best, powerSaver = false, thermalStatus = 2))
        assertEquals(PaneGlassTier.Matte, glassTier(best, powerSaver = false, thermalStatus = 3))
        assertEquals(PaneGlassTier.Matte, glassTier(best, powerSaver = true, thermalStatus = 0))
    }
}
