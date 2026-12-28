package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.schedule.Schedule
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

data class ProgramItem(
    val id: String,
    val exerciseId: String,
    val restSeconds: Int?,
    val weightStepGrams: Int?,
    val prepSeconds: Int?,
    val plannedMinutes: Int?,
)

data class Program(
    val id: String,
    val name: String,
    val color: ProgramColor,
    val schedule: Schedule?,
    val items: List<ProgramItem>,
    val lastWorkout: LocalDate?,
    val skippedDays: Set<LocalDate> = emptySet(),
    val notifyDuring: Boolean? = null,
    val figure: String? = null,
)

data class NewProgram(
    val name: String,
    val color: ProgramColor,
    val schedule: Schedule?,
    val items: List<ProgramItem>,
    val notifyDuring: Boolean? = null,
    val figure: String? = null,
    /** The id chosen by the form, so a repeated save finds the program already created. */
    val id: String? = null,
)

class ProgramRepository(
    database: BybbDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val now: () -> Instant = { Clock.System.now() },
    private val newId: () -> String = { Uuid.random().toString() },
) {
    private val programDao = database.programDao()
    private val invalidations = database.invalidationTracker.createFlow(
        "program",
        "program_weekday",
        "program_month_day",
        "program_skip",
        "program_item",
        "workout",
    )

    val programs: Flow<List<Program>> = invalidations
        .map { programDao.snapshot().toPrograms() }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    fun program(id: String): Flow<Program?> =
        programs
            .map { list -> list.firstOrNull { it.id == id } }
            .distinctUntilChanged()
            .flowOn(dispatcher)

    suspend fun create(new: NewProgram): String {
        val name = cleanName(new.name)
        val id = new.id ?: newId()
        val columns = scheduleColumns(new.schedule)
        val program = ProgramEntity(
            id = id,
            name = name,
            color = new.color.rgb,
            position = 0,
            repeatKindText = columns.repeatKind?.name,
            everyDays = columns.everyDays,
            startMinutes = columns.startMinutes,
            reminderKindText = columns.reminderKind?.name,
            reminderBeforeMinutes = columns.reminderBeforeMinutes,
            reminderAtMinutes = columns.reminderAtMinutes,
            notifyDuring = new.notifyDuring,
            figure = new.figure,
            updatedAt = nowMillis(),
        )
        val rows = scheduleRows(id, new.schedule)
        val items = new.items.mapIndexed { index, item ->
            ProgramItemEntity(
                id = newId(),
                programId = id,
                exerciseId = item.exerciseId,
                position = index,
                restSeconds = item.restSeconds,
                weightStepGrams = item.weightStepGrams,
                prepSeconds = item.prepSeconds,
                plannedMinutes = item.plannedMinutes,
            )
        }
        programDao.create(program, rows.weekdays, rows.monthDays, items)
        return id
    }

    suspend fun rename(id: String, name: String, color: ProgramColor) {
        programDao.rename(id, cleanName(name), color.rgb, nowMillis())
    }

    suspend fun edit(
        id: String,
        name: String,
        color: ProgramColor,
        items: List<ProgramItem>,
    ) {
        val cleaned = cleanName(name)
        val entities = items.map { it.toEntity(id) }
        programDao.edit(id, cleaned, color.rgb, entities, nowMillis()) { newId() }
    }

    suspend fun changeItems(id: String, change: (List<ProgramItem>) -> List<ProgramItem>) {
        programDao.changeItems(id, nowMillis(), { newId() }) { entities ->
            change(entities.map { it.toProgramItem() }).map { it.toEntity(id) }
        }
    }

    suspend fun change(
        id: String,
        name: String,
        color: ProgramColor,
        change: (List<ProgramItem>) -> List<ProgramItem>,
    ) {
        val cleaned = cleanName(name)
        programDao.change(id, cleaned, color.rgb, nowMillis(), { newId() }) { entities ->
            change(entities.map { it.toProgramItem() }).map { it.toEntity(id) }
        }
    }

    suspend fun save(
        id: String,
        name: String,
        color: ProgramColor,
        figure: String?,
        notifyDuring: Boolean?,
        change: (List<ProgramItem>) -> List<ProgramItem>,
    ) {
        val cleaned = cleanName(name)
        programDao.save(
            id = id,
            name = cleaned,
            color = color.rgb,
            figure = figure,
            notifyDuring = notifyDuring,
            nowMillis = nowMillis(),
            newItemId = { newId() },
        ) { entities ->
            change(entities.map { it.toProgramItem() }).map { it.toEntity(id) }
        }
    }

    suspend fun setNotifyDuring(id: String, notifyDuring: Boolean?) {
        programDao.setNotifyDuring(id, notifyDuring)
    }

    suspend fun setFigure(id: String, figure: String?) {
        programDao.setFigure(id, figure, nowMillis())
    }

    suspend fun setSchedule(id: String, schedule: Schedule?) {
        val columns = scheduleColumns(schedule)
        val rows = scheduleRows(id, schedule)
        programDao.setSchedule(
            id = id,
            repeatKind = columns.repeatKind,
            everyDays = columns.everyDays,
            startMinutes = columns.startMinutes,
            reminderKind = columns.reminderKind,
            reminderBeforeMinutes = columns.reminderBeforeMinutes,
            reminderAtMinutes = columns.reminderAtMinutes,
            weekdays = rows.weekdays,
            monthDays = rows.monthDays,
            nowMillis = nowMillis(),
        )
    }

    suspend fun skipDay(programId: String, day: LocalDate, today: LocalDate) {
        require(day >= today) { "Cannot skip $day before today $today" }
        programDao.addSkip(programId, day.toEpochDays().toInt())
    }

    suspend fun restoreDay(programId: String, day: LocalDate) {
        programDao.deleteSkip(programId, day.toEpochDays().toInt())
    }

    suspend fun copy(id: String, name: String): String {
        val cleaned = cleanName(name)
        val copyId = newId()
        return programDao.copy(id, copyId, cleaned, nowMillis()) { newId() }
    }

    suspend fun delete(id: String) {
        programDao.deleteById(id)
    }

    suspend fun reorderItems(id: String, itemIds: List<String>) {
        programDao.reorderItems(id, itemIds, nowMillis())
    }

    private fun nowMillis(): Long = now().toEpochMilliseconds()
}

