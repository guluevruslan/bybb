package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import kotlin.uuid.Uuid
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

class IntakeRepository(
    database: BybbDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val newId: () -> String = { Uuid.random().toString() },
    private val zone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) {
    private val intakeDao = database.intakeDao()
    private val invalidations = database.invalidationTracker.createFlow(
        "intake_item",
        "intake_plan",
        "intake_time",
        "intake_pause",
    )

    val items: Flow<List<IntakeItem>> = invalidations
        .map { intakeDao.snapshot().toIntakeItems() }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    /** Marked intakes of [from]..[to], both days inclusive. */
    fun records(from: LocalDate, to: LocalDate): Flow<List<IntakeRecord>> {
        require(from <= to) { "Range $from..$to is reversed" }
        val fromDay = from.toEpochDays().toInt()
        val toDay = to.toEpochDays().toInt()
        return intakeDao.recordsBetween(fromDay, toDay)
            .map { rows -> rows.mapNotNull { it.toIntakeRecord() } }
            .distinctUntilChanged()
            .flowOn(dispatcher)
    }

    suspend fun saveItem(item: IntakeItem): String {
        val id = item.id.ifBlank { newId() }
        val reminder = item.reminder
        val entity = IntakeItemEntity(
            id = id,
            name = cleanName(item.name),
            unit = item.unit.name,
            finishedFromDay = item.finishedOn?.toEpochDays()?.toInt(),
            position = 0,
            remind = reminder.on,
            remindEveryMinutes = reminder.repeatEvery(),
            remindMode = reminder.modeName(),
            nightRepeats = reminder.nightRepeats,
            showName = reminder.showName,
            remindBeforeMinutes = reminder.beforeMinutes,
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
        intakeDao.mark(recordEntity(record))
    }

    suspend fun markAll(records: List<IntakeRecord>) {
        if (records.isEmpty()) return
        intakeDao.markAll(records.map { recordEntity(it) })
    }

    suspend fun clearMark(itemId: String, day: LocalDate, time: LocalTime) {
        intakeDao.deleteRecord(itemId, day.toEpochDays().toInt(), minutesOf(time))
    }

    private suspend fun recordEntity(record: IntakeRecord): IntakeRecordEntity {
        val existing = intakeDao.record(
            itemId = record.itemId,
            day = record.day.toEpochDays().toInt(),
            timeMinutes = minutesOf(record.time),
        )
        return record.toEntity(existing, zone())
    }
}

private fun IntakeSnapshot.toIntakeItems(): List<IntakeItem> {
    val plansByItem = plans.groupBy { it.itemId }
    val timesByItem = times.groupBy { it.itemId }
    val pausesByItem = pauses.groupBy { it.itemId }
    return items.mapNotNull { entity ->
        entity.toIntakeItem(
            planRows = plansByItem[entity.id].orEmpty(),
            timeRows = timesByItem[entity.id].orEmpty(),
            pauseRows = pausesByItem[entity.id].orEmpty(),
        )
    }
}
