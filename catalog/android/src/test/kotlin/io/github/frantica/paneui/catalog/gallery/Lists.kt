package io.github.frantica.paneui.catalog.gallery

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.PaneListExpandable
import io.github.frantica.paneui.PaneListRow
import io.github.frantica.paneui.PaneListSection
import io.github.frantica.paneui.PaneListSwitch
import io.github.frantica.paneui.PaneTheme

private const val ListWidth = 360

internal fun lists() = listOf(
    Entry(
        id = "list-section",
        name = "List section",
        call = "PaneListSection",
        group = "Lists",
        summary = "A group of rows on one rounded surface, with an optional title above and footer below. Hairlines start where the text does.",
        code = """
            PaneListSection(title = "Kitchen", footer = "Units apply to every recipe.") {
                PaneListSwitch("Keep the screen on", screenOn, { screenOn = it })
                PaneListRow("Units", value = "Metric", onClick = { chooseUnits() })
                PaneListRow("Oven", value = "Fan", onClick = { chooseOven() })
            }
        """,
        params = listOf(
            "title" to "A short heading above the group.",
            "footer" to "A note below it.",
            "content" to "PaneListRow, PaneListSwitch, PaneListExpandable or PaneSwipeBox rows.",
        ),
        shots = listOf(
            still("Title and footer", width = ListWidth.dp) {
                PaneListSection(Modifier.fillMaxWidth(), title = "Kitchen", footer = "Units apply to every recipe.") {
                    PaneListSwitch("Keep the screen on", true, {})
                    PaneListRow("Units", value = "Metric", onClick = {})
                    PaneListRow("Oven", value = "Fan", onClick = {})
                }
            },
        ),
    ),
    Entry(
        id = "list-row",
        name = "List row",
        call = "PaneListRow",
        group = "Lists",
        summary = "One line in a list section: a label, with an optional icon, a second line, a value and a chevron when it opens something. The pressed row shades.",
        code = """
            PaneListRow(
                label = "Notifications",
                detail = "Timers and new recipes",
                icon = bellIcon,
                onClick = { openNotifications() },
            )
        """,
        params = listOf(
            "label" to "What the row is.",
            "detail" to "A second, muted line.",
            "value" to "The current value, at the end.",
            "icon" to "An optional icon at the start.",
            "onClick" to "Makes the row tappable and adds a chevron.",
            "trailing" to "Your own content at the end, instead of a value.",
            "enabled" to "False dims it and ignores taps.",
        ),
        shots = listOf(
            still("Kinds", width = ListWidth.dp) {
                PaneListSection(Modifier.fillMaxWidth()) {
                    PaneListRow("Name", value = "Ana")
                    PaneListRow("Notifications", detail = "Timers and new recipes", icon = Icons.bell, onClick = {})
                    PaneListRow("Cooking time", icon = Icons.clock, value = "35 min", onClick = {})
                    PaneListRow("Shopping list", trailing = { BasicText("New", style = PaneTheme.type.label.copy(color = PaneTheme.colors.accentInk)) })
                    PaneListRow("Export recipes", onClick = {}, enabled = false)
                }
            },
            motion("Press", width = ListWidth.dp, script = {
                pause(400); down("r"); pause(500); up(); pause(800)
            }) {
                PaneListSection(Modifier.fillMaxWidth()) {
                    PaneListRow("Notifications", Modifier.target("r"), detail = "Timers and new recipes", icon = Icons.bell, onClick = {})
                    PaneListRow("Units", value = "Metric", onClick = {})
                }
            },
        ),
    ),
    Entry(
        id = "list-switch",
        name = "List switch",
        call = "PaneListSwitch",
        group = "Lists",
        summary = "A row with a switch at the end. The whole row toggles it.",
        code = """
            PaneListSwitch(label = "Keep the screen on", checked = screenOn, onCheckedChange = { screenOn = it })
        """,
        params = listOf(
            "label" to "The setting it turns on or off.",
            "checked / onCheckedChange" to "Whether it is on, and the change.",
            "enabled" to "False dims it and ignores taps.",
            "tier" to "The glass of the held thumb.",
        ),
        shots = listOf(
            still("On, off and disabled", width = ListWidth.dp) {
                PaneListSection(Modifier.fillMaxWidth()) {
                    PaneListSwitch("Keep the screen on", true, {})
                    PaneListSwitch("Read steps aloud", false, {})
                    PaneListSwitch("Sync with tablet", true, {}, enabled = false)
                }
            },
            motion("Toggle", width = ListWidth.dp, script = {
                pause(400); tap("r", fx = 0.3f); pause(900); tap("r", fx = 0.3f); pause(900)
            }) {
                var on by remember { mutableStateOf(false) }
                PaneListSection(Modifier.fillMaxWidth()) {
                    PaneListSwitch("Read steps aloud", on, { on = it }, Modifier.target("r"))
                }
            },
        ),
    ),
    Entry(
        id = "list-expandable",
        name = "Expandable row",
        call = "PaneListExpandable",
        group = "Lists",
        summary = "A row that opens to show more below it, such as an answer under a question. Its chevron turns, and the content grows down without bounce.",
        code = """
            PaneListExpandable(
                label = "Can I cook offline?",
                expanded = open,
                onExpandedChange = { open = it },
            ) {
                BasicText("Downloaded recipes open without a connection, with their photos and timers.")
            }
        """,
        params = listOf(
            "label" to "What the row says when closed.",
            "expanded / onExpandedChange" to "Whether it is open, and the change.",
            "detail / icon" to "As in a list row.",
            "enabled" to "False dims it and ignores taps.",
            "content" to "What shows when open.",
        ),
        shots = listOf(
            still("One open", width = ListWidth.dp) {
                PaneListSection(Modifier.fillMaxWidth(), title = "Help") {
                    PaneListExpandable("Can I cook offline?", true, {}) {
                        BasicText(
                            "Downloaded recipes open without a connection, with their photos and timers.",
                            style = PaneTheme.type.body.copy(color = PaneTheme.colors.inkMuted),
                        )
                    }
                    PaneListExpandable("How do I share a list?", false, {}) {}
                }
            },
            motion("Open and close", width = ListWidth.dp, height = 300.dp, script = {
                pause(400); tap("r"); pause(1000); tap("r"); pause(900)
            }) {
                var open by remember { mutableStateOf(false) }
                PaneListSection(Modifier.fillMaxWidth(), title = "Help") {
                    PaneListExpandable("Can I cook offline?", open, { open = it }, Modifier.target("r")) {
                        BasicText(
                            "Downloaded recipes open without a connection, with their photos and timers.",
                            style = PaneTheme.type.body.copy(color = PaneTheme.colors.inkMuted),
                        )
                    }
                    PaneListExpandable("How do I share a list?", false, {}) {}
                }
            },
        ),
    ),
)
