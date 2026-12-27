package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.intake.IntakeMark
import io.github.guluevruslan.bybb.ui.components.AppSection
import io.github.guluevruslan.bybb.ui.components.BottomBar
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.food.FoodFittedTitle
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.food_add
import io.github.guluevruslan.bybb.ui.generated.resources.food_next_day
import io.github.guluevruslan.bybb.ui.generated.resources.food_previous_day
import io.github.guluevruslan.bybb.ui.generated.resources.history
import io.github.guluevruslan.bybb.ui.generated.resources.intake_back_to_today
import io.github.guluevruslan.bybb.ui.generated.resources.intake_empty_body
import io.github.guluevruslan.bybb.ui.generated.resources.intake_empty_note
import io.github.guluevruslan.bybb.ui.generated.resources.intake_empty_title
import io.github.guluevruslan.bybb.ui.generated.resources.intake_my_list
import io.github.guluevruslan.bybb.ui.generated.resources.intake_take_all
import io.github.guluevruslan.bybb.ui.generated.resources.menu_supplements
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import org.jetbrains.compose.resources.stringResource

internal val IntakeTakenGreen = Color(0xFF0B7A53)
private val DisabledArrowLight = Color(0xFFB4B5B8)
private val DisabledArrowDark = Color(0xFF74767C)

@Composable
internal fun IntakeDayScreen(
    view: IntakeDayView,
    contentReady: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onBackToToday: () -> Unit,
    onMyList: () -> Unit,
    onCalendar: () -> Unit,
    onAdd: () -> Unit,
    onRow: (IntakeRowView) -> Unit,
    onMark: (IntakeRowView) -> Unit,
    onTakeAll: (IntakeGroupView) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val scroll = rememberScrollState()
    val myListLabel = stringResource(Res.string.intake_my_list)
    val calendarLabel = stringResource(Res.string.history)
    val prevLabel = stringResource(Res.string.food_previous_day)
    val nextLabel = stringResource(Res.string.food_next_day)
    val dark = colors.background == DarkBybbColors.background
    val arrowDisabled = if (dark) DisabledArrowDark else DisabledArrowLight

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FoodFittedTitle(
                            text = stringResource(Res.string.menu_supplements),
                            modifier = Modifier.weight(1f),
                        )
                        IconButtonBox(
                            icon = BybbIconKind.PLAN,
                            description = myListLabel,
                            onClick = onMyList,
                        )
                        IconButtonBox(
                            icon = BybbIconKind.CALENDAR,
                            description = calendarLabel,
                            onClick = onCalendar,
                        )
                    }
                    if (!view.isEmptyList) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = view.title,
                                modifier = Modifier.weight(1f),
                                style = TextStyle(
                                    fontFamily = BybbTheme.typography.bodyFont,
                                    fontWeight = FontWeight.W700,
                                    fontSize = 16.sp,
                                    lineHeight = 21.6.sp,
                                ),
                                color = colors.text,
                            )
                            if (view.showBackToToday) {
                                BackToTodayButton(onClick = onBackToToday)
                            }
                            DayArrow(
                                icon = BybbIconKind.BACK,
                                description = prevLabel,
                                enabled = view.canPrevious,
                                disabledColor = arrowDisabled,
                                onClick = onPrevious,
                            )
                            DayArrow(
                                icon = BybbIconKind.NEXT,
                                description = nextLabel,
                                enabled = view.canNext,
                                disabledColor = arrowDisabled,
                                onClick = onNext,
                            )
                        }
                    } else if (view.showBackToToday) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BackToTodayButton(onClick = onBackToToday)
                        }
                    }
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
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (contentReady) {
                        if (view.isEmptyList) {
                            EmptyListCard(onAdd = onAdd)
                        } else {
                            val plannedText = view.plannedText
                            if (plannedText != null) PlannedCard(plannedText)
                            val summary = view.summary
                            if (summary != null) SummaryCard(summary)
                            val emptyDay = view.emptyDay
                            if (emptyDay != null) EmptyDayCard(emptyDay)
                            for (group in view.groups) {
                                TimeGroupCard(
                                    group = group,
                                    readOnly = view.future,
                                    onRow = onRow,
                                    onMark = onMark,
                                    onTakeAll = { onTakeAll(group) },
                                )
                            }
                            if (!view.future) AddAction(onAdd = onAdd)
                        }
                    }
                }
            }
            BottomBar(selected = AppSection.INTAKES)
        }
    }
}

