package io.github.guluevruslan.bybb.ui.body

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.body.BodyInput
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPair
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.before
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_check_number
import io.github.guluevruslan.bybb.ui.generated.resources.body_delete_measurement
import io.github.guluevruslan.bybb.ui.generated.resources.body_side_left
import io.github.guluevruslan.bybb.ui.generated.resources.body_side_right
import io.github.guluevruslan.bybb.ui.generated.resources.body_step_less
import io.github.guluevruslan.bybb.ui.generated.resources.body_step_more
import io.github.guluevruslan.bybb.ui.generated.resources.save
import io.github.guluevruslan.bybb.ui.home.formatDate
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
fun BodyMeasureSheet(
    draft: BodyMeasureDraft,
    records: List<BodyRecord>,
    today: LocalDate,
    decimalSeparator: Char,
    onDraft: (BodyMeasureDraft) -> Unit,
    onOpenDate: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val title = if (draft.editing) {
        "${metricName(draft.metric)}, ${formatDate(draft.day, today)}"
    } else {
        metricName(draft.metric)
    }
    val pair = draft.pair
    BottomSheet(
        onClose = onClose,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 12.dp,
    ) {
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 20.sp,
                lineHeight = 27.sp,
            ),
            color = colors.text,
        )
        if (!draft.editing) {
            DateButton(
                date = draft.day,
                today = today,
                onClick = onOpenDate,
            )
        }
        Column(modifier = Modifier.fillMaxWidth()) {
            draft.metrics.forEach { metric ->
                key(metric) {
                    MeasureRow(
                        draft = draft,
                        metric = metric,
                        pair = pair,
                        records = records,
                        today = today,
                        decimalSeparator = decimalSeparator,
                        onDraft = onDraft,
                    )
                }
            }
        }
        PrimaryButton(
            text = stringResource(Res.string.save),
            onClick = onSave,
        )
        if (draft.editing) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.body_delete_measurement),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W700,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.destructiveText,
                )
            }
        }
    }
}

@Composable
private fun MeasureRow(
    draft: BodyMeasureDraft,
    metric: BodyMetric,
    pair: BodyPair?,
    records: List<BodyRecord>,
    today: LocalDate,
    decimalSeparator: Char,
    onDraft: (BodyMeasureDraft) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val text = draft.values[metric].orEmpty()
    val error = bodyMeasureFieldError(text, metric)
    val previous = records.before(metric, draft.day)
    val hint = when {
        error -> stringResource(Res.string.body_check_number)
        previous != null -> "${bodyRelativeDate(previous.day, today)}: " +
            BodyInput.format(previous.value, metric, decimalSeparator)
        else -> ""
    }
    val label = when {
        pair == null -> entryMetricName(metric)
        metric == pair.right -> stringResource(Res.string.body_side_right)
        else -> stringResource(Res.string.body_side_left)
    }
    val fieldName = entryMetricName(metric)
    val unit = unitText(metric.unit)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
            if (hint.isNotEmpty()) {
                Text(
                    text = hint,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 13.sp,
                        lineHeight = 17.5.sp,
                    ),
                    color = if (error) colors.destructiveText else colors.secondaryText,
                )
            }
        }
        if (!draft.editing) {
            StepButton(
                icon = BybbIconKind.MINUS,
                description = stringResource(Res.string.body_step_less, fieldName),
                onClick = { onDraft(bodyMeasureStep(draft, metric, -1, decimalSeparator)) },
            )
        }
        MeasureField(
            metric = metric,
            name = fieldName,
            unit = unit,
            text = text,
            error = error,
            onText = { raw -> onDraft(bodyMeasureSetText(draft, metric, raw)) },
        )
        if (!draft.editing) {
            StepButton(
                icon = BybbIconKind.PLUS,
                description = stringResource(Res.string.body_step_more, fieldName),
                onClick = { onDraft(bodyMeasureStep(draft, metric, 1, decimalSeparator)) },
            )
        }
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
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 20.dp,
            color = colors.text,
        )
    }
}

@Composable
private fun MeasureField(
    metric: BodyMetric,
    name: String,
    unit: String,
    text: String,
    error: Boolean,
    onText: (String) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    var value by remember(metric) {
        mutableStateOf(TextFieldValue(text, selection = TextRange(text.length)))
    }
    var lastExternal by remember(metric) { mutableStateOf(text) }
    var wasFocused by remember(metric) { mutableStateOf(false) }
    var selectAllGesture by remember(metric) { mutableStateOf(false) }
    SideEffect {
        if (text != lastExternal) {
            lastExternal = text
            if (text != value.text) {
                value = TextFieldValue(text, selection = TextRange(text.length))
            }
        }
    }
    Box(
        modifier = Modifier
            .width(100.dp)
            .heightIn(min = 50.dp)
            .border(
                width = 1.dp,
                color = if (error) colors.destructiveText else colors.secondaryText,
                shape = RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 10.dp)
            .bringIntoViewRequester(requester)
            .pointerInput(metric) {
                awaitEachGesture {
                    awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    selectAllGesture = !wasFocused
                    try {
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Final)
                        } while (event.changes.any { it.pressed })
                    } finally {
                        selectAllGesture = false
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BasicTextField(
                value = value,
                onValueChange = { raw ->
                    if (selectAllGesture) {
                        if (raw.text == value.text) {
                            value = raw.copy(
                                selection = TextRange(0, raw.text.length),
                                composition = null,
                            )
                            return@BasicTextField
                        }
                    }
                    val cleaned = BodyInput.clean(raw.text)
                    val next = if (cleaned == raw.text) {
                        raw
                    } else {
                        TextFieldValue(
                            text = cleaned,
                            selection = TextRange(cleaned.length),
                            composition = null,
                        )
                    }
                    value = next
                    onText(cleaned)
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 46.dp)
                    .semantics { contentDescription = name }
                    .onFocusChanged { state ->
                        if (state.isFocused && !wasFocused) {
                            value = value.copy(
                                selection = TextRange(0, value.text.length),
                                composition = null,
                            )
                            scope.launch { requester.bringIntoView() }
                        } else if (!state.isFocused && wasFocused) {
                            value = value.copy(selection = TextRange(value.text.length))
                        }
                        wasFocused = state.isFocused
                    },
                textStyle = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                    color = colors.text,
                    textAlign = TextAlign.End,
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                cursorBrush = SolidColor(colors.primaryText),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        innerTextField()
                    }
                },
            )
            Text(
                text = unit,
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
}
