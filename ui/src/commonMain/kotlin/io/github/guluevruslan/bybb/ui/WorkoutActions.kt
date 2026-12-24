package io.github.guluevruslan.bybb.ui

interface WorkoutActions {
    suspend fun start(programId: String): String
    suspend fun finish(id: String)
    suspend fun cancel(id: String)
}
