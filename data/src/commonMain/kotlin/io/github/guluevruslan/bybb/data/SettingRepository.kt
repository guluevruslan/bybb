package io.github.guluevruslan.bybb.data

import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class SettingRepository(database: BybbDatabase) {
    private val settingDao = database.settingDao()

    val notificationsAsked: Flow<Boolean> = settingDao.all()
        .map { rows -> rows.any { it.key == NOTIFICATIONS_ASKED_KEY && it.value == "1" } }
        .distinctUntilChanged()

    suspend fun setNotificationsAsked() {
        settingDao.put(SettingEntity(key = NOTIFICATIONS_ASKED_KEY, value = "1"))
    }

    suspend fun remindersCheckedAt(): Instant? {
        val millis = settingDao.value(REMINDERS_CHECKED_AT_KEY)?.toLongOrNull() ?: return null
        return try {
            Instant.fromEpochMilliseconds(millis)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    suspend fun setRemindersCheckedAt(at: Instant) {
        settingDao.put(
            SettingEntity(
                key = REMINDERS_CHECKED_AT_KEY,
                value = at.toEpochMilliseconds().toString(),
            ),
        )
    }

    private companion object {
        const val NOTIFICATIONS_ASKED_KEY = "notifications_asked"
        const val REMINDERS_CHECKED_AT_KEY = "reminders_checked_at"
    }
}
