package io.github.frantica.paneui.catalog.gallery

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.PaneButton
import io.github.frantica.paneui.PaneButtonSize
import io.github.frantica.paneui.PaneButtonStyle
import io.github.frantica.paneui.PaneIconButton
import io.github.frantica.paneui.PaneListRow
import io.github.frantica.paneui.PaneListSection
import io.github.frantica.paneui.PaneMenu
import io.github.frantica.paneui.PaneMenuItem
import io.github.frantica.paneui.PaneSwipeAction
import io.github.frantica.paneui.PaneSwipeBox
import io.github.frantica.paneui.paneAnchor
import io.github.frantica.paneui.paneContextMenu
import io.github.frantica.paneui.rememberPaneAnchor

internal fun actions() = listOf(
    Entry(
        id = "button",
        name = "Button",
        call = "PaneButton",
        group = "Actions",
        summary = "Starts an action. The label says what happens, in sentence case. A button wraps its label; stretch it with fillMaxWidth().",
        code = """
            PaneButton(
                label = "Save changes",
                onClick = { save() },
                style = PaneButtonStyle.Prominent,
            )
        """,
        params = listOf(
            "label" to "What happens, such as \"Save changes\".",
            "onClick" to "Runs when the button is tapped, clicked or chosen with a key.",
            "style" to "Prominent for the main action, Soft (default) for the rest, Plain inside bars, Destructive for what can't be undone.",
            "size" to "Small inside rows, Medium (default) or Large. Every size takes a 48 dp touch target.",
            "icon" to "An optional icon before the label.",
            "enabled" to "False dims the button and ignores taps.",
        ),
        shots = listOf(
            still("Styles") {
                Down {
                    Across {
                        PaneButton("Save changes", {}, style = PaneButtonStyle.Prominent)
                        PaneButton("Add to list", {})
                    }
                    Across {
                        PaneButton("Skip", {}, style = PaneButtonStyle.Plain)
                        PaneButton("Delete recipe", {}, style = PaneButtonStyle.Destructive)
                    }
                }
            },
            still("Sizes") {
                Across {
                    PaneButton("Small", {}, size = PaneButtonSize.Small)
                    PaneButton("Medium", {})
                    PaneButton("Large", {}, size = PaneButtonSize.Large)
                }
            },
            still("Icon and disabled") {
                Across {
                    PaneButton("Share", {}, icon = Icons.share, style = PaneButtonStyle.Prominent)
                    PaneButton("Save changes", {}, enabled = false)
                }
            },
            motion("Press", script = {
                pause(400); down("b"); pause(480); up(); pause(800)
            }) {
                PaneButton("Save changes", {}, Modifier.target("b"), style = PaneButtonStyle.Prominent)
            },
        ),
    ),
    Entry(
        id = "icon-button",
        name = "Icon button",
        call = "PaneIconButton",
        group = "Actions",
        summary = "A round button with only an icon. Its description is read by screen readers and shown as a tooltip when held.",
        code = """
            PaneIconButton(
                icon = shareIcon,
                description = "Share recipe",
                onClick = { share() },
            )
        """,
        params = listOf(
            "icon" to "The icon to draw.",
            "description" to "What it does. Screen readers read it and a long press shows it.",
            "onClick" to "Runs when the button is tapped.",
            "style" to "Prominent, Soft (default), Plain (in bars) or Destructive.",
            "size" to "Small, Medium (default) or Large.",
            "enabled" to "False dims the button and ignores taps.",
        ),
        shots = listOf(
            still("Styles") {
                Across {
                    PaneIconButton(Icons.plus, "Add recipe", {}, style = PaneButtonStyle.Prominent)
                    PaneIconButton(Icons.share, "Share recipe", {})
                    PaneIconButton(Icons.more, "More", {}, style = PaneButtonStyle.Plain)
                    PaneIconButton(Icons.trash, "Delete recipe", {}, style = PaneButtonStyle.Destructive)
                    PaneIconButton(Icons.heart, "Favourite", {}, enabled = false)
                }
            },
            still("Sizes") {
                Across {
                    PaneIconButton(Icons.heart, "Favourite", {}, size = PaneButtonSize.Small)
                    PaneIconButton(Icons.heart, "Favourite", {})
                    PaneIconButton(Icons.heart, "Favourite", {}, size = PaneButtonSize.Large)
                }
            },
            still("Held, with its tooltip", width = 260.dp, height = 140.dp, script = {
                down("b"); pause(900)
            }) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    PaneIconButton(Icons.share, "Share recipe", {}, Modifier.target("b"))
                }
            },
        ),
    ),
    Entry(
        id = "menu",
        name = "Menu",
        call = "PaneMenu",
        group = "Actions",
        summary = "A short list of actions that grows out of the button that opened it. A tap elsewhere or back closes it. Pass a backdrop to draw it in glass.",
        code = """
            val more = rememberPaneAnchor()
            var open by remember { mutableStateOf(false) }

            PaneIconButton(moreIcon, "More", { open = true }, Modifier.paneAnchor(more))

            // Last in the screen's root Box, so it draws over everything.
            PaneMenu(visible = open, onDismiss = { open = false }, anchor = more, backdrop = backdrop) {
                PaneMenuItem("Sort recipes", { sort() }, icon = sortIcon)
                PaneMenuItem("Share list", { share() }, icon = shareIcon)
                PaneMenuItem("Export as PDF", {}, enabled = false)
            }
        """,
        params = listOf(
            "visible" to "Whether it is open.",
            "onDismiss" to "Called when a tap outside or back asks it to close.",
            "anchor" to "A PaneAnchor placed on the button with Modifier.paneAnchor. The menu opens below it, or above when there is more room.",
            "backdrop" to "What the glass shows through. Without one the menu is solid.",
            "content" to "PaneMenuItem rows, or PaneMenuChoice rows for a choice.",
        ),
        shots = listOf(
            still("Open", width = 340.dp, height = 300.dp) {
                MenuStage(stage = this, open = true)
            },
            motion("Opens and closes", width = 340.dp, height = 300.dp, script = {
                pause(400); tap("more"); pause(900); tap("item"); pause(700)
            }) {
                MenuStage(stage = this, open = false)
            },
        ),
    ),
    Entry(
        id = "context-menu",
        name = "Context menu",
        call = "Modifier.paneContextMenu",
        group = "Actions",
        summary = "Options for one item, opened by holding it or by a right click. The item sinks a little while held, then the menu opens from it.",
        code = """
            val anchor = rememberPaneAnchor()
            var open by remember { mutableStateOf(false) }

            PaneListRow(
                label = "Lemon tart",
                modifier = Modifier.paneContextMenu(anchor, onOpen = { open = true }),
            )

            PaneMenu(visible = open, onDismiss = { open = false }, anchor = anchor) {
                PaneMenuItem("Rename", { rename() })
                PaneMenuItem("Share recipe", { share() }, icon = shareIcon)
                PaneMenuItem("Delete recipe", { delete() }, icon = trashIcon)
            }
        """,
        params = listOf(
            "anchor" to "The PaneAnchor the menu opens from. Many items can share one.",
            "onOpen" to "Called when a hold or right click asks for the menu; open your PaneMenu here.",
            "enabled" to "False turns the gesture off.",
            "openLabel" to "The screen reader action that opens it. Default \"Show options\".",
        ),
        shots = listOf(
            still("Open", width = 360.dp, height = 380.dp, script = {
                down("row"); pause(800); up()
            }) {
                ContextStage(stage = this)
            },
            motion("Hold to open", width = 360.dp, height = 380.dp, script = {
                pause(300); down("row"); pause(800); up(); pause(1200); tap("away"); pause(600)
            }) {
                ContextStage(stage = this)
            },
        ),
    ),
    Entry(
        id = "swipe-box",
        name = "Swipe actions",
        call = "PaneSwipeBox",
        group = "Actions",
        summary = "A row that slides aside to show its actions. Swiped far enough, the first action runs. Screen readers get the actions as custom actions.",
        code = """
            PaneSwipeBox(
                endActions = listOf(
                    PaneSwipeAction("Delete", { delete() }, trashIcon, destructive = true),
                    PaneSwipeAction("Share", { share() }, shareIcon),
                ),
                startActions = listOf(PaneSwipeAction("Favourite", { favourite() }, heartIcon)),
            ) {
                PaneListRow("Lemon tart", detail = "35 minutes")
            }
        """,
        params = listOf(
            "endActions" to "Shown when the row slides toward the start. The first is furthest out and runs on a full swipe.",
            "startActions" to "Shown when it slides toward the end.",
            "enabled" to "False keeps the row still.",
            "content" to "The row, usually a PaneListRow.",
        ),
        shots = listOf(
            still("Open at the start", width = 360.dp, script = {
                drag("row", 110f, 0f, 320, fx = 0.2f); pause(800)
            }) {
                SwipeStage(stage = this)
            },
            motion("Swipe for actions", width = 360.dp, script = {
                pause(300); drag("row", -130f, 0f, 400, fx = 0.8f); pause(1000)
                drag("row", 130f, 0f, 400, fx = 0.2f); pause(400)
                drag("row", 110f, 0f, 400, fx = 0.2f); pause(1000)
                drag("row", -110f, 0f, 400, fx = 0.8f); pause(500)
            }) {
                SwipeStage(stage = this)
            },
        ),
    ),
)

