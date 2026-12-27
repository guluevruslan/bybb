package io.github.guluevruslan.bybb.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.ChoiceChip
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.break_title
import io.github.guluevruslan.bybb.ui.generated.resources.choose_date_hint
import io.github.guluevruslan.bybb.ui.generated.resources.choose_day_hint
import io.github.guluevruslan.bybb.ui.generated.resources.every_days_hint
import io.github.guluevruslan.bybb.ui.generated.resources.every_days_less
import io.github.guluevruslan.bybb.ui.generated.resources.every_days_more
import io.github.guluevruslan.bybb.ui.generated.resources.month_dates_title
import io.github.guluevruslan.bybb.ui.generated.resources.month_late_hint
import io.github.guluevruslan.bybb.ui.generated.resources.notify_open_settings
import io.github.guluevruslan.bybb.ui.generated.resources.notify_workouts_off_note
import io.github.guluevruslan.bybb.ui.generated.resources.one_time
import io.github.guluevruslan.bybb.ui.generated.resources.picker_for_program
import io.github.guluevruslan.bybb.ui.generated.resources.remind_at_time
import io.github.guluevruslan.bybb.ui.generated.resources.remind_before_start
import io.github.guluevruslan.bybb.ui.generated.resources.remind_time_row
import io.github.guluevruslan.bybb.ui.generated.resources.reminder_note
import io.github.guluevruslan.bybb.ui.generated.resources.reminder_row
import io.github.guluevruslan.bybb.ui.generated.resources.repeat_every
import io.github.guluevruslan.bybb.ui.generated.resources.repeat_label
import io.github.guluevruslan.bybb.ui.generated.resources.repeat_month
import io.github.guluevruslan.bybb.ui.generated.resources.repeat_none
import io.github.guluevruslan.bybb.ui.generated.resources.repeat_week
import io.github.guluevruslan.bybb.ui.generated.resources.save
import io.github.guluevruslan.bybb.ui.generated.resources.schedule
import io.github.guluevruslan.bybb.ui.generated.resources.separate_times
import io.github.guluevruslan.bybb.ui.generated.resources.time_any
import io.github.guluevruslan.bybb.ui.generated.resources.time_row
import io.github.guluevruslan.bybb.ui.generated.resources.untitled
import io.github.guluevruslan.bybb.ui.generated.resources.week_days_title
import io.github.guluevruslan.bybb.ui.generated.resources.weekdays_full
import io.github.guluevruslan.bybb.ui.generated.resources.weekdays_short
import io.github.guluevruslan.bybb.ui.program.ProgramFormTitle
import io.github.guluevruslan.bybb.ui.program.everyDaysText
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

enum class ScheduleSheet { NONE, TIME, LEAD, AT }

data class ScheduleSheetState(
    val sheet: ScheduleSheet = ScheduleSheet.NONE,
    val timeDay: DayOfWeek? = null,
) {
    companion object {
        val None = ScheduleSheetState()

        fun time(day: DayOfWeek? = null): ScheduleSheetState =
            ScheduleSheetState(ScheduleSheet.TIME, day)
    }
}

@Composable
fun ScheduleScreen(
    draft: ScheduleDraft,
    sheet: ScheduleSheetState,
    backTitle: String,
    programName: String,
    onBack: () -> Unit,
    onDraft: (ScheduleDraft) -> Unit,
    onSheet: (ScheduleSheetState) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    showNotificationsNote: Boolean = false,
    onOpenNotificationSettings: () -> Unit = {},
) {
    val colors = BybbTheme.colors
    val scrollState = rememberScrollState()
    val sheetOpen = sheet.sheet != ScheduleSheet.NONE
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .then(if (sheetOpen) Modifier.clearAndSetSemantics {} else Modifier),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ScreenHeader(
                title = backTitle,
                onBack = onBack,
            )
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val pinButton = maxHeight >= 480.dp
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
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
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            TitleBlock(programName)
                            RepeatSection(draft = draft, onDraft = onDraft)
                            when (draft.mode) {
                                ScheduleMode.NONE -> Unit
                                ScheduleMode.WEEK -> WeekDaysSection(draft = draft, onDraft = onDraft)
                                ScheduleMode.EVERY -> EverySection(draft = draft, onDraft = onDraft)
                                ScheduleMode.MONTH -> MonthSection(draft = draft, onDraft = onDraft)
                            }
                            if (draft.mode != ScheduleMode.NONE) {
                                ScheduleCard(
                                    draft = draft,
                                    onDraft = onDraft,
                                    onSheet = onSheet,
                                    showNotificationsNote = showNotificationsNote,
                                    onOpenNotificationSettings = onOpenNotificationSettings,
                                )
                            }
                        }
                        if (!pinButton) {
                            SaveButton(draft = draft, onSave = onSave)
                        }
                    }
                    if (pinButton) {
                        SaveButton(draft = draft, onSave = onSave)
                    }
                }
            }
        }
        when (sheet.sheet) {
            ScheduleSheet.NONE -> Unit

            ScheduleSheet.TIME -> ScheduleWorkoutTimeSheet(
                draft = draft,
                day = sheet.timeDay,
                onDraft = onDraft,
                onClose = { onSheet(ScheduleSheetState.None) },
            )

            ScheduleSheet.LEAD -> ReminderLeadSheet(
                draft = draft,
                onDone = { updated ->
                    onDraft(updated)
                    onSheet(ScheduleSheetState.None)
                },
                onClose = { onSheet(ScheduleSheetState.None) },
            )

            ScheduleSheet.AT -> ReminderAtSheet(
                draft = draft,
                onDone = { updated ->
                    onDraft(updated)
                    onSheet(ScheduleSheetState.None)
                },
                onClose = { onSheet(ScheduleSheetState.None) },
            )
        }
    }
}

