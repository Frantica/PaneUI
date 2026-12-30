package io.github.frantica.paneui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
public actual fun rememberPaneReducedMotion(): Boolean {
    var reduced by remember { mutableStateOf(reducedMotion()) }
    DisposableEffect(Unit) {
        val stop = watchReducedMotion { reduced = it }
        onDispose { call(stop) }
    }
    return reduced
}

private fun reducedMotion(): Boolean = js("window.matchMedia('(prefers-reduced-motion: reduce)').matches")

/** Calls [onChange] whenever the setting changes; returns the function that stops it. */
private fun watchReducedMotion(onChange: (Boolean) -> Unit): JsAny = js(
    "((m) => { const f = (e) => onChange(e.matches); m.addEventListener('change', f); return () => m.removeEventListener('change', f); })(window.matchMedia('(prefers-reduced-motion: reduce)'))",
)

private fun call(f: JsAny): Unit = js("f()")
