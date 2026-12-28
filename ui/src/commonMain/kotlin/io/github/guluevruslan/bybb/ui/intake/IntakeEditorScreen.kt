package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.ui.common.hiddenWhen
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.DateSheet
import io.github.guluevruslan.bybb.ui.components.NumberStepper
import io.github.guluevruslan.bybb.ui.components.PillChip
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.components.TimeSheet
import io.github.guluevruslan.bybb.ui.components.TimeSheetKind
import io.github.guluevruslan.bybb.ui.components.UnsavedChangesSheet
import io.github.guluevruslan.bybb.ui.components.smallStepperControlsWidth
import io.github.guluevruslan.bybb.ui.food.HeadingField
import io.github.guluevruslan.bybb.ui.food.SectionHeading
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_step_less
import io.github.guluevruslan.bybb.ui.generated.resources.body_step_more
import io.github.guluevruslan.bybb.ui.generated.resources.enter_name
import io.github.guluevruslan.bybb.ui.generated.resources.intake_add_time
import io.github.guluevruslan.bybb.ui.generated.resources.intake_check_dose
import io.github.guluevruslan.bybb.ui.generated.resources.intake_dosage
import io.github.guluevruslan.bybb.ui.generated.resources.intake_dose_at
import io.github.guluevruslan.bybb.ui.generated.resources.intake_food
import io.github.guluevruslan.bybb.ui.generated.resources.intake_how_long
import io.github.guluevruslan.bybb.ui.generated.resources.intake_meal_after
import io.github.guluevruslan.bybb.ui.generated.resources.intake_meal_any
import io.github.guluevruslan.bybb.ui.generated.resources.intake_meal_before
import io.github.guluevruslan.bybb.ui.generated.resources.intake_meal_row_description
import io.github.guluevruslan.bybb.ui.generated.resources.intake_meal_title
import io.github.guluevruslan.bybb.ui.generated.resources.intake_meal_with
import io.github.guluevruslan.bybb.ui.generated.resources.intake_remove_time
import io.github.guluevruslan.bybb.ui.generated.resources.intake_time_exists
import io.github.guluevruslan.bybb.ui.generated.resources.intake_time_title
import io.github.guluevruslan.bybb.ui.generated.resources.intake_times_a_day
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_capsules
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_drops
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_g
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_iu
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_locked
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_mg
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_ml
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_tablets
import io.github.guluevruslan.bybb.ui.generated.resources.name
import io.github.guluevruslan.bybb.ui.generated.resources.notify_intakes_off_note
import io.github.guluevruslan.bybb.ui.generated.resources.notify_open_settings
import io.github.guluevruslan.bybb.ui.generated.resources.notify_reminders
import io.github.guluevruslan.bybb.ui.generated.resources.repeat_label
import io.github.guluevruslan.bybb.ui.generated.resources.save
import io.github.guluevruslan.bybb.ui.generated.resources.settings_notifications_off
import io.github.guluevruslan.bybb.ui.generated.resources.settings_notifications_on
import io.github.guluevruslan.bybb.ui.generated.resources.workout_start
import io.github.guluevruslan.bybb.ui.settings.SettingsChoiceSheet
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private val UNIT_ORDER = listOf(
    DoseUnit.CAPSULE,
    DoseUnit.TABLET,
    DoseUnit.MG,
    DoseUnit.G,
    DoseUnit.ML,
    DoseUnit.DROP,
    DoseUnit.IU,
)

@Composable
private fun unitChipLabel(unit: DoseUnit): String = when (unit) {
    DoseUnit.CAPSULE -> stringResource(Res.string.intake_unit_capsules)
    DoseUnit.TABLET -> stringResource(Res.string.intake_unit_tablets)
    DoseUnit.MG -> stringResource(Res.string.intake_unit_mg)
    DoseUnit.G -> stringResource(Res.string.intake_unit_g)
    DoseUnit.ML -> stringResource(Res.string.intake_unit_ml)
    DoseUnit.DROP -> stringResource(Res.string.intake_unit_drops)
    DoseUnit.IU -> stringResource(Res.string.intake_unit_iu)
}

@Composable
private fun mealValueLabel(meal: MealRelation): String = when (meal) {
    MealRelation.ANY -> stringResource(Res.string.intake_meal_any)
    MealRelation.BEFORE -> stringResource(Res.string.intake_meal_before)
    MealRelation.WITH -> stringResource(Res.string.intake_meal_with)
    MealRelation.AFTER -> stringResource(Res.string.intake_meal_after)
}

