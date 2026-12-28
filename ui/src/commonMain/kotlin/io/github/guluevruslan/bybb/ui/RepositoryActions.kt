package io.github.guluevruslan.bybb.ui

import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.data.BodyRepository
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.ProgramRepository
import io.github.guluevruslan.bybb.data.SettingRepository
import io.github.guluevruslan.bybb.data.WorkoutRepository
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.body.BodyActions
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** Passes the program writes of the app straight to the repository. */
class RepositoryProgramActions(
    private val programs: ProgramRepository,
) : ProgramActions {
    override suspend fun create(new: NewProgram): String = programs.create(new)

    override suspend fun changeItems(
        id: String,
        change: (List<ProgramItem>) -> List<ProgramItem>,
    ) {
        programs.changeItems(id, change)
    }

    override suspend fun change(
        id: String,
        name: String,
        color: ProgramColor,
        change: (List<ProgramItem>) -> List<ProgramItem>,
    ) {
        programs.change(id, name, color, change)
    }

    override suspend fun save(
        id: String,
        name: String,
        color: ProgramColor,
        figure: String?,
        notifyDuring: Boolean?,
        change: (List<ProgramItem>) -> List<ProgramItem>,
    ) {
        programs.save(id, name, color, figure, notifyDuring, change)
    }

    override suspend fun setFigure(id: String, figure: String?) {
        programs.setFigure(id, figure)
    }

    override suspend fun setSchedule(id: String, schedule: Schedule?) {
        programs.setSchedule(id, schedule)
    }

    override suspend fun setNotifyDuring(id: String, notifyDuring: Boolean?) {
        programs.setNotifyDuring(id, notifyDuring)
    }

    override suspend fun copy(id: String, name: String): String = programs.copy(id, name)

    override suspend fun delete(id: String) {
        programs.delete(id)
    }

    override suspend fun skipDay(programId: String, day: LocalDate, today: LocalDate) {
        programs.skipDay(programId, day, today)
    }

    override suspend fun restoreDay(programId: String, day: LocalDate) {
        programs.restoreDay(programId, day)
    }
}

/** Passes the workout writes of the app straight to the repository. */
class RepositoryWorkoutActions(
    private val workouts: WorkoutRepository,
) : WorkoutActions {
    override suspend fun start(programId: String): String = workouts.start(programId)

    override suspend fun finish(id: String) {
        workouts.finish(id)
    }

    override suspend fun cancel(id: String) {
        workouts.cancel(id)
    }

    override suspend fun logSet(
        itemId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
    ): String = workouts.logSet(itemId, kind, values, warmUp)

    override suspend fun correctSet(
        setId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
    ) {
        workouts.correctSet(setId, kind, values, warmUp)
    }

    override suspend fun correctSetAndDone(
        setId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
        itemId: String,
    ) {
        workouts.correctSetAndDone(setId, kind, values, warmUp, itemId)
    }

    override suspend fun deleteSet(setId: String) {
        workouts.deleteSet(setId)
    }

    override suspend fun setDone(itemId: String, done: Boolean) {
        workouts.setDone(itemId, done)
    }

    override suspend fun extendRest(workoutId: String) {
        workouts.extendRest(workoutId)
    }

    override suspend fun skipRest(workoutId: String) {
        workouts.skipRest(workoutId)
    }

    override suspend fun startTimer(
        itemId: String,
        goalSeconds: Int,
        meters: Int?,
        warmUp: Boolean,
    ) {
        workouts.startTimer(itemId, goalSeconds, meters, warmUp)
    }

    override suspend fun skipTimerPrep(itemId: String) {
        workouts.skipTimerPrep(itemId)
    }

    override suspend fun cancelTimer(itemId: String) {
        workouts.cancelTimer(itemId)
    }

    override suspend fun stopTimer(itemId: String): WorkoutSet? =
        workouts.stopTimer(itemId)

    override suspend fun setPrep(itemId: String, seconds: Int) {
        workouts.setPrep(itemId, seconds)
    }

    override suspend fun setExerciseNote(exerciseId: String, note: String) {
        workouts.setExerciseNote(exerciseId, note)
    }

    override suspend fun startActivity(itemId: String) {
        workouts.startActivity(itemId)
    }

    override suspend fun pauseActivity(itemId: String) {
        workouts.pauseActivity(itemId)
    }

    override suspend fun addActivityMinutes(itemId: String, minutes: Int) {
        workouts.addActivityMinutes(itemId, minutes)
    }

    override suspend fun logActivity(itemId: String): WorkoutSet? =
        workouts.logActivity(itemId)

    override suspend fun setStart(workoutId: String, at: Instant) {
        workouts.setStart(workoutId, at)
    }

    override suspend fun addItem(
        workoutId: String,
        exerciseId: String,
        restSeconds: Int?,
        weightStepGrams: Int?,
        prepSeconds: Int?,
        plannedMinutes: Int?,
    ): String = workouts.addItem(
        workoutId,
        exerciseId,
        restSeconds,
        weightStepGrams,
        prepSeconds,
        plannedMinutes,
    )

    override suspend fun removeItem(itemId: String) {
        workouts.removeItem(itemId)
    }

    override suspend fun moveItem(itemId: String, toIndex: Int) {
        workouts.moveItem(itemId, toIndex)
    }

    override suspend fun setNote(workoutId: String, note: String) {
        workouts.setNote(workoutId, note)
    }

    override suspend fun deleteFinished(id: String) {
        workouts.deleteFinished(id)
    }

    override suspend fun setFinishedMinutes(workoutId: String, minutes: Int) {
        workouts.setFinishedMinutes(workoutId, minutes)
    }

    override suspend fun addFinishedItem(workoutId: String, exerciseId: String): String =
        workouts.addFinishedItem(workoutId, exerciseId)

    override suspend fun addFinishedSet(
        itemId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
    ): String = workouts.addFinishedSet(itemId, kind, values, warmUp)

    override suspend fun correctFinishedSet(
        setId: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
    ) {
        workouts.correctFinishedSet(setId, kind, values, warmUp)
    }

    override suspend fun setFinishedActivity(itemId: String, seconds: Int) {
        workouts.setFinishedActivity(itemId, seconds)
    }

    override suspend fun deleteFinishedSet(setId: String): Boolean =
        workouts.deleteFinishedSet(setId)
}

