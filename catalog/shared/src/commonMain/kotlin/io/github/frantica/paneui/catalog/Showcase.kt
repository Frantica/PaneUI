package io.github.frantica.paneui.catalog

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.paint
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.PaneAvatarStack
import io.github.frantica.paneui.PaneButton
import io.github.frantica.paneui.PaneButtonSize
import io.github.frantica.paneui.PaneButtonStyle
import io.github.frantica.paneui.PaneCheckbox
import io.github.frantica.paneui.PaneChip
import io.github.frantica.paneui.PaneChipFlow
import io.github.frantica.paneui.PaneOption
import io.github.frantica.paneui.PanePageIndicator
import io.github.frantica.paneui.PanePlaceholderLines
import io.github.frantica.paneui.PaneProgressBar
import io.github.frantica.paneui.PaneRangeSlider
import io.github.frantica.paneui.PaneSegmented
import io.github.frantica.paneui.PaneSlider
import io.github.frantica.paneui.PaneStepper
import io.github.frantica.paneui.PaneSwitch
import io.github.frantica.paneui.PaneTabBar
import io.github.frantica.paneui.PaneTextField
import io.github.frantica.paneui.PaneTheme
import io.github.frantica.paneui.PaneTimePicker
import io.github.frantica.paneui.PaneToastHost
import io.github.frantica.paneui.glass.paneBackdrop
import io.github.frantica.paneui.glass.rememberPaneBackdrop
import io.github.frantica.paneui.rememberPaneToastState
import io.github.frantica.paneui.tokens.PaneGap
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneShape
import io.github.frantica.paneui.tokens.PaneSpace
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import kotlin.math.ceil

/** How tall each tile of the wall is. The website sizes its frame with the same numbers. */
public val ShowcaseTileHeight: Dp = 204.dp

/** How many tiles fit across [width]: the website asks the same question. */
public fun showcaseColumns(width: Dp): Int = when {
    width >= 1000.dp -> 4
    width >= 720.dp -> 3
    width >= 480.dp -> 2
    else -> 1
}

/** How many tiles show at [columns] across. One column shows the first six. */
public fun showcaseTiles(columns: Int): Int = if (columns == 1) 6 else Tiles.size

/** How tall the wall is at [width]. */
public fun showcaseHeight(width: Dp): Dp {
    val columns = showcaseColumns(width)
    val rows = ceil(showcaseTiles(columns) / columns.toFloat()).toInt()
    return ShowcaseTileHeight * rows + PaneGap.item * (rows - 1)
}

/**
 * A wall of small moments from everyday apps, each made of PaneUI components that play by
 * themselves. With reduced motion every tile holds still.
 */
