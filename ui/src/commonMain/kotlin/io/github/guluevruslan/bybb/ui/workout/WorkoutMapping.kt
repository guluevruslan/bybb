package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.last_time
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_count
import io.github.guluevruslan.bybb.ui.generated.resources.plan_minutes
import io.github.guluevruslan.bybb.ui.generated.resources.set_in_progress
import io.github.guluevruslan.bybb.ui.generated.resources.status_never
import io.github.guluevruslan.bybb.ui.generated.resources.warmup_in_progress
import io.github.guluevruslan.bybb.ui.home.figureMove
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun workoutState(
    workout: Workout,
    backTitle: String,
    library: ExerciseLibrary,
    language: String,
): WorkoutState {
    val known = workout.items.mapNotNull { item ->
        val entry = library.byId(item.exerciseId) ?: return@mapNotNull null
        entry to item
    }
    val currentId = known.firstOrNull { (_, item) -> !item.done && item.sets.isNotEmpty() }?.second?.id
    val rows = known.map { (entry, item) ->
        val activity = entry.section == CatalogSection.ACTIVITY
        val status = when {
            item.done -> WorkoutRowStatus.DONE
            item.id == currentId -> WorkoutRowStatus.CURRENT
            else -> WorkoutRowStatus.PENDING
        }
        WorkoutRow(
            id = item.id,
            name = entry.name(language),
            details = rowDetails(item, entry.kind, activity),
            move = figureMove(entry.move),
            status = status,
        )
    }
    return WorkoutState(
        backTitle = backTitle,
        name = workout.name,
        startedAt = workout.startedAt,
        done = known.count { it.second.done },
        total = known.size,
        rows = rows,
        canFinish = known.any { (_, item) -> item.sets.isNotEmpty() },
    )
}

@Composable
private fun rowDetails(item: WorkoutItem, kind: SetKind, activity: Boolean): String {
    if (item.done) {
        val result = resultText(kind, item.sets, activity)
        if (result.isNotEmpty()) return result
    }
    val planned = item.plannedMinutes
    if (activity && planned != null) {
        val minutes = pluralStringResource(Res.plurals.minutes_count, planned, planned)
        return stringResource(Res.string.plan_minutes, minutes)
    }
    if (item.sets.isNotEmpty()) {
        val working = item.sets.count { !it.warmUp }
        if (working == 0) {
            return stringResource(Res.string.warmup_in_progress, 1)
        }
        return stringResource(
            Res.string.set_in_progress,
            resultText(kind, item.sets, activity),
            working + 1,
        )
    }
    val last = item.last?.sets?.firstOrNull { !it.warmUp }
    if (last != null) {
        return stringResource(Res.string.last_time, setText(kind, last.values, activity))
    }
    return stringResource(Res.string.status_never)
}
