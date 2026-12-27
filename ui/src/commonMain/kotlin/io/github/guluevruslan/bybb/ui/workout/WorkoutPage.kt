package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.ProgramMenu
import io.github.guluevruslan.bybb.ui.common.hiddenWhen
import io.github.guluevruslan.bybb.ui.components.MenuSheet
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.cancel_workout
import io.github.guluevruslan.bybb.ui.generated.resources.cancel_workout_confirm
import io.github.guluevruslan.bybb.ui.generated.resources.cancel_workout_note
import io.github.guluevruslan.bybb.ui.generated.resources.cancel_workout_question
import io.github.guluevruslan.bybb.ui.generated.resources.menu_workout_title
import kotlin.time.Instant
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun WorkoutPage(
    workout: Workout,
    state: AppState,
    library: ExerciseLibrary,
    localeLanguage: String,
    weightUnit: WeightUnit,
    titleWorkouts: String,
    pendingSets: Map<String, List<WorkoutSet>>,
    writing: Boolean,
    hiddenSetIds: Set<String>,
    now: () -> Instant,
    focusManager: FocusManager,
    onFinish: (String) -> Unit,
    onCancel: (guardSets: Boolean) -> Unit,
) {
    val screenState = workoutState(
        workout = workout,
        backTitle = titleWorkouts,
        library = library,
        language = localeLanguage,
        pendingSets = pendingSets,
        writing = writing,
        hiddenSetIds = hiddenSetIds,
        now = now,
    )
    WorkoutScreen(
        state = screenState,
        onBack = state::back,
        onMenu = state::openProgramMenu,
        onEdit = state::openEditWorkout,
        onRow = row@{ itemId ->
            val item = workout.items.firstOrNull { it.id == itemId } ?: return@row
            val entry = library.byId(item.exerciseId) ?: return@row
            if (entry.section == CatalogSection.ACTIVITY) {
                state.openActivity(item.id)
            } else {
                state.openLog(item, entry.kind, weightUnit)
            }
        },
        onAdd = {
            focusManager.clearFocus()
            state.openPicker()
        },
        onFinish = { onFinish(workout.id) },
        onCancel = { onCancel(true) },
        now = now,
        modifier = Modifier.hiddenWhen(
            state.menu != ProgramMenu.NONE || state.notificationsSheet,
        ),
    )
    if (state.menu != ProgramMenu.NONE) {
        val menuTitle = stringResource(Res.string.menu_workout_title, workout.name)
        val dangerText = stringResource(Res.string.cancel_workout)
        val question = stringResource(Res.string.cancel_workout_question)
        val note = stringResource(Res.string.cancel_workout_note)
        val confirm = stringResource(Res.string.cancel_workout_confirm)
        MenuSheet(
            title = menuTitle,
            actions = emptyList(),
            danger = dangerText,
            question = question,
            note = note,
            confirm = confirm,
            asking = state.menu == ProgramMenu.ASK_DELETE,
            onAsk = {
                if (screenState.canFinish) {
                    state.askDelete()
                } else {
                    onCancel(true)
                }
            },
            onConfirm = {
                onCancel(false)
            },
            onClose = state::closeMenu,
        )
    }
}
