package io.github.guluevruslan.bybb.ui.past

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.ui.AppState
import kotlinx.datetime.LocalDate

@Composable
internal fun EditPastPage(
    workout: FinishedWorkout,
    library: ExerciseLibrary,
    language: String,
    today: LocalDate,
    state: AppState,
    controller: PastEditController,
) {
    val editState = editPastState(
        workout = workout,
        library = library,
        language = language,
        today = today,
    )
    val edit = state.pastEdit
    val sheetState = edit?.let {
        pastSheetState(workout, library, language, it.target, it.draft)
    }
    EditPastScreen(
        state = editState,
        sheet = edit,
        sheetState = sheetState,
        onBack = state::back,
        onAddExercise = state::openPicker,
        scrollToEnd = state.pastScrollId,
        onDuration = { controller.openDuration(workout) },
        onSet = { itemId, setId ->
            controller.openSet(workout, library, itemId, setId)
        },
        onAdd = { row -> controller.openAdd(workout, library, row.itemId) },
        onDraft = state::changePastDraft,
        onSave = { controller.save(workout, library) },
        onDelete = { controller.delete(workout) },
        onCloseSheet = state::closePastEdit,
    )
}
