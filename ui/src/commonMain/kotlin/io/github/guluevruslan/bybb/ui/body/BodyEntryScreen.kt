package io.github.guluevruslan.bybb.ui.body

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.body.BodyInput
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_ask_title
import io.github.guluevruslan.bybb.ui.generated.resources.body_check_number
import io.github.guluevruslan.bybb.ui.generated.resources.body_composition
import io.github.guluevruslan.bybb.ui.generated.resources.body_date_description
import io.github.guluevruslan.bybb.ui.generated.resources.body_discard
import io.github.guluevruslan.bybb.ui.generated.resources.body_fill_hint
import io.github.guluevruslan.bybb.ui.generated.resources.body_girth
import io.github.guluevruslan.bybb.ui.generated.resources.body_save_count
import io.github.guluevruslan.bybb.ui.generated.resources.body_title
import io.github.guluevruslan.bybb.ui.generated.resources.body_was
import io.github.guluevruslan.bybb.ui.generated.resources.body_yesterday
import io.github.guluevruslan.bybb.ui.generated.resources.save
import io.github.guluevruslan.bybb.ui.generated.resources.status_today
import io.github.guluevruslan.bybb.ui.home.formatDate
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.stringResource

private const val ChevronDownPath = "M6 9 L12 15 L18 9"

@Composable
fun BodyEntryScreen(
    draft: BodyEntryDraft,
    records: List<BodyRecord>,
    today: LocalDate,
    decimalSeparator: Char,
    backTitle: String,
    onBack: () -> Unit,
    onOpenDate: () -> Unit,
    onField: (BodyMetric, String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val saveText = stringResource(Res.string.save)
    val count = bodyEntryFilledCount(draft)
    val buttonText = if (count > 0) {
        stringResource(Res.string.body_save_count, count)
    } else {
        saveText
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ScreenHeader(
                title = backTitle,
                onBack = onBack,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = partTitle(draft.part),
                        style = TextStyle(
                            fontFamily = typography.headingFont,
                            fontWeight = FontWeight.W800,
                            fontSize = 42.sp,
                            lineHeight = 42.sp,
                        ),
                        color = colors.text,
                    )
                    DateButton(
                        date = draft.day,
                        today = today,
                        onClick = onOpenDate,
                    )
                    Text(
                        text = stringResource(Res.string.body_fill_hint),
                        modifier = Modifier.fillMaxWidth(),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 16.sp,
                            lineHeight = 21.6.sp,
                        ),
                        color = colors.secondaryText,
                    )
                    Column(modifier = Modifier.fillMaxWidth()) {
                        bodyPartMetrics(draft.part).forEach { metric ->
                            val title = entryMetricName(metric)
                            val text = draft.values[metric].orEmpty()
                            val error = bodyEntryFieldError(text, metric)
                            val previous = bodyPreviousValue(records, metric, draft.day)
                            val unit = unitText(metric.unit)
                            val hint = when {
                                error -> stringResource(Res.string.body_check_number)
                                previous != null -> stringResource(
                                    Res.string.body_was,
                                    "${metricValueText(previous, metric, decimalSeparator)} $unit",
                                )
                                else -> ""
                            }
                            EntryField(
                                metric = metric,
                                title = title,
                                hint = hint,
                                unit = unit,
                                text = text,
                                error = error,
                                onText = { onField(metric, it) },
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
            ) {
                PrimaryButton(
                    text = buttonText,
                    onClick = onSave,
                )
            }
        }
    }
}

@Composable
private fun partTitle(part: BodyPart): String = when (part) {
    BodyPart.COMPOSITION -> stringResource(Res.string.body_composition)
    BodyPart.GIRTH -> stringResource(Res.string.body_girth)
    BodyPart.BASIC -> stringResource(Res.string.body_title)
}

@Composable
internal fun DateButton(
    date: LocalDate,
    today: LocalDate,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val label = when (date) {
        today -> stringResource(Res.string.status_today)
        today.minus(DatePeriod(days = 1)) -> stringResource(Res.string.body_yesterday)
        else -> formatDate(date, today)
    }
    val description = stringResource(Res.string.body_date_description, label)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BybbIcon(
                icon = BybbIconKind.CALENDAR,
                contentDescription = null,
                size = 22.dp,
                color = colors.text,
            )
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
            PathIcon(path = ChevronDownPath, size = 20.dp, color = colors.text)
        }
    }
}

@Composable
private fun PathIcon(
    path: String,
    size: Dp,
    color: Color,
) {
    val parsed = remember(path) { PathParser().parsePathString(path).toPath() }
    Canvas(modifier = Modifier.width(size).height(size)) {
        val scale = this.size.minDimension / 24f
        withTransform({ scale(scale, scale, pivot = Offset.Zero) }) {
            drawPath(
                path = parsed,
                color = color,
                style = Stroke(
                    width = 2.2f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}

@Composable
private fun EntryField(
    metric: BodyMetric,
    title: String,
    hint: String,
    unit: String,
    text: String,
    error: Boolean,
    onText: (String) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    var value by remember {
        mutableStateOf(TextFieldValue(text, selection = TextRange(text.length)))
    }
    var lastExternal by remember { mutableStateOf(text) }
    SideEffect {
        if (text != lastExternal) {
            lastExternal = text
            if (text != value.text) {
                value = TextFieldValue(text, selection = TextRange(text.length))
            }
        }
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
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
                if (hint.isNotEmpty()) {
                    Text(
                        text = hint,
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 13.sp,
                            lineHeight = 17.5.sp,
                        ),
                        color = colors.secondaryText,
                    )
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
                    .bringIntoViewRequester(requester),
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
                            .semantics { contentDescription = title }
                            .onFocusChanged { state ->
                                if (state.isFocused) {
                                    scope.launch { requester.bringIntoView() }
                                }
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.line),
        )
    }
}

@Composable
fun BodyEntryAskSheet(
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    BottomSheet(
        onClose = onClose,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 12.dp,
    ) {
        Text(
            text = stringResource(Res.string.body_ask_title),
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 20.sp,
                lineHeight = 27.sp,
            ),
            color = colors.text,
        )
        PrimaryButton(
            text = stringResource(Res.string.save),
            onClick = onSave,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.field)
                .clickable(role = Role.Button, onClick = onDiscard)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(Res.string.body_discard),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
                textAlign = TextAlign.Center,
            )
        }
    }
}
