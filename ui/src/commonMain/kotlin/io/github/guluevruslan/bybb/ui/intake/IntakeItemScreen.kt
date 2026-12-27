package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.SecondaryButton
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.delete_confirm
import io.github.guluevruslan.bybb.ui.generated.resources.edit
import io.github.guluevruslan.bybb.ui.generated.resources.intake_item_delete_question
import io.github.guluevruslan.bybb.ui.generated.resources.intake_item_finish
import io.github.guluevruslan.bybb.ui.generated.resources.intake_item_finish_confirm
import io.github.guluevruslan.bybb.ui.generated.resources.intake_item_finish_note
import io.github.guluevruslan.bybb.ui.generated.resources.intake_item_finish_question
import io.github.guluevruslan.bybb.ui.generated.resources.intake_item_legend_taken
import io.github.guluevruslan.bybb.ui.generated.resources.intake_item_legend_missed
import io.github.guluevruslan.bybb.ui.generated.resources.intake_item_pause
import io.github.guluevruslan.bybb.ui.generated.resources.intake_item_resume
import io.github.guluevruslan.bybb.ui.generated.resources.intake_item_take_again
import io.github.guluevruslan.bybb.ui.generated.resources.intake_legend_planned
import io.github.guluevruslan.bybb.ui.generated.resources.month_next
import io.github.guluevruslan.bybb.ui.generated.resources.month_previous
import io.github.guluevruslan.bybb.ui.generated.resources.time_sheet_cancel
import io.github.guluevruslan.bybb.ui.generated.resources.weekdays_short
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

private val TakenGreen = Color(0xFF0B7A53)
internal val MonthGreenLight = Color(0xFFC0E5CF)
internal val MonthGreenDark = Color(0xFF1D4A37)
internal val MonthOrangeLight = Color(0xFFFFD2B0)
internal val MonthOrangeDark = Color(0xFF5E3A1E)
private val DisabledArrowLight = Color(0xFFB4B5B8)
private val DisabledArrowDark = Color(0xFF74767C)
internal val MonthCellMinHeight = 48.dp

@Composable
internal fun IntakeItemScreen(
    view: IntakeItemView,
    contentReady: Boolean,
    backLabel: String,
    saving: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDay: (kotlinx.datetime.LocalDate) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinishAsk: () -> Unit,
    onTakeAgain: () -> Unit,
    onDeleteAsk: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val scroll = rememberScrollState()
    val editLabel = stringResource(Res.string.edit)
    val weeks = stringArrayResource(Res.array.weekdays_short)
    val prevLabel = stringResource(Res.string.month_previous)
    val nextLabel = stringResource(Res.string.month_next)
    val dark = colors.background == DarkBybbColors.background
    val arrowDisabled = if (dark) DisabledArrowDark else DisabledArrowLight
    val takenLegend = stringResource(Res.string.intake_item_legend_taken)
    val missedLegend = stringResource(Res.string.intake_item_legend_missed)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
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
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (contentReady) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = view.name,
                            modifier = Modifier.weight(1f),
                            style = TextStyle(
                                fontFamily = typography.headingFont,
                                fontWeight = FontWeight.W800,
                                fontSize = 34.sp,
                                lineHeight = 34.sp,
                            ),
                            color = colors.text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onEdit)
                                .semantics { contentDescription = editLabel },
                            contentAlignment = Alignment.Center,
                        ) {
                            BybbIcon(
                                icon = BybbIconKind.PLAN,
                                contentDescription = null,
                                size = 24.dp,
                                color = colors.text,
                            )
                        }
                    }
                    ItemCard(view.card)
                    MonthCard(
                        view = view.month,
                        weeks = weeks,
                        prevLabel = prevLabel,
                        nextLabel = nextLabel,
                        arrowDisabled = arrowDisabled,
                        dark = dark,
                        takenLegend = takenLegend,
                        missedLegend = missedLegend,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                        onDay = onDay,
                    )
                    IntakeItemActions(
                        paused = view.paused,
                        finished = view.finished,
                        saving = saving,
                        onPause = onPause,
                        onResume = onResume,
                        onFinishAsk = onFinishAsk,
                        onTakeAgain = onTakeAgain,
                        onDeleteAsk = onDeleteAsk,
                    )
                }
            }
        }
    }
}