private val MEAL_ORDER = listOf(
    MealRelation.ANY,
    MealRelation.BEFORE,
    MealRelation.WITH,
    MealRelation.AFTER,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun IntakeEditorScreen(
    draft: IntakeDraft,
    backLabel: String,
    today: LocalDate,
    language: String,
    saving: Boolean,
    timeOpenId: Int?,
    timeError: Boolean,
    mealOpenId: Int?,
    askOpen: Boolean,
    repeatSheet: RepeatSheetDraft?,
    courseSheet: CourseSheetDraft?,
    onBack: () -> Unit,
    onName: (String) -> Unit,
    onUnit: (DoseUnit) -> Unit,
    onAmount: (Int, String) -> Unit,
    onAddTime: () -> Unit,
    onOpenTime: (Int) -> Unit,
    onRemoveTime: (Int) -> Unit,
    onCloseTime: () -> Unit,
    onSetTime: (Int, Int) -> Unit,
    onOpenMeal: (Int) -> Unit,
    onCloseMeal: () -> Unit,
    onMeal: (MealRelation) -> Unit,
    onOpenRepeat: () -> Unit,
    onCloseRepeat: () -> Unit,
    onRepeatKind: (RepeatKind) -> Unit,
    onRepeatWeekday: (DayOfWeek) -> Unit,
    onRepeatEveryDays: (String) -> Unit,
    onRepeatEveryDaysStep: (Int) -> Unit,
    onRepeatBreakOn: (String) -> Unit,
    onRepeatBreakOnStep: (Int) -> Unit,
    onRepeatBreakOff: (String) -> Unit,
    onRepeatBreakOffStep: (Int) -> Unit,
    onRepeatBreakUnit: (PeriodUnit) -> Unit,
    onFinishRepeat: () -> Unit,
    onOpenCourse: () -> Unit,
    onCloseCourse: () -> Unit,
    onCourseKind: (CourseKind) -> Unit,
    onOpenCourseCalendar: (CourseCalendar) -> Unit,
    onCloseCourseCalendar: () -> Unit,
    onCourseUntil: (LocalDate) -> Unit,
    onCourseLength: (String) -> Unit,
    onCourseLengthStep: (Int) -> Unit,
    onCourseUnit: (PeriodUnit) -> Unit,
    onFinishCourse: () -> Unit,
    onReminders: () -> Unit,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onStay: () -> Unit,
    modifier: Modifier = Modifier,
    notifications: NotificationSettings = NotificationSettings(intakes = true),
    notificationsEnabled: Boolean = true,
    onOpenNotificationSettings: () -> Unit = {},
    startCalendarOpen: Boolean = false,
    onOpenStartCalendar: () -> Unit = {},
    onCloseStartCalendar: () -> Unit = {},
    onStart: (LocalDate) -> Unit = {},
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val scroll = rememberScrollState()
    val locked = draft.itemId != null
    val covered = timeOpenId != null || mealOpenId != null || askOpen ||
        repeatSheet != null || courseSheet != null || startCalendarOpen
    val sortedTimes = draft.times.sortedBy { it.time }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .hiddenWhen(covered),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                ) {
                    ScreenHeader(
                        title = backLabel,
                        onBack = onBack,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .verticalScroll(scroll)
                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    HeadingField(
                        value = draft.name,
                        onValueChange = onName,
                        placeholder = stringResource(Res.string.name),
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SectionHeading(stringResource(Res.string.intake_dosage))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (unit in UNIT_ORDER) {
                                EditorChip(
                                    text = unitChipLabel(unit),
                                    selected = draft.unit == unit,
                                    enabled = !locked,
                                    onClick = { onUnit(unit) },
                                )
                            }
                        }
                        if (locked) {
                            Text(
                                text = stringResource(Res.string.intake_unit_locked),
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
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SectionHeading(stringResource(Res.string.intake_times_a_day))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.field)
                                .padding(horizontal = 16.dp),
                        ) {
                            for ((index, entry) in sortedTimes.withIndex()) {
                                if (index > 0) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(colors.line),
                                    )
                                }
                                TimeRow(
                                    entry = entry,
                                    unit = draft.unit,
                                    language = language,
                                    onAmount = { text -> onAmount(entry.id, text) },
                                    onOpenTime = { onOpenTime(entry.id) },
                                    onOpenMeal = { onOpenMeal(entry.id) },
                                )
                            }
                        }
                        if (draft.times.size < INTAKE_MAX_TIMES) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clickable(role = Role.Button, onClick = onAddTime),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                BybbIcon(
                                    icon = BybbIconKind.PLUS,
                                    contentDescription = null,
                                    size = 24.dp,
                                    color = colors.primaryText,
                                )
                                Text(
                                    text = stringResource(Res.string.intake_add_time),
                                    style = TextStyle(
                                        fontFamily = typography.bodyFont,
                                        fontWeight = FontWeight.W700,
                                        fontSize = 16.sp,
                                        lineHeight = 21.6.sp,
                                    ),
                                    color = colors.primaryText,
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        ValueRow(
                            title = stringResource(Res.string.repeat_label),
                            value = repeatText(draft.repeat, language),
                            subtitle = null,
                            onClick = onOpenRepeat,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(colors.line),
                        )
                        ValueRow(
                            title = stringResource(Res.string.workout_start),
                            value = startDateText(draft.start, today, language),
                            subtitle = null,
                            onClick = onOpenStartCalendar,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(colors.line),
                        )
                        ValueRow(
                            title = stringResource(Res.string.intake_how_long),
                            value = courseText(draft.end, today, language),
                            subtitle = courseDatesText(draft.start, draft.end, today, language),
                            onClick = onOpenCourse,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(colors.line),
                        )
                        ValueRow(
                            title = stringResource(Res.string.notify_reminders),
                            value = stringResource(
                                if (draft.reminder.on) {
                                    Res.string.settings_notifications_on
                                } else {
                                    Res.string.settings_notifications_off
                                },
                            ),
                            subtitle = null,
                            onClick = onReminders,
                        )
                        if (
                            draft.reminder.on &&
                            (!notifications.takeOnEffective || !notificationsEnabled)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = stringResource(Res.string.notify_intakes_off_note),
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
                }
            }
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    PrimaryButton(
                        text = stringResource(Res.string.save),
                        onClick = onSave,
                        enabled = draft.canSave && !saving,
                        hint = if (draft.nameBlank) stringResource(Res.string.enter_name) else null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        val openTime = timeOpenId?.let { id -> draft.times.firstOrNull { it.id == id } }
        if (openTime != null) {
            key(openTime.id) {
                TimeSheet(
                    title = stringResource(Res.string.intake_time_title),
                    first = openTime.time.hour,
                    second = openTime.time.minute,
                    kind = TimeSheetKind.CLOCK,
                    onCancel = onCloseTime,
                    onDone = onSetTime,
                    onClear = if (draft.times.size >= 2) {
                        { onRemoveTime(openTime.id) }
                    } else {
                        null
                    },
                    clearText = stringResource(Res.string.intake_remove_time),
                    errorText = if (timeError) stringResource(Res.string.intake_time_exists) else null,
                )
            }
        }
        if (askOpen) {
            val blocked = when {
                draft.nameBlank -> stringResource(Res.string.enter_name)
                draft.doseInvalid -> stringResource(Res.string.intake_check_dose)
                else -> null
            }
            UnsavedChangesSheet(
                subtitle = draft.name,
                onSave = onSave,
                onDiscard = onDiscard,
                onStay = onStay,
                blocked = blocked,
            )
        }
        if (repeatSheet != null) {
            IntakeRepeatSheet(
                draft = repeatSheet,
                start = draft.start,
                language = language,
                onClose = onCloseRepeat,
                onKind = onRepeatKind,
                onWeekday = onRepeatWeekday,
                onEveryDays = onRepeatEveryDays,
                onEveryDaysStep = onRepeatEveryDaysStep,
                onBreakOn = onRepeatBreakOn,
                onBreakOnStep = onRepeatBreakOnStep,
                onBreakOff = onRepeatBreakOff,
                onBreakOffStep = onRepeatBreakOffStep,
                onBreakUnit = onRepeatBreakUnit,
                onDone = onFinishRepeat,
            )
        }
        if (courseSheet != null) {
            IntakeCourseSheet(
                draft = courseSheet,
                today = today,
                language = language,
                onClose = onCloseCourse,
                onKind = onCourseKind,
                onOpenCalendar = onOpenCourseCalendar,
                onCloseCalendar = onCloseCourseCalendar,
                onUntil = onCourseUntil,
                onLength = onCourseLength,
                onLengthStep = onCourseLengthStep,
                onUnit = onCourseUnit,
                onDone = onFinishCourse,
            )
        }
        if (startCalendarOpen) {
            val range = courseStartRange(today)
            DateSheet(
                today = today,
                selected = draft.start,
                marked = emptySet(),
                onSelect = onStart,
                onClose = onCloseStartCalendar,
                firstDay = range.start,
                lastDay = range.endInclusive,
            )
        }
        val openMeal = mealOpenId?.let { id -> draft.times.firstOrNull { it.id == id } }
        if (openMeal != null) {
            key(openMeal.id) {
                SettingsChoiceSheet(
                    title = stringResource(
                        Res.string.intake_meal_title,
                        formatIntakeTime(openMeal.time),
                    ),
                    options = MEAL_ORDER.map { meal -> mealValueLabel(meal) },
                    selectedIndex = MEAL_ORDER.indexOf(openMeal.meal),
                    onSelect = { index -> onMeal(MEAL_ORDER[index]) },
                    onClose = onCloseMeal,
                )
            }
        }
    }
}