@Composable
public fun Showcase(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = showcaseColumns(maxWidth)
        Column(verticalArrangement = Arrangement.spacedBy(PaneGap.item)) {
            Tiles.take(showcaseTiles(columns)).chunked(columns).forEachIndexed { row, tiles ->
                Row(horizontalArrangement = Arrangement.spacedBy(PaneGap.item)) {
                    tiles.forEachIndexed { column, tile ->
                        Tile(Modifier.weight(1f)) { tile((row * columns + column) * 350L) }
                    }
                    repeat(columns - tiles.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** Each tile gets how long to wait before it first moves, so the wall doesn't move as one. */
private val Tiles: List<@Composable ColumnScope.(Long) -> Unit> = listOf(
    { Lights(it) },
    { Backup(it) },
    { Photos(it) },
    { Heating(it) },
    { Recipe(it) },
    { Steps(it) },
    { Alarm(it) },
    { Groceries(it) },
    { Dinner(it) },
    { Rent(it) },
    { Inbox(it) },
    { Welcome(it) },
)

@Composable
private fun Tile(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .height(ShowcaseTileHeight)
            .clip(PaneShape(PaneRadius.group))
            .background(PaneTheme.colors.surface)
            .padding(PaneGap.inset),
    ) { content() }
}

@Composable
private fun Heading(place: String, what: String) {
    BasicText(place, style = PaneTheme.type.caption.copy(color = PaneTheme.colors.inkMuted))
    Spacer(Modifier.height(PaneGap.text))
    BasicText(what, style = PaneTheme.type.title.copy(color = PaneTheme.colors.ink), maxLines = 1)
}

/** Runs [step] forever, [start] ms after the tile first draws, unless motion is reduced. */
@Composable
private fun Loop(start: Long, step: suspend CoroutineScope.() -> Unit) {
    val reduced = PaneTheme.reducedMotion
    LaunchedEffect(reduced) {
        if (reduced) return@LaunchedEffect
        delay(1200 + start)
        while (true) step()
    }
}

@Composable
private fun ColumnScope.Lights(start: Long) {
    var on by remember { mutableStateOf(true) }
    var level by remember { mutableFloatStateOf(0.7f) }
    Loop(start) {
        delay(1600); on = false
        delay(1600); on = true
        delay(500); level = 0.35f
        delay(1400); level = 0.7f
    }
    Heading("Living room", if (on) "Lights at ${(level * 100).toInt()}%" else "Lights off")
    Spacer(Modifier.weight(1f))
    PaneSwitch(on, { on = it }, Modifier.fillMaxWidth(), label = "Floor lamp")
    Spacer(Modifier.height(PaneGap.item))
    PaneSlider(level, { level = it }, enabled = on, description = "Brightness")
}

@Composable
private fun ColumnScope.Backup(start: Long) {
    var done by remember { mutableIntStateOf(9) }
    Loop(start) {
        while (done < 24) { delay(180); done++ }
        delay(2200)
        done = 0
        delay(800)
    }
    Heading("Backup", if (done == 24) "All 24 photos saved" else "Uploading $done of 24")
    Spacer(Modifier.weight(1f))
    PaneProgressBar(done / 24f)
    Spacer(Modifier.height(PaneGap.item))
    BasicText(
        if (done == 24) "Done just now" else "About ${(24 - done) / 4 + 1} min left on Wi-Fi",
        style = PaneTheme.type.caption.copy(color = PaneTheme.colors.inkMuted),
    )
}

/** A colourful stand-in for a photo: a sky, a sun and a hill. */
internal class Photo(private val sky: Color, private val sun: Color, private val hill: Color) : Painter() {
    override val intrinsicSize: Size = Size.Unspecified
    override fun DrawScope.onDraw() {
        drawRect(sky)
        drawCircle(sun, radius = size.minDimension * 0.18f, center = Offset(size.width * 0.66f, size.height * 0.36f))
        drawOval(hill, topLeft = Offset(-size.width * 0.2f, size.height * 0.58f), size = Size(size.width * 1.4f, size.height))
    }
}

internal val Album: List<Photo> = listOf(
    Photo(Color(0xFF7FA7C9), Color(0xFFF4D58D), Color(0xFF4E7A4A)),
    Photo(Color(0xFFE9A06B), Color(0xFFFFE3A3), Color(0xFF8C4A3B)),
    Photo(Color(0xFF2E3A5C), Color(0xFFE8E6D9), Color(0xFF1C2438)),
    Photo(Color(0xFF9CC9B5), Color(0xFFFFF1C1), Color(0xFF3F7D6B)),
    Photo(Color(0xFFD7B9E3), Color(0xFFFFD7A8), Color(0xFF6E4F86)),
    Photo(Color(0xFFF2C14E), Color(0xFFFFF6D6), Color(0xFFB4552E)),
)

/** Photos behind a glass tab bar: the bar bends what passes under it. */
@Composable
private fun ColumnScope.Photos(start: Long) {
    val backdrop = rememberPaneBackdrop()
    var tab by remember { mutableIntStateOf(0) }
    val drift = remember { Animatable(0f) }
    Loop(start) {
        launch { drift.animateTo(1f, tween(5200, easing = LinearEasing)); drift.snapTo(0f) }
        delay(1300); tab = 1
        delay(1300); tab = 2
        delay(1300); tab = 0
        delay(1300)
    }
    Box(Modifier.fillMaxSize()) {
        // The album repeats, so moving up by one album and starting again looks like one long scroll.
        val album = (PhotoHeight + PaneSpace.xs) * (Album.size / 2)
        Box(
            Modifier
                .fillMaxSize()
                .clip(PaneShape(PaneRadius.concentric(PaneRadius.group, PaneGap.inset)))
                .paneBackdrop(backdrop),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(Alignment.Top, unbounded = true)
                    .offset { IntOffset(0, (drift.value * -album.toPx()).toInt()) },
                verticalArrangement = Arrangement.spacedBy(PaneSpace.xs),
            ) {
                (Album + Album + Album).chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(PaneSpace.xs)) {
                        pair.forEach { photo ->
                            Box(Modifier.weight(1f).height(PhotoHeight).clip(PaneShape(PaneRadius.mark)).paneDraw(photo))
                        }
                    }
                }
            }
        }
        PaneTabBar(
            backdrop = backdrop,
            tabs = listOf(PaneOption("Library", Icons.grid), PaneOption("Places", Icons.map), PaneOption("Search", Icons.search)),
            selected = tab,
            onSelect = { tab = it },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

internal val PhotoHeight = 64.dp

internal fun Modifier.paneDraw(painter: Painter): Modifier = paint(painter, contentScale = ContentScale.FillBounds)

@Composable
private fun ColumnScope.Heating(start: Long) {
    var target by remember { mutableIntStateOf(21) }
    Loop(start) {
        delay(1500); target = 22
        delay(700); target = 23
        delay(1500); target = 22
        delay(700); target = 21
    }
    BasicText("Heating", style = PaneTheme.type.caption.copy(color = PaneTheme.colors.inkMuted))
    Spacer(Modifier.height(PaneGap.text))
    BasicText("$target°", style = PaneTheme.type.largeTitle.copy(color = PaneTheme.colors.ink))
    BasicText("Now 19°, warming up", style = PaneTheme.type.caption.copy(color = PaneTheme.colors.inkMuted))
    Spacer(Modifier.weight(1f))
    PaneStepper(target, { target = it }, 16..26, Modifier.fillMaxWidth(), label = "Target")
}

@Composable
private fun ColumnScope.Recipe(start: Long) {
    val name = "Lemon tart"
    var typed by remember { mutableIntStateOf(name.length) }
    Loop(start) {
        delay(1800); typed = 0
        delay(500)
        while (typed < name.length) { delay(110); typed++ }
        delay(1600)
    }
    Heading("New recipe", "Add a name")
    Spacer(Modifier.weight(1f))
    PaneTextField(name.take(typed), {}, Modifier.fillMaxWidth(), placeholder = "Name")
    Spacer(Modifier.height(PaneGap.item))
    PaneButton(
        "Save recipe",
        {},
        style = PaneButtonStyle.Prominent,
        size = PaneButtonSize.Small,
        enabled = typed == name.length,
    )
}

@Composable
private fun ColumnScope.Steps(start: Long) {
    var range by remember { mutableIntStateOf(0) }
    Loop(start) {
        delay(1500); range = 1
        delay(1500); range = 2
        delay(1500); range = 0
    }
    Heading("Activity", listOf("8,412 steps", "61,050 steps", "248,300 steps")[range])
    BasicText(
        listOf("Today, 84% of your goal", "This week, 5 goals met", "December, best month yet")[range],
        style = PaneTheme.type.caption.copy(color = PaneTheme.colors.inkMuted),
    )
    Spacer(Modifier.weight(1f))
    PaneSegmented(
        options = listOf(PaneOption("Day"), PaneOption("Week"), PaneOption("Month")),
        selected = range,
        onSelect = { range = it },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ColumnScope.Alarm(start: Long) {
    var time by remember { mutableStateOf(LocalTime(6, 30)) }
    Loop(start) {
        delay(1700); time = LocalTime(7, 15)
        delay(2400); time = LocalTime(6, 30)
        delay(700)
    }
    Heading("Alarm", "Weekdays")
    Spacer(Modifier.weight(1f))
    PaneTimePicker(time, { time = it }, Modifier.fillMaxWidth(), use24Hour = true, minuteStep = 5)
}

@Composable
private fun ColumnScope.Groceries(start: Long) {
    val items = listOf("Lemons", "Butter", "Flour")
    var ticked by remember { mutableIntStateOf(1) }
    val toasts = rememberPaneToastState()
    val backdrop = rememberPaneBackdrop()
    Loop(start) {
        delay(1400); ticked = 2
        delay(1100); ticked = 3
        launch { toasts.show("List done", action = "Undo") }
        delay(3200); ticked = 1
        delay(600)
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().paneBackdrop(backdrop).background(PaneTheme.colors.surface)) {
            Heading("Groceries", "${items.size - ticked} left")
            Spacer(Modifier.weight(1f))
            items.forEachIndexed { i, item -> PaneCheckbox(i < ticked, {}, label = item) }
        }
        PaneToastHost(toasts, backdrop, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun ColumnScope.Dinner(start: Long) {
    val friends = listOf("Ana Ruiz", "Ben Ode", "Chloe Park", "Dev Shah")
    var going by remember { mutableStateOf(false) }
    Loop(start) {
        delay(1800); going = true
        delay(2600); going = false
    }
    val people = if (going) friends + "You" else friends
    Heading("Friday, 8 pm", "Dinner at Sol")
    BasicText("${people.size} going", style = PaneTheme.type.caption.copy(color = PaneTheme.colors.inkMuted))
    Spacer(Modifier.weight(1f))
    Row(verticalAlignment = Alignment.CenterVertically) {
        PaneAvatarStack(people, max = 4, ring = PaneTheme.colors.surface)
        Spacer(Modifier.weight(1f))
        PaneButton(
            if (going) "Going" else "Join",
            { going = !going },
            style = if (going) PaneButtonStyle.Soft else PaneButtonStyle.Prominent,
            size = PaneButtonSize.Small,
            icon = if (going) Icons.check else null,
        )
    }
}

@Composable
private fun ColumnScope.Rent(start: Long) {
    val low = remember { Animatable(900f) }
    val high = remember { Animatable(1400f) }
    Loop(start) {
        launch { low.animateTo(700f, tween(900)) }
        high.animateTo(1200f, tween(900))
        delay(1400)
        launch { low.animateTo(900f, tween(900)) }
        high.animateTo(1400f, tween(900))
        delay(1400)
    }
    val shown = low.value..high.value
    Heading("Flats to rent", "€${euros(shown.start)} – €${euros(shown.endInclusive)}")
    BasicText("${32 + ((shown.endInclusive - shown.start) / 20).toInt()} flats a month", style = PaneTheme.type.caption.copy(color = PaneTheme.colors.inkMuted))
    Spacer(Modifier.weight(1f))
    PaneRangeSlider(shown, {}, valueRange = 400f..2000f, startDescription = "Lowest rent", endDescription = "Highest rent")
}

private fun euros(value: Float): String {
    val n = (value / 50).toInt() * 50
    return if (n >= 1000) "${n / 1000},${(n % 1000).toString().padStart(3, '0')}" else "$n"
}

@Composable
private fun ColumnScope.Inbox(start: Long) {
    var loading by remember { mutableStateOf(false) }
    Loop(start) {
        delay(2600); loading = true
        delay(1500); loading = false
    }
    Heading("Inbox", "3 new")
    Spacer(Modifier.height(PaneGap.item))
    PanePlaceholderLines(visible = loading, lines = 3, description = "Loading messages") {
        Column(verticalArrangement = Arrangement.spacedBy(PaneSpace.xs)) {
            listOf("Ana: Tickets are booked", "Studio: Your print is ready", "Ben: Running ten minutes late").forEach {
                BasicText(it, style = PaneTheme.type.body.copy(color = PaneTheme.colors.ink), maxLines = 1)
            }
        }
    }
}

@Composable
private fun ColumnScope.Welcome(start: Long) {
    var page by remember { mutableIntStateOf(0) }
    Loop(start) {
        delay(1500); page = (page + 1) % 4
    }
    val words = listOf(
        "Plan the week" to "Pick five dinners in a minute.",
        "Shop once" to "One list, sorted by aisle.",
        "Cook together" to "Share a recipe with a link.",
        "Keep what works" to "Rate it, and it comes back.",
    )
    Heading("Welcome", words[page].first)
    BasicText(words[page].second, style = PaneTheme.type.caption.copy(color = PaneTheme.colors.inkMuted))
    Spacer(Modifier.weight(1f))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        PanePageIndicator(pageCount = 4, page = page, onPageChange = { page = it })
    }
}