@Composable
private fun ItemCard(card: IntakeItemCardView) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.field)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (card.heading.isNotEmpty()) {
            Text(
                text = card.heading,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W500,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.secondaryText,
            )
        }
        if (card.big.isNotEmpty()) {
            Text(
                text = card.big,
                style = TextStyle(
                    fontFamily = typography.headingFont,
                    fontWeight = FontWeight.W800,
                    fontSize = 32.sp,
                    lineHeight = 32.sp,
                ),
                color = colors.text,
            )
        }
        val progress = card.progress
        if (progress != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.line),
            ) {
                val share = progress.coerceIn(0f, 1f)
                if (share > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(share)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(TakenGreen),
                    )
                }
            }
        }
        for (line in card.lines) {
            Text(
                text = line,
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
private fun MonthCard(
    view: IntakeMonthView,
    weeks: List<String>,
    prevLabel: String,
    nextLabel: String,
    arrowDisabled: Color,
    dark: Boolean,
    takenLegend: String,
    missedLegend: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDay: (kotlinx.datetime.LocalDate) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.field)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MonthArrow(
                icon = BybbIconKind.BACK,
                description = prevLabel,
                enabled = view.canPrevious,
                disabledColor = arrowDisabled,
                onClick = onPreviousMonth,
            )
            Text(
                text = view.title,
                modifier = Modifier.weight(1f),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
                textAlign = TextAlign.Center,
            )
            MonthArrow(
                icon = BybbIconKind.NEXT,
                description = nextLabel,
                enabled = view.canNext,
                disabledColor = arrowDisabled,
                onClick = onNextMonth,
            )
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            for (name in weeks) {
                Text(
                    text = name,
                    modifier = Modifier.weight(1f),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W500,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                    ),
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                )
            }
        }
        val totalCells = view.leadingEmpty + view.cells.size
        val weeksCount = (totalCells + 6) / 7
        for (week in 0 until weeksCount) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                for (column in 0..6) {
                    val index = week * 7 + column - view.leadingEmpty
                    if (index in view.cells.indices) {
                        MonthCell(
                            cell = view.cells[index],
                            dark = dark,
                            onClick = { onDay(view.cells[index].date) },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = MonthCellMinHeight),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LegendItem(color = if (dark) MonthGreenDark else MonthGreenLight, text = takenLegend)
            LegendItem(color = if (dark) MonthOrangeDark else MonthOrangeLight, text = missedLegend)
            LegendItem(color = colors.secondaryText, text = stringResource(Res.string.intake_legend_planned), dot = true)
        }
    }
}

@Composable
private fun MonthArrow(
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
internal fun MonthCell(
    cell: IntakeMonthCellView,
    dark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val secondaryHeight = with(LocalDensity.current) { (11.sp * 1.2f).toDp() }
    val shape = RoundedCornerShape(12.dp)
    val background = when (cell.tone) {
        IntakeMonthTone.TAKEN -> if (dark) MonthGreenDark else MonthGreenLight
        IntakeMonthTone.MISSED -> if (dark) MonthOrangeDark else MonthOrangeLight
        IntakeMonthTone.NONE, IntakeMonthTone.PLANNED -> Color.Transparent
    }
    val clickable = if (cell.enabled) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    val bordered = cell.selected || cell.isToday
    Box(
        modifier = modifier
            .heightIn(min = MonthCellMinHeight)
            .clip(shape)
            .background(background)
            .border(
                width = if (bordered) 2.dp else 0.dp,
                color = if (bordered) colors.text else Color.Transparent,
                shape = shape,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = cell.description
                selected = cell.selected
            }
            .then(clickable)
            .padding(2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = cell.dayNumber.toString(),
                style = TextStyle(
                    fontFamily = BybbTheme.typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                ),
                color = if (cell.future) colors.secondaryText else colors.text,
            )
            Box(
                modifier = Modifier.height(secondaryHeight),
                contentAlignment = Alignment.Center,
            ) {
                when (cell.tone) {
                    IntakeMonthTone.TAKEN -> BybbIcon(
                        icon = BybbIconKind.CHECK,
                        contentDescription = null,
                        size = 12.dp,
                        color = if (dark) Color.White else TakenGreen,
                        strokeWidth = 3f,
                    )
                    IntakeMonthTone.MISSED -> Text(
                        text = cell.label,
                        style = TextStyle(
                            fontFamily = BybbTheme.typography.bodyFont,
                            fontWeight = FontWeight.W600,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                        ),
                        color = colors.text,
                    )
                    IntakeMonthTone.PLANNED -> Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.secondaryText),
                    )
                    IntakeMonthTone.NONE -> Unit
                }
            }
        }
    }
}

