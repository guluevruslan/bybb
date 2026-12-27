package io.github.guluevruslan.bybb.ui.body

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.fitTextStyle
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_basic
import io.github.guluevruslan.bybb.ui.generated.resources.body_composition
import io.github.guluevruslan.bybb.ui.generated.resources.body_empty_composition
import io.github.guluevruslan.bybb.ui.generated.resources.body_empty_girth
import io.github.guluevruslan.bybb.ui.generated.resources.body_girth
import io.github.guluevruslan.bybb.ui.generated.resources.body_record
import io.github.guluevruslan.bybb.ui.generated.resources.body_record_description
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.workout.weightUnitDescription
import org.jetbrains.compose.resources.stringResource

@Composable
fun BodyPartScreen(
    part: BodyPart,
    state: BodyPartState,
    backTitle: String,
    onBack: () -> Unit,
    onSex: () -> Unit,
    onBirthDate: () -> Unit,
    onHeight: () -> Unit,
    onMetric: (BodyMetric) -> Unit,
    onRecord: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val title = when (part) {
        BodyPart.BASIC -> stringResource(Res.string.body_basic)
        BodyPart.COMPOSITION -> stringResource(Res.string.body_composition)
        BodyPart.GIRTH -> stringResource(Res.string.body_girth)
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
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
                        .padding(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (part == BodyPart.BASIC) {
                        Text(
                            text = title,
                            style = TextStyle(
                                fontFamily = typography.headingFont,
                                fontWeight = FontWeight.W800,
                                fontSize = 42.sp,
                                lineHeight = 42.sp,
                            ),
                            color = colors.text,
                        )
                    } else {
                        PartTitleRow(
                            title = title,
                            onRecord = onRecord,
                        )
                    }
                    when (part) {
                        BodyPart.BASIC -> Column(modifier = Modifier.fillMaxWidth()) {
                            BodyValueRow(
                                row = state.sex,
                                onClick = onSex,
                            )
                            BodyValueRow(
                                row = state.birthDate,
                                onClick = onBirthDate,
                            )
                            BodyValueRow(
                                row = state.height,
                                onClick = onHeight,
                            )
                            BodyValueRow(
                                row = state.weight,
                                onClick = { onMetric(BodyMetric.WEIGHT) },
                            )
                        }

                        BodyPart.COMPOSITION -> Column(modifier = Modifier.fillMaxWidth()) {
                            if (state.compositionEmpty) {
                                EmptyPartText(
                                    stringResource(
                                        Res.string.body_empty_composition,
                                        weightUnitDescription(),
                                    ),
                                )
                            } else {
                                state.composition.forEach { row ->
                                    BodyValueRow(
                                        row = row,
                                        onClick = { row.metric?.let(onMetric) },
                                    )
                                }
                            }
                        }

                        BodyPart.GIRTH -> Column(modifier = Modifier.fillMaxWidth()) {
                            if (state.girthEmpty) {
                                EmptyPartText(stringResource(Res.string.body_empty_girth))
                            } else {
                                state.girth.forEach { row ->
                                    BodyValueRow(
                                        row = row,
                                        onClick = { row.metric?.let(onMetric) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PartTitleRow(
    title: String,
    onRecord: (() -> Unit)?,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val record = stringResource(Res.string.body_record)
    val description = stringResource(Res.string.body_record_description, title)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FittedPartTitle(
            text = title,
            modifier = Modifier.weight(1f),
        )
        if (onRecord != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onRecord)
                    .semantics { contentDescription = description }
                    .padding(start = 16.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(
                    text = record,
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
}

/** A 42 sp maximum part title that shrinks to stay on one line without being cut. */
@Composable
private fun FittedPartTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val measurer = rememberTextMeasurer()
    val base = TextStyle(
        fontFamily = typography.headingFont,
        fontWeight = FontWeight.W800,
        fontSize = 42.sp,
        lineHeight = 42.sp,
    )
    BoxWithConstraints(modifier = modifier) {
        val widthPx = constraints.maxWidth
        val fitted = remember(text, widthPx) {
            if (widthPx <= 0) {
                base
            } else {
                fitTextStyle(
                    textMeasurer = measurer,
                    text = text,
                    widthPx = widthPx,
                    maxHeightPx = Int.MAX_VALUE,
                    style = base,
                    minFontSize = 8.sp,
                    maxFontSize = 42.sp,
                    maxLines = 1,
                    keepWordsWhole = false,
                ).style.let { style -> style.copy(lineHeight = style.fontSize) }
            }
        }
        Text(
            text = text,
            style = fitted,
            color = colors.text,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun EmptyPartText(text: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        style = TextStyle(
            fontFamily = typography.bodyFont,
            fontWeight = FontWeight.W400,
            fontSize = 16.sp,
            lineHeight = 21.6.sp,
        ),
        color = colors.secondaryText,
    )
}

@Composable
private fun BodyValueRow(
    row: BodyRow,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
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
                if (row.subtitle.isNotEmpty()) {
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
            }
            Text(
                text = row.value,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = if (row.link) colors.primaryText else colors.text,
            )
            BybbIcon(
                icon = BybbIconKind.NEXT,
                contentDescription = null,
                size = 20.dp,
                color = colors.text,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.line),
        )
    }
}
