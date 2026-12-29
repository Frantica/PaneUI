package io.github.frantica.paneui.catalog.gallery

import android.provider.Settings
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
@Config(sdk = [34], qualifiers = "w420dp-h1000dp-xhdpi")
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
        val pages = Entries.filter { only.isEmpty() || it.id in only }.map { entry ->
            entry to entry.shots.map { shot -> Drawn(shot, studio.shoot(entry.id, shot, dark = false), studio.shoot(entry.id, shot, dark = true)) }
        }
        Site.write(File(out, "site"), pages, studio.background[0] to studio.background[1])
    }
}
