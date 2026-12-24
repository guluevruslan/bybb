package io.github.guluevruslan.bybb.data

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

    private companion object {
        const val NOTIFICATIONS_ASKED_KEY = "notifications_asked"
    }
}
