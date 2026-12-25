package io.github.guluevruslan.bybb.ui

/** Writes of the application defaults from the settings screens. */
interface SettingActions {
    suspend fun setRestSeconds(seconds: Int)
    suspend fun setExtendSeconds(seconds: Int)
    suspend fun setWeightStepGrams(grams: Int)
    suspend fun setPrepSeconds(seconds: Int)
}

/** The default actions for previews and tests: writes do nothing. */
object NoSettingActions : SettingActions {
    override suspend fun setRestSeconds(seconds: Int) = Unit

    override suspend fun setExtendSeconds(seconds: Int) = Unit

    override suspend fun setWeightStepGrams(grams: Int) = Unit

    override suspend fun setPrepSeconds(seconds: Int) = Unit
}
