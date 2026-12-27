package io.github.frantica.paneui

import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Size
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneActiveGlass
import io.github.frantica.paneui.motion.PaneMotion
import io.github.frantica.paneui.tokens.PaneRadius
import io.github.frantica.paneui.tokens.PaneSize
import io.github.frantica.paneui.tokens.PaneSpace
import io.github.frantica.paneui.tokens.paneCorner
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

/**
 * Picks a day from a month laid out as a calendar.
 *
 * Months slide: drag across the days, or use the buttons beside the month's name. Tap the name to
 * jump far with a month wheel and a year wheel, then tap it again to go back to the days.
 *
 * Today sits on a soft accent disc, and the chosen day on the accent's glass. Days before [min] or
 * after [max] can't be picked; without them the calendar reaches a hundred years either way of
 * today. Weeks start on [firstDayOfWeek], as the phone's region has it. [monthName] and [dayName] give
 * the words, in the phone's language unless you pass your own.
 *
 * It fills the width it is given, a seventh of it for each day.
 */
@Composable
public fun PaneDatePicker(
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    min: LocalDate? = null,
    max: LocalDate? = null,
    firstDayOfWeek: DayOfWeek = localFirstDayOfWeek(),
    monthName: (Month) -> String = ::localMonthName,
    dayName: (DayOfWeek) -> String = ::localDayName,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    Calendar(selected, null, onSelect, modifier, min, max, firstDayOfWeek, monthName, dayName, tier)
}

/**
 * Picks a stretch of days, such as the nights of a trip, on the same calendar as [PaneDatePicker].
 * The first tap sets [start], the next a later day sets [end]; a day before the start, or a tap
 * once both are set, starts again. Tap the start twice for a single day.
 *
 * The ends sit on the accent's glass, and the days between on a soft accent band that fades in.
 */
@Composable
public fun PaneDateRangePicker(
    start: LocalDate?,
    end: LocalDate?,
    onRangeChange: (start: LocalDate?, end: LocalDate?) -> Unit,
    modifier: Modifier = Modifier,
    min: LocalDate? = null,
    max: LocalDate? = null,
    firstDayOfWeek: DayOfWeek = localFirstDayOfWeek(),
    monthName: (Month) -> String = ::localMonthName,
    dayName: (DayOfWeek) -> String = ::localDayName,
    tier: PaneGlassTier = PaneTheme.tier,
) {
    val from by rememberUpdatedState(start)
    val to by rememberUpdatedState(end)
    Calendar(start, end, { day -> rangeTap(from, to, day).let { (s, e) -> onRangeChange(s, e) } }, modifier, min, max, firstDayOfWeek, monthName, dayName, tier)
}

/**
 * Where a tap on [day] leaves a range from [start] to [end]: the first tap starts it, a tap on the
 * start or a later day ends it, and a tap before the start, or on a finished range, starts again.
 */
internal fun rangeTap(start: LocalDate?, end: LocalDate?, day: LocalDate): Pair<LocalDate?, LocalDate?> = when {
    start == null || end != null || day < start -> day to null
    else -> start to day
}

