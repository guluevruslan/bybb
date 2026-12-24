package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.last_time
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_count
import io.github.guluevruslan.bybb.ui.generated.resources.plan_minutes
import io.github.guluevruslan.bybb.ui.generated.resources.set_in_progress
import io.github.guluevruslan.bybb.ui.generated.resources.status_never
import io.github.guluevruslan.bybb.ui.generated.resources.warmup_in_progress
import io.github.guluevruslan.bybb.ui.generated.resources.workout_timer_running
import io.github.guluevruslan.bybb.ui.home.figureMove
import kotlin.time.Clock
import kotlin.time.Instant
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun workoutState(
    workout: Workout,
    backTitle: String,
    library: ExerciseLibrary,
    language: String,
    pendingSets: Map<String, List<WorkoutSet>> = emptyMap(),
    writing: Boolean = false,
    hiddenSetIds: Set<String> = emptySet(),
    now: () -> Instant = { Clock.System.now() },
): WorkoutState {
    val known = workout.items.mapNotNull { item ->
        val entry = library.byId(item.exerciseId) ?: return@mapNotNull null
        Triple(entry, item, effectiveSets(item, pendingSets[item.id].orEmpty(), hiddenSetIds))
    }
    val timers = workout.items.mapNotNull { item -> item.timer?.let { item.id to it } }
    val countedTimers = rememberCountedTimers(workout.id, timers, now)
    val currentId = known.firstOrNull { (_, item, sets) -> !item.done && sets.isNotEmpty() }
        ?.second
        ?.id
    val rows = known.map { (entry, item, sets) ->
        val activity = entry.section == CatalogSection.ACTIVITY
        val status = when {
            item.timer != null -> WorkoutRowStatus.CURRENT
            item.done -> WorkoutRowStatus.DONE
            item.id == currentId -> WorkoutRowStatus.CURRENT
            else -> WorkoutRowStatus.PENDING
        }
        WorkoutRow(
            id = item.id,
            name = entry.name(language),
            details = rowDetails(item, sets, entry.kind, activity),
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
        canFinish = writing ||
            known.any { (_, _, sets) -> sets.isNotEmpty() } ||
            workout.items.any { it.id in countedTimers },
    )
}

@Composable
private fun rememberCountedTimers(
    workoutId: String,
    timers: List<Pair<String, SetTimer>>,
    now: () -> Instant,
): Set<String> {
    fun countedAt(time: Instant): Set<String> = timers
        .filter { (_, timer) -> timer.elapsedSeconds(time) >= 1 }
        .map { it.first }
        .toSet()

    var counted by remember(workoutId) { mutableStateOf(countedAt(now())) }
    val keys = timers.map { it.first to it.second }
    LaunchedEffect(keys) {
        while (true) {
            val time = now()
            val next = countedAt(time)
            if (next != counted) counted = next
            if (timers.all { (_, timer) -> timer.elapsedSeconds(time) >= 1 }) break
            withFrameNanos { }
        }
    }
    return counted
}

private fun effectiveSets(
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

@Composable
private fun rowDetails(
    item: WorkoutItem,
    sets: List<WorkoutSet>,
    kind: SetKind,
    activity: Boolean,
): String {
    if (item.timer != null) return stringResource(Res.string.workout_timer_running)
    if (item.done) {
        val result = resultText(kind, sets, activity)
        if (result.isNotEmpty()) return result
    }
    val planned = item.plannedMinutes
    if (activity && planned != null) {
        val minutes = pluralStringResource(Res.plurals.minutes_count, planned, planned)
        return stringResource(Res.string.plan_minutes, minutes)
    }
    if (sets.isNotEmpty()) {
        val working = sets.count { !it.warmUp }
        if (working == 0) {
            return stringResource(Res.string.warmup_in_progress, 1)
        }
        return stringResource(
            Res.string.set_in_progress,
            resultText(kind, sets, activity),
            working + 1,
        )
    }
    val last = item.last?.sets?.firstOrNull { !it.warmUp }
    if (last != null) {
        return stringResource(Res.string.last_time, setText(kind, last.values, activity))
    }
    return stringResource(Res.string.status_never)
}
