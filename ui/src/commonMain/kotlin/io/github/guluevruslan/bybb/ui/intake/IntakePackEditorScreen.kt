package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.DateSheet
import io.github.guluevruslan.bybb.ui.components.NumberStepper
import io.github.guluevruslan.bybb.ui.components.PillChip
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.TimeSheet
import io.github.guluevruslan.bybb.ui.components.TimeSheetKind
import io.github.guluevruslan.bybb.ui.components.UnsavedChangesSheet
import io.github.guluevruslan.bybb.ui.food.HeadingField
import io.github.guluevruslan.bybb.ui.food.SectionHeading
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_step_less
import io.github.guluevruslan.bybb.ui.generated.resources.body_step_more
import io.github.guluevruslan.bybb.ui.generated.resources.enter_name
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_21_7_empty
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_21_7_off
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_21_7_off_hint
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_24_4_empty
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_28
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_28_hint
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_28_no_break_hint
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_active
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_already
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_days_off
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_empty
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_own
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_own_hint
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_pill_number
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_scheme
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_scheme_note
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_start
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_starting
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_today
import io.github.guluevruslan.bybb.ui.generated.resources.intake_time_exists
import io.github.guluevruslan.bybb.ui.generated.resources.intake_time_title
import io.github.guluevruslan.bybb.ui.generated.resources.intake_today
import io.github.guluevruslan.bybb.ui.generated.resources.name
import io.github.guluevruslan.bybb.ui.generated.resources.notify_reminders
import io.github.guluevruslan.bybb.ui.generated.resources.save
import io.github.guluevruslan.bybb.ui.generated.resources.settings_notifications_off
import io.github.guluevruslan.bybb.ui.generated.resources.settings_notifications_on
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource

private val PACK_SCHEMES = listOf(
    PackScheme.P21_7_OFF,
    PackScheme.P21_7_EMPTY,
    PackScheme.P24_4_EMPTY,
    PackScheme.P28,
    PackScheme.OWN,
)

@Composable
private fun schemeTitle(scheme: PackScheme): String = when (scheme) {
    PackScheme.P21_7_OFF -> stringResource(Res.string.intake_pack_21_7_off)
    PackScheme.P21_7_EMPTY -> stringResource(Res.string.intake_pack_21_7_empty)
    PackScheme.P24_4_EMPTY -> stringResource(Res.string.intake_pack_24_4_empty)
    PackScheme.P28 -> stringResource(Res.string.intake_pack_28)
    PackScheme.OWN -> stringResource(Res.string.intake_pack_own)
}

@Composable
private fun schemeHint(scheme: PackScheme): String = when (scheme) {
    PackScheme.P21_7_OFF -> stringResource(Res.string.intake_pack_21_7_off_hint)
    PackScheme.P21_7_EMPTY -> stringResource(Res.string.intake_pack_28_no_break_hint)
    PackScheme.P24_4_EMPTY -> stringResource(Res.string.intake_pack_28_no_break_hint)
    PackScheme.P28 -> stringResource(Res.string.intake_pack_28_hint)
    PackScheme.OWN -> stringResource(Res.string.intake_pack_own_hint)
}

private fun schemeValues(
    scheme: PackScheme,
    active: String,
    empty: String,
    off: String,
): Triple<Int, Int, Int>? {
    val pack = packSchemeRepeat(scheme, active, empty, off) ?: return null
    return Triple(pack.active, pack.empty, pack.off)
}

