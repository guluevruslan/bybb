package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class IntakeRepository(
    database: BybbDatabase,
    private val newId: () -> String = { Uuid.random().toString() },
) {
    private val intakeDao = database.intakeDao()

    val items: Flow<List<IntakeItem>> = combine(
        intakeDao.items(),
        intakeDao.plans(),
        intakeDao.times(),
        intakeDao.pauses(),
    ) { itemRows, planRows, timeRows, pauseRows ->
        val plansByItem = planRows.groupBy { it.itemId }
        val timesByItem = timeRows.groupBy { it.itemId }
        val pausesByItem = pauseRows.groupBy { it.itemId }
        itemRows.mapNotNull { entity ->
            entity.toIntakeItem(
                planRows = plansByItem[entity.id].orEmpty(),
                timeRows = timesByItem[entity.id].orEmpty(),
                pauseRows = pausesByItem[entity.id].orEmpty(),
            )
        }
    }.distinctUntilChanged()

    /** Marked intakes of [from]..[to], both days inclusive. */
    fun records(from: LocalDate, to: LocalDate): Flow<List<IntakeRecord>> {
        require(from <= to) { "Range $from..$to is reversed" }
        val fromDay = from.toEpochDays().toInt()
        val toDay = to.toEpochDays().toInt()
        return intakeDao.recordsBetween(fromDay, toDay)
            .map { rows -> rows.mapNotNull { it.toIntakeRecord() } }
            .distinctUntilChanged()
    }

    suspend fun saveItem(item: IntakeItem): String {
        val id = item.id.ifBlank { newId() }
        val reminder = item.reminder
        val entity = IntakeItemEntity(
            id = id,
            name = cleanName(item.name),
            kind = item.kind.name,
            unit = item.unit.name,
            meal = item.meal.name,
            finishedOn = item.finishedOn?.toEpochDays()?.toInt(),
            position = 0,
            remind = reminder.on,
            remindEvery = reminder.repeatEvery(),
            remindMode = reminder.modeName(),
            nightRepeats = reminder.nightRepeats,
            showName = reminder.showName,
        )
        val plans = item.plans.map { it.toEntity(id) }
        val times = item.plans.flatMap { it.toTimeEntities(id) }
        val pauses = item.pauses.map { it.toEntity(id) }
        intakeDao.saveItem(entity, plans, times, pauses)
        return id
    }

    suspend fun deleteItem(id: String) {
        intakeDao.deleteItemRow(id)
    }

    suspend fun mark(record: IntakeRecord) {
        intakeDao.mark(record.toEntity())
    }

    suspend fun markAll(records: List<IntakeRecord>) {
        if (records.isEmpty()) return
        intakeDao.markAll(records.map { it.toEntity() })
    }

    suspend fun clearMark(itemId: String, day: LocalDate, time: LocalTime) {
        intakeDao.deleteRecord(itemId, day.toEpochDays().toInt(), minutesOf(time))
    }
}
