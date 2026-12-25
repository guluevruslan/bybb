package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal object SettingKeys {
    const val NOTIFICATIONS_ASKED = "notifications_asked"
    const val REMINDERS_CHECKED_AT = "reminders_checked_at"
    const val REST_SECONDS = "rest_seconds"
    const val EXTEND_SECONDS = "extend_seconds"
    const val WEIGHT_STEP_GRAMS = "weight_step_grams"
    const val PREP_SECONDS = "prep_seconds"
    const val THEME = "theme"
    const val LANGUAGE = "language"
}

class SettingRepository(database: BybbDatabase) {
    private val settingDao = database.settingDao()

    val notificationsAsked: Flow<Boolean> = settingDao.all()
        .map { rows -> rows.any { it.key == SettingKeys.NOTIFICATIONS_ASKED && it.value == "1" } }
        .distinctUntilChanged()

    /**
     * All application settings as one flow. A missing, broken or out-of-range
     * stored value reads as the default and never throws.
     */
    val settings: Flow<AppSettings> = settingDao.all()
        .map { rows ->
            val values = rows.associate { it.key to it.value }
            AppSettings(
                restSeconds = AppSettings.restSecondsOr(values[SettingKeys.REST_SECONDS]),
                extendSeconds = AppSettings.extendSecondsOr(values[SettingKeys.EXTEND_SECONDS]),
                weightStepGrams = AppSettings.weightStepGramsOr(values[SettingKeys.WEIGHT_STEP_GRAMS]),
                prepSeconds = AppSettings.prepSecondsOr(values[SettingKeys.PREP_SECONDS]),
                theme = AppSettings.themeOr(values[SettingKeys.THEME]),
                language = AppSettings.languageOr(values[SettingKeys.LANGUAGE]),
            )
        }
        .distinctUntilChanged()

    suspend fun setRestSeconds(seconds: Int) {
        require(seconds in AppSettings.MIN_REST_SECONDS..AppSettings.MAX_REST_SECONDS) {
            "restSeconds must be in ${AppSettings.MIN_REST_SECONDS}.." +
                "${AppSettings.MAX_REST_SECONDS}, was $seconds"
        }
        settingDao.put(SettingEntity(SettingKeys.REST_SECONDS, seconds.toString()))
    }

    suspend fun setExtendSeconds(seconds: Int) {
        require(seconds in AppSettings.MIN_EXTEND_SECONDS..AppSettings.MAX_EXTEND_SECONDS) {
            "extendSeconds must be in ${AppSettings.MIN_EXTEND_SECONDS}.." +
                "${AppSettings.MAX_EXTEND_SECONDS}, was $seconds"
        }
        settingDao.put(SettingEntity(SettingKeys.EXTEND_SECONDS, seconds.toString()))
    }

    suspend fun setWeightStepGrams(grams: Int) {
        require(grams in AppSettings.MIN_WEIGHT_STEP_GRAMS..AppSettings.MAX_WEIGHT_STEP_GRAMS) {
            "weightStepGrams must be in ${AppSettings.MIN_WEIGHT_STEP_GRAMS}.." +
                "${AppSettings.MAX_WEIGHT_STEP_GRAMS}, was $grams"
        }
        settingDao.put(SettingEntity(SettingKeys.WEIGHT_STEP_GRAMS, grams.toString()))
    }

    suspend fun setPrepSeconds(seconds: Int) {
        require(seconds in AppSettings.MIN_PREP_SECONDS..AppSettings.MAX_PREP_SECONDS) {
            "prepSeconds must be in ${AppSettings.MIN_PREP_SECONDS}.." +
                "${AppSettings.MAX_PREP_SECONDS}, was $seconds"
        }
        settingDao.put(SettingEntity(SettingKeys.PREP_SECONDS, seconds.toString()))
    }

    suspend fun setTheme(theme: ThemeChoice) {
        settingDao.put(SettingEntity(SettingKeys.THEME, theme.name))
    }

    suspend fun setLanguage(language: LanguageChoice) {
        settingDao.put(SettingEntity(SettingKeys.LANGUAGE, language.name))
    }

    suspend fun setNotificationsAsked() {
        settingDao.put(SettingEntity(key = SettingKeys.NOTIFICATIONS_ASKED, value = "1"))
    }

    suspend fun remindersCheckedAt(): Instant? {
        val millis = settingDao.value(SettingKeys.REMINDERS_CHECKED_AT)?.toLongOrNull() ?: return null
        return try {
            Instant.fromEpochMilliseconds(millis)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    suspend fun setRemindersCheckedAt(at: Instant) {
        settingDao.put(
            SettingEntity(
                key = SettingKeys.REMINDERS_CHECKED_AT,
                value = at.toEpochMilliseconds().toString(),
            ),
        )
    }
}
