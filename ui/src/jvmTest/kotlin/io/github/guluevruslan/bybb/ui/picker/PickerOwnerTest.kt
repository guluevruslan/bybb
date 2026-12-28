package io.github.guluevruslan.bybb.ui.picker

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import kotlinx.datetime.UtcOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class PickerOwnerTest {
    private val startedAt = Instant.parse("2026-12-24T18:00:00Z")

    private fun workoutItem(exerciseId: String) = WorkoutItem(
        id = "item-$exerciseId",
        exerciseId = exerciseId,
        restSeconds = null,
        weightStepGrams = null,
        prepSeconds = null,
        plannedMinutes = null,
        done = false,
        sets = emptyList(),
        last = null,
        timer = null,
    )

    private fun workout(items: List<WorkoutItem>) = Workout(
        id = "w1",
        programId = "p1",
        name = "Workout",
        color = ProgramColor.MAIN.first(),
        startedAt = startedAt,
        note = "",
        rest = RestTimer(),
        items = items,
    )

    private fun finished(items: List<WorkoutItem>) = FinishedWorkout(
        id = "w1",
        programId = "p1",
        name = "Past workout",
        color = ProgramColor.MAIN.first(),
        startedAt = startedAt,
        finishedAt = startedAt,
        offset = UtcOffset(seconds = 10_800),
        note = "",
        items = items,
    )

    private fun program(items: List<ProgramItem>) = Program(
        id = "p1",
        name = "Program",
        color = ProgramColor.MAIN.first(),
        schedule = null,
        items = items,
        lastWorkout = null,
    )

    private fun programItem(exerciseId: String) = ProgramItem(
        id = "item-$exerciseId",
        exerciseId = exerciseId,
        restSeconds = null,
        weightStepGrams = null,
        prepSeconds = null,
        plannedMinutes = null,
    )

    @Test
    fun runningWorkout() {
        val owner = PickerOwner.RunningWorkout(
            workout = workout(listOf(workoutItem("row"), workoutItem("squat"))),
            selected = setOf("row", "plank"),
            fromEdit = true,
        )

        assertEquals(PickerEntry(chosen = true, alreadyInWorkout = false), pickerEntry(owner, "row"))
        assertEquals(PickerEntry(chosen = true, alreadyInWorkout = false), pickerEntry(owner, "plank"))
        assertEquals(PickerEntry(chosen = false, alreadyInWorkout = false), pickerEntry(owner, "squat"))
        assertEquals(2, owner.chosenCount())
    }

    @Test
    fun pastWorkout() {
        val owner = PickerOwner.PastWorkout(
            workout = finished(listOf(workoutItem("row"))),
        )

        assertEquals(PickerEntry(chosen = false, alreadyInWorkout = true), pickerEntry(owner, "row"))
        assertEquals(PickerEntry(chosen = false, alreadyInWorkout = false), pickerEntry(owner, "squat"))
        assertEquals(0, owner.chosenCount())
        assertFalse(pickerEntry(owner, "row").chosen)
        assertTrue(pickerEntry(owner, "row").alreadyInWorkout)
    }

    @Test
    fun savedProgram() {
        val owner = PickerOwner.SavedProgram(
            program = program(listOf(programItem("row"), programItem("squat"))),
        )

        assertEquals(PickerEntry(chosen = true, alreadyInWorkout = false), pickerEntry(owner, "row"))
        assertEquals(PickerEntry(chosen = false, alreadyInWorkout = false), pickerEntry(owner, "plank"))
        assertEquals(2, owner.chosenCount())
    }

    @Test
    fun draftProgram() {
        val owner = PickerOwner.DraftProgram(
            name = "New",
            chosen = listOf("row", "squat"),
            editing = false,
        )

        assertEquals(PickerEntry(chosen = true, alreadyInWorkout = false), pickerEntry(owner, "row"))
        assertEquals(PickerEntry(chosen = false, alreadyInWorkout = false), pickerEntry(owner, "plank"))
        assertEquals(2, owner.chosenCount())
    }
}
