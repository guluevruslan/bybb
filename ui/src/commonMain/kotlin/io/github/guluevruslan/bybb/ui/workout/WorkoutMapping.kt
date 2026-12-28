package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.activity.activityElapsedSeconds
import io.github.guluevruslan.bybb.ui.activity.activityLogged
import io.github.guluevruslan.bybb.ui.activity.activityUnloggedSeconds
import io.github.guluevruslan.bybb.ui.common.delayThenFrame
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.last_time
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_count
import io.github.guluevruslan.bybb.ui.generated.resources.plan_minutes
import io.github.guluevruslan.bybb.ui.generated.resources.set_in_progress
import io.github.guluevruslan.bybb.ui.generated.resources.status_never
import io.github.guluevruslan.bybb.ui.generated.resources.unknown_exercise
import io.github.guluevruslan.bybb.ui.generated.resources.warmup_in_progress
import io.github.guluevruslan.bybb.ui.generated.resources.workout_paused
import io.github.guluevruslan.bybb.ui.generated.resources.workout_timer_running
import io.github.guluevruslan.bybb.ui.home.figureMove
import io.github.guluevruslan.bybb.ui.item.ItemDraft
import io.github.guluevruslan.bybb.ui.item.display
import io.github.guluevruslan.bybb.ui.item.itemKind
import io.github.guluevruslan.bybb.ui.item.stepFields
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

fun WorkoutItem.toItemDraft(
    library: ExerciseLibrary,
    decimalSeparator: Char,
    unit: WeightUnit = WeightUnit.KG,
): ItemDraft? {
    val entry = library.byId(exerciseId) ?: return null
    val kind = itemKind(entry.section, entry.kind)
    val step = weightStepGrams ?: AppSettings.DEFAULT_WEIGHT_STEP_GRAMS
    val (stepGrams, ownStep) = stepFields(step, decimalSeparator, unit)
    return ItemDraft(
        exerciseId = exerciseId,
        kind = kind,
        restSeconds = restSeconds ?: AppSettings.DEFAULT_REST_SECONDS,
        stepGrams = stepGrams,
        ownStep = ownStep,
        prepSeconds = prepSeconds ?: AppSettings.DEFAULT_PREP_SECONDS,
        minutes = plannedMinutes ?: 30,
        unit = unit,
    )
}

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
    val nowTime = now()
    val unknownName = stringResource(Res.string.unknown_exercise)
    val known = workout.items.map { item ->
        val sets = effectiveSets(item, pendingSets[item.id].orEmpty(), hiddenSetIds)
        val entry = library.display(item.exerciseId, language, unknownName, sets.map { it.values })
        Triple(entry, item, sets)
    }
    val timers = workout.items.mapNotNull { item -> item.timer?.let { item.id to it } }
    val countedTimers = rememberCountedTimers(workout.id, timers, now)
    val activityEntries = known.mapNotNull { (entry, item, sets) ->
        if (entry.section == CatalogSection.ACTIVITY) ActivityEntry(item, sets) else null
    }
    val countedActivities = rememberCountedActivities(workout.id, activityEntries, now)
    fun isDone(item: WorkoutItem, sets: List<WorkoutSet>, activity: Boolean): Boolean =
        if (activity) activityLogged(item, sets) else item.done
    val currentId = known.firstOrNull { (entry, item, sets) ->
        !isDone(item, sets, entry.section == CatalogSection.ACTIVITY) && sets.isNotEmpty()
    }?.second?.id
    val rows = known.map { (entry, item, sets) ->
        val activity = entry.section == CatalogSection.ACTIVITY
        val done = isDone(item, sets, activity)
        val activityUnlogged = activity &&
            !item.activity.isRunning &&
            !done &&
            activityUnloggedSeconds(item, sets, nowTime) >= 1
        val status = when {
            item.timer != null -> WorkoutRowStatus.CURRENT
            activity && item.activity.isRunning -> WorkoutRowStatus.CURRENT
            activityUnlogged -> WorkoutRowStatus.CURRENT
            done -> WorkoutRowStatus.DONE
            item.id == currentId -> WorkoutRowStatus.CURRENT
            else -> WorkoutRowStatus.PENDING
        }
        WorkoutRow(
            id = item.id,
            name = entry.name,
            details = rowDetails(item, sets, entry.kind, activity, nowTime),
            move = figureMove(entry.move),
            status = status,
        )
    }
    return WorkoutState(
        backTitle = backTitle,
        name = workout.name,
        startedAt = workout.startedAt,
        done = known.count { (entry, item, sets) ->
            isDone(item, sets, entry.section == CatalogSection.ACTIVITY)
        },
        total = known.size,
        rows = rows,
        canFinish = writing ||
            known.any { (_, _, sets) -> sets.isNotEmpty() } ||
            workout.items.any { it.id in countedTimers } ||
            countedActivities.isNotEmpty(),
    )
}

private data class ActivityEntry(
    val item: WorkoutItem,
    val sets: List<WorkoutSet>,
)

@Composable
private fun rememberCountedActivities(
    workoutId: String,
    entries: List<ActivityEntry>,
    now: () -> Instant,
): Set<String> {
    fun countedAt(time: Instant): Set<String> = entries
        .filter { entry -> activityUnloggedSeconds(entry.item, entry.sets, time) >= 1 }
        .map { it.item.id }
        .toSet()

    var counted by remember(workoutId) { mutableStateOf(countedAt(now())) }
    LaunchedEffect(workoutId, entries) {
        while (true) {
            val time = now()
            val next = countedAt(time)
            if (next != counted) counted = next
            val waiting = entries.filter { entry ->
                val timer = entry.item.activity
                timer.isRunning && activityElapsedSeconds(timer, time) < 1
            }
            if (waiting.isEmpty()) break
            val wakeAt = waiting.minOf { entry ->
                val since = entry.item.activity.runningSince ?: return@minOf time
                since + 1.seconds
            }
            delayThenFrame((wakeAt - time).inWholeMilliseconds.coerceAtLeast(1L))
        }
    }
    return counted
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
            val waiting = timers.filter { (_, timer) -> timer.elapsedSeconds(time) < 1 }
            if (waiting.isEmpty()) break
            val wakeAt = waiting.minOf { (_, timer) -> timer.countsFrom + 1.seconds }
            delayThenFrame((wakeAt - time).inWholeMilliseconds.coerceAtLeast(1L))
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
    now: Instant,
): String {
    if (item.timer != null) return stringResource(Res.string.workout_timer_running)
    if (activity) {
        if (item.activity.isRunning) return stringResource(Res.string.workout_timer_running)
        val logged = activityLogged(item, sets)
        if (!logged && activityUnloggedSeconds(item, sets, now) >= 1) {
            return stringResource(
                Res.string.workout_paused,
                Format.duration(item.activity.accumulatedSeconds),
            )
        }
        if (logged) {
            val result = resultText(kind, sets, activity = true)
            if (result.isNotEmpty()) return result
        }
    } else if (item.done) {
        val result = resultText(kind, sets, activity = false)
        if (result.isNotEmpty()) return result
    }
    val planned = item.plannedMinutes
    if (activity && planned != null) {
        val minutes = pluralStringResource(Res.plurals.minutes_count, planned, planned)
        return stringResource(Res.string.plan_minutes, minutes)
    }
    if (!activity && sets.isNotEmpty()) {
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