@Composable
internal fun IntakePackEditorScreen(
    draft: IntakeDraft,
    backLabel: String,
    today: LocalDate,
    language: String,
    saving: Boolean,
    timeOpenId: Int?,
    timeError: Boolean,
    askOpen: Boolean,
    calendarOpen: Boolean,
    onBack: () -> Unit,
    onName: (String) -> Unit,
    onScheme: (PackScheme) -> Unit,
    onActive: (String) -> Unit,
    onActiveStep: (Int) -> Unit,
    onEmpty: (String) -> Unit,
    onEmptyStep: (Int) -> Unit,
    onOff: (String) -> Unit,
    onOffStep: (Int) -> Unit,
    onMode: (PackMode) -> Unit,
    onPill: (String) -> Unit,
    onPillStep: (Int) -> Unit,
    onOpenCalendar: () -> Unit,
    onCloseCalendar: () -> Unit,
    onStart: (LocalDate) -> Unit,
    onOpenTime: () -> Unit,
    onCloseTime: () -> Unit,
    onSetTime: (Int, Int) -> Unit,
    onReminders: () -> Unit,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onStay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val scroll = rememberScrollState()
    val covered = timeOpenId != null || askOpen || calendarOpen
    val time = draft.times.firstOrNull() ?: DraftTime(1, LocalTime(21, 0), "1")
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
                .then(if (covered) Modifier.clearAndSetSemantics {} else Modifier),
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
                    ScreenHeader(title = backLabel, onBack = onBack)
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
                        SectionHeading(stringResource(Res.string.intake_pack_scheme))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            for (scheme in PACK_SCHEMES) {
                                val selected = draft.packScheme == scheme
                                SchemeOptionCard(
                                    title = schemeTitle(scheme),
                                    subtitle = schemeHint(scheme),
                                    selected = selected,
                                    onClick = { onScheme(scheme) },
                                    picture = {
                                        val values = schemeValues(
                                            scheme,
                                            draft.packActive,
                                            draft.packEmpty,
                                            draft.packOff,
                                        )
                                        if (values != null) {
                                            PackDots(
                                                active = values.first,
                                                empty = values.second,
                                            )
                                        }
                                    },
                                ) {
                                    if (scheme == PackScheme.OWN) {
                                        OwnSchemeSteppers(
                                            draft = draft,
                                            onActive = onActive,
                                            onActiveStep = onActiveStep,
                                            onEmpty = onEmpty,
                                            onEmptyStep = onEmptyStep,
                                            onOff = onOff,
                                            onOffStep = onOffStep,
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = stringResource(Res.string.intake_pack_scheme_note),
                            style = TextStyle(
                                fontFamily = typography.bodyFont,
                                fontWeight = FontWeight.W400,
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                            ),
                            color = colors.secondaryText,
                        )
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SectionHeading(stringResource(Res.string.intake_pack_today))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PillChip(
                                text = stringResource(Res.string.intake_pack_starting),
                                selected = draft.packMode == PackMode.STARTING,
                                onClick = { onMode(PackMode.STARTING) },
                                modifier = Modifier.weight(1f),
                            )
                            PillChip(
                                text = stringResource(Res.string.intake_pack_already),
                                selected = draft.packMode == PackMode.ALREADY,
                                onClick = { onMode(PackMode.ALREADY) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (draft.packMode == PackMode.STARTING) {
                            ValueRow(
                                title = stringResource(Res.string.intake_pack_start),
                                value = if (draft.start == today) {
                                    stringResource(Res.string.intake_today)
                                } else {
                                    courseDateText(draft.start, today, language)
                                },
                                onClick = onOpenCalendar,
                            )
                        } else {
                            val pillLabel = stringResource(Res.string.intake_pack_pill_number)
                            val range = packPillRange(draft)
                            NumberStepper(
                                value = draft.packPill,
                                onValueChange = onPill,
                                lessDescription = stringResource(
                                    Res.string.body_step_less,
                                    pillLabel,
                                ),
                                moreDescription = stringResource(
                                    Res.string.body_step_more,
                                    pillLabel,
                                ),
                                inputDescription = pillLabel,
                                onLess = { onPillStep(-1) },
                                onMore = { onPillStep(1) },
                                label = pillLabel,
                                hint = if (parseSheetNumber(draft.packPill, range) == null) {
                                    "${range.first}–${range.last}"
                                } else {
                                    null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    ValueRow(
                        title = stringResource(Res.string.intake_time_title),
                        value = formatIntakeTime(time.time),
                        onClick = onOpenTime,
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
                        onClick = onReminders,
                    )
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
                        enabled = draft.packCanSave && !saving,
                        hint = if (draft.name.isBlank()) {
                            stringResource(Res.string.enter_name)
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (timeOpenId != null) {
            TimeSheet(
                title = stringResource(Res.string.intake_time_title),
                first = time.time.hour,
                second = time.time.minute,
                kind = TimeSheetKind.CLOCK,
                onCancel = onCloseTime,
                onDone = onSetTime,
                errorText = if (timeError) stringResource(Res.string.intake_time_exists) else null,
            )
        }
        if (askOpen) {
            UnsavedChangesSheet(
                subtitle = draft.name,
                onSave = onSave,
                onDiscard = onDiscard,
                onStay = onStay,
                blocked = if (draft.name.isBlank()) {
                    stringResource(Res.string.enter_name)
                } else {
                    null
                },
            )
        }
        if (calendarOpen) {
            val last = today.plus(DatePeriod(days = PACK_START_DAYS))
            DateSheet(
                today = today,
                selected = draft.start,
                marked = emptySet(),
                onSelect = onStart,
                onClose = onCloseCalendar,
                firstDay = today,
                lastDay = last,
            )
        }
    }
}

@Composable
private fun OwnSchemeSteppers(
    draft: IntakeDraft,
    onActive: (String) -> Unit,
    onActiveStep: (Int) -> Unit,
    onEmpty: (String) -> Unit,
    onEmptyStep: (Int) -> Unit,
    onOff: (String) -> Unit,
    onOffStep: (Int) -> Unit,
) {
    val activeLabel = stringResource(Res.string.intake_pack_active)
    val emptyLabel = stringResource(Res.string.intake_pack_empty)
    val offLabel = stringResource(Res.string.intake_pack_days_off)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        NumberStepper(
            value = draft.packActive,
            onValueChange = onActive,
            label = activeLabel,
            lessDescription = stringResource(Res.string.body_step_less, activeLabel),
            moreDescription = stringResource(Res.string.body_step_more, activeLabel),
            inputDescription = activeLabel,
            onLess = { onActiveStep(-1) },
            onMore = { onActiveStep(1) },
            modifier = Modifier.fillMaxWidth(),
        )
        NumberStepper(
            value = draft.packEmpty,
            onValueChange = onEmpty,
            label = emptyLabel,
            lessDescription = stringResource(Res.string.body_step_less, emptyLabel),
            moreDescription = stringResource(Res.string.body_step_more, emptyLabel),
            inputDescription = emptyLabel,
            onLess = { onEmptyStep(-1) },
            onMore = { onEmptyStep(1) },
            modifier = Modifier.fillMaxWidth(),
        )
        NumberStepper(
            value = draft.packOff,
            onValueChange = onOff,
            label = offLabel,
            lessDescription = stringResource(Res.string.body_step_less, offLabel),
            moreDescription = stringResource(Res.string.body_step_more, offLabel),
            inputDescription = offLabel,
            onLess = { onOffStep(-1) },
            onMore = { onOffStep(1) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SchemeOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    picture: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val card = if (selected) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.field)
    } else {
        Modifier.fillMaxWidth()
    }
    Column(modifier = card) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(role = Role.RadioButton, onClick = onClick)
                .semantics(mergeDescendants = true) { this.selected = selected }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .border(
                        width = if (selected) 7.dp else 2.dp,
                        color = if (selected) colors.primaryText else colors.secondaryText,
                        shape = CircleShape,
                    ),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = if (selected) FontWeight.W700 else FontWeight.W600,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.text,
                )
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
            Box(modifier = Modifier.clearAndSetSemantics {}) {
                picture()
            }
        }
        if (selected) content()
    }
}

/** A decorative picture of 28 dots: active filled, empty outlined, a day off nothing. */
@Composable
private fun PackDots(active: Int, empty: Int) {
    val colors = BybbTheme.colors
    Column(
        modifier = Modifier.clearAndSetSemantics {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (row in 0 until 4) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (column in 0 until 7) {
                    val index = row * 7 + column + 1
                    val dot = Modifier.size(6.dp)
                    when {
                        index <= active -> Box(
                            modifier = dot
                                .clip(CircleShape)
                                .background(colors.primaryText),
                        )
                        index <= active + empty -> Box(
                            modifier = dot
                                .clip(CircleShape)
                                .border(1.dp, colors.secondaryText, CircleShape),
                        )
                        else -> Box(modifier = dot)
                    }
                }
            }
        }
    }
}

@Composable
private fun ValueRow(
    title: String,
    value: String,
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
        Text(
            text = title,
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
