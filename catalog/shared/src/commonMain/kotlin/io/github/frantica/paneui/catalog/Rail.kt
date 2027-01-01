package io.github.frantica.paneui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.PaneButtonStyle
import io.github.frantica.paneui.PaneIconButton
import io.github.frantica.paneui.PaneNavRail
import io.github.frantica.paneui.PaneOption
import io.github.frantica.paneui.glass.paneBackdrop
import io.github.frantica.paneui.glass.rememberPaneBackdrop
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneShape
import io.github.frantica.paneui.tokens.PaneSpace

/** The rail's items in the demo: an album app on a wide screen. */
internal val RailItems = listOf(
    PaneOption("Library", Icons.grid),
    PaneOption("Places", Icons.map),
    PaneOption("Search", Icons.search),
    PaneOption("Messages", Icons.chat, badge = 2),
)

/** A wide screen's album, with the rail floating over its start edge. */
@Composable
internal fun NavRails() {
    var item by remember { mutableIntStateOf(0) }
    Section("Navigation rail")
    Note("For wide screens. Rest a pointer on an icon, or hold it, to see its name")
    RailScreen(item, { item = it }, Modifier.fillMaxWidth().height(RailDemoHeight))
}

/** How tall the demo screen is: a header, four items and a footer, with room to spare. */
internal val RailDemoHeight = 420.dp

/** The album with a rail over it, the photos passing under its glass; each item orders them its own way. */
@Composable
internal fun RailScreen(item: Int, onItem: (Int) -> Unit, modifier: Modifier) {
    val backdrop = rememberPaneBackdrop()
    Box(modifier.clip(PaneShape(PaneRadius.container))) {
        val photos = Album.drop(item) + Album.take(item)
        Column(
            Modifier
                .fillMaxSize()
                .paneBackdrop(backdrop),
            verticalArrangement = Arrangement.spacedBy(PaneSpace.xs),
        ) {
            (photos + photos + photos).chunked(3).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(PaneSpace.xs)) {
                    pair.forEach { photo ->
                        Box(Modifier.weight(1f).height(PhotoHeight).clip(PaneShape(PaneRadius.mark)).paneDraw(photo))
                    }
                }
            }
        }
        PaneNavRail(
            backdrop = backdrop,
            items = RailItems,
            selected = item,
            onSelect = onItem,
            header = { PaneIconButton(Icons.plus, "New album", {}) },
            footer = { PaneIconButton(Icons.settings, "Settings", {}, style = PaneButtonStyle.Plain) },
            modifier = Modifier.align(Alignment.CenterStart).fillMaxHeight().padding(PaneSpace.l),
        )
    }
}