@Composable
internal fun LegendItem(
    color: Color,
    text: String,
    dot: Boolean = false,
) {
    val colors = BybbTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (dot) {
            Box(
                modifier = Modifier.size(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(color),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color),
            )
        }
        Text(
            text = text,
            style = TextStyle(
                fontFamily = BybbTheme.typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            ),
            color = colors.secondaryText,
        )
    }
}

/** The pause, finish, take again and delete actions of the item page. */
@Composable
internal fun IntakeItemActions(
    paused: Boolean,
    finished: Boolean,
    saving: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinishAsk: () -> Unit,
    onTakeAgain: () -> Unit,
    onDeleteAsk: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (finished) {
            PrimaryButton(
                text = stringResource(Res.string.intake_item_take_again),
                onClick = onTakeAgain,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
            )
            ActionDivider()
        } else if (paused) {
            PrimaryActionRow(
                icon = BybbIconKind.PLAY,
                text = stringResource(Res.string.intake_item_resume),
                enabled = !saving,
                onClick = onResume,
            )
            ActionDivider()
        } else {
            QuietActionRow(
                icon = BybbIconKind.PAUSE,
                text = stringResource(Res.string.intake_item_pause),
                enabled = !saving,
                onClick = onPause,
            )
            ActionDivider()
        }
        if (!finished) {
            RedAction(
                icon = BybbIconKind.STOP,
                text = stringResource(Res.string.intake_item_finish),
                enabled = !saving,
                onClick = onFinishAsk,
            )
            ActionDivider()
        }
        RedAction(
            icon = BybbIconKind.BIN,
            text = stringResource(Res.string.delete_confirm),
            enabled = !saving,
            onClick = onDeleteAsk,
        )
    }
}

@Composable
private fun ActionDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(BybbTheme.colors.line),
    )
}

@Composable
private fun QuietActionRow(
    icon: BybbIconKind,
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 24.dp,
            color = if (enabled) colors.text else colors.secondaryText,
        )
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = BybbTheme.typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = if (enabled) colors.text else colors.secondaryText,
            textAlign = TextAlign.Start,
        )
    }
}

@Composable
private fun PrimaryActionRow(
    icon: BybbIconKind,
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) colors.primaryFill else colors.field)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 24.dp,
            color = if (enabled) Color.White else colors.secondaryText,
        )
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = BybbTheme.typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = if (enabled) Color.White else colors.secondaryText,
            textAlign = TextAlign.Start,
        )
    }
}

@Composable
private fun RedAction(
    icon: BybbIconKind,
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 24.dp,
            color = if (enabled) colors.destructiveText else colors.secondaryText,
        )
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = BybbTheme.typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = if (enabled) colors.destructiveText else colors.secondaryText,
            textAlign = TextAlign.Start,
        )
    }
}

@Composable
internal fun IntakeItemAskSheet(
    ask: IntakeItemAsk,
    saving: Boolean,
    onClose: () -> Unit,
    onConfirmFinish: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val title = when (ask) {
        IntakeItemAsk.FINISH -> stringResource(Res.string.intake_item_finish_question)
        IntakeItemAsk.DELETE -> stringResource(Res.string.intake_item_delete_question)
    }
    val note = when (ask) {
        IntakeItemAsk.FINISH -> stringResource(Res.string.intake_item_finish_note)
        IntakeItemAsk.DELETE -> null
    }
    val confirm = when (ask) {
        IntakeItemAsk.FINISH -> stringResource(Res.string.intake_item_finish_confirm)
        IntakeItemAsk.DELETE -> stringResource(Res.string.delete_confirm)
    }
    val cancel = stringResource(Res.string.time_sheet_cancel)
    BottomSheet(
        onClose = onClose,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 12.dp,
    ) {
        Text(
            text = title,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 20.sp,
                lineHeight = 27.sp,
            ),
            color = colors.text,
        )
        if (note != null) {
            Text(
                text = note,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.secondaryText,
            )
        }
        PrimaryButton(
            text = confirm,
            onClick = when (ask) {
                IntakeItemAsk.FINISH -> onConfirmFinish
                IntakeItemAsk.DELETE -> onConfirmDelete
            },
            enabled = !saving,
            background = colors.destructiveFill,
            textColor = Color.White,
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            text = cancel,
            onClick = onClose,
            enabled = !saving,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
