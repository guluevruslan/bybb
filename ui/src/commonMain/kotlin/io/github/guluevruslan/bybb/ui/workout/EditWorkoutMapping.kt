package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.components.ReorderItem
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_count
import io.github.guluevruslan.bybb.ui.generated.resources.sets_count
import io.github.guluevruslan.bybb.ui.generated.resources.unknown_exercise
import io.github.guluevruslan.bybb.ui.home.figureMove
import io.github.guluevruslan.bybb.ui.item.display
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

data class EditWorkoutState(
    val name: String,
    val startTime: LocalTime,
    val note: String,
    val items: List<ReorderItem>,
    val startSheet: Boolean = false,
    val startError: Boolean = false,
    val noteOpen: Boolean = false,
    val noteDraft: String = "",
)

@Composable
fun editWorkoutState(
    workout: Workout,
    library: ExerciseLibrary,
    language: String,
    pendingSets: Map<String, List<WorkoutSet>> = emptyMap(),
    hiddenSetIds: Set<String> = emptySet(),
    order: List<String>? = null,
    zone: TimeZone = TimeZone.currentSystemDefault(),
): EditWorkoutState {
    val stored = workout.items
    val unknownName = stringResource(Res.string.unknown_exercise)
    val ordered = if (order == null) {
        stored
    } else {
        val known = order.mapNotNull { id -> stored.firstOrNull { it.id == id } }
        val knownIds = known.map { it.id }.toSet()
        known + stored.filter { it.id !in knownIds }
    }
    val items = ordered.map { item ->
        val sets = effectiveEditSets(item, pendingSets[item.id].orEmpty(), hiddenSetIds)
        val entry = library.display(item.exerciseId, language, unknownName, sets.map { it.values })
        val activity = entry.section == CatalogSection.ACTIVITY
        val details = when {
            sets.isEmpty() -> ""
            activity -> {
                val seconds = sets.first().values.seconds ?: 0
                val minutes = ((seconds + 30) / 60).coerceAtLeast(1)
                pluralStringResource(Res.plurals.minutes_count, minutes, minutes)
            }
            else -> pluralStringResource(Res.plurals.sets_count, sets.size, sets.size)
        }
        ReorderItem(
            id = item.id,
            name = entry.name,
            details = details,
            move = figureMove(entry.move),
            removable = sets.isEmpty(),
        )
    }
    return EditWorkoutState(
        name = workout.name,
        startTime = workout.startedAt.toLocalDateTime(zone).time,
        note = workout.note,
        items = items,
    )
}

private fun effectiveEditSets(
    item: WorkoutItem,
    pending: List<WorkoutSet>,
    hidden: Set<String>,
): List<WorkoutSet> {
    val base = item.sets.filter { it.id !in hidden }
    val visiblePending = pending.filter { it.id !in hidden }
    if (visiblePending.isEmpty()) return base
    val pendingById = visiblePending.associateBy { it.id }
    val knownIds = base.map { it.id }.toSet()
    return base.map { pendingById[it.id] ?: it } +
        visiblePending.filter { it.id !in knownIds }
}
