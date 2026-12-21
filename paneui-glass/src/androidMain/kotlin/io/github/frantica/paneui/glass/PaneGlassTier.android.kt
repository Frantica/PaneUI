package io.github.frantica.paneui.glass

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

internal actual val bestGlassTier: PaneGlassTier = bestGlassTier(Build.VERSION.SDK_INT)

@Composable
public actual fun rememberPaneGlassTier(): PaneGlassTier {
    val context = LocalContext.current
    val power = remember(context) { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    var tier by remember(power) { mutableStateOf(power.glassTier()) }
    DisposableEffect(context, power) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                tier = power.glassTier()
            }
        }
        context.registerReceiver(receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        val stopThermal = if (Build.VERSION.SDK_INT >= 29) {
            val listener = PowerManager.OnThermalStatusChangedListener { tier = power.glassTier() }
            power.addThermalStatusListener(context.mainExecutor, listener);
            { power.removeThermalStatusListener(listener) }
        } else {
            {}
        }
        // Power saver may have changed between the first read and the registration.
        tier = power.glassTier()
        onDispose {
            context.unregisterReceiver(receiver)
            stopThermal()
        }
    }
    return tier
}

private fun PowerManager.glassTier(): PaneGlassTier = glassTier(
    best = bestGlassTier,
    powerSaver = isPowerSaveMode,
    thermalStatus = if (Build.VERSION.SDK_INT >= 29) currentThermalStatus else 0,
)

internal fun bestGlassTier(sdk: Int): PaneGlassTier = when {
    sdk >= 33 -> PaneGlassTier.Lens
    sdk >= 31 -> PaneGlassTier.Frost
    else -> PaneGlassTier.Veil
}

/** [thermalStatus] uses the `PowerManager.THERMAL_STATUS_*` scale, where 2 is moderate and 3 is severe. */
internal fun glassTier(best: PaneGlassTier, powerSaver: Boolean, thermalStatus: Int): PaneGlassTier = when {
    powerSaver || thermalStatus >= 3 -> PaneGlassTier.Matte
    thermalStatus == 2 -> minOf(best, PaneGlassTier.Veil)
    else -> best
}