internal fun cleanName(name: String): String {
    val trimmed = name.trim()
    require(trimmed.isNotEmpty()) { "Name must not be blank" }
    return trimmed
}

private fun ProgramSnapshot.toPrograms(): List<Program> {
    val weekdaysByProgram = weekdays.groupBy { it.programId }
    val monthDaysByProgram = monthDays.groupBy { it.programId }
    val skipsByProgram = skips.groupBy { it.programId }
    val itemsByProgram = items.groupBy { it.programId }
    val lastByProgram = lastWorkouts.associateBy { it.programId }
    return programs.map { entity ->
        Program(
            id = entity.id,
            name = entity.name,
            color = ProgramColor(entity.color),
            schedule = scheduleFrom(
                entity,
                weekdaysByProgram[entity.id].orEmpty(),
                monthDaysByProgram[entity.id].orEmpty(),
            ),
            items = itemsByProgram[entity.id].orEmpty().map { it.toProgramItem() },
            lastWorkout = lastByProgram[entity.id]?.let(::lastWorkoutDate),
            skippedDays = skipsByProgram[entity.id].orEmpty()
                .map { LocalDate.fromEpochDays(it.day) }
                .toSet(),
            notifyDuring = entity.notifyDuring,
            figure = entity.figure,
        )
    }
}

private fun ProgramItem.toEntity(programId: String): ProgramItemEntity = ProgramItemEntity(
    id = id,
    programId = programId,
    exerciseId = exerciseId,
    position = 0,
    restSeconds = restSeconds,
    weightStepGrams = weightStepGrams,
    prepSeconds = prepSeconds,
    plannedMinutes = plannedMinutes,
)

private fun ProgramItemEntity.toProgramItem(): ProgramItem = ProgramItem(
    id = id,
    exerciseId = exerciseId,
    restSeconds = restSeconds,
    weightStepGrams = weightStepGrams,
    prepSeconds = prepSeconds,
    plannedMinutes = plannedMinutes,
)

private fun lastWorkoutDate(row: LastWorkoutRow): LocalDate {
    val instant = Instant.fromEpochMilliseconds(row.startedAt)
    val offset = UtcOffset(seconds = row.offsetSeconds)
    return instant.toLocalDateTime(offset.asTimeZone()).date
}
