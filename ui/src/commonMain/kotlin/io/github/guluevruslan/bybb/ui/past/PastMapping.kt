package io.github.guluevruslan.bybb.ui.past

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.SetEditor
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.log_warm_up
import io.github.guluevruslan.bybb.ui.generated.resources.menu_finished_workout_title
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_count
import io.github.guluevruslan.bybb.ui.generated.resources.past_activity_time
import io.github.guluevruslan.bybb.ui.generated.resources.past_add
import io.github.guluevruslan.bybb.ui.generated.resources.past_add_set
import io.github.guluevruslan.bybb.ui.generated.resources.past_add_set_description
import io.github.guluevruslan.bybb.ui.generated.resources.past_add_time
import io.github.guluevruslan.bybb.ui.generated.resources.past_add_time_description
import io.github.guluevruslan.bybb.ui.generated.resources.past_delete_activity
import io.github.guluevruslan.bybb.ui.generated.resources.past_delete_set
import io.github.guluevruslan.bybb.ui.generated.resources.past_duration
import io.github.guluevruslan.bybb.ui.generated.resources.past_new_set
import io.github.guluevruslan.bybb.ui.generated.resources.past_set
import io.github.guluevruslan.bybb.ui.generated.resources.past_set_edit_description
import io.github.guluevruslan.bybb.ui.generated.resources.past_warm_up_edit_description
import io.github.guluevruslan.bybb.ui.generated.resources.past_workout_duration
import io.github.guluevruslan.bybb.ui.generated.resources.save
import io.github.guluevruslan.bybb.ui.generated.resources.unknown_exercise
import io.github.guluevruslan.bybb.ui.home.formatDate
import io.github.guluevruslan.bybb.ui.item.display
import io.github.guluevruslan.bybb.ui.log.LogDraft
import io.github.guluevruslan.bybb.ui.workout.setText
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What the correction sheet of a past workout edits. */
sealed interface PastTarget {
    data object Duration : PastTarget
    data class Set(val itemId: String, val setId: String?) : PastTarget
    data class Activity(val itemId: String) : PastTarget

    /** An exercise or activity that is not in the workout yet. */
    data class New(val exerciseId: String) : PastTarget
}

/** The open correction sheet: its target and the editable draft. */
data class PastEdit(
    val target: PastTarget,
    val draft: LogDraft,
)

data class PastSetButton(
    val setId: String,
    val text: String,
    val warmUp: Boolean,
    val description: String,
)

data class PastItemRow(
    val itemId: String,
    val exerciseId: String,
    val name: String,
    val activity: Boolean,
    val sets: List<PastSetButton>,
    val addSet: Boolean,
    val addText: String,
    val addDescription: String,
)

data class EditPastState(
    val subtitle: String,
    val durationTitle: String,
    val durationText: String,
    val items: List<PastItemRow>,
)

data class PastSheetState(
    val title: String,
    val subtitle: String?,
    val canWarmUp: Boolean,
    val canDelete: Boolean,
    val deleteText: String?,
    val saveText: String,
)

/** Minutes of an activity as the set text rounds them, at least one. */
fun activityMinutes(seconds: Int): Int = ((seconds + 30) / 60).coerceAtLeast(1)

/** Keeps only the values the set kind shows, so a stored set has no stale fields. */
fun normalizedSetValues(kind: SetKind, values: SetValues): SetValues = when (kind) {
    SetKind.WEIGHT_REPS -> SetValues(weightGrams = values.weightGrams, reps = values.reps)
    SetKind.REPS -> SetValues(reps = values.reps)
    SetKind.TIME -> SetValues(seconds = values.seconds)
    SetKind.DISTANCE_TIME -> SetValues(seconds = values.seconds, meters = values.meters)
}

/** The correction draft of an exercise or activity that is not in the workout yet. */
fun newPastDraft(
    exerciseId: String,
    kind: SetKind,
    activity: Boolean,
    unit: WeightUnit = WeightUnit.KG,
): LogDraft = LogDraft(
    itemId = exerciseId,
    kind = kind,
    weightStepGrams = null,
    values = if (activity) {
        SetValues()
    } else {
        SetEditor.preparedValues(kind, emptyList(), emptyList())
    },
    warmUp = false,
    minutes = if (activity) MinutesDraft.of(30) else null,
    unit = unit,
)