/** The month pages, header and wheels both pickers share, with the days from [start] to [end] chosen. */
@OptIn(ExperimentalTime::class)
@Composable
private fun Calendar(
    start: LocalDate?,
    end: LocalDate?,
    onDay: (LocalDate) -> Unit,
    modifier: Modifier,
    min: LocalDate?,
    max: LocalDate?,
    firstDayOfWeek: DayOfWeek,
    monthName: (Month) -> String,
    dayName: (DayOfWeek) -> String,
    tier: PaneGlassTier,
) {
    val colors = PaneTheme.colors
    val type = PaneTheme.type
    val today = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }
    val first = monthIndex(min ?: LocalDate(today.year - CalendarYears, 1, 1))
    val last = monthIndex(max ?: LocalDate(today.year + CalendarYears, 12, 1))
    val pager = rememberPagerState(initialPage = (monthIndex(start ?: today) - first).coerceIn(0, last - first)) { last - first + 1 }
    val scope = rememberCoroutineScope()
    var choosingMonth by rememberSaveable { mutableStateOf(false) }
    val shown = monthStart(first + pager.currentPage)
    // The days and the wheels cross-fade, without overshoot.
    val wheels by animateFloatAsState(if (choosingMonth) 1f else 0f, PaneMotion.snap.spec())

    // Seven days must fit across a phone, so its words grow with the phone's text size only up to
    // CalendarTextScale; screen readers still hear every day in full.
    val density = LocalDensity.current
    val capped = remember(density) { Density(density.density, minOf(density.fontScale, CalendarTextScale)) }
    CompositionLocalProvider(LocalDensity provides capped) {
        Column(modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonthTitle(
                    text = "${monthName(shown.month)} ${shown.year}",
                    open = choosingMonth,
                    modifier = Modifier.weight(1f),
                ) { choosingMonth = !choosingMonth }
                val stepping = !choosingMonth
                ChevronButton(back = true, enabled = stepping && pager.currentPage > 0, description = "Previous month") {
                    scope.launch { pager.animateScrollToPage(pager.currentPage - 1, animationSpec = PaneMotion.glide.spec()) }
                }
                ChevronButton(back = false, enabled = stepping && pager.currentPage < pager.pageCount - 1, description = "Next month") {
                    scope.launch { pager.animateScrollToPage(pager.currentPage + 1, animationSpec = PaneMotion.glide.spec()) }
                }
            }
            // The days and the wheels share one fixed space, so the page never jumps when they swap.
            Box(Modifier.fillMaxWidth().height(PaneSize.control + PaneSize.touch * 6)) {
                if (wheels < 1f) {
                    Column(Modifier.graphicsLayer { alpha = 1f - wheels }) {
                        Row(Modifier.fillMaxWidth().height(PaneSize.control), verticalAlignment = Alignment.CenterVertically) {
                            weekDays(firstDayOfWeek).forEach { day ->
                                BasicText(
                                    text = dayName(day),
                                    style = type.smallLabel.copy(color = colors.inkMuted, textAlign = TextAlign.Center),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        HorizontalPager(state = pager, userScrollEnabled = !choosingMonth, beyondViewportPageCount = 1) { page ->
                            // The months either side are kept ready for swiping, but screen readers only find the one shown.
                            Box(Modifier.semantics { if (page != pager.currentPage) hideFromAccessibility() }) {
                                MonthGrid(monthStart(first + page), start, end, today, min, max, firstDayOfWeek, monthName, dayName, tier, onDay) {
                                    page == pager.currentPage
                                }
                            }
                        }
                    }
                }
                if (wheels > 0f) {
                    MonthAndYear(
                        shown = shown,
                        first = first,
                        last = last,
                        monthName = monthName,
                        tier = tier,
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer { alpha = wheels },
                    ) { scope.launch { pager.scrollToPage((it - first).coerceIn(0, pager.pageCount - 1)) } }
                }
            }
        }
    }
}

/** The month's name as a button that opens the month and year wheels, with a chevron that turns. */
@Composable
private fun MonthTitle(text: String, open: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = PaneTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val focused by interactions.collectIsFocusedAsState()
    val shade by animateFloatAsState(if (pressed) 1f else 0f, PaneMotion.snap.spec())
    val scale by animateFloatAsState(if (pressed) PressScale else 1f, PaneMotion.snap.spec())
    val turn by animateFloatAsState(if (open) 90f else 0f, PaneMotion.snap.spec())
    val radius = PaneRadius.capsule(PaneSize.control)
    Box(modifier.height(PaneSize.touch), contentAlignment = Alignment.CenterStart) {
        Row(
            modifier = Modifier
                .height(PaneSize.control)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .focusRing(focused, colors.accentInk, radius)
                .drawBehind { if (shade > 0f) drawPath(paneCorner(radius.toPx(), size).path(size), colors.well, alpha = shade) }
                .clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
                .semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                    stateDescription = if (open) "Choosing month and year" else "Showing days"
                }
                .padding(horizontal = PaneSpace.s),
            horizontalArrangement = Arrangement.spacedBy(PaneSpace.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(text, style = PaneTheme.type.headline.copy(color = colors.ink), maxLines = 1)
            Canvas(Modifier.size(PaneSize.icon)) {
                val arm = size.minDimension * 0.18f
                // Closed, it points to the end of the line: right, or left in right-to-left layouts.
                val flip = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
                scale(flip, 1f) {
                    rotate(turn) { drawChevron(colors.accentInk, Offset(center.x + arm / 2, center.y), -arm, arm, size.minDimension / 9) }
                }
            }
        }
    }
}

/** A month wheel and a year wheel on one band, for jumping far. */
@Composable
private fun MonthAndYear(
    shown: LocalDate,
    first: Int,
    last: Int,
    monthName: (Month) -> String,
    tier: PaneGlassTier,
    modifier: Modifier,
    onPick: (Int) -> Unit,
) {
    val firstYear = monthStart(first).year
    val years = remember(first, last) { (firstYear..monthStart(last).year).map { it.toString() } }
    val months = remember(monthName) { Month.entries.map(monthName) }
    Box(modifier, contentAlignment = Alignment.Center) {
        WheelFrame(Modifier, enabled = true, tier = tier) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WheelColumn(months, shown.month.number - 1, { onPick(shown.year * 12 + it) }, enabled = true, label = "Month", cyclic = true)
                WheelColumn(years, shown.year - firstYear, { onPick((firstYear + it) * 12 + shown.month.number - 1) }, enabled = true, label = "Year")
            }
        }
    }
}

