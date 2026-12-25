package io.github.guluevruslan.bybb.ui.body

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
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
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_basic
import io.github.guluevruslan.bybb.ui.generated.resources.body_composition
import io.github.guluevruslan.bybb.ui.generated.resources.body_done
import io.github.guluevruslan.bybb.ui.generated.resources.body_empty_composition
import io.github.guluevruslan.bybb.ui.generated.resources.body_empty_girth
import io.github.guluevruslan.bybb.ui.generated.resources.body_girth
import io.github.guluevruslan.bybb.ui.generated.resources.body_record
import io.github.guluevruslan.bybb.ui.generated.resources.body_record_description
import io.github.guluevruslan.bybb.ui.generated.resources.body_sex
import io.github.guluevruslan.bybb.ui.generated.resources.body_sex_female
import io.github.guluevruslan.bybb.ui.generated.resources.body_sex_male
import io.github.guluevruslan.bybb.ui.generated.resources.body_sex_none
import io.github.guluevruslan.bybb.ui.generated.resources.body_sex_why
import io.github.guluevruslan.bybb.ui.generated.resources.body_title
import io.github.guluevruslan.bybb.ui.generated.resources.save
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun BodyScreen(
    state: BodyState,
    backTitle: String,
    onBack: () -> Unit,
    onSex: () -> Unit,
    onBirthDate: () -> Unit,
    onHeight: () -> Unit,
    onWeight: () -> Unit,
    onMetric: (BodyMetric) -> Unit,
    onRecord: (BodyPart) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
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
                    Text(
                        text = stringResource(Res.string.body_title),
                        style = TextStyle(
                            fontFamily = typography.headingFont,
                            fontWeight = FontWeight.W800,
                            fontSize = 42.sp,
                            lineHeight = 42.sp,
                        ),
                        color = colors.text,
                    )
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SectionTitle(stringResource(Res.string.body_basic))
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
                            onClick = onWeight,
                        )
                    }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader(
                            title = stringResource(Res.string.body_composition),
                            onRecord = { onRecord(BodyPart.COMPOSITION) },
                        )
                        if (state.compositionEmpty) {
                            EmptyPartText(stringResource(Res.string.body_empty_composition))
                        } else {
                            state.composition.forEach { row ->
                                BodyValueRow(
                                    row = row,
                                    onClick = { row.metric?.let(onMetric) },
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader(
                            title = stringResource(Res.string.body_girth),
                            onRecord = { onRecord(BodyPart.GIRTH) },
                        )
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

@Composable
private fun SectionTitle(text: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = text,
        modifier = Modifier.padding(vertical = 6.dp),
        style = TextStyle(
            fontFamily = typography.bodyFont,
            fontWeight = FontWeight.W700,
            fontSize = 18.sp,
            lineHeight = 24.3.sp,
        ),
        color = colors.text,
    )
}

@Composable
private fun SectionHeader(
    title: String,
    onRecord: () -> Unit,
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
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 18.sp,
                lineHeight = 24.3.sp,
            ),
            color = colors.text,
        )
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

@Composable
private fun BodySheetTitle(title: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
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
}

@Composable
fun BodySexSheet(
    draft: BodySheetState,
    onDraft: (BodySheetState) -> Unit,
    onDone: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val options = listOf(
        Sex.FEMALE to stringResource(Res.string.body_sex_female),
        Sex.MALE to stringResource(Res.string.body_sex_male),
        null to stringResource(Res.string.body_sex_none),
    )
    BottomSheet(
        onClose = onClose,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 12.dp,
    ) {
        BodySheetTitle(stringResource(Res.string.body_sex))
        Column(modifier = Modifier.fillMaxWidth()) {
            options.forEach { (value, label) ->
                val selected = draft.sex == value
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = { onDraft(draft.copy(sex = value)) },
                            )
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(22.dp)
                                .border(
                                    width = if (selected) 7.dp else 2.dp,
                                    color = if (selected) colors.primaryFill else colors.line,
                                    shape = CircleShape,
                                ),
                        )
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
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.line),
                    )
                }
            }
        }
        Text(
            text = stringResource(Res.string.body_sex_why),
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.secondaryText,
        )
        PrimaryButton(
            text = stringResource(Res.string.body_done),
            onClick = onDone,
        )
    }
}

@Composable
fun BodyNumberSheet(
    title: String,
    text: String,
    unit: String?,
    hint: String?,
    error: String?,
    fieldWidth: Dp,
    keyboardType: KeyboardType,
    clean: (String) -> String,
    onText: (String) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val textStyle = TextStyle(
        fontFamily = typography.headingFont,
        fontWeight = FontWeight.W800,
        fontSize = 56.sp,
        lineHeight = 56.sp,
    )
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
    BottomSheet(
        onClose = onClose,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 12.dp,
    ) {
        BodySheetTitle(title)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BasicTextField(
                    value = value,
                    onValueChange = { raw ->
                        val cleaned = clean(raw.text)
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
                        .width(fieldWidth)
                        .height(64.dp)
                        .semantics { contentDescription = title },
                    textStyle = textStyle.copy(
                        color = colors.text,
                        textAlign = TextAlign.Center,
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    cursorBrush = SolidColor(colors.primaryText),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            innerTextField()
                        }
                    },
                )
                Box(
                    modifier = Modifier
                        .width(fieldWidth)
                        .height(2.dp)
                        .background(if (error != null) colors.destructiveText else colors.secondaryText),
                )
            }
            if (unit != null) {
                Text(
                    text = unit,
                    modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W700,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.text,
                )
            }
        }
        if (hint != null) {
            Text(
                text = hint,
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.secondaryText,
            )
        }
        if (error != null) {
            Text(
                text = error,
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W500,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.destructiveText,
            )
        }
        PrimaryButton(
            text = stringResource(Res.string.save),
            onClick = onSave,
        )
    }
}
