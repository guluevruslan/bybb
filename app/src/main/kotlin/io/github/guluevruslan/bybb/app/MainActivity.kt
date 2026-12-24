package io.github.guluevruslan.bybb.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.ProgramActions
import io.github.guluevruslan.bybb.ui.WorkoutActions
import io.github.guluevruslan.bybb.ui.rememberAppState
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class MainActivity : ComponentActivity() {
    private var today by mutableStateOf(currentDate())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val app = application as BybbApplication
            val state = rememberAppState()
            val actions = remember {
                object : ProgramActions {
                    override suspend fun create(new: NewProgram): String = app.programs.create(new)

                    override suspend fun changeItems(
                        id: String,
                        change: (List<ProgramItem>) -> List<ProgramItem>,
                    ) {
                        app.programs.changeItems(id, change)
                    }

                    override suspend fun change(
                        id: String,
                        name: String,
                        color: ProgramColor,
                        change: (List<ProgramItem>) -> List<ProgramItem>,
                    ) {
                        app.programs.change(id, name, color, change)
                    }

                    override suspend fun setSchedule(id: String, schedule: Schedule?) {
                        app.programs.setSchedule(id, schedule)
                    }

                    override suspend fun copy(id: String, name: String): String =
                        app.programs.copy(id, name)

                    override suspend fun delete(id: String) {
                        app.programs.delete(id)
                    }
                }
            }
            val workoutActions = remember {
                object : WorkoutActions {
                    override suspend fun start(programId: String): String = app.workouts.start(programId)

                    override suspend fun finish(id: String) {
                        app.workouts.finish(id)
                    }

                    override suspend fun cancel(id: String) {
                        app.workouts.cancel(id)
                    }

                    override suspend fun logSet(
                        itemId: String,
                        kind: SetKind,
                        values: SetValues,
                        warmUp: Boolean,
                    ): String = app.workouts.logSet(itemId, kind, values, warmUp)

                    override suspend fun correctSet(
                        setId: String,
                        kind: SetKind,
                        values: SetValues,
                        warmUp: Boolean,
                    ) {
                        app.workouts.correctSet(setId, kind, values, warmUp)
                    }

                    override suspend fun setDone(itemId: String, done: Boolean) {
                        app.workouts.setDone(itemId, done)
                    }

                    override suspend fun extendRest(workoutId: String) {
                        app.workouts.extendRest(workoutId)
                    }

                    override suspend fun skipRest(workoutId: String) {
                        app.workouts.skipRest(workoutId)
                    }

                    override suspend fun setExerciseNote(exerciseId: String, note: String) {
                        app.workouts.setExerciseNote(exerciseId, note)
                    }
                }
            }
            BackHandler(enabled = state.canGoBack) { state.back() }
            val dark = isSystemInDarkTheme()
            val view = LocalView.current
            val lightStatusBars = state.screen != AppScreen.Card &&
                state.screen != AppScreen.Log &&
                !dark
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                if (controller.isAppearanceLightStatusBars != lightStatusBars) {
                    controller.isAppearanceLightStatusBars = lightStatusBars
                }
            }
            BybbApp(
                state = state,
                programs = app.programs.programs,
                ownExercises = app.exercises.own,
                actions = actions,
                createExercise = app.exercises::create,
                today = today,
                dark = dark,
                workout = app.workouts.running,
                exerciseNotes = app.workouts.exerciseNotes,
                workoutActions = workoutActions,
                now = Clock.System::now,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        today = currentDate()
    }
}

private fun currentDate(): LocalDate =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
