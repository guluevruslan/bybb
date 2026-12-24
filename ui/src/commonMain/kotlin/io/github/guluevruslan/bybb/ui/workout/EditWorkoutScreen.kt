package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ReorderList
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.components.TextSheet
import io.github.guluevruslan.bybb.ui.components.TimeSheet
import io.github.guluevruslan.bybb.ui.components.TimeSheetKind
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.edit_workout
import io.github.guluevruslan.bybb.ui.generated.resources.exercise_or_activity
import io.github.guluevruslan.bybb.ui.generated.resources.exercises_section
import io.github.guluevruslan.bybb.ui.generated.resources.note_none
import io.github.guluevruslan.bybb.ui.generated.resources.reorder_hint
import io.github.guluevruslan.bybb.ui.generated.resources.start_in_future
import io.github.guluevruslan.bybb.ui.generated.resources.start_time_title
import io.github.guluevruslan.bybb.ui.generated.resources.time_sheet_done
import io.github.guluevruslan.bybb.ui.generated.resources.workout_note_placeholder
import io.github.guluevruslan.bybb.ui.generated.resources.workout_note_row
import io.github.guluevruslan.bybb.ui.generated.resources.workout_note_title
import io.github.guluevruslan.bybb.ui.generated.resources.workout_start
import io.github.guluevruslan.bybb.ui.program.ProgramFormScaffold
import io.github.guluevruslan.bybb.ui.program.ProgramFormTitle
import io.github.guluevruslan.bybb.ui.schedule.clockText
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun EditWorkoutScreen(
    state: EditWorkoutState,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onStartDone: (hour: Int, minute: Int) -> Unit,
    onStartCancel: () -> Unit,
    onNote: () -> Unit,
    onNoteDraft: (String) -> Unit,
    onNoteClose: () -> Unit,
    onMoveItem: (id: String, delta: Int) -> Unit,
    onRemove: (String) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val scrollState = rememberScrollState()
    var viewport by remember { mutableStateOf<LayoutCoordinates?>(null) }
    Box(modifier = modifier) {
        ProgramFormScaffold(
            headerTitle = state.name,
            onBack = onBack,
            scrollState = scrollState,
            colorSheet = false,
            selectedColor = ProgramColor.MAIN.first(),
            onColor = {},
            onColorSheet = {},
            button = {
                PrimaryButton(
                    text = stringResource(Res.string.time_sheet_done),
                    onClick = onBack,
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
                )
            },
            onViewport = { viewport = it },
            modifier = if (state.startSheet || state.noteOpen) {
                Modifier.clearAndSetSemantics {}
            } else {
                Modifier
            },
            content = {
                ProgramFormTitle(stringResource(Res.string.edit_workout))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    EditWorkoutRow(
                        title = stringResource(Res.string.workout_start),
                        value = clockText(state.startTime.hour * 60 + state.startTime.minute),
                        onClick = onStart,
                    )
                    EditWorkoutRow(
                        title = stringResource(Res.string.workout_note_row),
                        value = state.note.ifEmpty { stringResource(Res.string.note_none) },
                        onClick = onNote,
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(if (state.items.isEmpty()) 8.dp else 4.dp),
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
                    if (state.items.size > 1) {
                        Text(
                            text = stringResource(Res.string.reorder_hint),
                            style = TextStyle(
                                fontFamily = typography.bodyFont,
                                fontWeight = FontWeight.W400,
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                            ),
                            color = colors.secondaryText,
                        )
                    }
                    if (state.items.isNotEmpty()) {
                        ReorderList(
                            items = state.items,
                            onMove = { from, to ->
                                state.items.getOrNull(from)?.let { onMoveItem(it.id, to - from) }
                            },
                            onRemove = onRemove,
                            scrollState = scrollState,
                            viewport = { viewport },
                            modifier = Modifier.fillMaxWidth(),
                            onMoveItem = onMoveItem,
                        )
                    }
                    TextAction(
                        text = stringResource(Res.string.exercise_or_activity),
                        icon = BybbIconKind.PLUS,
                        onClick = onAdd,
                    )
                }
            },
        )
        if (state.startSheet) {
            TimeSheet(
                title = stringResource(Res.string.start_time_title),
                first = state.startTime.hour,
                second = state.startTime.minute,
                kind = TimeSheetKind.CLOCK,
                onCancel = onStartCancel,
                onDone = { hour, minute, _ -> onStartDone(hour, minute) },
                errorText = if (state.startError) stringResource(Res.string.start_in_future) else null,
            )
        }
        if (state.noteOpen) {
            TextSheet(
                title = stringResource(Res.string.workout_note_title),
                placeholder = stringResource(Res.string.workout_note_placeholder),
                text = state.noteDraft,
                limit = 1000,
                onText = onNoteDraft,
                onClose = onNoteClose,
                onSave = onNoteClose,
            )
        }
    }
}

@Composable
private fun EditWorkoutRow(
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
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
            Text(
                text = value,
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.secondaryText,
                maxLines = 1,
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
