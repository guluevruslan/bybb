package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.history.monthGrid
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.MonthArrow
import io.github.guluevruslan.bybb.ui.food.OpenDayCard
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.food_stats_open_day
import io.github.guluevruslan.bybb.ui.generated.resources.intake_calendar_empty
import io.github.guluevruslan.bybb.ui.generated.resources.intake_calendar_legend_not_all
import io.github.guluevruslan.bybb.ui.generated.resources.intake_item_legend_taken
import io.github.guluevruslan.bybb.ui.generated.resources.intake_legend_planned
import io.github.guluevruslan.bybb.ui.generated.resources.month_next
import io.github.guluevruslan.bybb.ui.generated.resources.month_previous
import io.github.guluevruslan.bybb.ui.generated.resources.save_changes_failed
import io.github.guluevruslan.bybb.ui.generated.resources.weekdays_short
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/**
 * The host of the intakes calendar month inside the calendar tab: loads the items and
 * the records of the month and draws the month, the legend, the selected day card and
 * the open-day action. It writes nothing.
 */
@Composable
internal fun IntakeCalendarHost(
    state: IntakeState,
    source: IntakeSource,
    language: String,
    today: LocalDate,
    onMessage: (String) -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val saveFailed = stringResource(Res.string.save_changes_failed)
    val month = state.calendarMonth ?: YearMonth.of(today)
    val grid = monthGrid(month)
    val monthStart = LocalDate(month.year, month.month, 1)
    val monthEnd = LocalDate(month.year, month.month, grid.days)

    var itemsLoaded by remember(source) { mutableStateOf(false) }
    var items by remember { mutableStateOf(emptyList<IntakeItem>()) }
    LaunchedEffect(source) {
        try {
            source.items.collect {
                items = it
                itemsLoaded = true
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            onMessage(saveFailed)
        }
    }
    var loadedMonth by remember(source) { mutableStateOf<YearMonth?>(null) }
    var records by remember { mutableStateOf(emptyList<IntakeRecord>()) }
    LaunchedEffect(source, month) {
        loadedMonth = null
        try {
            source.records(monthStart, monthEnd).collect {
                records = it
                loadedMonth = month
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            onMessage(saveFailed)
        }
    }
    val ready = itemsLoaded && loadedMonth == month
    val view = if (ready) {
        remember(items, records, month, today, state.calendarDay, language) {
            intakeCalendarView(
                items = items,
                records = records,
                month = month,
                today = today,
                selectedDay = state.calendarDay,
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
    val takenLegend = stringResource(Res.string.intake_item_legend_taken)
    val missedLegend = stringResource(Res.string.intake_calendar_legend_not_all)
    val plannedLegend = stringResource(Res.string.intake_legend_planned)
    val emptyText = stringResource(Res.string.intake_calendar_empty)
    val weekdayLabels = stringArrayResource(Res.array.weekdays_short)
    val sourceCells = view?.cells ?: remember(month) { loadingCalendarCells(month) }
    val leadingEmpty = view?.leadingEmpty ?: grid.leadingEmpty
    val cells = remember(leadingEmpty, sourceCells) {
        buildList<IntakeMonthCellView?> {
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
                text = view?.title ?: intakeMonthTitle(month.year, month.month, language),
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
                                    Spacer(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = MonthCellMinHeight),
                                    )
                                } else {
                                    MonthCell(
                                        cell = cell,
                                        dark = dark,
                                        onClick = { state.selectCalendarDay(cell.date) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (view != null && items.isEmpty()) {
            Text(
                text = emptyText,
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.secondaryText,
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LegendItem(
                    color = if (dark) MonthGreenDark else MonthGreenLight,
                    text = takenLegend,
                )
                LegendItem(
                    color = if (dark) MonthOrangeDark else MonthOrangeLight,
                    text = missedLegend,
                )
                LegendItem(
                    color = colors.secondaryText,
                    text = plannedLegend,
                    dot = true,
                )
            }
        }
        view?.card?.let { card ->
            OpenDayCard(
                title = card.title,
                subtitle = card.subtitle,
                canOpen = card.canOpen,
                openText = openDayText,
                onOpen = { onOpenDay(card.day) },
                corner = 20.dp,
                lines = card.lines,
            )
        }
    }
}

private fun loadingCalendarCells(month: YearMonth): List<IntakeMonthCellView> {
    val grid = monthGrid(month)
    return (1..grid.days).map { day ->
        IntakeMonthCellView(
            date = LocalDate(month.year, month.month, day),
            dayNumber = day,
            tone = IntakeMonthTone.NONE,
            label = "",
            description = "",
            future = false,
            isToday = false,
            enabled = false,
        )
    }
}
