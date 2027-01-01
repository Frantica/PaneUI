package io.github.frantica.paneui.catalog.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.PaneTheme
import io.github.frantica.paneui.tokens.PaneGap

/** One component's page on the website. */
internal class Entry(
    val id: String,
    val name: String,
    val call: String,
    val group: String,
    val summary: String,
    val code: String,
    val params: List<Pair<String, String>>,
    val shots: List<Shot>,
)

/** The website's groups, in the README's order. */
internal val Groups = listOf("Actions", "Choices", "Text and pickers", "Navigation", "Lists", "Feedback", "People and counts")

internal val Entries: List<Entry>
    get() = actions() + choices() + textAndPickers() + navigation() + lists() + feedback() + people()

@Composable
internal fun Across(content: @Composable () -> Unit) =
    Row(horizontalArrangement = Arrangement.spacedBy(PaneGap.item), verticalAlignment = Alignment.CenterVertically) { content() }

@Composable
internal fun Down(content: @Composable () -> Unit) =
    Column(verticalArrangement = Arrangement.spacedBy(PaneGap.item)) { content() }

/** A short muted line naming what a picture shows. */
@Composable
internal fun Note(text: String, modifier: Modifier = Modifier) =
    BasicText(text, modifier, style = PaneTheme.type.caption.copy(color = PaneTheme.colors.inkMuted))

/** The demo's line icons, drawn on a 24-point grid. */
internal object Icons {
    val list = icon("M9 6H20 M9 12H20 M9 18H20 M4 6H4.01 M4 12H4.01 M4 18H4.01")
    val grid = icon("M4 6a2 2 0 0 1 2-2h4v6H4z M14 4h4a2 2 0 0 1 2 2v4h-6z M4 14h6v6H6a2 2 0 0 1-2-2z M14 14h6v4a2 2 0 0 1-2 2h-4z")
    val map = icon("M12 21c4-4.5 6-8 6-11a6 6 0 0 0-12 0c0 3 2 6.5 6 11z M12 12a2 2 0 1 0 0-4a2 2 0 0 0 0 4z")
    val plus = icon("M12 5V19 M5 12H19")
    val share = icon("M12 15V4 M8 8l4-4 4 4 M5 13v5a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-5")
    val heart = icon("M12 20C7 16 4 13 4 9.5A4.5 4.5 0 0 1 12 7a4.5 4.5 0 0 1 8 2.5C20 13 17 16 12 20z")
    val back = icon("M15 5l-7 7 7 7", mirrored = true)
    val bell = icon("M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15z M10 20.5a2 2 0 0 0 4 0")
    val search = icon("M11 18a7 7 0 1 0 0-14a7 7 0 0 0 0 14z M20 20l-4-4")
    val more = icon("M5 11a1 1 0 1 0 0 2a1 1 0 1 0 0-2z M12 11a1 1 0 1 0 0 2a1 1 0 1 0 0-2z M19 11a1 1 0 1 0 0 2a1 1 0 1 0 0-2z")
    val info = icon("M12 21a9 9 0 1 0 0-18a9 9 0 0 0 0 18z M12 11v5 M12 8h.01")
    val sort = icon("M4 7h16 M7 12h10 M10 17h4")
    val trash = icon("M4 7h16 M9 7V4h6v3 M6 7l1 13h10l1-13")
    val home = icon("M4 11l8-7 8 7 M6 9.5V20h12V9.5")
    val chat = icon("M5 5h14a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H9l-4 3V6a1 1 0 0 1 1-1z")
    val settings = icon("M4 7h9 M17 7h3 M4 17h3 M11 17h9 M15 5v4 M9 15v4")
    val user = icon("M12 12a4 4 0 1 0 0-8a4 4 0 0 0 0 8z M4 21a8 8 0 0 1 16 0")
    val clock = icon("M12 21a9 9 0 1 0 0-18a9 9 0 0 0 0 18z M12 7v5l3 2")

    private fun icon(path: String, mirrored: Boolean = false): ImageVector =
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f, autoMirror = mirrored)
            .addPath(
                pathData = addPathNodes(path),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
            .build()
}