@Composable
private fun TimeRow(
    entry: DraftTime,
    unit: DoseUnit,
    language: String,
    onAmount: (String) -> Unit,
    onOpenTime: () -> Unit,
    onOpenMeal: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val density = LocalDensity.current
    val fontScale = density.fontScale
    val timeText = formatIntakeTime(entry.time)
    val doseLabel = stringResource(Res.string.intake_dose_at, timeText)
    val lessLabel = stringResource(Res.string.body_step_less, doseLabel)
    val moreLabel = stringResource(Res.string.body_step_more, doseLabel)
    val suffix = doseUnitSuffix(unit)
    val timeStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W700,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    )
    val textMeasurer = rememberTextMeasurer()
    val timeWidth = remember(timeText, timeStyle, density, textMeasurer) {
        with(density) {
            textMeasurer.measure(
                text = AnnotatedString(timeText),
                style = timeStyle,
                maxLines = 1,
                softWrap = false,
            ).size.width.toDp()
        }
    }
    Column(modifier = Modifier.fillMaxWidth()) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val stepperWidth = smallStepperControlsWidth(suffix, fontScale)
        val stacked = maxWidth < timeWidth + stepperWidth + 12.dp
        val timeButton: @Composable (Modifier) -> Unit = { modifier ->
            Box(
                modifier = modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onOpenTime),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = timeText,
                    style = timeStyle,
                    color = colors.text,
                )
            }
        }
        if (stacked) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                timeButton(Modifier.fillMaxWidth())
                NumberStepper(
                    value = entry.amount,
                    onValueChange = onAmount,
                    lessDescription = lessLabel,
                    moreDescription = moreLabel,
                    inputDescription = doseLabel,
                    onLess = { onAmount(stepIntakeAmount(entry.amount, unit, -1, language)) },
                    onMore = { onAmount(stepIntakeAmount(entry.amount, unit, 1, language)) },
                    suffix = suffix,
                    modifier = Modifier.fillMaxWidth(),
                    matchWidth = false,
                    stretch = true,
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                timeButton(Modifier.weight(1f))
                NumberStepper(
                    value = entry.amount,
                    onValueChange = onAmount,
                    lessDescription = lessLabel,
                    moreDescription = moreLabel,
                    inputDescription = doseLabel,
                    onLess = { onAmount(stepIntakeAmount(entry.amount, unit, -1, language)) },
                    onMore = { onAmount(stepIntakeAmount(entry.amount, unit, 1, language)) },
                    suffix = suffix,
                    modifier = Modifier,
                    matchWidth = false,
                )
            }
        }
    }
    MealRow(
        meal = entry.meal,
        timeText = timeText,
        language = language,
        onClick = onOpenMeal,
    )
    }
}

@Composable
private fun MealRow(
    meal: MealRelation,
    timeText: String,
    language: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val label = stringResource(Res.string.intake_food)
    val description = stringResource(
        Res.string.intake_meal_row_description,
        timeText,
        mealRelationSpoken(meal, language),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(vertical = 4.dp),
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
        Text(
            text = mealValueLabel(meal),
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

@Composable
private fun EditorChip(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    if (enabled) {
        PillChip(
            text = text,
            selected = selected,
            onClick = onClick,
        )
    } else {
        DisabledChip(text = text, selected = selected)
    }
}

@Composable
private fun DisabledChip(
    text: String,
    selected: Boolean,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .alpha(0.55f)
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) colors.text else colors.field)
            .semantics(mergeDescendants = true) {
                this.selected = selected
                disabled()
            }
            .padding(horizontal = 16.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = if (selected) colors.background else colors.text,
        )
    }
}

@Composable
private fun ValueRow(
    title: String,
    value: String,
    subtitle: String?,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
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
        Text(
            text = value,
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
