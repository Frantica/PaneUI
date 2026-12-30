package io.github.frantica.paneui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.window.ComposeViewport
import io.github.frantica.paneui.PaneTheme
import io.github.frantica.paneui.tokens.PaneAccents

/**
 * The website's live parts: the demo app in its phone frame (#catalog) and the wall of moments
 * (#showcase). Both follow the look and accent the page has chosen.
 */
@OptIn(ExperimentalComposeUiApi::class)
public fun main() {
    if (hasElement("catalog")) {
        ComposeViewport("catalog") {
            val site = rememberSite()
            Catalog(systemDark = site.dark ?: isSystemInDarkTheme(), startAccent = site.accent)
        }
    }
    if (hasElement("showcase")) {
        ComposeViewport("showcase") {
            val site = rememberSite()
            PaneTheme(PaneAccents.all[site.accent], darkTheme = site.dark ?: isSystemInDarkTheme()) {
                // The wall plays by itself; nobody is touching it, so nothing buzzes.
                CompositionLocalProvider(LocalHapticFeedback provides NoHaptics) {
                    Showcase(Modifier.fillMaxSize().background(PaneTheme.colors.background))
                }
            }
            LaunchedEffect(Unit) { ready() }
        }
    }
}

private object NoHaptics : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

private class Site(val dark: Boolean?, val accent: Int)

@Composable
private fun rememberSite(): Site {
    var site by remember { mutableStateOf(readSite()) }
    DisposableEffect(Unit) {
        watchSite { site = readSite() }
        onDispose { }
    }
    return site
}

private fun readSite(): Site {
    val accent = PaneAccents.all.indexOfFirst { it.name == siteAccent() }.coerceAtLeast(0)
    return Site(dark = when (siteTheme()) { "dark" -> true; "light" -> false; else -> null }, accent = accent)
}

private fun hasElement(id: String): Boolean = js("document.getElementById(id) !== null")

private fun siteTheme(): String = js("document.documentElement.dataset.theme || ''")

private fun siteAccent(): String = js("document.documentElement.dataset.accent || 'Indigo'")

private fun watchSite(onChange: () -> Unit): Unit =
    js("new MutationObserver(() => onChange()).observe(document.documentElement, { attributes: true, attributeFilter: ['data-theme', 'data-accent'] })")

/** Tells the page the wall has drawn, so it can fade out its still picture. */
private fun ready(): Unit = js("document.documentElement.classList.add('live')")
