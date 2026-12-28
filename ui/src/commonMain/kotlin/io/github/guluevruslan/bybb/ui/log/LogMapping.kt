package io.github.guluevruslan.bybb.ui.log

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.data.LastResult
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.data.preparedSetValues
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.log_last_time
import io.github.guluevruslan.bybb.ui.home.formatDate
import io.github.guluevruslan.bybb.ui.workout.LocalWeightUnit
import io.github.guluevruslan.bybb.ui.workout.setText
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import io.github.guluevruslan.bybb.data.nextWorkingSetNumber as sharedNextWorkingSetNumber

/** One logged set as shown in a slot. */
data class LoggedSlotItem(
    val setId: String,
    val text: String,
    val warmUp: Boolean,
)

/**
 * Builds the slots of the log screen: all logged sets with their ids, then the
 * CURRENT slot with the number of the next working set (warm-ups are not
 * counted), then the next numbers to make at least four slots. The set being
 * corrected is shown as CORRECTING, also when it is a warm-up.
 */
fun buildLogSlots(
    logged: List<LoggedSlotItem>,
    nextWorkingNumber: Int,
    correctingSetId: String?,
): List<LogSlot> {
    val result = logged.map { item ->
        val kind = when {
            item.setId == correctingSetId -> LogSlotKind.CORRECTING
            item.warmUp -> LogSlotKind.WARM_UP
            else -> LogSlotKind.LOGGED
        }
        LogSlot(item.text, kind, item.setId)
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
fun nextWorkingSetNumber(sets: List<WorkoutSet>): Int = sharedNextWorkingSetNumber(sets)

/**
 * The effective sets of an exercise: stored sets with pending ones applied
 * and hidden ones removed.
 */
fun effectiveSetsOf(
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

/**
 * Whether the warm-up button is shown on the set screen. It stays while a set
 * is being corrected (also after a stopped timer), while the draft itself is a
 * warm-up (so it can be switched off), and until a working set of the exercise
 * is logged. Warm-ups alone never hide it. [sets] are the effective sets of the
 * exercise: pending sets included, hidden sets excluded.
 */
fun showWarmUpButton(sets: List<WorkoutSet>, draft: LogDraft): Boolean =
    draft.correction != null || draft.warmUp || sets.none { !it.warmUp }

/** A fresh draft prepared by the rules of core for the next set of [item]. */
fun preparedDraft(
    item: WorkoutItem,
    kind: SetKind,
    unit: WeightUnit = WeightUnit.KG,
): LogDraft = LogDraft(
    itemId = item.id,
    kind = kind,
    weightStepGrams = item.weightStepGrams,
    values = item.preparedSetValues(kind),
    warmUp = false,
    unit = unit,
)

/** Text of the previous result: its date and the working sets. */
@Composable
fun logLastText(
    kind: SetKind,
    last: LastResult?,
    today: LocalDate,
    unit: WeightUnit = LocalWeightUnit.current,
): String? {
    if (last == null) return null
    val working = last.sets.filter { !it.warmUp }
    if (working.isEmpty()) return null
    val parts = mutableListOf<String>()
    for (set in working) {
        parts += setText(kind, set.values, unit = unit)
    }
    val sets = parts.joinToString(", ")
    return stringResource(Res.string.log_last_time, formatDate(last.date, today), sets)
}

private const val LOG_SLOT_COUNT = 4
