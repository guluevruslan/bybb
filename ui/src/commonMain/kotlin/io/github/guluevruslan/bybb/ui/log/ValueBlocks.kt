package io.github.guluevruslan.bybb.ui.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.fitTextStyle
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.decimal_separator
import io.github.guluevruslan.bybb.ui.generated.resources.log_comma
import io.github.guluevruslan.bybb.ui.generated.resources.log_distance
import io.github.guluevruslan.bybb.ui.generated.resources.log_done
import io.github.guluevruslan.bybb.ui.generated.resources.log_erase
import io.github.guluevruslan.bybb.ui.generated.resources.log_goal
import io.github.guluevruslan.bybb.ui.generated.resources.log_less
import io.github.guluevruslan.bybb.ui.generated.resources.log_more
import io.github.guluevruslan.bybb.ui.generated.resources.log_next
import io.github.guluevruslan.bybb.ui.generated.resources.log_reps
import io.github.guluevruslan.bybb.ui.generated.resources.log_result
import io.github.guluevruslan.bybb.ui.generated.resources.log_time
import io.github.guluevruslan.bybb.ui.generated.resources.log_weight
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_wheel_label
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.workout.weightUnitLabel
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ValueBlocks(
    draft: LogDraft,
    onDraft: (LogDraft) -> Unit,
    goalLabel: Boolean = true,
) {
    val fields = when (draft.kind) {
        SetKind.WEIGHT_REPS, SetKind.DISTANCE_TIME -> listOf(LogField.FIRST, LogField.SECOND)
        SetKind.REPS, SetKind.TIME -> listOf(LogField.SECOND)
    }
    if (fields.size == 2) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            fields.forEach { field ->
                ValueBlock(
                    draft = draft,
                    field = field,
                    onDraft = onDraft,
                    goalLabel = goalLabel,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    } else {
        ValueBlock(
            draft = draft,
            field = fields.first(),
            onDraft = onDraft,
            goalLabel = goalLabel,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun ValueBlock(
    draft: LogDraft,
    field: LogField,
    onDraft: (LogDraft) -> Unit,
    modifier: Modifier = Modifier,
    goalLabel: Boolean = true,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val label = when {
        draft.minutes != null -> stringResource(Res.string.minutes_wheel_label)
        draft.kind == SetKind.WEIGHT_REPS && field == LogField.FIRST ->
            stringResource(Res.string.log_weight, weightUnitLabel(draft.unit))
        draft.kind == SetKind.DISTANCE_TIME && field == LogField.FIRST -> stringResource(Res.string.log_distance)
        draft.kind == SetKind.WEIGHT_REPS || draft.kind == SetKind.REPS -> stringResource(Res.string.log_reps)
        draft.correction?.afterStop == true -> stringResource(Res.string.log_result)
        goalLabel && draft.kind == SetKind.TIME && draft.correction == null && draft.field == null ->
            stringResource(Res.string.log_goal)
        else -> stringResource(Res.string.log_time)
    }
    val less = stringResource(Res.string.log_less)
    val more = stringResource(Res.string.log_more)
    val separator = stringResource(Res.string.decimal_separator).first()
    val open = draft.field == field
    val valueText = draft.text(field, separator)
    val numberBackground = if (open) colors.primaryFill else colors.buttonOnCard
    val numberColor = if (open) Color.White else colors.text

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.field)
            .padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 14.sp,
                lineHeight = 18.sp,
            ),
            color = colors.secondaryText,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(numberBackground)
                .clickable(role = Role.Button) { onDraft(draft.open(field)) }
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            FittedText(
                text = valueText,
                style = TextStyle(
                    fontFamily = typography.headingFont,
                    fontWeight = FontWeight.W800,
                    fontSize = 68.sp,
                    lineHeight = 62.sp,
                    fontFeatureSettings = "tnum",
                    color = numberColor,
                ),
                minFontSize = 24.sp,
                modifier = Modifier.fillMaxWidth().height(62.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StepButton(
                icon = BybbIconKind.MINUS,
                description = "$label: $less",
                onClick = { onDraft(draft.minus(field)) },
                modifier = Modifier.weight(1f),
            )
            StepButton(
                icon = BybbIconKind.PLUS,
                description = "$label: $more",
                onClick = { onDraft(draft.plus(field)) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun StepButton(
    icon: BybbIconKind,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.buttonOnCard)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick),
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
internal fun FittedText(
    text: String,
    style: TextStyle,
    minFontSize: TextUnit,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    keepWordsWhole: Boolean = false,
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()
        val widthPx = constraints.maxWidth
        val heightPx = constraints.maxHeight
        if (widthPx <= 0 || heightPx <= 0 || text.isEmpty()) return@BoxWithConstraints
        val measureStyle = style.copy(lineHeight = TextUnit.Unspecified)
        val fitted = remember(text, widthPx, heightPx, measureStyle, minFontSize, maxLines, keepWordsWhole) {
            fitTextStyle(
                textMeasurer = textMeasurer,
                text = text,
                widthPx = widthPx,
                maxHeightPx = heightPx,
                style = measureStyle,
                minFontSize = minFontSize,
                maxFontSize = measureStyle.fontSize,
                maxLines = maxLines,
                keepWordsWhole = keepWordsWhole,
            )
        }
        BasicText(
            text = text,
            modifier = Modifier.fillMaxWidth(),
            style = fitted.style.copy(textAlign = TextAlign.Center),
            maxLines = maxLines,
            softWrap = maxLines > 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun Keypad(draft: LogDraft, onDraft: (LogDraft) -> Unit, compact: Boolean = false) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val separatorActive =
        draft.field == LogField.FIRST && draft.kind == SetKind.WEIGHT_REPS
    val separatorLabel = stringResource(Res.string.log_comma)
    val eraseLabel = stringResource(Res.string.log_erase)
    val nextLabel = if (draft.field == LogField.FIRST) {
        stringResource(Res.string.log_next)
    } else {
        stringResource(Res.string.log_done)
    }
    val gap = 4.dp
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cellWidth = (maxWidth - gap * 3) / 4
        val cellHeight = if (compact) 44.dp else 52.dp
        val fullHeight = cellHeight * 4 + gap * 3
        Box(modifier = Modifier.fillMaxWidth().height(fullHeight)) {
            val digits = listOf(
                Triple("1", 0, 0), Triple("2", 1, 0), Triple("3", 2, 0),
                Triple("4", 0, 1), Triple("5", 1, 1), Triple("6", 2, 1),
                Triple("7", 0, 2), Triple("8", 1, 2), Triple("9", 2, 2),
            )
            digits.forEach { (text, col, row) ->
                KeyButton(
                    text = text,
                    onClick = { onDraft(draft.digit(text.first())) },
                    modifier = Modifier
                        .offset(
                            x = (cellWidth + gap) * col.toFloat(),
                            y = (cellHeight + gap) * row.toFloat(),
                        )
                        .size(width = cellWidth, height = cellHeight),
                )
            }
            KeyButton(
                text = stringResource(Res.string.decimal_separator),
                onClick = { onDraft(draft.separator()) },
                enabled = separatorActive,
                description = separatorLabel,
                textColor = if (separatorActive) {
                    colors.text
                } else {
                    colors.secondaryText.copy(alpha = 0.4f)
                },
                modifier = Modifier
                    .offset(
                        x = 0.dp,
                        y = (cellHeight + gap) * 3f,
                    )
                    .size(width = cellWidth, height = cellHeight),
            )
            KeyButton(
                text = "0",
                onClick = { onDraft(draft.digit('0')) },
                modifier = Modifier
                    .offset(
                        x = cellWidth + gap,
                        y = (cellHeight + gap) * 3f,
                    )
                    .size(width = cellWidth * 2 + gap, height = cellHeight),
            )
            Box(
                modifier = Modifier
                    .offset(
                        x = (cellWidth + gap) * 3f,
                        y = 0.dp,
                    )
                    .size(width = cellWidth, height = cellHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.line)
                    .semantics { contentDescription = eraseLabel }
                    .clickable(role = Role.Button) { onDraft(draft.erase()) },
                contentAlignment = Alignment.Center,
            ) {
                BybbIcon(
                    icon = BybbIconKind.ERASE,
                    contentDescription = null,
                    size = 26.dp,
                    color = colors.text,
                )
            }
            Box(
                modifier = Modifier
                    .offset(
                        x = (cellWidth + gap) * 3f,
                        y = cellHeight + gap,
                    )
                    .size(width = cellWidth, height = cellHeight * 3 + gap * 2)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.text)
                    .clickable(role = Role.Button) { onDraft(draft.next()) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = nextLabel,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W700,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.background,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
internal fun KeyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    description: String? = null,
    textColor: Color? = null,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val semanticsModifier = if (description != null) {
        Modifier.semantics { contentDescription = description }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.field)
            .then(semanticsModifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 24.sp,
                lineHeight = 30.sp,
            ),
            color = textColor ?: colors.text,
            maxLines = 1,
        )
    }
}
