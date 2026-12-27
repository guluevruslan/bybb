package io.github.guluevruslan.bybb.ui.picker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.common.hiddenWhen
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.edit_program
import io.github.guluevruslan.bybb.ui.generated.resources.edit_workout
import io.github.guluevruslan.bybb.ui.generated.resources.new_program
import io.github.guluevruslan.bybb.ui.generated.resources.picker_for_new_program
import io.github.guluevruslan.bybb.ui.generated.resources.picker_for_program
import io.github.guluevruslan.bybb.ui.generated.resources.picker_for_workout
import io.github.guluevruslan.bybb.ui.generated.resources.picker_in_workout
import io.github.guluevruslan.bybb.ui.home.figureMove
import io.github.guluevruslan.bybb.ui.item.catalogDetails
import org.jetbrains.compose.resources.stringResource

internal sealed interface PickerOwner {
    data class RunningWorkout(
        val workout: Workout,
        val selected: Set<String>,
        val fromEdit: Boolean,
    ) : PickerOwner

    data class PastWorkout(val workout: FinishedWorkout) : PickerOwner

    data class SavedProgram(val program: Program) : PickerOwner

    data class DraftProgram(
        val name: String,
        val chosen: List<String>,
        val editing: Boolean,
    ) : PickerOwner
}

internal data class PickerEntry(
    val chosen: Boolean,
    val alreadyInWorkout: Boolean,
)

internal fun pickerEntry(owner: PickerOwner, exerciseId: String): PickerEntry = when (owner) {
    is PickerOwner.RunningWorkout -> PickerEntry(
        chosen = exerciseId in owner.selected,
        alreadyInWorkout = false,
    )
    is PickerOwner.PastWorkout -> PickerEntry(
        chosen = false,
        alreadyInWorkout = owner.workout.items.any { it.exerciseId == exerciseId },
    )
    is PickerOwner.SavedProgram -> PickerEntry(
        chosen = owner.program.items.any { it.exerciseId == exerciseId },
        alreadyInWorkout = false,
    )
    is PickerOwner.DraftProgram -> PickerEntry(
        chosen = exerciseId in owner.chosen,
        alreadyInWorkout = false,
    )
}

internal fun PickerOwner.chosenCount(): Int = when (this) {
    is PickerOwner.RunningWorkout -> selected.size
    is PickerOwner.PastWorkout -> 0
    is PickerOwner.SavedProgram -> program.items.size
    is PickerOwner.DraftProgram -> chosen.size
}

@Composable
internal fun PickerHost(
    owner: PickerOwner,
    state: AppState,
    library: ExerciseLibrary,
    language: String,
    onToggle: (String) -> Unit,
    covered: Boolean,
) {
    val focusManager = LocalFocusManager.current
    val ids = remember(library, state.query, state.section, state.group) {
        pickerIds(library, state.query, state.section, state.group)
    }
    val backTitle = when (owner) {
        is PickerOwner.RunningWorkout -> if (owner.fromEdit) {
            stringResource(Res.string.edit_workout)
        } else {
            owner.workout.name
        }
        is PickerOwner.PastWorkout -> stringResource(Res.string.edit_workout)
        is PickerOwner.SavedProgram -> owner.program.name
        is PickerOwner.DraftProgram -> if (owner.editing) {
            stringResource(Res.string.edit_program)
        } else {
            stringResource(Res.string.new_program)
        }
    }
    val purpose = when (owner) {
        is PickerOwner.RunningWorkout -> stringResource(
            Res.string.picker_for_workout,
            owner.workout.name,
        )
        is PickerOwner.PastWorkout -> stringResource(
            Res.string.picker_for_workout,
            owner.workout.name,
        )
        is PickerOwner.SavedProgram -> stringResource(
            Res.string.picker_for_program,
            owner.program.name,
        )
        is PickerOwner.DraftProgram -> if (owner.editing) {
            stringResource(Res.string.picker_for_program, owner.name)
        } else {
            stringResource(Res.string.picker_for_new_program)
        }
    }
    val pickerState = PickerState(
        backTitle = backTitle,
        purpose = purpose,
        query = state.query,
        section = state.section,
        group = state.group,
        items = ids.mapNotNull { id ->
            val entry = library.byId(id) ?: return@mapNotNull null
            val mapped = pickerEntry(owner, entry.id)
            PickerItem(
                id = entry.id,
                name = entry.name(language),
                details = if (mapped.alreadyInWorkout) {
                    stringResource(Res.string.picker_in_workout)
                } else {
                    catalogDetails(entry, state.query, language)
                },
                move = figureMove(entry.move),
                chosen = mapped.chosen,
                activityGroup = entry.activityGroup,
            )
        },
        chosenCount = owner.chosenCount(),
    )
    PickerScreen(
        state = pickerState,
        onBack = state::back,
        onQuery = { state.query = it },
        onSection = state::chooseSection,
        onGroup = { state.group = it },
        onOpen = { exerciseId ->
            focusManager.clearFocus()
            state.openCard(exerciseId)
        },
        onToggle = { exerciseId ->
            focusManager.clearFocus()
            onToggle(exerciseId)
        },
        onCreateOwn = {
            focusManager.clearFocus()
            state.openOwn()
        },
        modifier = Modifier.hiddenWhen(covered),
    )
}
