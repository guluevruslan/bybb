package io.github.guluevruslan.bybb.ui.food

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.history.monthGrid
import io.github.guluevruslan.bybb.data.FoodDaySum
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.MonthArrow
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.components.fitTextStyle
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.food_calendar_legend_above
import io.github.guluevruslan.bybb.ui.generated.resources.food_calendar_legend_below
import io.github.guluevruslan.bybb.ui.generated.resources.food_calendar_legend_within
import io.github.guluevruslan.bybb.ui.generated.resources.food_calendar_month_totals
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_open_day
import io.github.guluevruslan.bybb.ui.generated.resources.month_next
import io.github.guluevruslan.bybb.ui.generated.resources.month_previous
import io.github.guluevruslan.bybb.ui.generated.resources.save_changes_failed
import io.github.guluevruslan.bybb.ui.generated.resources.weekdays_short
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** The current calendar kind and the action that switches it. */
data class CalendarKindController(
    val kind: CalendarKind,
    val select: (CalendarKind) -> Unit,
)

/**
 * Collects the remembered calendar kind and writes a switch once. A failed write shows
 * the existing error message and the old kind stays.
 */
@Composable
fun rememberCalendarKind(
    source: FoodSource,
    onMessage: (String) -> Unit,
): CalendarKindController {
    val scope = rememberCoroutineScope()
    val saveFailed = stringResource(Res.string.save_changes_failed)
    var kind by remember { mutableStateOf(CalendarKind.WORKOUTS) }
    var loaded by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    LaunchedEffect(source) {
        try {
            source.calendarKind.collect {
                kind = it
                loaded = true
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            onMessage(saveFailed)
        }
    }
    return CalendarKindController(kind = kind) { next ->
        if (loaded && !saving && next != kind) {
            val previous = kind
            kind = next
            saving = true
            scope.launch {
                try {
                    source.setCalendarKind(next)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    kind = previous
                    onMessage(saveFailed)
                } finally {
                    saving = false
                }
            }
        }
    }
}

private val CalendarBelowLight = Color(0xFFD5DCFB)
private val CalendarBelowDark = Color(0xFF2A3670)
private val CalendarWithinLight = Color(0xFFBFE3CD)
private val CalendarWithinDark = Color(0xFF1F573B)
private val CalendarAboveLight = Color(0xFFFFD2B0)
private val CalendarAboveDark = Color(0xFF73390F)

/**
 * The host of the nutrition calendar month inside the calendar tab: loads the month
 * sums, the norms and the training days and draws the month, the legend, the selected
 * day card and the month totals action.
 */
@Composable
internal fun FoodCalendarHost(
    state: FoodState,
    source: FoodSource,
    language: String,
    today: LocalDate,
    onMessage: (String) -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onOpenTotals: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val saveFailed = stringResource(Res.string.save_changes_failed)
    val month = state.calendarMonth(today)
    val grid = monthGrid(month)
    val monthStart = LocalDate(month.year, month.month, 1)
    val monthEnd = LocalDate(month.year, month.month, grid.days)

    var loadedMonth by remember(source) { mutableStateOf<YearMonth?>(null) }
    var sums by remember { mutableStateOf(emptyList<FoodDaySum>()) }
    LaunchedEffect(source, month) {
        loadedMonth = null
        try {
            source.range(monthStart, monthEnd).collect {
                sums = it
                loadedMonth = month
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            onMessage(saveFailed)
        }
    }
    var normsLoaded by remember(source) { mutableStateOf(false) }
    var norms by remember { mutableStateOf(emptyList<Norm>()) }
    LaunchedEffect(source) {
        try {
            source.norms.collect {
                norms = it
                normsLoaded = true
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            onMessage(saveFailed)
        }
    }
    var trainingLoaded by remember(source) { mutableStateOf(false) }
    var trainingDays by remember(source) {
        mutableStateOf<(LocalDate) -> Boolean>({ _: LocalDate -> false })
    }
    LaunchedEffect(source) {
        try {
            source.trainingDays.collect {
                trainingDays = it
                trainingLoaded = true
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            onMessage(saveFailed)
        }
    }
    var todayLoaded by remember(source) { mutableStateOf(false) }
    var todayChoice by remember { mutableStateOf<DayChoice?>(null) }
    LaunchedEffect(source, today) {
        try {
            source.day(today).collect {
                todayChoice = it.choice
                todayLoaded = true
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            onMessage(saveFailed)
        }
    }
    val ready = loadedMonth == month && normsLoaded && trainingLoaded && todayLoaded
    val view = if (ready) {
        val data = remember(month, sums, today, todayChoice, norms, trainingDays) {
            calendarData(
                month = month,
                today = today,
                sums = sums,
                todayChoice = todayChoice,
                norms = norms,
                isTraining = trainingDays,
            )
        }
        remember(data, today, state.foodCalendar.selectedDay, language) {
            calendarView(
                data = data,
                today = today,
                selectedDay = state.foodCalendar.selectedDay,
                language = language,
            )
        }
    } else {
        null
    }
    val dark = colors.background == DarkBybbColors.background
    val previousLabel = stringResource(Res.string.month_previous)
    val nextLabel = stringResource(Res.string.month_next)
    val openDayText = stringResource(Res.string.food_stats_open_day)
    val weekdayLabels = stringArrayResource(Res.array.weekdays_short)
    val sourceCells = view?.cells ?: remember(month) { loadingCalendarCells(month) }
    val leadingEmpty = view?.leadingEmpty ?: grid.leadingEmpty
    val cells = remember(leadingEmpty, sourceCells) {
        buildList<CalendarCellView?> {
            repeat(leadingEmpty) { add(null) }
            addAll(sourceCells)
            while (size % 7 != 0) add(null)
        }
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = view?.monthTitle ?: monthTitle(month, language),
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 18.sp,
                    lineHeight = 24.3.sp,
                ),
                color = colors.text,
            )
            MonthArrow(
                icon = BybbIconKind.BACK,
                description = previousLabel,
                enabled = view?.canPrevious ?: true,
                onClick = { state.changeCalendarMonth(month.previous(), today) },
            )
            MonthArrow(
                icon = BybbIconKind.NEXT,
                description = nextLabel,
                enabled = view?.canNext ?: true,
                onClick = { state.changeCalendarMonth(month.next(), today) },
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                weekdayLabels.forEach { label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 13.sp,
                            lineHeight = 17.5.sp,
                        ),
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                cells.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        week.forEach { cell ->
                            Box(modifier = Modifier.weight(1f)) {
                                if (cell == null) {
                                    Spacer(modifier = Modifier.fillMaxWidth().height(52.dp))
                                } else {
                                    CalendarDayCell(
                                        cell = cell,
                                        dark = dark,
                                        enabled = view != null,
                                        onClick = { state.selectCalendarDay(cell.date) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        CalendarLegend(dark = dark, norms = view?.normLegend.orEmpty())
        view?.card?.let { card ->
            OpenDayCard(
                title = card.title,
                subtitle = card.subtitle,
                canOpen = card.canOpen,
                openText = openDayText,
                onOpen = { if (card.canOpen) onOpenDay(card.day) },
                corner = 20.dp,
            )
        }
        TextAction(
            text = stringResource(Res.string.food_calendar_month_totals),
            icon = BybbIconKind.STATS,
            onClick = { onOpenTotals(month) },
        )
    }
}

private fun loadingCalendarCells(month: YearMonth): List<CalendarCellView> {
    val grid = monthGrid(month)
    return (1..grid.days).map { day ->
        CalendarCellView(
            date = LocalDate(month.year, month.month, day),
            dayNumber = day,
            tone = CalendarTone.EMPTY,
            secondaryText = "",
            description = "",
            selected = false,
        )
    }
}

@Composable
private fun CalendarDayCell(
    cell: CalendarCellView,
    dark: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val background = when (cell.tone) {
        CalendarTone.BELOW -> if (dark) CalendarBelowDark else CalendarBelowLight
        CalendarTone.WITHIN -> if (dark) CalendarWithinDark else CalendarWithinLight
        CalendarTone.ABOVE -> if (dark) CalendarAboveDark else CalendarAboveLight
        CalendarTone.NEUTRAL, CalendarTone.PLANNED -> colors.field
        CalendarTone.EMPTY -> Color.Transparent
    }
    val dayColor = if (cell.tone == CalendarTone.EMPTY) colors.secondaryText else colors.text
    val secondaryColor = if (
        cell.tone == CalendarTone.EMPTY || cell.tone == CalendarTone.PLANNED
    ) {
        colors.secondaryText
    } else {
        colors.text
    }
    val shape = RoundedCornerShape(12.dp)
    val secondaryHeight = with(LocalDensity.current) { (11.sp * 1.2f).toDp() }
    val clickable = if (enabled) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(background)
            .border(
                width = 2.dp,
                color = if (cell.selected) colors.text else Color.Transparent,
                shape = shape,
            )
            .semantics(mergeDescendants = true) {
                if (enabled) {
                    contentDescription = cell.description
                    selected = cell.selected
                }
            }
            .then(clickable)
            .padding(horizontal = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            FittedLine(
                text = cell.dayNumber.toString(),
                color = dayColor,
                maxSize = 16.sp,
                minSize = 8.sp,
                fontWeight = FontWeight.W600,
                typographyBody = true,
            )
            Box(
                modifier = Modifier.fillMaxWidth().height(secondaryHeight),
                contentAlignment = Alignment.Center,
            ) {
                if (cell.secondaryText.isNotEmpty()) {
                    FittedLine(
                        text = cell.secondaryText,
                        color = secondaryColor,
                        maxSize = 11.sp,
                        minSize = 6.sp,
                        fontWeight = FontWeight.W500,
                        typographyBody = true,
                    )
                }
            }
            Box(
                modifier = Modifier.height(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                val norm = cell.norm
                if (norm != null) {
                    NormDot(color = normRgb(norm.color))
                }
            }
        }
    }
}

@Composable
private fun NormDot(color: Color) {
    Box(
        modifier = Modifier
            .size(12.dp)
            .background(Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .background(color, CircleShape),
        )
    }
}

@Composable
private fun LegendNormDot(color: Color, dark: Boolean) {
    if (dark) {
        NormDot(color = color)
    } else {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape),
        )
    }
}

@Composable
private fun FittedLine(
    text: String,
    color: Color,
    maxSize: TextUnit,
    minSize: TextUnit,
    fontWeight: FontWeight,
    typographyBody: Boolean,
) {
    val typography = BybbTheme.typography
    val measurer = rememberTextMeasurer()
    val base = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = fontWeight,
        fontSize = maxSize,
        lineHeight = maxSize * 1.2f,
    )
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val widthPx = constraints.maxWidth
        val fitted = remember(text, widthPx, maxSize, minSize) {
            if (widthPx <= 0) {
                base
            } else {
                fitTextStyle(
                    textMeasurer = measurer,
                    text = text,
                    widthPx = widthPx,
                    maxHeightPx = Int.MAX_VALUE,
                    style = base,
                    minFontSize = minSize,
                    maxFontSize = maxSize,
                    maxLines = 1,
                    keepWordsWhole = false,
                ).style
            }
        }
        Text(
            text = text,
            modifier = Modifier.align(Alignment.Center),
            style = fitted,
            color = color,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarLegend(dark: Boolean, norms: List<CalendarNorm>) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val style = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W400,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            LegendSwatch(
                color = if (dark) CalendarWithinDark else CalendarWithinLight,
                text = stringResource(Res.string.food_calendar_legend_within),
                style = style,
            )
            LegendSwatch(
                color = if (dark) CalendarAboveDark else CalendarAboveLight,
                text = stringResource(Res.string.food_calendar_legend_above),
                style = style,
            )
            LegendSwatch(
                color = if (dark) CalendarBelowDark else CalendarBelowLight,
                text = stringResource(Res.string.food_calendar_legend_below),
                style = style,
            )
        }
        if (norms.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                norms.forEach { norm ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LegendNormDot(color = normRgb(norm.color), dark = dark)
                        Text(text = norm.name, style = style, color = colors.text)
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendSwatch(
    color: Color,
    text: String,
    style: TextStyle,
) {
    val colors = BybbTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color),
        )
        Text(text = text, style = style, color = colors.text)
    }
}
