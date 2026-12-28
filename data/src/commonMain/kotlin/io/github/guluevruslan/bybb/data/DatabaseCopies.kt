package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.data.backup.BackupFiles
import kotlinx.datetime.LocalDate

/** Number of different days after a migration until the copy before it is deleted. */
internal const val MIGRATION_COPY_KEEP_DAYS = 7

/**
 * Cleans up `bybb-before-v<N>.db` copies after the database was opened successfully
 * on [today]. Copies of older versions are deleted as soon as a newer copy exists.
 * The copy of the newest migration is kept until the app was opened on
 * [MIGRATION_COPY_KEEP_DAYS] different days after the migration; the days are
 * remembered in `device_setting`.
 */
suspend fun cleanUpDatabaseCopies(
    database: BybbDatabase,
    path: String,
    files: BackupFiles,
    today: LocalDate,
) {
    val directory = path.substringBeforeLast('/', "")
    val deviceSettings = database.deviceSettingDao()
    val copies = files.list().filter { file ->
        isMigrationCopy(file) && file.substringBeforeLast('/', "") == directory
    }
    if (copies.isEmpty()) {
        if (deviceSettings.value(SettingKeys.MIGRATION_COPY_DAYS) != null) {
            deviceSettings.delete(SettingKeys.MIGRATION_COPY_DAYS)
        }
        return
    }
    val newest = copies.maxOf { migrationCopyVersion(it) ?: 0 }
    for (copy in copies) {
        val version = migrationCopyVersion(copy) ?: continue
        if (version < newest) files.delete(copy)
    }
    val remaining = copies.filter { migrationCopyVersion(it) == newest }
    val stored = deviceSettings.value(SettingKeys.MIGRATION_COPY_DAYS).orEmpty()
    val days = stored.split(',')
        .mapNotNull { it.trim().toLongOrNull() }
        .toMutableSet()
    val todayDay = today.toEpochDays().toLong()
    if (days.add(todayDay)) {
        deviceSettings.put(
            DeviceSettingEntity(
                key = SettingKeys.MIGRATION_COPY_DAYS,
                value = days.sorted().joinToString(","),
            ),
        )
    }
    if (days.size >= MIGRATION_COPY_KEEP_DAYS) {
        for (copy in remaining) files.delete(copy)
        deviceSettings.delete(SettingKeys.MIGRATION_COPY_DAYS)
    }
}
