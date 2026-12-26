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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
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
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.food.SectionHeading
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.delete_confirm
import io.github.guluevruslan.bybb.ui.generated.resources.edit
import io.github.guluevruslan.bybb.ui.generated.resources.intake_item_finish
import io.github.guluevruslan.bybb.ui.generated.resources.intake_item_pause
import io.github.guluevruslan.bybb.ui.generated.resources.intake_item_resume
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_missed_body
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_missed_heading
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_missed_text
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_missed_title
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_new_confirm
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_new_today
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_new_today_note
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_new_tomorrow
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_new_tomorrow_note
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_skipped
import io.github.guluevruslan.bybb.ui.generated.resources.intake_pack_taken_forgot
import io.github.guluevruslan.bybb.ui.generated.resources.intake_taken
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unmark_action
import io.github.guluevruslan.bybb.ui.generated.resources.time_sheet_cancel
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private val PackOrangeLight = Color(0xFFFFD2B0)
private val PackOrangeDark = Color(0xFF5E3A1E)

@Composable
internal fun IntakePackScreen(
    view: IntakePackView,
    contentReady: Boolean,
    backLabel: String,
    language: String,
    saving: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onTake: () -> Unit,
    onUnmark: () -> Unit,
    onPill: (PackPillView) -> Unit,
    onCheckUnmarked: (PackUnmarkedView) -> Unit,
    onStartEarlier: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinishAsk: () -> Unit,
    onDeleteAsk: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val scroll = rememberScrollState()
    val editLabel = stringResource(Res.string.edit)
    val dark = colors.background == DarkBybbColors.background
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
                    PackTodayCard(
                        view = view,
                        saving = saving,
                        onTake = onTake,
                        onUnmark = onUnmark,
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SectionHeading(view.packTitle)
                        PackGridCard(view = view, dark = dark, onPill = onPill)
                    }
                    if (view.unmarked.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            for (row in view.unmarked) {
                                UnmarkedPillRow(row = row, onClick = { onCheckUnmarked(row) })
                            }
                        }
                    }
                    if (view.nextPackText != null) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = view.nextTitle,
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
                                    text = view.nextPackText,
                                    style = TextStyle(
                                        fontFamily = typography.bodyFont,
                                        fontWeight = FontWeight.W600,
                                        fontSize = 16.sp,
                                        lineHeight = 21.6.sp,
                                    ),
                                    color = colors.text,
                                )
                            }
                            TextAction(
                                text = view.startEarlierText,
                                icon = BybbIconKind.CALENDAR,
                                onClick = onStartEarlier,
                            )
                        }
                    }
                    PackActions(
                        view = view,
                        saving = saving,
                        onPause = onPause,
                        onResume = onResume,
                        onFinishAsk = onFinishAsk,
                        onDeleteAsk = onDeleteAsk,
                    )
                }
            }
        }
    }
}

@Composable
private fun PackTodayCard(
    view: IntakePackView,
    saving: Boolean,
    onTake: () -> Unit,
    onUnmark: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.field)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = view.heading,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W500,
                fontSize = 14.sp,
                lineHeight = 19.sp,
            ),
            color = colors.secondaryText,
        )
        Text(
            text = view.big,
            style = TextStyle(
                fontFamily = typography.headingFont,
                fontWeight = FontWeight.W800,
                fontSize = 32.sp,
                lineHeight = 32.sp,
            ),
            color = colors.text,
        )
        val marked = view.markedText
        if (marked != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = marked,
                    modifier = Modifier.weight(1f),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W600,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.text,
                )
            }
            TextAction(
                text = stringResource(Res.string.intake_unmark_action),
                icon = BybbIconKind.ERASE,
                onClick = onUnmark,
            )
        } else {
            PrimaryButton(
                text = stringResource(Res.string.intake_taken),
                onClick = onTake,
                enabled = view.canTake && !saving,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PackGridCard(
    view: IntakePackView,
    dark: Boolean,
    onPill: (PackPillView) -> Unit,
) {
    val colors = BybbTheme.colors
    val orange = if (dark) PackOrangeDark else PackOrangeLight
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.field)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        for (row in view.pills.chunked(7)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (pill in row) {
                    PackPillCell(
                        pill = pill,
                        dark = dark,
                        orange = orange,
                        onClick = { onPill(pill) },
                        modifier = Modifier.weight(1f),
                    )
                }
                for (missing in row.size until 7) {
                    Box(modifier = Modifier.weight(1f).height(34.dp))
                }
            }
        }
        PackLegend(
            view = view,
            dark = dark,
            orange = orange,
        )
    }
}

