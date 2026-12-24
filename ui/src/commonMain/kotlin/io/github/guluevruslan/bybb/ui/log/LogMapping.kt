package io.github.guluevruslan.bybb.ui.log

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.workout.LoggedSet
import io.github.guluevruslan.bybb.core.workout.SetEditor
import io.github.guluevruslan.bybb.data.LastResult
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.log_last_time
import io.github.guluevruslan.bybb.ui.home.formatDate
import io.github.guluevruslan.bybb.ui.workout.setText
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** One logged set as shown in a slot. */
data class LoggedSlotItem(
    val setId: String,
    val text: String,
    val warmUp: Boolean,
)

/**
 * Builds the four slots of the log screen: at most the last three logged sets,
 * then the CURRENT slot with the number of the next working set (warm-ups are
 * not counted), then the next numbers. The set being corrected is shown as
 * CORRECTING, also when it is a warm-up.
 */
fun buildLogSlots(
    logged: List<LoggedSlotItem>,
    nextWorkingNumber: Int,
    correctingSetId: String?,
): List<LogSlot> {
    val result = logged.takeLast(3).map { item ->
        val kind = when {
            item.setId == correctingSetId -> LogSlotKind.CORRECTING
            item.warmUp -> LogSlotKind.WARM_UP
            else -> LogSlotKind.LOGGED
        }
        LogSlot(item.text, kind)
    }.toMutableList()
    result += LogSlot(nextWorkingNumber.toString(), LogSlotKind.CURRENT)
    var number = nextWorkingNumber + 1
    while (result.size < LOG_SLOT_COUNT) {
        result += LogSlot(number.toString(), LogSlotKind.NEXT)
        number++
    }
    return result
}

/** The next working set number of an exercise after [sets] are logged. */
fun nextWorkingSetNumber(sets: List<WorkoutSet>): Int =
    sets.count { !it.warmUp } + 1

/** A fresh draft prepared by the rules of core for the next set of [item]. */
fun preparedDraft(item: WorkoutItem, kind: SetKind): LogDraft {
    val today = item.sets.map { LoggedSet(it.values, it.warmUp) }
    val lastTime = item.last?.sets?.map { LoggedSet(it.values, it.warmUp) }.orEmpty()
    return LogDraft(
        itemId = item.id,
        kind = kind,
        weightStepGrams = item.weightStepGrams,
        values = SetEditor.preparedValues(kind, today, lastTime),
        warmUp = false,
    )
}

/** Text of the previous result: its date and the working sets. */
@Composable
fun logLastText(kind: SetKind, last: LastResult?, today: LocalDate): String? {
    if (last == null) return null
    val working = last.sets.filter { !it.warmUp }
    if (working.isEmpty()) return null
    val parts = mutableListOf<String>()
    for (set in working) {
        parts += setText(kind, set.values)
    }
    val sets = parts.joinToString(", ")
    return stringResource(Res.string.log_last_time, formatDate(last.date, today), sets)
}

private const val LOG_SLOT_COUNT = 4
