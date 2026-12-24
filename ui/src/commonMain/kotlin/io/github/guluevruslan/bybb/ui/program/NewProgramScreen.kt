package io.github.guluevruslan.bybb.ui.program

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.BybbTextField
import io.github.guluevruslan.bybb.ui.components.ItemRow
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ScheduleRow
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.figure.FigureMove
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.add_more
import io.github.guluevruslan.bybb.ui.generated.resources.create_program
import io.github.guluevruslan.bybb.ui.generated.resources.enter_name
import io.github.guluevruslan.bybb.ui.generated.resources.exercises_section
import io.github.guluevruslan.bybb.ui.generated.resources.name
import io.github.guluevruslan.bybb.ui.generated.resources.name_placeholder
import io.github.guluevruslan.bybb.ui.generated.resources.new_program
import io.github.guluevruslan.bybb.ui.generated.resources.schedule_placeholder
import io.github.guluevruslan.bybb.ui.generated.resources.title_workouts
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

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
    ProgramFormScaffold(
        headerTitle = stringResource(Res.string.title_workouts),
        onBack = onBack,
        scrollState = rememberScrollState(),
        colorSheet = state.colorSheet,
        selectedColor = state.color,
        onColor = onColor,
        onColorSheet = onColorSheet,
        button = {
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
        },
        modifier = modifier,
        content = {
            ProgramFormTitle(stringResource(Res.string.new_program))
            ProgramPreviewCard(
                name = state.name,
                color = state.color,
                move = state.items.firstOrNull()?.move ?: FigureMove.PRESS,
                enabled = state.canCreate,
            )
            BybbTextField(
                value = state.name,
                onValueChange = onName,
                placeholder = stringResource(Res.string.name_placeholder),
                label = stringResource(Res.string.name),
            )
            ProgramColorBlock(
                selected = state.color,
                onSelect = onColor,
                onMore = { onColorSheet(true) },
            )
            ScheduleRow(
                text = state.scheduleText ?: stringResource(Res.string.schedule_placeholder),
                onClick = onSchedule,
            )
            ExercisesSection(
                items = state.items,
                onAddItem = onAddItem,
                onItem = onItem,
            )
        },
    )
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
            ProgramChooseButton(onClick = onAddItem)
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEach { item ->
                    ItemRow(
                        name = item.name,
                        details = item.details,
                        move = item.move,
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
