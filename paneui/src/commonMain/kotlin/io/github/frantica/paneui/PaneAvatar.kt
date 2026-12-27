package io.github.frantica.paneui

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneShape

/** How large a [PaneAvatar] is. */
public enum class PaneAvatarSize(internal val diameter: Dp) {
    /** In a dense list or a stack of people, such as who has a recipe. */
    Small(PaneSize.small),

    /** Beside a list row's label. */
    Medium(PaneSize.control),

    /** At the top of a profile or an account row. */
    Large(PaneSize.bar),
}

/**
 * A person, shown as their [picture] or, without one, as the initials of their [name] on the
 * accent's soft colour. A name with no letters shows a plain figure. Screen readers hear
 * [description], which defaults to the name.
 *
 * It is a circle, [size] across. It is not a button: put it in a row or button that does something.
 */
@Composable
public fun PaneAvatar(
    name: String,
    modifier: Modifier = Modifier,
    picture: Painter? = null,
    size: PaneAvatarSize = PaneAvatarSize.Medium,
    description: String = name,
) {
    Disc(name, picture, size, modifier.semantics { contentDescription = description })
}

/**
 * A row of people, such as who a recipe is shared with, each [PaneAvatar] overlapping the one
 * before it. Past [max] the rest are counted on a last disc, such as "+4". A [ring] in the colour
 * under the stack separates them; give the surface's colour when it isn't on the page background.
 * Screen readers hear the whole stack as one, such as "Ana Ruiz, Ben Ode and 4 more".
 */
@Composable
public fun PaneAvatarStack(
    names: List<String>,
    modifier: Modifier = Modifier,
    pictures: Map<String, Painter> = emptyMap(),
    max: Int = 3,
    size: PaneAvatarSize = PaneAvatarSize.Small,
    ring: Color = PaneTheme.colors.background,
) {
    require(max >= 1) { "max must be at least 1, but it is $max" }
    val (shown, rest) = stackSplit(names.size, max)
    val overlap = size.diameter / 4
    val ringWidth = PaneSize.stroke
    // Each disc overlaps the one before it, and its ring cuts into it.
    Row(
        modifier.clearAndSetSemantics { contentDescription = stackDescription(names, shown, rest) },
        horizontalArrangement = Arrangement.spacedBy(-overlap),
    ) {
        val discs = names.take(shown).map { name -> @Composable { Disc(name, pictures[name], size, Modifier) } } +
            if (rest > 0) listOf(@Composable { Count(rest, size) }) else emptyList()
        discs.forEach { disc ->
            Box(
                Modifier
                    .size(size.diameter + ringWidth * 2)
                    .drawBehind { drawCircle(ring) },
                contentAlignment = Alignment.Center,
            ) { disc() }
        }
    }
}

/** How many of [count] people a stack shows, and how many it counts instead, with at most [max] discs in all. */
internal fun stackSplit(count: Int, max: Int): Pair<Int, Int> =
    if (count <= max) count to 0 else (max - 1).coerceAtLeast(1).let { it to count - it }

/** What a screen reader hears for a stack: the names shown, then how many more. */
internal fun stackDescription(names: List<String>, shown: Int, rest: Int): String {
    val listed = names.take(shown)
    return when {
        rest > 0 -> listed.joinToString(", ") + " and $rest more"
        listed.size <= 1 -> listed.joinToString()
        else -> listed.dropLast(1).joinToString(", ") + " and " + listed.last()
    }
}

/** Up to two initials: the first letter of the first word and of the last, in capitals. */
internal fun initials(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { w -> w.any { it.isLetter() } }
    fun first(word: String): String {
        val at = word.indexOfFirst { it.isLetter() }
        val end = if (word[at].isHighSurrogate() && at + 1 < word.length) at + 2 else at + 1
        return word.substring(at, end).uppercase()
    }
    return when (words.size) {
        0 -> ""
        1 -> first(words[0])
        else -> first(words.first()) + first(words.last())
    }
}

@Composable
private fun Disc(name: String, picture: Painter?, size: PaneAvatarSize, modifier: Modifier) {
    val colors = PaneTheme.colors
    val shape = PaneShape(size.diameter / 2)
    if (picture != null) {
        Image(picture, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier.size(size.diameter).clip(shape))
        return
    }
    val letters = initials(name)
    Box(
        modifier.size(size.diameter).clip(shape).drawBehind { drawRect(colors.accentSoft) },
        contentAlignment = Alignment.Center,
    ) {
        if (letters.isEmpty()) {
            Canvas(Modifier.size(size.diameter)) {
                // A plain figure: a head and shoulders cut by the circle.
                val w = this.size.width
                drawCircle(colors.accentInk, radius = w * 0.18f, center = Offset(w / 2, w * 0.4f))
                drawOval(colors.accentInk, topLeft = Offset(w * 0.18f, w * 0.66f), size = Size(w * 0.64f, w * 0.6f))
            }
        } else {
            BasicText(letters, style = size.style().copy(color = colors.accentInk), maxLines = 1)
        }
    }
}

/** The last disc of a stack, counting the people it leaves out. */
@Composable
private fun Count(rest: Int, size: PaneAvatarSize) {
    val colors = PaneTheme.colors
    Box(
        Modifier.size(size.diameter).clip(PaneShape(size.diameter / 2)).drawBehind { drawRect(colors.well) },
        contentAlignment = Alignment.Center,
    ) {
        BasicText("+$rest", style = size.style().copy(color = colors.ink, fontFeatureSettings = "tnum"), maxLines = 1)
    }
}

/** The initials' style. It keeps one size whatever the phone's text size, since it has to fit the circle. */
@Composable
private fun PaneAvatarSize.style(): TextStyle {
    val style = when (this) {
        PaneAvatarSize.Small -> PaneTheme.type.smallLabel
        PaneAvatarSize.Medium -> PaneTheme.type.label
        PaneAvatarSize.Large -> PaneTheme.type.headline
    }
    val scale = LocalDensity.current.fontScale
    return style.copy(fontSize = style.fontSize / scale, lineHeight = style.lineHeight / scale)
}
