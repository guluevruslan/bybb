package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.DateSheet
import io.github.guluevruslan.bybb.ui.components.NumberStepper
import io.github.guluevruslan.bybb.ui.components.PillChip
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.SheetOptionCard
import io.github.guluevruslan.bybb.ui.components.SheetTitle
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_step_less
import io.github.guluevruslan.bybb.ui.generated.resources.body_step_more
import io.github.guluevruslan.bybb.ui.generated.resources.break_title
import io.github.guluevruslan.bybb.ui.generated.resources.every_day
import io.github.guluevruslan.bybb.ui.generated.resources.food_done
import io.github.guluevruslan.bybb.ui.generated.resources.intake_break_on
import io.github.guluevruslan.bybb.ui.generated.resources.intake_break_unit_days
import io.github.guluevruslan.bybb.ui.generated.resources.intake_break_unit_months
import io.github.guluevruslan.bybb.ui.generated.resources.intake_break_unit_weeks
import io.github.guluevruslan.bybb.ui.generated.resources.intake_course_length
import io.github.guluevruslan.bybb.ui.generated.resources.intake_course_no_end
import io.github.guluevruslan.bybb.ui.generated.resources.intake_course_until
import io.github.guluevruslan.bybb.ui.generated.resources.intake_how_long
import io.github.guluevruslan.bybb.ui.generated.resources.intake_length_unit_days
import io.github.guluevruslan.bybb.ui.generated.resources.intake_length_unit_months
import io.github.guluevruslan.bybb.ui.generated.resources.intake_length_unit_weeks
import io.github.guluevruslan.bybb.ui.generated.resources.intake_repeat_breaks
import io.github.guluevruslan.bybb.ui.generated.resources.intake_repeat_week
import io.github.guluevruslan.bybb.ui.generated.resources.repeat_every
import io.github.guluevruslan.bybb.ui.generated.resources.repeat_label
import io.github.guluevruslan.bybb.ui.generated.resources.weekdays_short
import io.github.guluevruslan.bybb.ui.generated.resources.workout_start
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

@Composable
private fun repeatKindTitle(kind: RepeatKind): String = when (kind) {
    RepeatKind.EVERY_DAY -> stringResource(Res.string.every_day)
    RepeatKind.WEEKDAYS -> stringResource(Res.string.intake_repeat_week)
    RepeatKind.EVERY_DAYS -> stringResource(Res.string.repeat_every)
    RepeatKind.BREAKS -> stringResource(Res.string.intake_repeat_breaks)
}

@Composable
private fun breakUnitLabel(unit: PeriodUnit): String = when (unit) {
    PeriodUnit.DAY -> stringResource(Res.string.intake_break_unit_days)
    PeriodUnit.WEEK -> stringResource(Res.string.intake_break_unit_weeks)
    PeriodUnit.MONTH -> stringResource(Res.string.intake_break_unit_months)
}