@Composable
private fun TitleBlock(programName: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val name = programName.trim().ifEmpty { stringResource(Res.string.untitled) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ProgramFormTitle(stringResource(Res.string.schedule))
        Text(
            text = stringResource(Res.string.picker_for_program, name),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = text,
        style = TextStyle(
            fontFamily = typography.bodyFont,
            fontWeight = FontWeight.W700,
            fontSize = 15.sp,
            lineHeight = 20.sp,
        ),
        color = colors.text,
    )
}

private data class RepeatOption(val mode: ScheduleMode, val label: StringResource)

@Composable
private fun RepeatSection(
    draft: ScheduleDraft,
    onDraft: (ScheduleDraft) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(Res.string.repeat_label))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RepeatRow(
                left = RepeatOption(ScheduleMode.NONE, Res.string.repeat_none),
                right = RepeatOption(ScheduleMode.WEEK, Res.string.repeat_week),
                selected = draft.mode,
                onMode = { onDraft(draft.withMode(it)) },
            )
            RepeatRow(
                left = RepeatOption(ScheduleMode.EVERY, Res.string.repeat_every),
                right = RepeatOption(ScheduleMode.MONTH, Res.string.repeat_month),
                selected = draft.mode,
                onMode = { onDraft(draft.withMode(it)) },
            )
        }
    }
}

@Composable
private fun RepeatRow(
    left: RepeatOption,
    right: RepeatOption,
    selected: ScheduleMode,
    onMode: (ScheduleMode) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf(left, right).forEach { option ->
            ChoiceChip(
                text = stringResource(option.label),
                selected = selected == option.mode,
                onClick = { onMode(option.mode) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                fontSize = 15.sp,
                lineHeight = 20.sp,
                horizontalPadding = 8.dp,
            )
        }
    }
}

@Composable
private fun WeekDaysSection(
    draft: ScheduleDraft,
    onDraft: (ScheduleDraft) -> Unit,
) {
    val shortNames = stringArrayResource(Res.array.weekdays_short)
    val fullNames = stringArrayResource(Res.array.weekdays_full)
    val fontScale = LocalDensity.current.fontScale
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(Res.string.week_days_title))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val twoRows = (maxWidth - 36.dp) / 7 < 30.dp * fontScale
            if (twoRows) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WeekDayRow(weekDays.take(4), shortNames, fullNames, draft, onDraft)
                    WeekDayRow(weekDays.drop(4), shortNames, fullNames, draft, onDraft)
                }
            } else {
                WeekDayRow(weekDays, shortNames, fullNames, draft, onDraft)
            }
        }
    }
}

@Composable
private fun WeekDayRow(
    days: List<DayOfWeek>,
    shortNames: List<String>,
    fullNames: List<String>,
    draft: ScheduleDraft,
    onDraft: (ScheduleDraft) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        days.forEach { day ->
            val index = dayIndex(day)
            ChoiceChip(
                text = shortNames[index],
                selected = day in draft.days,
                onClick = { onDraft(draft.toggleDay(day)) },
                modifier = Modifier.weight(1f),
                horizontalPadding = 0.dp,
                description = fullNames[index],
            )
        }
    }
}

