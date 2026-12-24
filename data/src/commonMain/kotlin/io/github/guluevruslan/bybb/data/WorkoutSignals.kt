package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.LoggedSet
import io.github.guluevruslan.bybb.core.workout.SetEditor
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

enum class SignalKind {
    REST_END,
    TIMER_GOAL,
    ACTIVITY_PLAN,
}

data class WorkoutSignal(
    val kind: SignalKind,
    val itemId: String?,
    val at: Instant,
)

/**
 * Signals of a running workout that are still ahead at [now], ordered by
 * their instant and then by kind. A signal at exactly [now] is kept.
 */
fun Workout.signals(now: Instant): List<WorkoutSignal> {
    val result = mutableListOf<WorkoutSignal>()
    val lastDone = lastLoggedItemId?.let { id -> items.firstOrNull { it.id == id }?.done } == true
    rest.endsAt?.let { end ->
        if (end >= now && !lastDone) {
            result += WorkoutSignal(SignalKind.REST_END, lastLoggedItemId, end)
        }
    }
    for (item in items) {
        if (item.done) continue
        item.timer?.let { timer ->
            if (timer.goalAt >= now) {
                result += WorkoutSignal(SignalKind.TIMER_GOAL, item.id, timer.goalAt)
            }
        }
        val plannedMinutes = item.plannedMinutes
        val runningSince = item.activity.runningSince
        if (plannedMinutes != null && runningSince != null) {
            val remaining = plannedMinutes * 60L - item.activity.accumulatedSeconds
            val goalAt = runningSince + remaining.seconds
            if (goalAt >= now) {
                result += WorkoutSignal(SignalKind.ACTIVITY_PLAN, item.id, goalAt)
            }
        }
    }
    return result.sortedWith(compareBy<WorkoutSignal>({ it.at }, { it.kind }))
}

data class NextSet(
    val item: WorkoutItem,
    val number: Int,
    val values: SetValues,
)

/** The number of the next working set; warm-up sets are not counted. */
fun nextWorkingSetNumber(sets: List<WorkoutSet>): Int =
    sets.count { !it.warmUp } + 1

/** Values prepared by the rules of core for the next set of [kind]. */
fun WorkoutItem.preparedSetValues(kind: SetKind): SetValues {
    val today = sets.map { LoggedSet(it.values, it.warmUp) }
    val lastTime = last?.sets?.map { LoggedSet(it.values, it.warmUp) }.orEmpty()
    return SetEditor.preparedValues(kind, today, lastTime)
}

/** The next working set of [itemId], or null for an unknown item. */
fun Workout.nextSet(itemId: String, kind: SetKind): NextSet? {
    val item = items.firstOrNull { it.id == itemId } ?: return null
    return NextSet(
        item = item,
        number = nextWorkingSetNumber(item.sets),
        values = item.preparedSetValues(kind),
    )
}