@Composable
fun editPastState(
    workout: FinishedWorkout,
    library: ExerciseLibrary,
    language: String,
    today: LocalDate,
): EditPastState {
    val unknownName = stringResource(Res.string.unknown_exercise)
    val items = workout.items.map { item ->
        val entry = library.display(item.exerciseId, language, unknownName, item.sets.map { it.values })
        val activity = entry.section == CatalogSection.ACTIVITY
        val name = entry.name
        var working = 0
        val sets = item.sets.map { set ->
            val description = if (!entry.known) {
                ""
            } else if (set.warmUp) {
                stringResource(Res.string.past_warm_up_edit_description, name)
            } else {
                working += 1
                stringResource(Res.string.past_set_edit_description, name, working)
            }
            PastSetButton(
                setId = set.id,
                text = setText(entry.kind, set.values, activity),
                warmUp = set.warmUp,
                description = description,
            )
        }
        val showAdd = entry.known && (!activity || item.sets.isEmpty())
        PastItemRow(
            itemId = item.id,
            exerciseId = item.exerciseId,
            name = name,
            activity = activity,
            sets = sets,
            addSet = showAdd,
            addText = if (activity) {
                stringResource(Res.string.past_add_time)
            } else {
                stringResource(Res.string.past_add_set)
            },
            addDescription = if (activity) {
                stringResource(Res.string.past_add_time_description, name)
            } else {
                stringResource(Res.string.past_add_set_description, name)
            },
        )
    }
    return EditPastState(
        subtitle = stringResource(
            Res.string.menu_finished_workout_title,
            workout.name,
            formatDate(workout.date, today),
        ),
        durationTitle = stringResource(Res.string.past_duration),
        durationText = pluralStringResource(
            Res.plurals.minutes_count,
            workout.minutes,
            workout.minutes,
        ),
        items = items,
    )
}

@Composable
fun pastSheetState(
    workout: FinishedWorkout,
    library: ExerciseLibrary,
    language: String,
    target: PastTarget,
    draft: LogDraft,
): PastSheetState? {
    val saveText = stringResource(Res.string.save)
    return when (target) {
        PastTarget.Duration -> PastSheetState(
            title = stringResource(Res.string.past_workout_duration),
            subtitle = null,
            canWarmUp = false,
            canDelete = false,
            deleteText = null,
            saveText = saveText,
        )

        is PastTarget.New -> {
            val entry = library.byId(target.exerciseId) ?: return null
            val activity = entry.section == CatalogSection.ACTIVITY
            PastSheetState(
                title = entry.name(language),
                subtitle = if (activity) {
                    stringResource(Res.string.past_activity_time)
                } else {
                    stringResource(Res.string.past_new_set)
                },
                canWarmUp = !activity,
                canDelete = false,
                deleteText = null,
                saveText = stringResource(Res.string.past_add),
            )
        }

        is PastTarget.Activity -> {
            val item = workout.items.firstOrNull { it.id == target.itemId } ?: return null
            val entry = library.byId(item.exerciseId) ?: return null
            val hasResult = item.sets.isNotEmpty()
            PastSheetState(
                title = entry.name(language),
                subtitle = stringResource(Res.string.past_activity_time),
                canWarmUp = false,
                canDelete = hasResult,
                deleteText = if (hasResult) {
                    stringResource(Res.string.past_delete_activity)
                } else {
                    null
                },
                saveText = saveText,
            )
        }

        is PastTarget.Set -> {
            val item = workout.items.firstOrNull { it.id == target.itemId } ?: return null
            val entry = library.byId(item.exerciseId) ?: return null
            val subtitle = when {
                target.setId == null -> stringResource(Res.string.past_new_set)
                draft.warmUp -> stringResource(Res.string.log_warm_up)
                else -> {
                    val index = item.sets.indexOfFirst { it.id == target.setId }
                    if (index < 0) return null
                    val number = item.sets.take(index).count { !it.warmUp } + 1
                    stringResource(Res.string.past_set, number)
                }
            }
            PastSheetState(
                title = entry.name(language),
                subtitle = subtitle,
                canWarmUp = true,
                canDelete = target.setId != null,
                deleteText = if (target.setId != null) {
                    stringResource(Res.string.past_delete_set)
                } else {
                    null
                },
                saveText = if (target.setId == null) {
                    stringResource(Res.string.past_add)
                } else {
                    saveText
                },
            )
        }
    }
}
