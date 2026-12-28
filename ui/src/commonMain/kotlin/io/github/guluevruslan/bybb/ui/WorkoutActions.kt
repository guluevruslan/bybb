package io.github.guluevruslan.bybb.ui

import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.WorkoutSet
import kotlin.time.Instant

interface WorkoutActions {
    suspend fun start(programId: String): String
    suspend fun finish(id: String)
    suspend fun cancel(id: String)
    suspend fun logSet(itemId: String, kind: SetKind, values: SetValues, warmUp: Boolean): String
    suspend fun correctSet(setId: String, kind: SetKind, values: SetValues, warmUp: Boolean)
    suspend fun correctSetAndDone(
        setId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
        itemId: String,
    ) {
        correctSet(setId, kind, values, warmUp)
        setDone(itemId, true)
    }
    suspend fun deleteSet(setId: String)
    suspend fun setDone(itemId: String, done: Boolean)
    suspend fun extendRest(workoutId: String)
    suspend fun skipRest(workoutId: String)
    suspend fun startTimer(itemId: String, goalSeconds: Int, meters: Int?, warmUp: Boolean)
    suspend fun skipTimerPrep(itemId: String)
    suspend fun cancelTimer(itemId: String)
    suspend fun stopTimer(itemId: String): WorkoutSet?
    suspend fun setPrep(itemId: String, seconds: Int)
    suspend fun setExerciseNote(exerciseId: String, note: String)
    suspend fun startActivity(itemId: String)
    suspend fun pauseActivity(itemId: String)
    suspend fun addActivityMinutes(itemId: String, minutes: Int)
    suspend fun logActivity(itemId: String): WorkoutSet?
    suspend fun setStart(workoutId: String, at: Instant)
    suspend fun addItem(
        workoutId: String,
        exerciseId: String,
        restSeconds: Int?,
        weightStepGrams: Int?,
        prepSeconds: Int?,
        plannedMinutes: Int?,
    ): String
    suspend fun removeItem(itemId: String)
    suspend fun moveItem(itemId: String, toIndex: Int)
    suspend fun setNote(workoutId: String, note: String)
    suspend fun deleteFinished(id: String)
    suspend fun setFinishedMinutes(workoutId: String, minutes: Int)
    suspend fun addFinishedItem(workoutId: String, exerciseId: String): String
    suspend fun addFinishedSet(itemId: String, kind: SetKind, values: SetValues, warmUp: Boolean): String
    suspend fun correctFinishedSet(setId: String, kind: SetKind, values: SetValues, warmUp: Boolean)
    suspend fun setFinishedActivity(itemId: String, seconds: Int)
    suspend fun deleteFinishedSet(setId: String): Boolean
}