@androidx.compose.runtime.Composable
private fun MenuStage(stage: Stage, open: Boolean) = with(stage) {
    val more = rememberPaneAnchor()
    var shown by remember { mutableStateOf(open) }
    Box(Modifier.fillMaxSize()) {
        PaneIconButton(
            Icons.more, "More", { shown = true },
            Modifier.align(Alignment.TopEnd).paneAnchor(more).target("more"),
        )
        PaneMenu(visible = shown, onDismiss = { shown = false }, anchor = more, backdrop = backdrop) {
            PaneMenuItem("Sort recipes", { shown = false }, Modifier.target("item"), icon = Icons.sort)
            PaneMenuItem("Share list", { shown = false }, icon = Icons.share)
            PaneMenuItem("Export as PDF", {}, enabled = false)
            PaneMenuItem("Delete all recipes", { shown = false }, icon = Icons.trash)
        }
    }
}

@androidx.compose.runtime.Composable
private fun ContextStage(stage: Stage) = with(stage) {
    val anchor = rememberPaneAnchor()
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().target("away")) {
        PaneListSection(title = "Saved recipes") {
            PaneListRow("Lemon tart", Modifier.paneContextMenu(anchor, { open = true }).target("row"), detail = "35 minutes")
            PaneListRow("Mushroom risotto", Modifier.paneContextMenu(anchor, { open = true }), detail = "50 minutes")
        }
        PaneMenu(visible = open, onDismiss = { open = false }, anchor = anchor, backdrop = backdrop) {
            PaneMenuItem("Rename", { open = false })
            PaneMenuItem("Share recipe", { open = false }, icon = Icons.share)
            PaneMenuItem("Delete recipe", { open = false }, icon = Icons.trash)
        }
    }
}

@androidx.compose.runtime.Composable
private fun SwipeStage(stage: Stage) = with(stage) {
    val rows = remember { mutableStateListOf("Lemon tart", "Mushroom risotto") }
    PaneListSection(Modifier.fillMaxWidth(), title = "Saved recipes") {
        rows.forEachIndexed { i, name ->
            PaneSwipeBox(
                modifier = if (i == 0) Modifier.target("row") else Modifier,
                endActions = listOf(
                    PaneSwipeAction("Delete", {}, Icons.trash, destructive = true),
                    PaneSwipeAction("Share", {}, Icons.share),
                ),
                startActions = listOf(PaneSwipeAction("Favourite", {}, Icons.heart)),
            ) {
                PaneListRow(name, detail = if (i == 0) "35 minutes" else "50 minutes")
            }
        }
    }
}
