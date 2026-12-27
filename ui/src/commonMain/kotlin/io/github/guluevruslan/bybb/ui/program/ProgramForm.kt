package io.github.guluevruslan.bybb.ui.program

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.color.fill
import io.github.guluevruslan.bybb.core.color.figureColors as coreFigureColors
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.ColorRow
import io.github.guluevruslan.bybb.ui.components.ColorSheet
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.components.fitTextStyle
import io.github.guluevruslan.bybb.ui.figure.Figure
import io.github.guluevruslan.bybb.ui.figure.FigureColors
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.choose_exercise
import io.github.guluevruslan.bybb.ui.generated.resources.choose_picture
import io.github.guluevruslan.bybb.ui.generated.resources.color_hint
import io.github.guluevruslan.bybb.ui.generated.resources.name
import io.github.guluevruslan.bybb.ui.generated.resources.notify_during_workout_sub
import io.github.guluevruslan.bybb.ui.generated.resources.notify_open_settings
import io.github.guluevruslan.bybb.ui.generated.resources.notify_program_during
import io.github.guluevruslan.bybb.ui.generated.resources.notify_workouts_off_note
import io.github.guluevruslan.bybb.ui.generated.resources.program_name
import io.github.guluevruslan.bybb.ui.settings.SwitchGraphic
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import org.jetbrains.compose.resources.stringResource

private fun ProgramColor.toFormColor(): Color = Color(0xFF000000L or rgb.toLong())

@Composable
internal fun ProgramFormScaffold(
    headerTitle: String,
    onBack: () -> Unit,
    scrollState: ScrollState,
    colorSheet: Boolean,
    selectedColor: ProgramColor,
    onColor: (ProgramColor) -> Unit,
    onColorSheet: (Boolean) -> Unit,
    pictureOpen: Boolean = false,
    pictureContent: (@Composable () -> Unit)? = null,
    button: (@Composable () -> Unit)? = null,
    onViewport: ((LayoutCoordinates) -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .then(if (colorSheet || pictureOpen) Modifier.clearAndSetSemantics {} else Modifier),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ScreenHeader(
                title = headerTitle,
                onBack = onBack,
            )
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val pinButton = maxHeight >= 480.dp
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .then(
                                if (onViewport != null) {
                                    Modifier.onGloballyPositioned { onViewport(it) }
                                } else {
                                    Modifier
                                },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            content()
                        }
                        if (button != null && !pinButton) {
                            button()
                        }
                    }
                    if (button != null && pinButton) {
                        button()
                    }
                }
            }
        }
        if (colorSheet) {
            ColorSheet(
                selected = selectedColor,
                onSelect = { color ->
                    onColor(color)
                    onColorSheet(false)
                },
                onClose = { onColorSheet(false) },
            )
        }
        if (pictureOpen && pictureContent != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background),
            ) {
                pictureContent()
            }
        }
    }
}

@Composable
internal fun ProgramFormTitle(text: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = TextStyle(
            fontFamily = typography.headingFont,
            fontWeight = FontWeight.W800,
            fontSize = 42.sp,
            lineHeight = 42.sp,
        ),
        color = colors.text,
    )
}

internal fun cleanProgramName(raw: String): String =
    raw.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')

private fun cleanProgramNameOffset(raw: String, offset: Int): Int {
    val limit = offset.coerceIn(0, raw.length)
    var index = 0
    var cleaned = 0
    while (index < limit) {
        if (raw[index] == '\r' && index + 1 < raw.length && raw[index + 1] == '\n') {
            cleaned += 1
            index += 2
        } else {
            cleaned += 1
            index += 1
        }
    }
    return cleaned
}

