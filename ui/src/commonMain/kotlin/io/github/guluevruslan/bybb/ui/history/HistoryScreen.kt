package io.github.guluevruslan.bybb.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.color.fill
import io.github.guluevruslan.bybb.ui.components.BottomBar
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.EditPill
import io.github.guluevruslan.bybb.ui.components.MainTab
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.calendar_remove
import io.github.guluevruslan.bybb.ui.generated.resources.calendar_remove_description
import io.github.guluevruslan.bybb.ui.generated.resources.calendar_removed_note
import io.github.guluevruslan.bybb.ui.generated.resources.calendar_restore
import io.github.guluevruslan.bybb.ui.generated.resources.calendar_restore_description
import io.github.guluevruslan.bybb.ui.components.PillChip
import io.github.guluevruslan.bybb.ui.food.CalendarKind
import io.github.guluevruslan.bybb.ui.generated.resources.export
import io.github.guluevruslan.bybb.ui.generated.resources.food_title
import io.github.guluevruslan.bybb.ui.generated.resources.history
import io.github.guluevruslan.bybb.ui.generated.resources.history_empty
import io.github.guluevruslan.bybb.ui.generated.resources.history_month_empty
import io.github.guluevruslan.bybb.ui.generated.resources.history_planned_note
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_count
import io.github.guluevruslan.bybb.ui.generated.resources.month_next
import io.github.guluevruslan.bybb.ui.generated.resources.month_previous
import io.github.guluevruslan.bybb.ui.generated.resources.title_workouts
import io.github.guluevruslan.bybb.ui.generated.resources.weekdays_short
import io.github.guluevruslan.bybb.ui.home.formatDate
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.pow
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

private fun ProgramColor.toColor(): Color = Color(0xFF000000L or rgb.toLong())

@Composable
fun HistoryScreen(
    state: HistoryState,
    onBack: () -> Unit,
    onExport: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onWorkout: (String) -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
    onSelectDay: (LocalDate) -> Unit = {},
    onSkipProgram: (String, LocalDate) -> Unit = { _, _ -> },
    onRestoreProgram: (String, LocalDate) -> Unit = { _, _ -> },
    calendarKind: CalendarKind = CalendarKind.WORKOUTS,
    onCalendarKind: (CalendarKind) -> Unit = {},
    nutrition: (@Composable () -> Unit)? = null,
) {
    val colors = BybbTheme.colors
    val dark = colors == DarkBybbColors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val low = maxHeight < 480.dp
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
            ) {
                if (low) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(scrollState),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth(),
                        ) {
                            HistoryHeader(state, onBack, onExport)
                            HistoryTitle()
                            HistoryContent(
                                state,
                                dark,
                                onPrevious,
                                onNext,
                                onWorkout,
                                onSelectDay,
                                onSkipProgram,
                                onRestoreProgram,
                                calendarKind,
                                onCalendarKind,
                                nutrition,
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth(),
                        ) {
                            HistoryHeader(state, onBack, onExport)
                            HistoryTitle()
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .verticalScroll(scrollState),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            HistoryContent(
                                state,
                                dark,
                                onPrevious,
                                onNext,
                                onWorkout,
                                onSelectDay,
                                onSkipProgram,
                                onRestoreProgram,
                                calendarKind,
                                onCalendarKind,
                                nutrition,
                            )
                        }
                    }
                }
                BottomBar(
                    selected = MainTab.HISTORY,
                    onTab = { tab -> if (tab == MainTab.WORKOUTS) onHome() },
                )
            }
        }
    }
}

@Composable
private fun HistoryHeader(
    state: HistoryState,
    onBack: () -> Unit,
    onExport: () -> Unit,
) {
    val exportText = stringResource(Res.string.export)
    val trailing: (@Composable () -> Unit)? = if (state.showExport) {
        {
            Box(modifier = Modifier.padding(end = 8.dp)) {
                EditPill(
                    text = exportText,
                    icon = null,
                    onClick = onExport,
                )
            }
        }
    } else {
        null
    }
    ScreenHeader(
        title = stringResource(Res.string.title_workouts),
        onBack = onBack,
        trailing = trailing,
    )
}

