package io.github.guluevruslan.bybb.ui.activity

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.log_last_time
import io.github.guluevruslan.bybb.ui.home.figureMove
import io.github.guluevruslan.bybb.ui.home.formatDate
import io.github.guluevruslan.bybb.ui.workout.setText
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

internal fun activityElapsedSeconds(timer: ActivityTimer, now: Instant): Int =
    timer.elapsed(now).inWholeSeconds
        .coerceIn(0L, SetValues.MAX_SECONDS.toLong())
        .toInt()

/** Whether the current time of the activity is already saved as its single result. */
internal fun activityLogged(item: WorkoutItem, sets: List<WorkoutSet>): Boolean {
    val set = sets.firstOrNull() ?: return false
    if (item.done) return true
    val timer = item.activity
    return !timer.isRunning && set.values.seconds == timer.accumulatedSeconds
}

/** Seconds of activity time that are not logged yet; zero below one second or when logged. */
internal fun activityUnloggedSeconds(
    item: WorkoutItem,
    sets: List<WorkoutSet>,
    now: Instant,
): Int {
    val timer = item.activity
    val current = activityElapsedSeconds(timer, now)
    if (current < 1) return 0
    val loggedSeconds = sets.firstOrNull()?.values?.seconds
    val matches = loggedSeconds == current && !timer.isRunning
    return if (matches) 0 else current
}

@Composable
fun activityState(
    workout: Workout,
    item: WorkoutItem,
    entry: CatalogExercise,
    today: LocalDate,
    language: String,
): ActivityState {
    val lastResult = item.last
    val working = lastResult?.sets?.filter { !it.warmUp }.orEmpty()
    val lastText = if (lastResult == null || working.isEmpty()) {
        null
    } else {
        val setsText = working.map {
            setText(SetKind.TIME, it.values, activity = true)
        }.joinToString(", ")
        stringResource(Res.string.log_last_time, formatDate(lastResult.date, today), setsText)
    }
    return ActivityState(
        name = entry.name(language),
        move = figureMove(entry.move),
        last = lastText,
        header = ActivityHeader(workout.name, workout.startedAt, workout.color),
        timer = item.activity,
        plannedMinutes = item.plannedMinutes,
    )
}
