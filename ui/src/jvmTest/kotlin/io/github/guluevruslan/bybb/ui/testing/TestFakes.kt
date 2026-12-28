package io.github.guluevruslan.bybb.ui.testing

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.ProgramActions
import io.github.guluevruslan.bybb.ui.WorkoutActions
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

object NoProgramActions : ProgramActions {
    override suspend fun create(new: NewProgram): String = error("Not used")
    override suspend fun changeItems(
        id: String,
        change: (List<ProgramItem>) -> List<ProgramItem>,
    ) = error("Not used")
    override suspend fun change(
        id: String,
        name: String,
        color: ProgramColor,
        change: (List<ProgramItem>) -> List<ProgramItem>,
    ) = error("Not used")
    override suspend fun setFigure(id: String, figure: String?) = Unit
    override suspend fun setNotifyDuring(id: String, notifyDuring: Boolean?) = Unit
    override suspend fun setSchedule(id: String, schedule: Schedule?) = error("Not used")
    override suspend fun copy(id: String, name: String): String = error("Not used")
    override suspend fun delete(id: String) = error("Not used")
    override suspend fun skipDay(programId: String, day: LocalDate, today: LocalDate) =
        error("Not used")
    override suspend fun restoreDay(programId: String, day: LocalDate) = error("Not used")
}

object NoWorkoutActions : WorkoutActions {
    override suspend fun start(programId: String): String = error("Not used")
    override suspend fun finish(id: String) = error("Not used")
    override suspend fun cancel(id: String) = error("Not used")
    override suspend fun logSet(
        itemId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
    ): String = error("Not used")
    override suspend fun correctSet(
        setId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
    ) = error("Not used")
    override suspend fun deleteSet(setId: String) = error("Not used")
    override suspend fun setDone(itemId: String, done: Boolean) = error("Not used")
    override suspend fun extendRest(workoutId: String) = error("Not used")
    override suspend fun skipRest(workoutId: String) = error("Not used")
    override suspend fun startTimer(
        itemId: String,
        goalSeconds: Int,
        meters: Int?,
        warmUp: Boolean,
    ) = error("Not used")
    override suspend fun skipTimerPrep(itemId: String) = error("Not used")
    override suspend fun cancelTimer(itemId: String) = error("Not used")
    override suspend fun stopTimer(itemId: String): WorkoutSet? = error("Not used")
    override suspend fun setPrep(itemId: String, seconds: Int) = error("Not used")
    override suspend fun setExerciseNote(exerciseId: String, note: String) = error("Not used")
    override suspend fun startActivity(itemId: String) = error("Not used")
    override suspend fun pauseActivity(itemId: String) = error("Not used")
    override suspend fun addActivityMinutes(itemId: String, minutes: Int) = error("Not used")
    override suspend fun logActivity(itemId: String): WorkoutSet? = error("Not used")
    override suspend fun setStart(workoutId: String, at: Instant) = error("Not used")
    override suspend fun addItem(
        workoutId: String,
        exerciseId: String,
        restSeconds: Int?,
        weightStepGrams: Int?,
        prepSeconds: Int?,
        plannedMinutes: Int?,
    ): String = error("Not used")
    override suspend fun removeItem(itemId: String) = error("Not used")
    override suspend fun moveItem(itemId: String, toIndex: Int) = error("Not used")
    override suspend fun setNote(workoutId: String, note: String) = error("Not used")
    override suspend fun deleteFinished(id: String) = error("Not used")
    override suspend fun setFinishedMinutes(workoutId: String, minutes: Int) = error("Not used")
    override suspend fun addFinishedItem(workoutId: String, exerciseId: String): String =
        error("Not used")
    override suspend fun addFinishedSet(
        itemId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
    ): String = error("Not used")
    override suspend fun correctFinishedSet(
        setId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
    ) = error("Not used")
    override suspend fun setFinishedActivity(itemId: String, seconds: Int) = error("Not used")
    override suspend fun deleteFinishedSet(setId: String): Boolean = error("Not used")
}
