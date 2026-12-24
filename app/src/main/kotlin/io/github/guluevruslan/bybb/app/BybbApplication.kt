package io.github.guluevruslan.bybb.app

import android.app.Application
import io.github.guluevruslan.bybb.data.BybbDatabase
import io.github.guluevruslan.bybb.data.ExerciseRepository
import io.github.guluevruslan.bybb.data.ProgramRepository
import io.github.guluevruslan.bybb.data.WorkoutRepository
import io.github.guluevruslan.bybb.data.openDatabase

class BybbApplication : Application() {
    private val database: BybbDatabase by lazy { openDatabase(this) }

    val programs: ProgramRepository by lazy { ProgramRepository(database) }

    val exercises: ExerciseRepository by lazy { ExerciseRepository(database) }

    val workouts: WorkoutRepository by lazy { WorkoutRepository(database) }
}
