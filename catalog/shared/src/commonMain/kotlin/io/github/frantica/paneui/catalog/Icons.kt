package io.github.frantica.paneui.catalog

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The few line icons the demo needs, drawn on a 24-point grid. */
internal object Icons {
    val list = icon("M9 6H20 M9 12H20 M9 18H20 M4 6H4.01 M4 12H4.01 M4 18H4.01")
    val grid = icon("M4 6a2 2 0 0 1 2-2h4v6H4z M14 4h4a2 2 0 0 1 2 2v4h-6z M4 14h6v6H6a2 2 0 0 1-2-2z M14 14h6v4a2 2 0 0 1-2 2h-4z")
    val map = icon("M12 21c4-4.5 6-8 6-11a6 6 0 0 0-12 0c0 3 2 6.5 6 11z M12 12a2 2 0 1 0 0-4a2 2 0 0 0 0 4z")
    val components = icon("M12 3l8 4.5-8 4.5-8-4.5z M4 12l8 4.5 8-4.5 M4 16.5L12 21l8-4.5")
    val glass = icon("M12 3c4 4.5 6 7.5 6 10.5a6 6 0 0 1-12 0C6 10.5 8 7.5 12 3z M9 14a3 3 0 0 0 3 3")
    val plus = icon("M12 5V19 M5 12H19")
    val share = icon("M12 15V4 M8 8l4-4 4 4 M5 13v5a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-5")
    val heart = icon("M12 20C7 16 4 13 4 9.5A4.5 4.5 0 0 1 12 7a4.5 4.5 0 0 1 8 2.5C20 13 17 16 12 20z")
    val check = icon("M5 12.5l4.5 4.5L19 7.5")
    val inputs = icon("M7 7h10a5 5 0 0 1 0 10H7A5 5 0 0 1 7 7z M16 14a2 2 0 1 0 0-4a2 2 0 0 0 0 4z")
    val screens = icon("M7 3h10a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z M9 7h6 M9 11h6 M9 15h3")
    // Back points to the start of the line, so it turns round in right-to-left layouts.
    val back = icon("M15 5l-7 7 7 7", mirrored = true)
    val bell = icon("M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15z M10 20.5a2 2 0 0 0 4 0")
    val search = icon("M11 18a7 7 0 1 0 0-14a7 7 0 0 0 0 14z M20 20l-4-4")
    val more = icon("M5 11a1 1 0 1 0 0 2a1 1 0 1 0 0-2z M12 11a1 1 0 1 0 0 2a1 1 0 1 0 0-2z M19 11a1 1 0 1 0 0 2a1 1 0 1 0 0-2z")
    val info = icon("M12 21a9 9 0 1 0 0-18a9 9 0 0 0 0 18z M12 11v5 M12 8h.01")
    val sort = icon("M4 7h16 M7 12h10 M10 17h4")
    val trash = icon("M4 7h16 M9 7V4h6v3 M6 7l1 13h10l1-13")
    val home = icon("M4 11l8-7 8 7v8a1 1 0 0 1-1 1h-4v-6h-6v6H5a1 1 0 0 1-1-1z")
    val chat = icon("M5 5h14a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H9l-4 3V6a1 1 0 0 1 1-1z")
    val settings = icon("M4 7h9 M17 7h3 M4 17h3 M11 17h9 M15 5v4 M9 15v4")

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
