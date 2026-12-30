package io.github.frantica.paneui.catalog.gallery

import android.provider.Settings
import androidx.compose.foundation.background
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