@Composable
private fun EverySection(
    draft: ScheduleDraft,
    onDraft: (ScheduleDraft) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val density = LocalDensity.current
    val labelStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W600,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
    )
    val labelText = everyDaysText(draft.everyDays)
    val textMeasurer = rememberTextMeasurer()
    val labelWidth = remember(labelText, labelStyle, density, textMeasurer) {
        with(density) {
            textMeasurer.measure(
                text = AnnotatedString(labelText),
                style = labelStyle,
                maxLines = 1,
                softWrap = false,
            ).size.width.toDp()
        }
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val controlsWidth = (48 + 4 + 50 + 4 + 48).dp
        val stacked = labelWidth + 12.dp + controlsWidth > maxWidth
        val label: @Composable () -> Unit = {
            Text(
                text = labelText,
                style = labelStyle,
                color = colors.text,
            )
        }
        val controls: @Composable () -> Unit = {
            EveryControls(draft = draft, onDraft = onDraft)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(Res.string.break_title))
            if (stacked) {
                label()
                controls()
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        label()
                    }
                    controls()
                }
            }
            Text(
                text = stringResource(Res.string.every_days_hint),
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
private fun EveryControls(
    draft: ScheduleDraft,
    onDraft: (ScheduleDraft) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        StepButton(
            icon = BybbIconKind.MINUS,
            description = stringResource(Res.string.every_days_less),
            onClick = { onDraft(draft.everyBy(-1)) },
        )
        Text(
            text = draft.everyDays.toString(),
            modifier = Modifier
                .widthIn(min = 50.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            style = TextStyle(
                fontFamily = typography.headingFont,
                fontWeight = FontWeight.W800,
                fontSize = 40.sp,
                lineHeight = 40.sp,
                fontFeatureSettings = "tnum",
            ),
            color = colors.text,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        StepButton(
            icon = BybbIconKind.PLUS,
            description = stringResource(Res.string.every_days_more),
            onClick = { onDraft(draft.everyBy(1)) },
        )
    }
}

@Composable
private fun StepButton(
    icon: BybbIconKind,
    description: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = Modifier
            .width(48.dp)
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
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
private fun MonthSection(
    draft: ScheduleDraft,
    onDraft: (ScheduleDraft) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(Res.string.month_dates_title))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in 0 until 5) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (column in 0 until 7) {
                        val date = row * 7 + column + 1
                        if (date <= 31) {
                            ChoiceChip(
                                text = date.toString(),
                                selected = date in draft.dates,
                                onClick = { onDraft(draft.toggleDate(date)) },
                                modifier = Modifier.weight(1f),
                                minHeight = 40.dp,
                                corner = 12.dp,
                                horizontalPadding = 0.dp,
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        if (draft.dates.any { it > 28 }) {
            Text(
                text = stringResource(Res.string.month_late_hint),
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

private data class CardRowData(
    val label: String,
    val value: String,
    val sheet: ScheduleSheetState,
)

@Composable
private fun ScheduleCard(
    draft: ScheduleDraft,
    onDraft: (ScheduleDraft) -> Unit,
    onSheet: (ScheduleSheetState) -> Unit,
    showNotificationsNote: Boolean,
    onOpenNotificationSettings: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val dayNames = stringArrayResource(Res.array.weekdays_full)
    val timeRows = buildList {
        if (draft.separateTimes) {
            for (day in weekDays) {
                if (day in draft.days) {
                    add(
                        CardRowData(
                            label = dayNames[dayIndex(day)],
                            value = clockText(draft.minutesOn(day)),
                            sheet = ScheduleSheetState.time(day),
                        ),
                    )
                }
            }
        } else {
            add(
                CardRowData(
                    label = stringResource(Res.string.time_row),
                    value = if (draft.timed) {
                        clockText(draft.minutes)
                    } else {
                        stringResource(Res.string.time_any)
                    },
                    sheet = ScheduleSheetState.time(),
                ),
            )
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.field)
                .padding(horizontal = 16.dp),
        ) {
            timeRows.forEachIndexed { index, row ->
                if (index > 0) CardLine()
                CardRow(row = row, onClick = { onSheet(row.sheet) })
            }
            CardLine()
            ReminderSwitchRow(
                label = stringResource(Res.string.reminder_row),
                on = draft.reminder != ReminderChoice.OFF,
                onToggle = { on ->
                    when {
                        !on -> onDraft(draft.withReminder(ReminderChoice.OFF))
                        draft.timed -> onDraft(draft.withReminder(ReminderChoice.LEAD))
                        else -> onSheet(ScheduleSheetState(ScheduleSheet.AT))
                    }
                },
            )
            when {
                draft.reminder == ReminderChoice.OFF -> Unit
                draft.timed -> {
                    CardLine()
                    ReminderRadioRow(
                        label = stringResource(Res.string.remind_before_start),
                        value = if (draft.reminder == ReminderChoice.LEAD) {
                            leadReminderText(draft.ownLead)
                        } else {
                            ""
                        },
                        selected = draft.reminder == ReminderChoice.LEAD,
                        onClick = { onSheet(ScheduleSheetState(ScheduleSheet.LEAD)) },
                    )
                    CardLine()
                    ReminderRadioRow(
                        label = stringResource(Res.string.remind_at_time),
                        value = if (draft.reminder == ReminderChoice.AT) {
                            clockText(draft.ownTime)
                        } else {
                            ""
                        },
                        selected = draft.reminder == ReminderChoice.AT,
                        onClick = { onSheet(ScheduleSheetState(ScheduleSheet.AT)) },
                    )
                }
                else -> {
                    CardLine()
                    CardRow(
                        row = CardRowData(
                            label = stringResource(Res.string.remind_time_row),
                            value = clockText(draft.ownTime),
                            sheet = ScheduleSheetState(ScheduleSheet.AT),
                        ),
                        onClick = { onSheet(ScheduleSheetState(ScheduleSheet.AT)) },
                    )
                }
            }
        }
        if (draft.reminder != ReminderChoice.OFF) {
            Text(
                text = stringResource(Res.string.reminder_note),
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.secondaryText,
            )
            if (showNotificationsNote) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.notify_workouts_off_note),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                        ),
                        color = colors.secondaryText,
                    )
                    TextAction(
                        text = stringResource(Res.string.notify_open_settings),
                        icon = BybbIconKind.GEAR,
                        onClick = onOpenNotificationSettings,
                    )
                }
            }
        }
        if (draft.showsPerDay) {
            val text = if (draft.separateTimes) {
                stringResource(Res.string.one_time)
            } else {
                stringResource(Res.string.separate_times)
            }
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clickable(role = Role.Button, onClick = { onDraft(draft.withPerDay(!draft.perDay)) })
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = text,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W600,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                    ),
                    color = colors.primaryText,
                )
            }
        }
    }
}

