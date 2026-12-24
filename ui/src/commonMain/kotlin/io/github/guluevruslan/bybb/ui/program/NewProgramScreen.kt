package io.github.guluevruslan.bybb.ui.program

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.color.figureColors as coreFigureColors
import io.github.guluevruslan.bybb.core.color.fill
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.BybbTextField
import io.github.guluevruslan.bybb.ui.components.ColorRow
import io.github.guluevruslan.bybb.ui.components.ColorSheet
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.figure.Figure
import io.github.guluevruslan.bybb.ui.figure.FigureColors
import io.github.guluevruslan.bybb.ui.figure.FigureMove
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.add_more
import io.github.guluevruslan.bybb.ui.generated.resources.choose_exercise
import io.github.guluevruslan.bybb.ui.generated.resources.color_hint
import io.github.guluevruslan.bybb.ui.generated.resources.create_program
import io.github.guluevruslan.bybb.ui.generated.resources.enter_name
import io.github.guluevruslan.bybb.ui.generated.resources.exercises_section
import io.github.guluevruslan.bybb.ui.generated.resources.name
import io.github.guluevruslan.bybb.ui.generated.resources.name_placeholder
import io.github.guluevruslan.bybb.ui.generated.resources.new_program
import io.github.guluevruslan.bybb.ui.generated.resources.schedule
import io.github.guluevruslan.bybb.ui.generated.resources.schedule_placeholder
import io.github.guluevruslan.bybb.ui.generated.resources.title_workouts
import io.github.guluevruslan.bybb.ui.generated.resources.untitled
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import org.jetbrains.compose.resources.stringResource

private fun ProgramColor.toComposeColor(): Color = Color(0xFF000000L or rgb.toLong())

@Composable
fun NewProgramScreen(
    state: NewProgramState,
    onBack: () -> Unit,
    onName: (String) -> Unit,
    onColor: (ProgramColor) -> Unit,
    onColorSheet: (Boolean) -> Unit,
    onSchedule: () -> Unit,
    onAddItem: () -> Unit,
    onItem: (String) -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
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
                .then(if (state.colorSheet) Modifier.clearAndSetSemantics {} else Modifier),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ScreenHeader(
                title = stringResource(Res.string.title_workouts),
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
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            ScreenTitle()
                            PreviewCard(state)
                            BybbTextField(
                                value = state.name,
                                onValueChange = onName,
                                placeholder = stringResource(Res.string.name_placeholder),
                                label = stringResource(Res.string.name),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ColorRow(
                                    selected = state.color,
                                    onSelect = onColor,
                                    onMore = { onColorSheet(true) },
                                )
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
                            ScheduleRow(
                                text = state.scheduleText ?: stringResource(Res.string.schedule_placeholder),
                                onClick = onSchedule,
                            )
                            ExercisesSection(
                                items = state.items,
                                onAddItem = onAddItem,
                                onItem = onItem,
                            )
                        }
                        if (!pinButton) {
                            CreateButton(state, onCreate)
                        }
                    }
                    if (pinButton) {
                        CreateButton(state, onCreate)
                    }
                }
            }
        }
        if (state.colorSheet) {
            ColorSheet(
                selected = state.color,
                onSelect = { color ->
                    onColor(color)
                    onColorSheet(false)
                },
                onClose = { onColorSheet(false) },
            )
        }
    }
}

@Composable
private fun CreateButton(
    state: NewProgramState,
    onCreate: () -> Unit,
) {
    PrimaryButton(
        text = stringResource(Res.string.create_program),
        onClick = { if (state.canCreate) onCreate() },
        enabled = state.canCreate,
        hint = if (state.canCreate) null else stringResource(Res.string.enter_name),
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
    )
}

@Composable
private fun ScreenTitle() {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = stringResource(Res.string.new_program),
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

@Composable
private fun PreviewCard(state: NewProgramState) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val dark = colors == DarkBybbColors
    val palette = coreFigureColors(state.color)
    val figureColors = FigureColors(
        body = palette.body.toComposeColor(),
        far = palette.far.toComposeColor(),
        accent = palette.accent.toComposeColor(),
        plate = palette.plate.toComposeColor(),
    )
    val title = state.name.trim().ifEmpty { stringResource(Res.string.untitled) }
    val move = state.items.firstOrNull()?.move ?: FigureMove.PRESS
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(state.color.fill(dark).toComposeColor())
            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = typography.headingFont,
                fontWeight = FontWeight.W800,
                fontSize = 40.sp,
                lineHeight = 40.sp,
            ),
            color = palette.text.toComposeColor().copy(alpha = if (state.canCreate) 1f else 0.6f),
        )
        Figure(
            move = move,
            colors = figureColors,
            animated = false,
            modifier = Modifier
                .width(110.dp)
                .height(100.dp),
        )
    }
}

@Composable
private fun ScheduleRow(
    text: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 62.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.schedule),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
            Text(
                text = text,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.secondaryText,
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

@Composable
private fun ExercisesSection(
    items: List<NewProgramItem>,
    onAddItem: () -> Unit,
    onItem: (String) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.exercises_section),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 15.sp,
                lineHeight = 20.sp,
            ),
            color = colors.text,
        )
        if (items.isEmpty()) {
            ChooseButton(onClick = onAddItem)
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEach { item ->
                    ItemRow(
                        item = item,
                        onClick = { onItem(item.id) },
                    )
                }
                TextAction(
                    text = stringResource(Res.string.add_more),
                    icon = BybbIconKind.PLUS,
                    onClick = onAddItem,
                )
            }
        }
    }
}

@Composable
private fun ChooseButton(onClick: () -> Unit) {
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
private fun ItemRow(
    item: NewProgramItem,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.field)
                    .padding(4.dp),
            ) {
                Figure(
                    move = item.move,
                    colors = FigureColors(
                        body = colors.text,
                        far = colors.figureFar,
                        accent = colors.workingMuscle,
                        plate = colors.restTimer,
                    ),
                    animated = false,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W600,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.text,
                )
                Text(
                    text = item.details,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
            }
            BybbIcon(
                icon = BybbIconKind.NEXT,
                contentDescription = null,
                size = 22.dp,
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