/** Six weeks of one month. */
@Composable
private fun MonthGrid(
    month: LocalDate,
    start: LocalDate?,
    end: LocalDate?,
    today: LocalDate,
    min: LocalDate?,
    max: LocalDate?,
    firstDayOfWeek: DayOfWeek,
    monthName: (Month) -> String,
    dayName: (DayOfWeek) -> String,
    tier: PaneGlassTier,
    onDay: (LocalDate) -> Unit,
    // Only the month shown takes keyboard focus; those kept ready either side don't.
    reachable: () -> Boolean,
) {
    val colors = PaneTheme.colors
    // A new range fades in; a page that comes into view with one already set shows it at once.
    val shown = remember { mutableStateOf(false) }
    val band = remember(start, end) { Animatable(if (shown.value) 0f else 1f) }
    LaunchedEffect(start, end) {
        shown.value = true
        band.animateTo(1f, PaneMotion.snap.spec())
    }
    Column {
        monthCells(month, firstDayOfWeek).chunked(7).forEach { week ->
            val span = if (start != null && end != null && end > start) bandSpan(week, start, end) else null
            Row(
                Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        if (span == null) return@drawBehind
                        // One capsule per week, from the middle of its first day in the range to
                        // the middle of its last, as wide as the discs on its ends.
                        val cell = size.width / 7
                        val disc = PaneSize.control.toPx()
                        val (from, to) = if (layoutDirection == LayoutDirection.Rtl) (6 - span.last) to (6 - span.first) else span.first to span.last
                        val left = cell * from + (cell - disc) / 2
                        val shape = Size(cell * (to - from) + disc, disc)
                        translate(left, (size.height - disc) / 2) {
                            drawPath(paneCorner(disc / 2, shape).path(shape), colors.accentSoft, alpha = band.value.coerceIn(0f, 1f))
                        }
                    },
            ) {
                week.forEach { date ->
                    Box(Modifier.weight(1f).height(PaneSize.touch), contentAlignment = Alignment.Center) {
                        if (date != null) {
                            val between = start != null && end != null && date > start && date < end
                            val words = "${dayName(date.dayOfWeek)} ${date.day} ${monthName(date.month)} ${date.year}"
                            DayCell(
                                date = date,
                                chosen = date == start || date == end,
                                today = date == today,
                                enabled = (min == null || date >= min) && (max == null || date <= max),
                                description = when {
                                    end == null || start == end -> words
                                    date == start -> "$words, start"
                                    date == end -> "$words, end"
                                    between -> "$words, in range"
                                    else -> words
                                },
                                tier = tier,
                                reachable = reachable,
                            ) { onDay(date) }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The columns of [week] that a range from [start] to [end] covers, ends included, or null when it
 * covers none of them. Blank days around the month never count.
 */
internal fun bandSpan(week: List<LocalDate?>, start: LocalDate, end: LocalDate): IntRange? {
    val inside = week.indices.filter { i -> week[i]?.let { it in start..end } == true }
    return if (inside.isEmpty()) null else inside.first()..inside.last()
}

@Composable
private fun DayCell(
    date: LocalDate,
    chosen: Boolean,
    today: Boolean,
    enabled: Boolean,
    description: String,
    tier: PaneGlassTier,
    reachable: () -> Boolean,
    onClick: () -> Unit,
) {
    val colors = PaneTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val focused by interactions.collectIsFocusedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) PressScale else 1f, PaneMotion.snap.spec())
    // The glass grows in under a newly chosen day and shrinks away from the last one, without overshoot.
    val glass by animateFloatAsState(if (chosen) 1f else 0f, PaneMotion.snap.spec())
    val radius = PaneRadius.capsule(PaneSize.control)
    val ink = when {
        chosen -> colors.onAccent
        !enabled -> colors.inkMuted
        today -> colors.accentInk
        else -> colors.ink
    }
    Box(
        modifier = Modifier
            .size(PaneSize.touch)
            .focusProperties { canFocus = reachable() }
            .selectable(chosen, interactions, indication = null, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = if (today) "Today, $description" else description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(PaneSize.control)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .focusRing(focused, colors.accentInk, radius)
                .drawBehind {
                    when {
                        pressed && enabled && !chosen -> drawCircle(if (today) colors.accentSoft else colors.well)
                        today -> drawCircle(colors.accentSoft)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (glass > 0f) {
                Box(
                    Modifier
                        .size(PaneSize.control)
                        .graphicsLayer {
                            scaleX = 0.6f + 0.4f * glass
                            scaleY = scaleX
                            alpha = glass
                        }
                        .paneActiveGlass(null, colors, radius, tier),
                )
            }
            BasicText(
                text = date.day.toString(),
                // The cell already says the whole date, so the number isn't read a second time.
                modifier = Modifier.clearAndSetSemantics {},
                style = PaneTheme.type.body.copy(
                    color = ink,
                    fontWeight = if (today || chosen) FontWeight.SemiBold else null,
                    textAlign = TextAlign.Center,
                    fontFeatureSettings = "tnum",
                ),
            )
        }
    }
}

/** A full touch target with a chevron, for stepping through months. */
@Composable
private fun ChevronButton(back: Boolean, enabled: Boolean, description: String, onClick: () -> Unit) {
    val colors = PaneTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectPressAsState()
    val focused by interactions.collectIsFocusedAsState()
    val shade by animateFloatAsState(if (pressed && enabled) 1f else 0f, PaneMotion.snap.spec())
    val scale by animateFloatAsState(if (pressed && enabled) PressScale else 1f, PaneMotion.snap.spec())
    val ink = if (enabled) colors.accentInk else colors.inkMuted
    Box(
        modifier = Modifier
            .size(PaneSize.touch)
            .clickable(interactions, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier
                .size(PaneSize.control)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .focusRing(focused, colors.accentInk, PaneSize.control / 2),
        ) {
            if (shade > 0f) drawCircle(colors.well, alpha = shade)
            val arm = PaneSize.icon.toPx() * 0.25f
            val stroke = PaneSize.icon.toPx() / 9
            // Back points to the start of the line and forward to its end, so both turn round in right-to-left layouts.
            scale(if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, 1f) {
                drawChevron(ink, Offset(center.x + if (back) -arm / 2 else arm / 2, center.y), if (back) arm else -arm, arm, stroke)
            }
        }
    }
}

internal fun DrawScope.drawChevron(color: Color, tip: Offset, dx: Float, dy: Float, stroke: Float) {
    drawLine(color, tip, Offset(tip.x + dx, tip.y - dy), stroke, StrokeCap.Round)
    drawLine(color, tip, Offset(tip.x + dx, tip.y + dy), stroke, StrokeCap.Round)
}

/** Without a [PaneDatePicker] min or max, how many years it reaches each way of today. */
private const val CalendarYears = 100

/** The most a calendar's words grow with the phone's text size. */
private const val CalendarTextScale = 1.5f

/** Months counted from year 0, so stepping a month is adding one. */
internal fun monthIndex(date: LocalDate): Int = date.year * 12 + date.month.number - 1

internal fun monthStart(index: Int): LocalDate = LocalDate(index.floorDiv(12), index.mod(12) + 1, 1)

/** The seven days of a week, from [first]. */
internal fun weekDays(first: DayOfWeek): List<DayOfWeek> =
    List(7) { DayOfWeek.entries[(first.isoDayNumber - 1 + it) % 7] }

/**
 * Six weeks of cells for the month that starts on [first]: blanks before its first day, then every
 * day, then blanks. Always six weeks, so the picker keeps its height from month to month.
 */
internal fun monthCells(first: LocalDate, firstDayOfWeek: DayOfWeek): List<LocalDate?> {
    val lead = (first.dayOfWeek.isoDayNumber - firstDayOfWeek.isoDayNumber + 7) % 7
    val next = first.plus(DatePeriod(months = 1))
    return List(42) { cell ->
        val date = first.plus(DatePeriod(days = cell - lead))
        if (cell < lead || date >= next) null else date
    }
}

internal fun englishMonth(month: Month): String = month.name.lowercase().replaceFirstChar { it.uppercase() }

internal fun englishDay(day: DayOfWeek): String = day.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