@Composable
private fun CardLine() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(BybbTheme.colors.line),
    )
}

@Composable
private fun ReminderSwitchRow(
    label: String,
    on: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .toggleable(value = on, role = Role.Switch, onValueChange = onToggle)
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.text,
        )
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (on) colors.primaryFill else colors.line)
                .padding(4.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White),
            )
        }
    }
}

@Composable
private fun ReminderRadioRow(
    label: String,
    value: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .border(
                    width = if (selected) 7.dp else 2.dp,
                    color = if (selected) colors.primaryFill else colors.line,
                    shape = CircleShape,
                ),
        )
        AdaptiveLabelValue(
            label = label,
            value = value,
            labelStyle = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            valueStyle = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            labelColor = colors.text,
            valueColor = colors.secondaryText,
            gap = 12.dp,
            modifier = Modifier.weight(1f),
        )
        BybbIcon(
            icon = BybbIconKind.NEXT,
            contentDescription = null,
            size = 20.dp,
            color = colors.text,
        )
    }
}

@Composable
private fun CardRow(
    row: CardRowData,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AdaptiveLabelValue(
            label = row.label,
            value = row.value,
            labelStyle = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            valueStyle = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            labelColor = colors.text,
            valueColor = colors.secondaryText,
            modifier = Modifier.weight(1f),
        )
        BybbIcon(
            icon = BybbIconKind.NEXT,
            contentDescription = null,
            size = 20.dp,
            color = colors.text,
        )
    }
}

@Composable
private fun SaveButton(
    draft: ScheduleDraft,
    onSave: () -> Unit,
) {
    val problem = draft.problem
    PrimaryButton(
        text = stringResource(Res.string.save),
        onClick = { if (problem == null) onSave() },
        enabled = problem == null,
        hint = when (problem) {
            ScheduleProblem.NO_DAYS -> stringResource(Res.string.choose_day_hint)
            ScheduleProblem.NO_DATES -> stringResource(Res.string.choose_date_hint)
            null -> null
        },
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
    )
}