@Composable
private fun PackPillCell(
    pill: PackPillView,
    dark: Boolean,
    orange: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val shape = RoundedCornerShape(7.dp)
    val ringShape = RoundedCornerShape(10.dp)
    val background = when (pill.tone) {
        PackPillTone.TAKEN -> colors.primaryFill
        PackPillTone.MISSED -> orange
        PackPillTone.COMING -> colors.background
        PackPillTone.PLAIN -> Color.Transparent
    }
    val cell = modifier
        .height(34.dp)
        .then(
            if (pill.isToday) {
                Modifier
                    .clip(ringShape)
                    .drawBehind {
                        drawRoundRect(
                            color = colors.text,
                            style = Stroke(width = 3.dp.toPx()),
                            cornerRadius = CornerRadius(10.dp.toPx()),
                        )
                    }
                    .padding(3.dp)
            } else {
                Modifier
            },
        )
        .clip(shape)
        .background(background)
        .then(
            if (pill.empty && pill.tone == PackPillTone.COMING) {
                Modifier.drawBehind {
                    drawRoundRect(
                        color = colors.secondaryText,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(4.dp.toPx(), 3.dp.toPx()),
                            ),
                        ),
                        cornerRadius = CornerRadius(7.dp.toPx()),
                    )
                }
            } else {
                Modifier
            },
        )
        .semantics(mergeDescendants = true) { contentDescription = pill.description }
        .then(
            if (pill.enabled) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier,
        )
    Box(
        modifier = cell,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = pill.number.toString(),
            modifier = Modifier.clearAndSetSemantics {},
            style = TextStyle(
                fontFamily = BybbTheme.typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 13.sp,
                lineHeight = 16.sp,
            ),
            color = when {
                pill.tone == PackPillTone.TAKEN -> Color.White
                pill.tone == PackPillTone.PLAIN -> BybbTheme.colors.secondaryText
                else -> BybbTheme.colors.text
            },
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PackLegend(
    view: IntakePackView,
    dark: Boolean,
    orange: Color,
) {
    val colors = BybbTheme.colors
    val coming = if (dark) colors.background else colors.background
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        LegendDot(label = view.legendTaken, fill = colors.primaryFill)
        LegendDot(label = view.legendUnmarked, fill = orange)
        LegendDot(label = view.legendComing, fill = coming, outline = colors.line)
        LegendDot(label = view.legendEmpty, fill = coming, dashed = true)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LegendDot(
    label: String,
    fill: Color,
    outline: Color? = null,
    dashed: Boolean = false,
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
                .background(fill)
                .then(
                    if (outline != null) {
                        Modifier.drawBehind {
                            drawRoundRect(
                                color = outline,
                                style = Stroke(width = 1.dp.toPx()),
                                cornerRadius = CornerRadius(4.dp.toPx()),
                            )
                        }
                    } else {
                        Modifier
                    },
                )
                .then(
                    if (dashed) {
                        Modifier.drawBehind {
                            drawRoundRect(
                                color = colors.secondaryText,
                                style = Stroke(
                                    width = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(
                                        floatArrayOf(3.dp.toPx(), 2.dp.toPx()),
                                    ),
                                ),
                                cornerRadius = CornerRadius(4.dp.toPx()),
                            )
                        }
                    } else {
                        Modifier
                    },
                ),
        )
        Text(
            text = label,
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

@Composable
private fun UnmarkedPillRow(
    row: PackUnmarkedView,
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
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = row.title,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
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
        Text(
            text = row.action,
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

@Composable
private fun PackActions(
    view: IntakePackView,
    saving: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinishAsk: () -> Unit,
    onDeleteAsk: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (view.paused) {
            PrimaryButton(
                text = stringResource(Res.string.intake_item_resume),
                onClick = onResume,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
            )
            PackDivider()
        } else {
            PackQuietAction(
                icon = BybbIconKind.CALENDAR,
                text = stringResource(Res.string.intake_item_pause),
                enabled = !saving,
                onClick = onPause,
            )
            PackDivider()
        }
        if (!view.finished) {
            PackRedAction(
                text = stringResource(Res.string.intake_item_finish),
                enabled = !saving,
                onClick = onFinishAsk,
            )
            PackDivider()
        }
        PackRedAction(
            text = stringResource(Res.string.delete_confirm),
            enabled = !saving,
            onClick = onDeleteAsk,
        )
    }
}

@Composable
private fun PackDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(BybbTheme.colors.line),
    )
}

@Composable
private fun PackQuietAction(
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
private fun PackRedAction(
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
    ) {
        Text(
            text = text,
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

/** The card of the missed pill advice shared by both sheets. */
@Composable
internal fun MissedPillCard() {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.field)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(Res.string.intake_pack_missed_heading),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.text,
        )
        Text(
            text = stringResource(Res.string.intake_pack_missed_body),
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
internal fun IntakeMissedPillSheet(
    pillNumber: Int,
    day: LocalDate,
    language: String,
    saving: Boolean,
    onClose: () -> Unit,
    onTaken: () -> Unit,
    onSkipped: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val title = if (language == "ru") {
        stringResource(
            Res.string.intake_pack_missed_title,
            pillNumber,
            formatLongDate(day, language),
        )
    } else {
        stringResource(
            Res.string.intake_pack_missed_title,
            pillNumber,
            formatLongDate(day, language),
        )
    }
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
        Text(
            text = stringResource(Res.string.intake_pack_missed_text),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.text,
        )
        PrimaryButton(
            text = stringResource(Res.string.intake_pack_taken_forgot),
            onClick = onTaken,
            enabled = !saving,
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            text = stringResource(Res.string.intake_pack_skipped),
            onClick = onSkipped,
            enabled = !saving,
            modifier = Modifier.fillMaxWidth(),
        )
        MissedPillCard()
    }
}

@Composable
internal fun IntakeNewPackAskSheet(
    tomorrow: Boolean,
    saving: Boolean,
    onClose: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val title = if (tomorrow) {
        stringResource(Res.string.intake_pack_new_tomorrow)
    } else {
        stringResource(Res.string.intake_pack_new_today)
    }
    val note = if (tomorrow) {
        stringResource(Res.string.intake_pack_new_tomorrow_note)
    } else {
        stringResource(Res.string.intake_pack_new_today_note)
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
        PrimaryButton(
            text = stringResource(Res.string.intake_pack_new_confirm),
            onClick = onConfirm,
            enabled = !saving,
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