@Composable
private fun BackToTodayButton(onClick: () -> Unit) {
    val colors = BybbTheme.colors
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.intake_back_to_today),
            style = TextStyle(
                fontFamily = BybbTheme.typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.primaryText,
        )
    }
}

@Composable
private fun PlannedCard(text: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.field)
            .padding(16.dp),
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.text,
        )
    }
}

@Composable
private fun IconButtonBox(
    icon: BybbIconKind,
    description: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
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
private fun DayArrow(
    icon: BybbIconKind,
    description: String,
    enabled: Boolean,
    disabledColor: Color,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 22.dp,
            color = if (enabled) colors.text else disabledColor,
        )
    }
}

@Composable
internal fun EmptyListCard(onAdd: () -> Unit) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(colors.field)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            BybbIcon(
                icon = BybbIconKind.PILL,
                contentDescription = null,
                size = 48.dp,
                color = colors.primaryText,
            )
            Text(
                text = stringResource(Res.string.intake_empty_title),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 20.sp,
                    lineHeight = 27.sp,
                ),
                color = colors.text,
                textAlign = TextAlign.Start,
            )
            Text(
                text = stringResource(Res.string.intake_empty_body),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.secondaryText,
                textAlign = TextAlign.Start,
            )
            PrimaryButton(
                text = stringResource(Res.string.food_add),
                onClick = onAdd,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(
            text = stringResource(Res.string.intake_empty_note),
            modifier = Modifier.padding(top = 14.dp),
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

@Composable
private fun SummaryCard(summary: IntakeSummaryView) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.field)
            .semantics(mergeDescendants = true) {}
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = summary.label,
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
                text = summary.countText,
                style = TextStyle(
                    fontFamily = typography.headingFont,
                    fontWeight = FontWeight.W800,
                    fontSize = 32.sp,
                    lineHeight = 32.sp,
                ),
                color = colors.text,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (fraction in summary.bars) {
                val share = fraction.coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.line),
                ) {
                    if (share > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(share)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(IntakeTakenGreen),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDayCard(emptyDay: IntakeEmptyDayView) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.field)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = emptyDay.text,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.text,
        )
        val next = emptyDay.nextText
        if (next != null) {
            Text(
                text = next,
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
private fun TimeGroupCard(
    group: IntakeGroupView,
    readOnly: Boolean,
    onRow: (IntakeRowView) -> Unit,
    onMark: (IntakeRowView) -> Unit,
    onTakeAll: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.field)
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = group.heading,
                modifier = Modifier.weight(1f),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                ),
                color = colors.text,
            )
            if (group.canTakeAll && !readOnly) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClick = onTakeAll)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.intake_take_all),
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
        for ((index, row) in group.rows.withIndex()) {
            if (index > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.line),
                )
            }
            IntakeRow(
                row = row,
                readOnly = readOnly,
                onClick = { onRow(row) },
                onMark = { onMark(row) },
            )
        }
    }
}

@Composable
private fun IntakeRow(
    row: IntakeRowView,
    readOnly: Boolean,
    onClick: () -> Unit,
    onMark: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .then(if (readOnly) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick))
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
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
        if (!readOnly) RoundMarkButton(row = row, onClick = onMark)
    }
}

@Composable
private fun RoundMarkButton(
    row: IntakeRowView,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val shape = CircleShape
    val base = Modifier
        .size(48.dp)
        .clip(shape)
    val styled = when (row.mark) {
        IntakeMark.TAKEN -> base.background(IntakeTakenGreen)
        IntakeMark.SKIPPED -> base.background(colors.buttonOnCard)
        IntakeMark.WAITING, IntakeMark.UNMARKED -> base.border(2.dp, colors.secondaryText, shape)
    }
    Box(
        modifier = styled
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = row.markDescription },
        contentAlignment = Alignment.Center,
    ) {
        when (row.mark) {
            IntakeMark.TAKEN -> BybbIcon(
                icon = BybbIconKind.CHECK,
                contentDescription = null,
                size = 20.dp,
                color = Color.White,
            )
            IntakeMark.SKIPPED -> BybbIcon(
                icon = BybbIconKind.MINUS,
                contentDescription = null,
                size = 20.dp,
                color = colors.text,
            )
            IntakeMark.WAITING, IntakeMark.UNMARKED -> BybbIcon(
                icon = BybbIconKind.CHECK,
                contentDescription = null,
                size = 20.dp,
                color = colors.secondaryText,
            )
        }
    }
}

@Composable
internal fun AddAction(onAdd: () -> Unit) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(role = Role.Button, onClick = onAdd),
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
            text = stringResource(Res.string.food_add),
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
