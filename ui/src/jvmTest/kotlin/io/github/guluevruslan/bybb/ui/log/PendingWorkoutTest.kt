package io.github.guluevruslan.bybb.ui.log

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class PendingWorkoutTest {
    private fun set(
        id: String,
        weight: Int = 50_000,
        reps: Int = 10,
        warmUp: Boolean = false,
    ) = WorkoutSet(
        id = id,
        values = SetValues(weightGrams = weight, reps = reps),
        warmUp = warmUp,
    )

    private fun item(id: String, sets: List<WorkoutSet> = emptyList()) = WorkoutItem(
        id = id,
        exerciseId = "e-$id",
        restSeconds = null,
        weightStepGrams = null,
        prepSeconds = null,
        plannedMinutes = null,
        done = false,
        sets = sets,
        last = null,
    )

    private fun workout(vararg items: WorkoutItem) = Workout(
        id = "w1",
        programId = null,
        name = "Workout",
        color = ProgramColor(0x1F3FD6),
        startedAt = Instant.fromEpochSeconds(0),
        note = "",
        rest = RestTimer(),
        items = items.toList(),
    )

    @Test
    fun replaceKeepsOrderOfOthersAndPutsSetLast() {
        val pending = PendingWorkout()
        pending.add("i1", set("s1"))
        pending.add("i1", set("s2"))
        pending.add("i1", set("s3"))
        pending.replace("i1", set("s2", weight = 60_000))
        assertEquals(
            listOf("s1", "s3", "s2"),
            pending.sets["i1"].orEmpty().map { it.id },
        )
        assertEquals(60_000, pending.sets["i1"]?.last()?.values?.weightGrams)
    }

    @Test
    fun replaceOnEmptyItemStoresTheSet() {
        val pending = PendingWorkout()
        pending.replace("i1", set("s1"))
        assertEquals(listOf(set("s1")), pending.sets["i1"])
        assertTrue(pending.anyPending)
    }

    @Test
    fun hideLeavesEmptyListAndHidesSet() {
        val pending = PendingWorkout()
        pending.add("i1", set("s1"))
        pending.hide("i1", "s1")
        assertEquals(emptyList(), pending.sets["i1"])
        assertEquals(setOf("s1"), pending.hiddenIds)
        assertFalse(pending.anyPending)
    }

    @Test
    fun hideWithoutPendingSetsStillStoresEmptyList() {
        val pending = PendingWorkout()
        pending.hide("i1", "s9")
        assertTrue("i1" in pending.sets)
        assertEquals(emptyList(), pending.sets["i1"])
        assertEquals(setOf("s9"), pending.hiddenIds)
    }

    @Test
    fun deliverRemovesDeliveredEqualSet() {
        val pending = PendingWorkout()
        pending.add("i1", set("s1"))
        pending.deliver(workout(item("i1", listOf(set("s1")))))
        assertTrue(pending.sets.isEmpty())
        assertFalse(pending.anyPending)
    }

    @Test
    fun deliverKeepsSetWithOtherValuesOrWarmUp() {
        val pending = PendingWorkout()
        pending.add("i1", set("s1", weight = 60_000))
        pending.add("i1", set("s2", warmUp = true))
        pending.deliver(
            workout(
                item(
                    "i1",
                    listOf(
                        set("s1", weight = 50_000),
                        set("s2", warmUp = false),
                    ),
                ),
            ),
        )
        assertEquals(listOf("s1", "s2"), pending.sets["i1"].orEmpty().map { it.id })
    }

    @Test
    fun deliverRemovesUnknownItemsAndGoneHiddenIds() {
        val pending = PendingWorkout()
        pending.add("i1", set("s1"))
        pending.add("gone", set("s2"))
        pending.hide("i1", "s3")
        pending.hide("i1", "s4")
        pending.deliver(workout(item("i1", listOf(set("s1"), set("s4")))))
        assertFalse("gone" in pending.sets)
        assertEquals(setOf("s4"), pending.hiddenIds)
    }

    @Test
    fun clearEmptiesSetsAndHiddenIds() {
        val pending = PendingWorkout()
        pending.add("i1", set("s1"))
        pending.hide("i1", "s2")
        pending.clear()
        assertTrue(pending.sets.isEmpty())
        assertTrue(pending.hiddenIds.isEmpty())
        assertFalse(pending.anyPending)
    }

    @Test
    fun onlyReplacesListWithOneSet() {
        val pending = PendingWorkout()
        pending.add("i1", set("s1"))
        pending.add("i1", set("s2"))
        pending.only("i1", set("s3"))
        assertEquals(listOf(set("s3")), pending.sets["i1"])
    }

    @Test
    fun effectiveAppliesCorrectionAndHidesSet() {
        val pending = PendingWorkout()
        val stored = item("i1", listOf(set("s1"), set("s2")))
        pending.replace("i1", set("s1", weight = 70_000))
        pending.hide("i1", "s2")
        assertEquals(listOf(set("s1", weight = 70_000)), pending.effective(stored))
    }
}
