package io.github.guluevruslan.bybb.ui.log

import androidx.compose.runtime.mutableStateMapOf
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet

/**
 * Sets logged or corrected in this session but not delivered by the workout
 * flow yet: new sets are added, corrected sets override the delivered ones
 * until the flow carries the same values. Deleted sets stay hidden until the
 * flow drops them.
 */
internal class PendingWorkout {
    private val pending = mutableStateMapOf<String, List<WorkoutSet>>()
    private val hidden = mutableStateMapOf<String, Boolean>()

    val sets: Map<String, List<WorkoutSet>>
        get() = pending

    val hiddenIds: Set<String>
        get() = hidden.keys

    val anyPending: Boolean
        get() = pending.values.any { it.isNotEmpty() }

    fun effective(item: WorkoutItem): List<WorkoutSet> =
        effectiveSetsOf(item, pending[item.id].orEmpty(), hidden.keys)

    /** Stores [set] in place of a pending set with the same id, at the end of the list. */
    fun replace(itemId: String, set: WorkoutSet) {
        val others = pending[itemId].orEmpty().filterNot { it.id == set.id }
        pending[itemId] = others + set
    }

    fun add(itemId: String, set: WorkoutSet) {
        pending[itemId] = pending[itemId].orEmpty() + set
    }

    fun only(itemId: String, set: WorkoutSet) {
        pending[itemId] = listOf(set)
    }

    /** Hides [setId] and drops it from the pending sets of [itemId], even when the list becomes empty. */
    fun hide(itemId: String, setId: String) {
        hidden[setId] = true
        pending[itemId] = pending[itemId].orEmpty().filterNot { it.id == setId }
    }

    fun clear() {
        pending.clear()
        hidden.clear()
    }

    /** Drops what [workout] no longer has: unknown items, hidden ids and delivered pending sets. */
    fun deliver(workout: Workout) {
        val itemIds = workout.items.map { it.id }.toSet()
        pending.keys.filterNot { it in itemIds }.forEach(pending::remove)
        val deliveredIds = workout.items
            .flatMap { item -> item.sets.map { it.id } }
            .toSet()
        hidden.keys.filterNot { it in deliveredIds }.forEach(hidden::remove)
        val present = workout.items.associate { item ->
            item.id to item.sets.associateBy { it.id }
        }
        pending.keys.toList().forEach { itemId ->
            val delivered = present[itemId].orEmpty()
            val left = pending[itemId].orEmpty().filterNot { pendingSet ->
                val set = delivered[pendingSet.id]
                set != null && set.values == pendingSet.values && set.warmUp == pendingSet.warmUp
            }
            if (left.isEmpty()) pending.remove(itemId) else pending[itemId] = left
        }
    }
}
