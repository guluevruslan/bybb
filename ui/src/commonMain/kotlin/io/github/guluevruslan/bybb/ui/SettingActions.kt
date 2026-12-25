package io.github.guluevruslan.bybb.ui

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
}

/** The default actions for previews and tests: writes do nothing. */
object NoSettingActions : SettingActions {
    override suspend fun setRestSeconds(seconds: Int) = Unit

    override suspend fun setExtendSeconds(seconds: Int) = Unit

    override suspend fun setWeightStepGrams(grams: Int) = Unit

    override suspend fun setPrepSeconds(seconds: Int) = Unit

    override suspend fun setTheme(theme: ThemeChoice) = Unit

    override suspend fun setLanguage(language: LanguageChoice) = Unit
}
