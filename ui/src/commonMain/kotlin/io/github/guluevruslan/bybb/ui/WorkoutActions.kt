package io.github.guluevruslan.bybb.ui

import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues

interface WorkoutActions {
    suspend fun start(programId: String): String
    suspend fun finish(id: String)
    suspend fun cancel(id: String)
    suspend fun logSet(itemId: String, kind: SetKind, values: SetValues, warmUp: Boolean): String
    suspend fun correctSet(setId: String, kind: SetKind, values: SetValues, warmUp: Boolean)
    suspend fun setDone(itemId: String, done: Boolean)
    suspend fun extendRest(workoutId: String)
    suspend fun skipRest(workoutId: String)
    suspend fun setExerciseNote(exerciseId: String, note: String)
}