@Composable
private fun HistoryTitle() {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = stringResource(Res.string.history),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
        style = TextStyle(
            fontFamily = typography.headingFont,
            fontWeight = FontWeight.W800,
            fontSize = 42.sp,
            lineHeight = 42.sp,
        ),
        color = colors.text,
    )
}

@Composable
private fun HistoryContent(
    state: HistoryState,
    dark: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onWorkout: (String) -> Unit,
    onSelectDay: (LocalDate) -> Unit,
    onSkipProgram: (String, LocalDate) -> Unit,
    onRestoreProgram: (String, LocalDate) -> Unit,
    calendarKind: CalendarKind,
    onCalendarKind: (CalendarKind) -> Unit,
    nutrition: (@Composable () -> Unit)?,
) {
    val colors = BybbTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PillChip(
                text = stringResource(Res.string.title_workouts),
                selected = calendarKind == CalendarKind.WORKOUTS,
                onClick = { onCalendarKind(CalendarKind.WORKOUTS) },
                modifier = Modifier.weight(1f),
            )
            PillChip(
                text = stringResource(Res.string.food_title),
                selected = calendarKind == CalendarKind.NUTRITION,
                onClick = { onCalendarKind(CalendarKind.NUTRITION) },
                modifier = Modifier.weight(1f),
            )
        }
        if (calendarKind == CalendarKind.NUTRITION) {
            nutrition?.invoke()
        } else {
            MonthRow(state, onPrevious, onNext)
            CalendarGrid(state, dark, onSelectDay)
            state.card?.let { card ->
                DayCard(
                    card = card,
                    dark = dark,
                    canChange = card.date >= state.today,
                    onWorkout = onWorkout,
                    onSkip = { programId -> onSkipProgram(programId, card.date) },
                    onRestore = { programId -> onRestoreProgram(programId, card.date) },
                )
            }
            if (state.showPlannedHint) {
                Text(
                    text = stringResource(Res.string.history_planned_note),
                    modifier = Modifier.fillMaxWidth(),
                    style = TextStyle(
                        fontFamily = BybbTheme.typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
            }
            if (state.showEmptyAll || state.showEmptyMonth) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = colors.line, thickness = 1.dp)
                    Text(
                        text = stringResource(
                            if (state.showEmptyAll) Res.string.history_empty else Res.string.history_month_empty,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        style = TextStyle(
                            fontFamily = BybbTheme.typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 16.sp,
                            lineHeight = 21.6.sp,
                        ),
                        color = colors.secondaryText,
                    )
                }
            }
            if (state.rows.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    state.rows.forEachIndexed { index, row ->
                        HistoryRowItem(row, dark, onWorkout)
                        if (index != state.rows.lastIndex) {
                            HorizontalDivider(color = colors.line, thickness = 1.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCard(
    card: HistoryDayCard,
    dark: Boolean,
    canChange: Boolean,
    onWorkout: (String) -> Unit,
    onSkip: (String) -> Unit,
    onRestore: (String) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.field, RoundedCornerShape(20.dp))
            .padding(14.dp),
    ) {
        Text(
            text = card.title,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.text,
        )
        if (card.emptyText != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = card.emptyText,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                ),
                color = colors.secondaryText,
            )
        }
        card.rows.forEachIndexed { index, row ->
            Spacer(Modifier.height(if (index == 0) 10.dp else 14.dp))
            val workoutId = row.workoutId
            when {
                workoutId != null -> CardWorkoutRow(row, dark, onWorkout)
                row.removed -> CardRemovedRow(row)
                else -> CardPlannedRow(row, dark)
            }
            if (row.removed) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(Res.string.calendar_removed_note),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.text,
                )
            }
            val programId = row.programId
            if (programId != null && (row.removed || canChange)) {
                Spacer(Modifier.height(4.dp))
                CardActionButton(
                    text = if (row.removed) {
                        stringResource(Res.string.calendar_restore)
                    } else {
                        stringResource(Res.string.calendar_remove)
                    },
                    description = if (row.removed) {
                        stringResource(Res.string.calendar_restore_description, row.name)
                    } else {
                        stringResource(Res.string.calendar_remove_description, row.name)
                    },
                    color = if (row.removed) colors.primaryText else colors.destructiveText,
                    onClick = { if (row.removed) onRestore(programId) else onSkip(programId) },
                )
            }
        }
    }
}

