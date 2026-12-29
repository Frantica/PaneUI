package io.github.frantica.paneui.catalog.gallery

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.geometry.Size
import io.github.frantica.paneui.PaneAvatar
import io.github.frantica.paneui.PaneAvatarSize
import io.github.frantica.paneui.PaneAvatarStack
import io.github.frantica.paneui.PaneBadge
import io.github.frantica.paneui.PaneBadgeBox
import io.github.frantica.paneui.PaneIconButton

/** A drawn photo of hills under a sky, so the gallery needs no image files. */
private object Hills : Painter() {
    override val intrinsicSize = Size(96f, 96f)

    override fun DrawScope.onDraw() {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF9CC7E8), Color(0xFFE9D8B4))))
        drawCircle(Color(0xFFF6E7A8), radius = size.width * 0.12f, center = Offset(size.width * 0.7f, size.height * 0.32f))
        drawCircle(Color(0xFF6E9B6A), radius = size.width * 0.6f, center = Offset(size.width * 0.2f, size.height * 1.15f))
        drawCircle(Color(0xFF4F7D55), radius = size.width * 0.55f, center = Offset(size.width * 0.9f, size.height * 1.25f))
    }
}

internal fun people() = listOf(
    Entry(
        id = "avatar",
        name = "Avatar",
        call = "PaneAvatar",
        group = "People and counts",
        summary = "A person as a round picture, or their initials on the soft accent when there is no picture. A name with no letters shows a drawn head and shoulders.",
        code = """
            PaneAvatar(name = "Ana Lima", picture = photo, size = PaneAvatarSize.Medium)
        """,
        params = listOf(
            "name" to "Whose avatar it is; the initials come from its first and last words.",
            "picture" to "An optional Painter, cropped into a circle.",
            "size" to "Small, Medium (default) or Large.",
            "description" to "What screen readers hear; the name by default.",
        ),
        shots = listOf(
            still("Sizes") {
                Across {
                    PaneAvatar("Ana Lima", size = PaneAvatarSize.Small)
                    PaneAvatar("Ana Lima")
                    PaneAvatar("Ana Lima", size = PaneAvatarSize.Large)
                }
            },
            still("Initials, picture and no name") {
                Across {
                    PaneAvatar("Ben Okafor", size = PaneAvatarSize.Large)
                    PaneAvatar("Chloé", picture = Hills, size = PaneAvatarSize.Large)
                    PaneAvatar("42", size = PaneAvatarSize.Large, description = "Guest")
                }
            },
        ),
    ),
    Entry(
        id = "avatar-stack",
        name = "Avatar stack",
        call = "PaneAvatarStack",
        group = "People and counts",
        summary = "A few people in an overlapping row, such as who shares a list. Past the limit, a count stands for the rest. Screen readers hear one line: \"Ana, Ben and 4 more\".",
        code = """
            PaneAvatarStack(names = listOf("Ana Lima", "Ben Okafor", "Chloé Martin", "Dev Patel"), max = 3)
        """,
        params = listOf(
            "names" to "The people, in order.",
            "pictures" to "Pictures by name, for those who have one.",
            "max" to "How many discs show; past it the last becomes \"+N\".",
            "size" to "Small by default.",
            "ring" to "The colour of what is under the stack, so each disc stands apart.",
        ),
        shots = listOf(
            still("Three, and more than fit") {
                Down {
                    PaneAvatarStack(listOf("Ana Lima", "Ben Okafor", "Chloé Martin"), pictures = mapOf("Ben Okafor" to Hills))
                    PaneAvatarStack(listOf("Ana Lima", "Ben Okafor", "Chloé Martin", "Dev Patel", "Eva Novak", "Femi Ade"), size = PaneAvatarSize.Medium)
                }
            },
        ),
    ),
    Entry(
        id = "badge",
        name = "Badge",
        call = "PaneBadge",
        group = "People and counts",
        summary = "A count or a dot for something new. Over 99 shows \"99+\". A ring in the page colour keeps it readable on anything, even on an accent.",
        code = """
            PaneBadgeBox(count = 3) {
                PaneIconButton(bellIcon, "Notifications", { openNotifications() })
            }

            PaneBadge(count = 7)
        """,
        params = listOf(
            "count" to "The number, or null for a dot.",
            "max" to "Past this it shows \"99+\".",
            "description" to "What screen readers hear, \"3 new\" by default.",
            "PaneBadgeBox" to "Puts a badge (or a dot) on the corner of its content.",
        ),
        shots = listOf(
            still("Count, past 99 and a dot") {
                Across {
                    PaneBadge(count = 7)
                    PaneBadge(count = 250)
                    PaneBadge()
                }
            },
            still("On an icon") {
                Across {
                    PaneBadgeBox(3) { PaneIconButton(Icons.bell, "Notifications", {}) }
                    PaneBadgeBox(0, dot = true) { PaneIconButton(Icons.heart, "Saved", {}) }
                }
            },
        ),
    ),
)