@Composable
private fun lengthUnitLabel(unit: PeriodUnit): String = when (unit) {
    PeriodUnit.DAY -> stringResource(Res.string.intake_length_unit_days)
    PeriodUnit.WEEK -> stringResource(Res.string.intake_length_unit_weeks)
    PeriodUnit.MONTH -> stringResource(Res.string.intake_length_unit_months)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun IntakeRepeatSheet(
    draft: RepeatSheetDraft,
    start: LocalDate,
    language: String,
    onClose: () -> Unit,
    onKind: (RepeatKind) -> Unit,
    onWeekday: (DayOfWeek) -> Unit,
    onEveryDays: (String) -> Unit,
    onEveryDaysStep: (Int) -> Unit,
    onBreakOn: (String) -> Unit,
    onBreakOnStep: (Int) -> Unit,
    onBreakOff: (String) -> Unit,
    onBreakOffStep: (Int) -> Unit,
    onBreakUnit: (PeriodUnit) -> Unit,
    onDone: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val weekdays = stringArrayResource(Res.array.weekdays_short)
    val everyDaysLabel = stringResource(Res.string.repeat_every)
    val breakOnLabel = stringResource(Res.string.intake_break_on)
    val breakOffLabel = stringResource(Res.string.break_title)
    BottomSheet(
        onClose = onClose,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 12.dp,
    ) {
        SheetTitle(stringResource(Res.string.repeat_label))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (kind in RepeatKind.entries) {
                SheetOptionCard(
                    title = repeatKindTitle(kind),
                    selected = draft.kind == kind,
                    onClick = { onKind(kind) },
                ) {
                    when (kind) {
                        RepeatKind.EVERY_DAY -> Unit
                        RepeatKind.WEEKDAYS -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    for (day in DayOfWeek.entries) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            WeekdayCell(
                                                label = weekdays[day.isoDayNumber - 1],
                                                selected = day in draft.weekdays,
                                                onClick = { onWeekday(day) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        RepeatKind.EVERY_DAYS -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                NumberStepper(
                                    value = draft.everyDays,
                                    onValueChange = onEveryDays,
                                    lessDescription = stringResource(
                                        Res.string.body_step_less,
                                        everyDaysLabel,
                                    ),
                                    moreDescription = stringResource(
                                        Res.string.body_step_more,
                                        everyDaysLabel,
                                    ),
                                    inputDescription = everyDaysLabel,
                                    onLess = { onEveryDaysStep(-1) },
                                    onMore = { onEveryDaysStep(1) },
                                    big = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                val preview = repeatSheetPreviewText(draft, start, language)
                                if (preview != null) {
                                    Text(
                                        text = preview,
                                        modifier = Modifier.fillMaxWidth(),
                                        style = TextStyle(
                                            fontFamily = typography.bodyFont,
                                            fontWeight = FontWeight.W400,
                                            fontSize = 14.sp,
                                            lineHeight = 19.sp,
                                        ),
                                        color = colors.secondaryText,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                        RepeatKind.BREAKS -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                NumberStepper(
                                    value = draft.breakOn,
                                    onValueChange = onBreakOn,
                                    label = breakOnLabel,
                                    lessDescription = stringResource(
                                        Res.string.body_step_less,
                                        breakOnLabel,
                                    ),
                                    moreDescription = stringResource(
                                        Res.string.body_step_more,
                                        breakOnLabel,
                                    ),
                                    inputDescription = breakOnLabel,
                                    onLess = { onBreakOnStep(-1) },
                                    onMore = { onBreakOnStep(1) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                NumberStepper(
                                    value = draft.breakOff,
                                    onValueChange = onBreakOff,
                                    label = breakOffLabel,
                                    lessDescription = stringResource(
                                        Res.string.body_step_less,
                                        breakOffLabel,
                                    ),
                                    moreDescription = stringResource(
                                        Res.string.body_step_more,
                                        breakOffLabel,
                                    ),
                                    inputDescription = breakOffLabel,
                                    onLess = { onBreakOffStep(-1) },
                                    onMore = { onBreakOffStep(1) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    for (unit in PeriodUnit.entries) {
                                        PillChip(
                                            text = breakUnitLabel(unit),
                                            selected = draft.breakUnit == unit,
                                            onClick = { onBreakUnit(unit) },
                                            unselectedColor = colors.background,
                                        )
                                    }
                                }
                                val on = parseSheetNumber(draft.breakOn, BREAK_RANGE)
                                val off = parseSheetNumber(draft.breakOff, BREAK_RANGE)
                                if (draft.breakUnit == PeriodUnit.DAY && on != null && off != null) {
                                    BreakStrip(on = on, off = off)
                                }
                                val preview = repeatSheetPreviewText(draft, start, language)
                                if (preview != null) {
                                    Text(
                                        text = preview,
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
                }
            }
        }
        PrimaryButton(
            text = stringResource(Res.string.food_done),
            onClick = onDone,
            enabled = repeatFromSheet(draft) != null,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun WeekdayCell(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.text else colors.background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 2.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = if (selected) colors.background else colors.text,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun BreakStrip(on: Int, off: Int) {
    val colors = BybbTheme.colors
    val days = breakStripDays(on, off)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {},
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (row in days.chunked(14)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (intake in row) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (intake) colors.primaryFill else colors.line),
                    )
                }
            }
        }
    }
}

@Composable
private fun courseKindTitle(kind: CourseKind): String = when (kind) {
    CourseKind.NO_END -> stringResource(Res.string.intake_course_no_end)
    CourseKind.LENGTH -> stringResource(Res.string.intake_course_length)
    CourseKind.UNTIL -> stringResource(Res.string.intake_course_until)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun IntakeCourseSheet(
    draft: CourseSheetDraft,
    today: LocalDate,
    language: String,
    onClose: () -> Unit,
    onKind: (CourseKind) -> Unit,
    onOpenCalendar: (CourseCalendar) -> Unit,
    onCloseCalendar: () -> Unit,
    onStart: (LocalDate) -> Unit,
    onUntil: (LocalDate) -> Unit,
    onLength: (String) -> Unit,
    onLengthStep: (Int) -> Unit,
    onUnit: (PeriodUnit) -> Unit,
    onDone: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val startLabel = stringResource(Res.string.workout_start)
    val calendar = draft.calendar
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = if (calendar != null) {
                Modifier.fillMaxSize().clearAndSetSemantics {}
            } else {
                Modifier.fillMaxSize()
            },
        ) {
            BottomSheet(
                onClose = onClose,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 22.dp,
                    bottom = 20.dp,
                ),
                spacing = 12.dp,
            ) {
                SheetTitle(stringResource(Res.string.intake_how_long))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable(
                            role = Role.Button,
                            onClick = { onOpenCalendar(CourseCalendar.START) },
                        )
                        .semantics(mergeDescendants = true) {}
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = startLabel,
                        modifier = Modifier.weight(1f),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W600,
                            fontSize = 16.sp,
                            lineHeight = 21.6.sp,
                        ),
                        color = colors.text,
                    )
                    Text(
                        text = startDateText(draft.start, today, language),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W600,
                            fontSize = 16.sp,
                            lineHeight = 21.6.sp,
                        ),
                        color = colors.text,
                    )
                    BybbIcon(
                        icon = BybbIconKind.NEXT,
                        contentDescription = null,
                        size = 20.dp,
                        color = colors.secondaryText,
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (kind in CourseKind.entries) {
                        SheetOptionCard(
                            title = courseKindTitle(kind),
                            selected = draft.kind == kind,
                            onClick = { onKind(kind) },
                        ) {
                            when (kind) {
                                CourseKind.NO_END -> Unit
                                CourseKind.LENGTH -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        val unitLabel = lengthUnitLabel(draft.unit)
                                        NumberStepper(
                                            value = draft.length,
                                            onValueChange = onLength,
                                            lessDescription = stringResource(
                                                Res.string.body_step_less,
                                                unitLabel,
                                            ),
                                            moreDescription = stringResource(
                                                Res.string.body_step_more,
                                                unitLabel,
                                            ),
                                            inputDescription = unitLabel,
                                            onLess = { onLengthStep(-1) },
                                            onMore = { onLengthStep(1) },
                                            big = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            for (unit in PeriodUnit.entries) {
                                                PillChip(
                                                    text = lengthUnitLabel(unit),
                                                    selected = draft.unit == unit,
                                                    onClick = { onUnit(unit) },
                                                    unselectedColor = colors.background,
                                                )
                                            }
                                        }
                                        val count = parseSheetNumber(
                                            draft.length,
                                            courseLengthRange(draft.unit),
                                        )
                                        if (count != null) {
                                            Text(
                                                text = courseLengthText(
                                                    start = draft.start,
                                                    count = count,
                                                    unit = draft.unit,
                                                    language = language,
                                                ),
                                                modifier = Modifier.fillMaxWidth(),
                                                style = TextStyle(
                                                    fontFamily = typography.bodyFont,
                                                    fontWeight = FontWeight.W400,
                                                    fontSize = 14.sp,
                                                    lineHeight = 19.sp,
                                                ),
                                                color = colors.secondaryText,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                                CourseKind.UNTIL -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable(
                                                role = Role.Button,
                                                onClick = {
                                                    onOpenCalendar(CourseCalendar.UNTIL)
                                                },
                                            )
                                            .semantics(mergeDescendants = true) {}
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = courseDateText(
                                                draft.until,
                                                today,
                                                language,
                                            ),
                                            modifier = Modifier.weight(1f),
                                            style = TextStyle(
                                                fontFamily = typography.bodyFont,
                                                fontWeight = FontWeight.W600,
                                                fontSize = 16.sp,
                                                lineHeight = 21.6.sp,
                                            ),
                                            color = colors.text,
                                        )
                                        BybbIcon(
                                            icon = BybbIconKind.NEXT,
                                            contentDescription = null,
                                            size = 20.dp,
                                            color = colors.secondaryText,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                PrimaryButton(
                    text = stringResource(Res.string.food_done),
                    onClick = onDone,
                    enabled = courseEndFromSheet(draft) != null,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (calendar != null) {
            val range = when (calendar) {
                CourseCalendar.START -> courseStartRange(today)
                CourseCalendar.UNTIL -> courseUntilRange(draft.start, today)
            }
            key(calendar) {
                DateSheet(
                    today = today,
                    selected = if (calendar == CourseCalendar.START) {
                        draft.start
                    } else {
                        draft.until
                    },
                    marked = emptySet(),
                    onSelect = { day ->
                        if (calendar == CourseCalendar.START) onStart(day) else onUntil(day)
                    },
                    onClose = onCloseCalendar,
                    firstDay = range.start,
                    lastDay = range.endInclusive,
                )
            }
        }
    }
}