/** Passes the body writes of the app straight to the repository. */
class RepositoryBodyActions(
    private val body: BodyRepository,
) : BodyActions {
    override suspend fun save(day: LocalDate, values: Map<BodyMetric, Int>, today: LocalDate) {
        body.save(day, values, today)
    }

    override suspend fun delete(metric: BodyMetric, day: LocalDate) {
        body.delete(metric, day)
    }

    override suspend fun setSex(sex: Sex?) {
        body.setSex(sex)
    }

    override suspend fun setBirthDate(date: LocalDate?) {
        body.setBirthDate(date)
    }

    override suspend fun setHeight(heightMillimetres: Int?) {
        body.setHeight(heightMillimetres)
    }
}

/**
 * Passes the setting writes to the repository. The theme touches the Android night mode
 * and the language touches the Android locale, so both after-the-write steps stay with
 * the caller; the language is not stored in the repository.
 */
class RepositorySettingActions(
    private val settings: SettingRepository,
    private val onTheme: (ThemeChoice) -> Unit,
    private val onLanguage: (LanguageChoice) -> Unit,
) : SettingActions {
    override suspend fun setRestSeconds(seconds: Int) {
        settings.setRestSeconds(seconds)
    }

    override suspend fun setExtendSeconds(seconds: Int) {
        settings.setExtendSeconds(seconds)
    }

    override suspend fun setWeightStepGrams(grams: Int) {
        settings.setWeightStepGrams(grams)
    }

    override suspend fun setPrepSeconds(seconds: Int) {
        settings.setPrepSeconds(seconds)
    }

    override suspend fun setNotifyWorkouts(on: Boolean) {
        settings.setNotifyWorkouts(on)
    }

    override suspend fun setNotifyWorkoutReminders(on: Boolean) {
        settings.setNotifyWorkoutReminders(on)
    }

    override suspend fun setNotifyDuringWorkout(on: Boolean) {
        settings.setNotifyDuringWorkout(on)
    }

    override suspend fun setNotifyIntakes(on: Boolean) {
        settings.setNotifyIntakes(on)
    }

    override suspend fun setIntakeRemindersOn(on: Boolean) {
        settings.setIntakeRemindersOn(on)
    }

    override suspend fun setIntakeReminderMode(mode: ReminderMode) {
        settings.setIntakeReminderMode(mode)
    }

    override suspend fun setCourseNoticesOn(on: Boolean) {
        settings.setCourseNoticesOn(on)
    }

    override suspend fun setIntakeExactTime(on: Boolean) {
        settings.setIntakeExactTime(on)
    }

    override suspend fun setTheme(theme: ThemeChoice) {
        settings.setTheme(theme)
        onTheme(theme)
    }

    override suspend fun setWeightUnit(unit: WeightUnit) {
        settings.setWeightUnit(unit)
    }

    override suspend fun setLanguage(language: LanguageChoice) {
        onLanguage(language)
    }
}
