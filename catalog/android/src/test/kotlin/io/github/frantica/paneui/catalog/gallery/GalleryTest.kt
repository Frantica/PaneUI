package io.github.frantica.paneui.catalog.gallery

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import io.github.frantica.paneui.tokens.PaneGap
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.PaneTheme
import io.github.frantica.paneui.catalog.Showcase
import androidx.activity.ComponentActivity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * Draws every component alone, in both themes, and writes the website's pages around the
 * pictures. `./gradlew gallery` runs it and copies the result into docs/.
 */
@RunWith(RobolectricTestRunner::class)
// Wide enough for the wall of moments, which the README and the home page show.
@Config(sdk = [34], qualifiers = "w1120dp-h1000dp-xhdpi")
class GalleryTest {
    @Test
    fun gallery() {
        // Set only for the debug tests; the release ones skip the gallery.
        val out = File(System.getProperty("gallery.out") ?: return)
        // Compose scales every animation by this system setting; Robolectric leaves it at 0, which ends
        // each animation in one frame.
        Settings.Global.putFloat(RuntimeEnvironment.getApplication().contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val studio = Studio(activity, File(out, "gallery"))
        val only = System.getProperty("gallery.only").orEmpty().split(',').filter { it.isNotBlank() }
        val api = Api(File(System.getProperty("gallery.sources")))
        val pages = Entries.filter { only.isEmpty() || it.id in only }.map { entry ->
            val shots = entry.shots.map { shot -> Drawn(shot, studio.shoot(entry.id, shot, dark = false), studio.shoot(entry.id, shot, dark = true)) }
            Page(entry, shots, api.signatures(entry.call))
        }
        val wall = if (only.isEmpty() || "showcase" in only) Drawn(Wall, studio.shoot("showcase", Wall, false), studio.shoot("showcase", Wall, true)) else null
        val site = File(out, "site")
        Site.write(site, pages, studio.background[0] to studio.background[1], wall, File(System.getProperty("gallery.principles")).readText())
        Tokens.write(File(site, "tokens.css"))
        if (only.isEmpty() || "social" in only) {
            // GitHub's social preview for the repository: 1280 by 640, set by hand in its settings.
            val card = File(File(out, "gallery"), studio.shoot("social", Social, dark = true).file)
            card.copyTo(File(site, "social.png"), overwrite = true)
            card.delete()
        }
    }
}

/** The home page's widest column, less its margins: 1120 less two page gaps. */
private val ShowcaseWidth = 1072.dp

/** The wall of moments, held still: the README's picture and the home page's poster while the live one loads. */
private val Wall = still("Wall", width = ShowcaseWidth, padded = false) {
    PaneTheme(GalleryAccent, darkTheme = PaneTheme.colors.isDark, tier = GalleryTier, reducedMotion = true) {
        Showcase(Modifier.background(PaneTheme.colors.background))
    }
}

/**
 * The card GitHub shows when the repository is shared: the name, one line, and the wall bleeding off
 * the edge. It is laid out 480 by 240 and drawn at a density that makes that 1280 by 640 pixels, so
 * text stays sharp and every size stays a token.
 */
private val Social = still("Social", width = 640.dp, height = 320.dp, padded = false) {
    val density = LocalDensity.current
    val card = remember(density) { Density(density.density * 640f / 480f, density.fontScale) }
    PaneTheme(GalleryAccent, darkTheme = true, tier = GalleryTier, reducedMotion = true) {
        val colors = PaneTheme.colors
        val type = PaneTheme.type
        CompositionLocalProvider(LocalDensity provides card) {
            Box(Modifier.requiredSize(480.dp, 240.dp).background(colors.background).clipToBounds()) {
                // The wall, at two fifths, from a little past the middle to beyond the edge.
                Box(
                    Modifier
                        .offset(x = 232.dp, y = PaneGap.page)
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .requiredWidth(ShowcaseWidth)
                        .graphicsLayer {
                            scaleX = 0.4f
                            scaleY = 0.4f
                            transformOrigin = TransformOrigin(0f, 0f)
                        },
                ) { Showcase(Modifier.background(colors.background)) }
                Column(
                    Modifier.padding(PaneGap.section).width(184.dp).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(PaneGap.item),
                ) {
                    BasicText("PaneUI", style = type.largeTitle.copy(color = colors.ink))
                    BasicText("Compose Multiplatform components, in Matte and Glass.", style = type.body.copy(color = colors.inkMuted))
                    Spacer(Modifier.weight(1f))
                    BasicText("Android and iOS · Apache 2.0", style = type.caption.copy(color = colors.inkMuted))
                }
            }
        }
    }
}
