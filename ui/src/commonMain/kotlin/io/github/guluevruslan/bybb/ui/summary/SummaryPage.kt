package io.github.guluevruslan.bybb.ui.summary

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.figure.programFigure
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.ProgramMenu
import io.github.guluevruslan.bybb.ui.WorkoutActions
import io.github.guluevruslan.bybb.ui.common.WriteRunner
import io.github.guluevruslan.bybb.ui.common.hiddenWhen
import io.github.guluevruslan.bybb.ui.components.MenuSheet
import io.github.guluevruslan.bybb.ui.components.TextSheet
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.delete_confirm
import io.github.guluevruslan.bybb.ui.generated.resources.delete_workout
import io.github.guluevruslan.bybb.ui.generated.resources.delete_workout_note
import io.github.guluevruslan.bybb.ui.generated.resources.delete_workout_question
import io.github.guluevruslan.bybb.ui.generated.resources.menu_finished_workout_title
import io.github.guluevruslan.bybb.ui.generated.resources.summary_note_placeholder
import io.github.guluevruslan.bybb.ui.generated.resources.workout_note_title
import io.github.guluevruslan.bybb.ui.home.figureMove
import io.github.guluevruslan.bybb.ui.home.formatDate
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SummaryPage(
    finished: FinishedWorkout,
    best: Map<String, Int>,
    state: AppState,
    library: ExerciseLibrary,
    localeLanguage: String,
    today: LocalDate,
    programList: List<Program>?,
    writeRunner: WriteRunner,
    workoutActions: WorkoutActions,
    onDelete: (String) -> Unit,
) {
    var summaryNoteWasOpen by remember(finished.id) {
        mutableStateOf(state.summaryNoteOpen)
    }
    LaunchedEffect(state.summaryNoteOpen, finished.id) {
        if (state.summaryNoteOpen) {
            summaryNoteWasOpen = true
        } else if (summaryNoteWasOpen) {
            summaryNoteWasOpen = false
            val draft = state.summaryNoteDraft.trim()
            if (draft != finished.note) {
                val workoutId = finished.id
                writeRunner.launch(write = { workoutActions.setNote(workoutId, draft) })
            }
        }
    }
    val fromHistory = state.summaryFromHistory
    val menuOpen = state.menu != ProgramMenu.NONE
    val summaryProgram = finished.programId?.let { id ->
        programList?.firstOrNull { it.id == id }
    }
    val summaryProgramMove = summaryProgram?.let { source ->
        programFigure(
            source.figure,
            source.items.map { item ->
                library.byId(item.exerciseId)?.let { figureMove(it.move) }
            },
        )
    }
    SummaryScreen(
        state = summaryState(
            workout = finished,
            best = best,
            library = library,
            language = localeLanguage,
            today = today,
            fromHistory = fromHistory,
            programMove = summaryProgramMove,
        ),
        onDone = state::goHome,
        onNote = { state.openSummaryNote(finished.note) },
        modifier = Modifier.hiddenWhen(state.summaryNoteOpen || menuOpen),
        onBack = if (fromHistory) state::back else null,
        onMenu = if (fromHistory) state::openProgramMenu else null,
        onEdit = if (fromHistory) state::openEditPast else null,
    )
    if (state.summaryNoteOpen) {
        TextSheet(
            title = stringResource(Res.string.workout_note_title),
            placeholder = stringResource(Res.string.summary_note_placeholder),
            text = state.summaryNoteDraft,
            limit = 1000,
            onText = { state.summaryNoteDraft = it },
            onClose = state::closeSummaryNote,
            onSave = state::closeSummaryNote,
        )
    }
    if (fromHistory && menuOpen) {
        val menuTitle = stringResource(
            Res.string.menu_finished_workout_title,
            finished.name,
            formatDate(finished.date, today),
        )
        val dangerText = stringResource(Res.string.delete_workout)
        val question = stringResource(Res.string.delete_workout_question)
        val note = stringResource(Res.string.delete_workout_note)
        val confirm = stringResource(Res.string.delete_confirm)
        MenuSheet(
            title = menuTitle,
            actions = emptyList(),
            danger = dangerText,
            question = question,
            note = note,
            confirm = confirm,
            asking = state.menu == ProgramMenu.ASK_DELETE,
            onAsk = state::askDelete,
            onConfirm = { onDelete(finished.id) },
            onClose = state::closeMenu,
        )
    }
}
