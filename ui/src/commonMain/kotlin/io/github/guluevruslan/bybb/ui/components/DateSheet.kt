package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.history.monthGrid
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_day_marked
import io.github.guluevruslan.bybb.ui.generated.resources.body_marked_legend
import io.github.guluevruslan.bybb.ui.generated.resources.body_yesterday
import io.github.guluevruslan.bybb.ui.generated.resources.month_next
import io.github.guluevruslan.bybb.ui.generated.resources.month_previous
import io.github.guluevruslan.bybb.ui.generated.resources.months_nominative
import io.github.guluevruslan.bybb.ui.generated.resources.status_today
import io.github.guluevruslan.bybb.ui.generated.resources.weekdays_short
import io.github.guluevruslan.bybb.ui.home.formatDate
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/**
 * A bottom sheet with one month of a calendar. Days in [marked] have a dot,
 * [selected] is filled, and days outside [firstDay]..[lastDay] cannot be chosen.
 * By default [lastDay] is [today] and there is no lower limit. [month] and [onMonth]
 * are optional: without them the sheet keeps the month itself.
 */
@Composable
fun DateSheet(
    today: LocalDate,
    selected: LocalDate,
    marked: Set<LocalDate>,
    onSelect: (LocalDate) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    month: YearMonth? = null,
    onMonth: ((YearMonth) -> Unit)? = null,
    firstDay: LocalDate? = null,
    lastDay: LocalDate = today,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    var ownMonth by remember { mutableStateOf(YearMonth.of(selected)) }
    val shownMonth = month ?: ownMonth
    val lastMonth = YearMonth.of(lastDay)
    val firstMonth = firstDay?.let { YearMonth.of(it) }
    val canNext = shownMonth < lastMonth
    val canPrev = firstMonth == null || shownMonth > firstMonth
    val changeMonth: (YearMonth) -> Unit = { target ->
        if (onMonth != null) onMonth(target) else ownMonth = target
    }
    val weekdays = stringArrayResource(Res.array.weekdays_short)
    val monthNames = stringArrayResource(Res.array.months_nominative)
    val grid = remember(shownMonth) { monthGrid(shownMonth) }
    val cells = remember(grid, shownMonth) {
        buildList<LocalDate?> {
            repeat(grid.leadingEmpty) { add(null) }
            for (day in 1..grid.days) {
                add(LocalDate(shownMonth.year, shownMonth.month, day))
            }
        }
    }
    BottomSheet(
        onClose = onClose,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 12.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${monthNames[shownMonth.month - 1]} ${shownMonth.year}",
                modifier = Modifier.weight(1f),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 20.sp,
                    lineHeight = 27.sp,
                ),
                color = colors.text,
            )
            MonthArrow(
                icon = BybbIconKind.BACK,
                description = stringResource(Res.string.month_previous),
                enabled = canPrev,
                onClick = { if (canPrev) changeMonth(shownMonth.previous()) },
            )
            MonthArrow(
                icon = BybbIconKind.NEXT,
                description = stringResource(Res.string.month_next),
                enabled = canNext,
                onClick = { if (canNext) changeMonth(shownMonth.next()) },
            )
        }
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdays.forEach { label ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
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
            }
            cells.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { date ->
                        Box(modifier = Modifier.weight(1f)) {
                            if (date == null) {
                                Spacer(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                )
                            } else {
                                DayCell(
                                    date = date,
                                    today = today,
                                    selected = date == selected,
                                    marked = date in marked,
                                    enabled = (firstDay == null || date >= firstDay) &&
                                        date <= lastDay,
                                    onSelect = onSelect,
                                )
                            }
                        }
                    }
                    repeat(7 - week.size) {
                        Box(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        if (marked.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(colors.primaryText),
                )
                Text(
                    text = stringResource(Res.string.body_marked_legend),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
            }
        }
    }
}

@Composable
internal fun MonthArrow(
    icon: BybbIconKind,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = Modifier
            .size(48.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 22.dp,
            color = colors.text,
        )
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    today: LocalDate,
    selected: Boolean,
    marked: Boolean,
    enabled: Boolean,
    onSelect: (LocalDate) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val dayText = dayLabel(date, today)
    val description = if (marked) {
        stringResource(Res.string.body_day_marked, dayText)
    } else {
        dayText
    }
    val numberColor = when {
        selected -> colors.background
        !enabled -> colors.secondaryText.copy(alpha = 0.5f)
        else -> colors.text
    }
    val dotColor = when {
        !marked -> Color.Transparent
        selected -> colors.background
        else -> colors.primaryText
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.Button,
                onClick = { onSelect(date) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(if (selected) colors.text else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = date.day.toString(),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W600,
                        fontSize = 16.sp,
                        lineHeight = 17.6.sp,
                    ),
                    color = numberColor,
                    textAlign = TextAlign.Center,
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
            }
        }
    }
}

@Composable
private fun dayLabel(date: LocalDate, today: LocalDate): String = when (date) {
    today -> stringResource(Res.string.status_today)
    today.minus(DatePeriod(days = 1)) -> stringResource(Res.string.body_yesterday)
    else -> formatDate(date, today)
}
