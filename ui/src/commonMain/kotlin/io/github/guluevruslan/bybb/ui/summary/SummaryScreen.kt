package io.github.guluevruslan.bybb.ui.summary

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.color.figureColors as coreFigureColors
import io.github.guluevruslan.bybb.core.color.fill
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.EditPill
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.fitTextStyle
import io.github.guluevruslan.bybb.ui.figure.Figure
import io.github.guluevruslan.bybb.ui.figure.FigureColors
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.history
import io.github.guluevruslan.bybb.ui.generated.resources.note_none
import io.github.guluevruslan.bybb.ui.generated.resources.summary_done
import io.github.guluevruslan.bybb.ui.generated.resources.summary_done_section
import io.github.guluevruslan.bybb.ui.generated.resources.summary_kg_lifted
import io.github.guluevruslan.bybb.ui.generated.resources.summary_records
import io.github.guluevruslan.bybb.ui.generated.resources.workout_note_row
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import io.github.guluevruslan.bybb.ui.workout.weightUnitLabel
import org.jetbrains.compose.resources.stringResource

private fun ProgramColor.toColor(): Color = Color(0xFF000000L or rgb.toLong())

@Composable
fun SummaryScreen(
    state: SummaryState,
    onDone: () -> Unit,
    onNote: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val low = maxHeight < 480.dp
            val contentWidth = if (low) 760.dp else 600.dp
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (low) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = contentWidth)
                                .fillMaxWidth(),
                        ) {
                            SummaryHeader(state, onBack, onMenu)
                            SummaryContent(state, onNote, onEdit)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = contentWidth)
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        SummaryHeader(state, onBack, onMenu)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            SummaryContent(state, onNote, onEdit)
                            if (state.past) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .windowInsetsPadding(
                                            WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom),
                                        ),
                                )
                            }
                        }
                    }
                }
                if (!state.past) {
                    PrimaryButton(
                        text = stringResource(Res.string.summary_done),
                        onClick = onDone,
                        background = colors.text,
                        textColor = colors.background,
                        modifier = Modifier
                            .widthIn(max = contentWidth)
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                            )
                            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryHeader(
    state: SummaryState,
    onBack: (() -> Unit)?,
    onMenu: (() -> Unit)?,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val dark = colors == DarkBybbColors
    val palette = coreFigureColors(state.color)
    val background = state.color.fill(dark).toColor()
    val textColor = palette.text.toColor()
    val figureColors = FigureColors(
        body = palette.body.toColor(),
        far = palette.far.toColor(),
        accent = palette.accent.toColor(),
        plate = palette.plate.toColor(),
    )
    val whenStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W600,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        color = textColor,
    )
    val titleStyle = TextStyle(
        fontFamily = typography.headingFont,
        fontWeight = FontWeight.W800,
        fontSize = 52.sp,
        lineHeight = 48.sp,
        color = textColor,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .statusBarsPadding(),
    ) {
        if (state.past && onBack != null) {
            ScreenHeader(
                title = stringResource(Res.string.history),
                onBack = onBack,
                onMenu = onMenu,
                color = textColor,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = if (state.past) 4.dp else 24.dp,
                    bottom = 18.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = state.whenText,
                        style = whenStyle,
                    )
                    Text(
                        text = state.name,
                        style = titleStyle,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val figure = state.figure
                if (figure != null) {
                    Figure(
                        move = figure,
                        colors = figureColors,
                        animated = false,
                        modifier = Modifier.size(130.dp),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SummaryFigureNumber(
                    value = state.number,
                    label = state.numberLabel,
                    color = textColor,
                    modifier = Modifier.weight(1f),
                )
                val kg = state.kg
                if (kg != null) {
                    SummaryFigureNumber(
                        value = kg,
                        label = stringResource(
                            Res.string.summary_kg_lifted,
                            weightUnitLabel(),
                        ),
                        color = textColor,
                        modifier = Modifier.weight(1f),
                    )
                }
                SummaryFigureNumber(
                    value = state.minutes,
                    label = state.minutesLabel,
                    color = textColor,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SummaryFigureNumber(
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val typography = BybbTheme.typography
    val textMeasurer = rememberTextMeasurer()
    val numberHeight = with(LocalDensity.current) { 40.sp.toDp() }
    val numberStyle = remember(typography) {
        TextStyle(
            fontFamily = typography.headingFont,
            fontWeight = FontWeight.W800,
            lineHeight = 1.em,
        )
    }
    Column(modifier = modifier) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(numberHeight),
            contentAlignment = Alignment.BottomStart,
        ) {
            val widthPx = constraints.maxWidth.coerceAtLeast(1)
            val fitted = remember(value, widthPx, numberStyle, textMeasurer) {
                fitTextStyle(
                    textMeasurer = textMeasurer,
                    text = value,
                    widthPx = widthPx,
                    maxHeightPx = Int.MAX_VALUE / 2,
                    style = numberStyle.copy(lineHeight = TextUnit.Unspecified),
                    minFontSize = 10.sp,
                    maxFontSize = 40.sp,
                    maxLines = 1,
                    keepWordsWhole = false,
                )
            }
            BasicText(
                text = value,
                style = fitted.style.copy(color = color, lineHeight = 1.em),
                maxLines = 1,
                softWrap = false,
            )
        }
        Text(
            text = label,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                color = color,
            ),
        )
    }
}

@Composable
private fun SummaryContent(
    state: SummaryState,
    onNote: () -> Unit,
    onEdit: (() -> Unit)?,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.records.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.primaryFill)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(Res.string.summary_records),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W700,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = Color.White,
                )
                state.records.forEach { line ->
                    Text(
                        text = line,
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                        ),
                        color = Color.White,
                    )
                }
            }
        }
        if (state.rows.isNotEmpty() || (state.past && onEdit != null)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.summary_done_section),
                        modifier = Modifier.weight(1f),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W700,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                        ),
                        color = colors.text,
                    )
                    if (state.past && onEdit != null) {
                        EditPill(onClick = onEdit)
                    }
                }
                state.rows.forEach { row ->
                    SummaryRowItem(row)
                }
            }
        }
        SummaryNoteRow(state.note, onNote)
    }
}

@Composable
private fun SummaryRowItem(row: SummaryRow) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = row.name,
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
                text = row.result,
                modifier = Modifier.weight(1f),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.secondaryText,
                textAlign = TextAlign.End,
            )
        }
        HorizontalDivider(color = colors.line, thickness = 1.dp)
    }
}

@Composable
private fun SummaryNoteRow(note: String, onNote: () -> Unit) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onNote)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.workout_note_row),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
            Text(
                text = note.ifEmpty { stringResource(Res.string.note_none) },
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.secondaryText,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
            )
        }
        BybbIcon(
            icon = BybbIconKind.NEXT,
            contentDescription = null,
            size = 22.dp,
            color = colors.text,
        )
    }
}
