package io.github.guluevruslan.bybb.ui

import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.ThemeChoice

/** Writes of the application defaults from the settings screens. */
interface SettingActions {
    suspend fun setRestSeconds(seconds: Int)
    suspend fun setExtendSeconds(seconds: Int)
    suspend fun setWeightStepGrams(grams: Int)
    suspend fun setPrepSeconds(seconds: Int)
    suspend fun setTheme(theme: ThemeChoice)
    suspend fun setLanguage(language: LanguageChoice)
    suspend fun setWeightUnit(unit: WeightUnit)
    suspend fun setNotifyWorkouts(on: Boolean)
    suspend fun setNotifyWorkoutReminders(on: Boolean)
    suspend fun setNotifyDuringWorkout(on: Boolean)
    suspend fun setNotifyIntakes(on: Boolean)
    suspend fun setIntakeRemindersOn(on: Boolean)
    suspend fun setIntakeReminderMode(mode: ReminderMode)
    suspend fun setCourseNoticesOn(on: Boolean)
    suspend fun setIntakeExactTime(on: Boolean)
}

/** The default actions for previews and tests: writes do nothing. */
object NoSettingActions : SettingActions {
    override suspend fun setRestSeconds(seconds: Int) = Unit

    override suspend fun setExtendSeconds(seconds: Int) = Unit

    override suspend fun setWeightStepGrams(grams: Int) = Unit

    override suspend fun setPrepSeconds(seconds: Int) = Unit

    override suspend fun setTheme(theme: ThemeChoice) = Unit

    override suspend fun setLanguage(language: LanguageChoice) = Unit

    override suspend fun setWeightUnit(unit: WeightUnit) = Unit

    override suspend fun setNotifyWorkouts(on: Boolean) = Unit

    override suspend fun setNotifyWorkoutReminders(on: Boolean) = Unit

    override suspend fun setNotifyDuringWorkout(on: Boolean) = Unit

    override suspend fun setNotifyIntakes(on: Boolean) = Unit

    override suspend fun setIntakeRemindersOn(on: Boolean) = Unit

    override suspend fun setIntakeReminderMode(mode: ReminderMode) = Unit

    override suspend fun setCourseNoticesOn(on: Boolean) = Unit

    override suspend fun setIntakeExactTime(on: Boolean) = Unit
}