@Composable
private fun CardActionButton(
    text: String,
    description: String,
    color: Color,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.buttonOnCard)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = color,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CardRemovedRow(row: HistoryCardRow) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .background(colors.secondaryText, CircleShape),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.name,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = row.subtitle,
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

@Composable
private fun CardWorkoutRow(
    row: HistoryCardRow,
    dark: Boolean,
    onWorkout: (String) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button) { row.workoutId?.let(onWorkout) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .background(row.color.fill(dark).toColor(), CircleShape),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.name,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = row.subtitle,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.secondaryText,
            )
        }
        BybbIcon(
            icon = BybbIconKind.NEXT,
            contentDescription = null,
            size = 22.dp,
            color = colors.text,
        )
    }
}

@Composable
private fun CardPlannedRow(
    row: HistoryCardRow,
    dark: Boolean,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .background(row.color.fill(dark).toColor(), CircleShape),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.name,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = row.subtitle,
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

@Composable
private fun MonthRow(
    state: HistoryState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = state.title,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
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
            description = stringResource(Res.string.month_previous),
            enabled = state.canPrevious,
            onClick = onPrevious,
        )
        MonthArrow(
            icon = BybbIconKind.NEXT,
            description = stringResource(Res.string.month_next),
            enabled = state.canNext,
            onClick = onNext,
        )
    }
}

@Composable
private fun MonthArrow(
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
            size = 24.dp,
            color = colors.text,
        )
    }
}