@Composable
internal fun ProgramNameCard(
    name: String,
    onName: (String) -> Unit,
    color: ProgramColor,
    move: FigureMove,
    onPicture: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val dark = colors == DarkBybbColors
    val palette = coreFigureColors(color)
    val textColor = palette.text.toFormColor()
    val figureColors = FigureColors(
        body = palette.body.toFormColor(),
        far = palette.far.toFormColor(),
        accent = palette.accent.toFormColor(),
        plate = palette.plate.toFormColor(),
    )
    val placeholder = stringResource(Res.string.name)
    val description = stringResource(Res.string.program_name)
    val choosePicture = stringResource(Res.string.choose_picture)
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    var value by remember {
        mutableStateOf(TextFieldValue(name, selection = TextRange(name.length)))
    }
    var lastExternal by remember { mutableStateOf(name) }

    SideEffect {
        if (name != lastExternal) {
            lastExternal = name
            if (name != value.text) {
                value = TextFieldValue(name, selection = TextRange(name.length))
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(color.fill(dark).toFormColor())
            .pointerInput(keyboardController) {
                detectTapGestures {
                    value = value.copy(
                        selection = TextRange(value.text.length),
                        composition = null,
                    )
                    focusRequester.requestFocus()
                    keyboardController?.show()
                }
            }
            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val widthPx = constraints.maxWidth
            val textMeasurer = rememberTextMeasurer()
            val baseStyle = remember(typography) {
                TextStyle(
                    fontFamily = typography.headingFont,
                    fontWeight = FontWeight.W800,
                    lineHeight = 1.em,
                )
            }
            val fitted = remember(value.text, widthPx, baseStyle, textMeasurer) {
                fitTextStyle(
                    textMeasurer = textMeasurer,
                    text = value.text,
                    widthPx = widthPx,
                    maxHeightPx = Int.MAX_VALUE,
                    style = baseStyle,
                    minFontSize = 24.sp,
                    maxFontSize = 40.sp,
                    maxLines = Int.MAX_VALUE,
                    keepWordsWhole = true,
                )
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                BasicTextField(
                    value = value,
                    onValueChange = { newValue ->
                        val previous = value.text
                        val cleaned = cleanProgramName(newValue.text)
                        val next = if (cleaned == newValue.text) {
                            newValue
                        } else {
                            newValue.copy(
                                text = cleaned,
                                selection = TextRange(
                                    cleanProgramNameOffset(newValue.text, newValue.selection.start),
                                    cleanProgramNameOffset(newValue.text, newValue.selection.end),
                                ),
                                composition = null,
                            )
                        }
                        value = next
                        if (cleaned != previous) onName(cleaned)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { focused = it.isFocused }
                        .semantics { contentDescription = description },
                    textStyle = fitted.style.copy(color = textColor),
                    singleLine = false,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    cursorBrush = SolidColor(textColor),
                    decorationBox = { innerTextField ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (value.text.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    modifier = Modifier.fillMaxWidth(),
                                    style = fitted.style,
                                    color = textColor.copy(alpha = 0.7f),
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(textColor.copy(alpha = if (focused) 1f else 0.45f)),
                )
            }
        }
        Box(
            modifier = Modifier
                .width(110.dp)
                .height(100.dp)
                .clickable(role = Role.Button) {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    onPicture()
                }
                .semantics { contentDescription = choosePicture },
            contentAlignment = Alignment.Center,
        ) {
            Figure(
                move = move,
                colors = figureColors,
                animated = false,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(palette.text.toFormColor()),
                contentAlignment = Alignment.Center,
            ) {
                BybbIcon(
                    icon = BybbIconKind.PEN,
                    contentDescription = null,
                    size = 14.dp,
                    color = color.fill(dark).toFormColor(),
                )
            }
        }
    }
}

@Composable
internal fun ProgramColorBlock(
    selected: ProgramColor,
    onSelect: (ProgramColor) -> Unit,
    onMore: () -> Unit,
    showHint: Boolean = true,
) {
    val colors = BybbTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ColorRow(
            selected = selected,
            onSelect = onSelect,
            onMore = onMore,
        )
        if (showHint) {
            Text(
                text = stringResource(Res.string.color_hint),
                style = TextStyle(
                    fontFamily = BybbTheme.typography.bodyFont,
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
internal fun ProgramChooseButton(onClick: () -> Unit) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val shape = RoundedCornerShape(18.dp)
    val borderColor = colors.secondaryText.copy(alpha = 0.5f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .clip(shape)
            .drawBehind {
                drawRoundRect(
                    color = borderColor,
                    cornerRadius = CornerRadius(18.dp.toPx()),
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(6.dp.toPx(), 5.dp.toPx()),
                        ),
                    ),
                )
            }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BybbIcon(
                icon = BybbIconKind.PLUS,
                contentDescription = null,
                size = 24.dp,
                color = colors.primaryText,
            )
            Text(
                text = stringResource(Res.string.choose_exercise),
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
internal fun ProgramNotifyRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    showNote: Boolean,
    onOpenNotificationSettings: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.field)
                .toggleable(
                    value = checked,
                    role = Role.Switch,
                    onValueChange = onCheckedChange,
                )
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(Res.string.notify_program_during),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W600,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.text,
                )
                Text(
                    text = stringResource(Res.string.notify_during_workout_sub),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
            }
            SwitchGraphic(checked = checked)
        }
        if (showNote) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(Res.string.notify_workouts_off_note),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
                TextAction(
                    text = stringResource(Res.string.notify_open_settings),
                    icon = BybbIconKind.GEAR,
                    onClick = onOpenNotificationSettings,
                )
            }
        }
    }
}