@Composable
private fun CalendarGrid(
    state: HistoryState,
    dark: Boolean,
    onSelectDay: (LocalDate) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val weekdays = stringArrayResource(Res.array.weekdays_short)
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val cells = remember(state.leadingEmpty, state.days) {
        buildList<HistoryDay?> {
            repeat(state.leadingEmpty) { add(null) }
            addAll(state.days)
            while (size % 7 != 0) add(null)
        }
    }
    val plainStyle = remember(typography) {
        TextStyle(
            fontFamily = typography.bodyFont,
            fontWeight = FontWeight.W400,
            fontSize = 16.sp,
            lineHeight = 19.sp,
        )
    }
    val boldStyle = remember(plainStyle) {
        plainStyle.copy(fontWeight = FontWeight.Bold, lineHeight = TextUnit.Unspecified)
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cellWidthPx = constraints.maxWidth / 7f
        val defaultDiameterPx = with(density) { 38.dp.toPx() }
        val gapPx = with(density) { 6.dp.toPx() }
        val numberGapPx = with(density) { 3.dp.toPx() }
        val widestNumber = remember(boldStyle, textMeasurer) {
            (10..31)
                .map { it.toString() }
                .maxByOrNull { diagonalOf(it, boldStyle, textMeasurer) }
                ?: "10"
        }
        val widestDiagonalPx = remember(widestNumber, boldStyle, textMeasurer) {
            diagonalOf(widestNumber, boldStyle, textMeasurer)
        }
        val circlePx = minOf(cellWidthPx, maxOf(defaultDiameterPx, widestDiagonalPx + gapPx))
        val holePx = circlePx * 2f / 3f
        val circle = with(density) { circlePx.toDp() }
        val rowHeight = maxOf(44.dp, circle)
        val circleStyle = remember(widestNumber, holePx, numberGapPx, boldStyle, textMeasurer) {
            fitInsideCircle(widestNumber, holePx, boldStyle, numberGapPx, textMeasurer)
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
            Spacer(Modifier.height(2.dp))
            Column {
                cells.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        week.forEach { day ->
                            Box(modifier = Modifier.weight(1f)) {
                                if (day == null) {
                                    Spacer(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(rowHeight),
                                    )
                                } else {
                                    DayCell(
                                        day = day,
                                        dark = dark,
                                        circle = circle,
                                        rowHeight = rowHeight,
                                        plainStyle = plainStyle,
                                        numberStyle = circleStyle,
                                        onSelectDay = onSelectDay,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: HistoryDay,
    dark: Boolean,
    circle: Dp,
    rowHeight: Dp,
    plainStyle: TextStyle,
    numberStyle: TextStyle,
    onSelectDay: (LocalDate) -> Unit,
) {
    val colors = BybbTheme.colors
    val baseModifier = Modifier
        .fillMaxWidth()
        .height(rowHeight)
        .background(
            color = if (day.selected) colors.field else Color.Transparent,
            shape = RoundedCornerShape(12.dp),
        )
        .semantics(mergeDescendants = true) {
            contentDescription = day.description
            selected = day.selected
        }
        .clickable(role = Role.Button) { onSelectDay(day.date) }
    if (day.segments.isEmpty() && !day.hasRemoved) {
        Box(
            modifier = baseModifier,
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = day.day.toString(),
                modifier = Modifier.clearAndSetSemantics {},
                style = plainStyle,
                color = colors.text,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
            )
        }
        return
    }
    if (day.segments.isEmpty()) {
        Box(
            modifier = baseModifier,
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(circle)
                    .drawBehind {
                        val outer = size.minDimension / 2f
                        val hole = outer * 2f / 3f
                        val radius = (outer + hole) / 2f
                        val width = 1.5.dp.toPx()
                        val dash = 4.dp.toPx()
                        drawCircle(
                            color = colors.secondaryText,
                            radius = radius,
                            style = Stroke(
                                width = width,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
                            ),
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = day.day.toString(),
                    modifier = Modifier.clearAndSetSemantics {},
                    style = plainStyle,
                    color = colors.text,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        return
    }
    Box(
        modifier = baseModifier,
        contentAlignment = Alignment.Center,
    ) {
        RingDay(
            day = day,
            circle = circle,
            numberStyle = numberStyle,
            dark = dark,
        )
    }
}

@Composable
private fun RingDay(
    day: HistoryDay,
    circle: Dp,
    numberStyle: TextStyle,
    dark: Boolean,
) {
    val colors = BybbTheme.colors
    val background = colors.background
    val fills = day.segments.map { segment -> segment.color.fill(dark).toColor() }
    val outlines = day.segments.map { segment ->
        if (!segment.planned) {
            null
        } else {
            val fillColor = segment.color.fill(dark).toColor()
            if (contrastRatio(fillColor, background) < 1.4) {
                colors.secondaryText
            } else {
                fillColor
            }
        }
    }
    Box(
        modifier = Modifier
            .size(circle)
            .drawBehind {
                val outer = size.minDimension / 2f
                val hole = outer * 2f / 3f
                val ring = outer - hole
                val strokeRadius = (outer + hole) / 2f
                val gapPx = 1.5.dp.toPx()
                val outlinePx = 1.5.dp.toPx()
                val count = day.segments.size
                if (count == 1) {
                    val segment = day.segments[0]
                    if (!segment.planned) {
                        drawCircle(
                            color = fills[0],
                            radius = strokeRadius,
                            style = Stroke(width = ring),
                        )
                    } else {
                        drawCircle(
                            color = fills[0].copy(alpha = 0.25f),
                            radius = strokeRadius,
                            style = Stroke(width = ring),
                        )
                        val outlineColor = (outlines[0] ?: fills[0]).copy(alpha = 0.6f)
                        drawCircle(
                            color = outlineColor,
                            radius = outer - outlinePx / 2f,
                            style = Stroke(width = outlinePx),
                        )
                        drawCircle(
                            color = outlineColor,
                            radius = hole + outlinePx / 2f,
                            style = Stroke(width = outlinePx),
                        )
                    }
                    return@drawBehind
                }
                val step = 360f / count
                val gapAngle = if (count > 1 && strokeRadius > 0f) {
                    (gapPx / strokeRadius) * (180f / PI.toFloat())
                } else {
                    0f
                }
                val sweep = step - gapAngle
                day.segments.forEachIndexed { index, segment ->
                    val start = -90f + index * step + gapAngle / 2f
                    if (!segment.planned) {
                        drawArc(
                            color = fills[index],
                            startAngle = start,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(center.x - strokeRadius, center.y - strokeRadius),
                            size = Size(strokeRadius * 2f, strokeRadius * 2f),
                            style = Stroke(width = ring, cap = StrokeCap.Butt),
                        )
                    } else {
                        val outerInset = outer - outlinePx / 2f
                        val innerInset = hole + outlinePx / 2f
                        val path = Path().apply {
                            arcTo(
                                rect = Rect(
                                    left = center.x - outerInset,
                                    top = center.y - outerInset,
                                    right = center.x + outerInset,
                                    bottom = center.y + outerInset,
                                ),
                                startAngleDegrees = start,
                                sweepAngleDegrees = sweep,
                                forceMoveTo = true,
                            )
                            arcTo(
                                rect = Rect(
                                    left = center.x - innerInset,
                                    top = center.y - innerInset,
                                    right = center.x + innerInset,
                                    bottom = center.y + innerInset,
                                ),
                                startAngleDegrees = start + sweep,
                                sweepAngleDegrees = -sweep,
                                forceMoveTo = false,
                            )
                            close()
                        }
                        drawPath(path, fills[index].copy(alpha = 0.25f))
                        val outline = outlines[index] ?: fills[index]
                        drawPath(
                            path = path,
                            color = outline.copy(alpha = 0.6f),
                            style = Stroke(width = outlinePx),
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = day.day.toString(),
            modifier = Modifier.clearAndSetSemantics {},
            style = numberStyle.copy(color = colors.text),
            maxLines = 1,
            softWrap = false,
        )
    }
}

private fun contrastRatio(a: Color, b: Color): Double {
    val first = relativeLuminance(a)
    val second = relativeLuminance(b)
    return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
}

private fun relativeLuminance(color: Color): Double {
    fun channel(value: Float): Double {
        val x = value.toDouble()
        return if (x <= 0.04045) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(color.red) +
        0.7152 * channel(color.green) +
        0.0722 * channel(color.blue)
}

private fun diagonalOf(text: String, style: TextStyle, textMeasurer: TextMeasurer): Float {
    val layout = textMeasurer.measure(
        text = AnnotatedString(text),
        style = style,
        maxLines = 1,
        softWrap = false,
        constraints = Constraints(),
    )
    return hypot(layout.size.width.toFloat(), layout.size.height.toFloat())
}

private fun fitInsideCircle(
    text: String,
    diameterPx: Float,
    style: TextStyle,
    gapPx: Float,
    textMeasurer: TextMeasurer,
): TextStyle {
    val limit = (diameterPx - gapPx).coerceAtLeast(1f)
    var size = style.fontSize.value
    while (size > 8f) {
        val candidate = style.copy(fontSize = size.sp)
        if (diagonalOf(text, candidate, textMeasurer) <= limit) return candidate
        size -= 1f
    }
    return style.copy(fontSize = 8.sp)
}

@Composable
private fun HistoryRowItem(
    row: HistoryRow,
    dark: Boolean,
    onWorkout: (String) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(role = Role.Button) { onWorkout(row.id) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .background(row.color.fill(dark).toColor(), CircleShape),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.name,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = row.subtitle,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.secondaryText,
            )
        }
        BybbIcon(
            icon = BybbIconKind.NEXT,
            contentDescription = null,
            size = 22.dp,
            color = colors.text,
        )
    }
}
