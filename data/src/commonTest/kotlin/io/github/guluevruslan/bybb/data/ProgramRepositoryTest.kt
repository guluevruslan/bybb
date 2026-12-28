package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.schedule.Reminder
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class ProgramRepositoryTest {
    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private fun item(
        id: String = "ignored",
        exerciseId: String = "e1",
        restSeconds: Int? = null,
        weightStepGrams: Int? = null,
        prepSeconds: Int? = null,
        plannedMinutes: Int? = null,
    ) = ProgramItem(
        id = id,
        exerciseId = exerciseId,
        restSeconds = restSeconds,
        weightStepGrams = weightStepGrams,
        prepSeconds = prepSeconds,
        plannedMinutes = plannedMinutes,
    )

    private fun workout(
        id: String,
        programId: String? = null,
        startedAt: Long = 1_000,
        finishedAt: Long? = null,
        offsetSeconds: Int = 0,
    ) = WorkoutEntity(
        id = id,
        programId = programId,
        name = "Push",
        color = 0x1F3FD6,
        startedAt = startedAt,
        offsetSeconds = offsetSeconds,
        finishedAt = finishedAt,
    )

    @Test
    fun notifyDuringChoiceRoundTripsCopiesAndClears() = runTest {
        val db = open()
        try {
            val repository = ProgramRepository(db)
            val color = ProgramColor(0x1F3FD6)
            val plainId = repository.create(
                NewProgram(name = "Plain", color = color, schedule = null, items = emptyList()),
            )
            assertNull(repository.program(plainId).first()?.notifyDuring)

            val onId = repository.create(
                NewProgram(
                    name = "On",
                    color = color,
                    schedule = null,
                    items = emptyList(),
                    notifyDuring = true,
                ),
            )
            assertEquals(true, repository.program(onId).first()?.notifyDuring)

            repository.setNotifyDuring(onId, false)
            assertEquals(false, repository.program(onId).first()?.notifyDuring)

            repository.setNotifyDuring(onId, true)
            val copyId = repository.copy(onId, "Copy")
            assertEquals(true, repository.program(copyId).first()?.notifyDuring)

            repository.setNotifyDuring(onId, null)
            assertNull(repository.program(onId).first()?.notifyDuring)
            assertEquals(true, repository.program(copyId).first()?.notifyDuring)
        } finally {
            db.close()
        }
    }

    @Test
    fun schedulesRoundTripForEveryKindAndReminder() = runTest {
        val db = open()
        try {
            val dao = db.programDao()
            val repository = ProgramRepository(db)
            val color = ProgramColor(0x1F3FD6)
            val cases = listOf(
                Schedule(Repeat.Weekly(mapOf(DayOfWeek.MONDAY to null, DayOfWeek.WEDNESDAY to null))),
                Schedule(
                    Repeat.Weekly(
                        mapOf(
                            DayOfWeek.MONDAY to LocalTime(7, 30),
                            DayOfWeek.SATURDAY to LocalTime(10, 15),
                        ),
                    ),
                    Reminder.Before(60),
                ),
                Schedule(Repeat.EveryDays(3), Reminder.At(LocalTime(9, 0))),
                Schedule(Repeat.EveryDays(2, LocalTime(18, 30)), Reminder.Before(0)),
                Schedule(Repeat.EveryDays(1, LocalTime(6, 0))),
                Schedule(Repeat.Monthly(setOf(1, 15, 31)), Reminder.At(LocalTime(20, 0))),
                Schedule(Repeat.Monthly(setOf(5, 20), LocalTime(12, 45)), Reminder.Before(60)),
                Schedule(Repeat.Monthly(setOf(10)), Reminder.None),
                null,
            )

            cases.forEachIndexed { index, schedule ->
                val id = repository.create(
                    NewProgram(name = "P$index", color = color, schedule = schedule, items = emptyList()),
                )
                assertEquals(schedule, repository.program(id).first()?.schedule, "case $index")

                val entity = assertNotNull(dao.byId(id))
                when (val repeat = schedule?.repeat) {
                    null -> {
                        assertEquals(null, entity.repeatKind)
                        assertEquals(null, entity.everyDays)
                        assertEquals(null, entity.startMinutes)
                        assertEquals(null, entity.reminderKind)
                        assertEquals(null, entity.reminderBeforeMinutes)
                        assertEquals(null, entity.reminderAtMinutes)
                        assertTrue(dao.weekdays(id).first().isEmpty())
                        assertTrue(dao.monthDays(id).first().isEmpty())
                    }
                    is Repeat.Weekly -> {
                        assertEquals(RepeatKind.WEEKLY, entity.repeatKind)
                        assertEquals(null, entity.everyDays)
                        assertEquals(null, entity.startMinutes)
                        val rows = dao.weekdays(id).first()
                        assertEquals(
                            repeat.days.entries.sortedBy { it.key.isoDayNumber }.map { entry ->
                                entry.key.isoDayNumber to entry.value?.let { it.hour * 60 + it.minute }
                            },
                            rows.map { it.weekday to it.startMinutes },
                        )
                        assertTrue(dao.monthDays(id).first().isEmpty())
                    }
                    is Repeat.EveryDays -> {
                        assertEquals(RepeatKind.EVERY_DAYS, entity.repeatKind)
                        assertEquals(repeat.n, entity.everyDays)
                        assertEquals(repeat.time?.let { it.hour * 60 + it.minute }, entity.startMinutes)
                        assertTrue(dao.weekdays(id).first().isEmpty())
                        assertTrue(dao.monthDays(id).first().isEmpty())
                    }
                    is Repeat.Monthly -> {
                        assertEquals(RepeatKind.MONTHLY, entity.repeatKind)
                        assertEquals(null, entity.everyDays)
                        assertEquals(repeat.time?.let { it.hour * 60 + it.minute }, entity.startMinutes)
                        assertTrue(dao.weekdays(id).first().isEmpty())
                        val rows = dao.monthDays(id).first()
                        assertEquals(repeat.dates.sorted(), rows.map { it.monthDay })
                    }
                }
                when (val reminder = schedule?.reminder) {
                    null, Reminder.None -> {
                        assertEquals(null, entity.reminderKind)
                        assertEquals(null, entity.reminderBeforeMinutes)
                        assertEquals(null, entity.reminderAtMinutes)
                    }
                    is Reminder.Before -> {
                        assertEquals(ReminderKind.BEFORE, entity.reminderKind)
                        assertEquals(reminder.minutes, entity.reminderBeforeMinutes)
                        assertEquals(null, entity.reminderAtMinutes)
                    }
                    is Reminder.At -> {
                        assertEquals(ReminderKind.AT, entity.reminderKind)
                        assertEquals(
                            reminder.time.hour * 60 + reminder.time.minute,
                            entity.reminderAtMinutes,
                        )
                        assertEquals(null, entity.reminderBeforeMinutes)
                    }
                }
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun changingScheduleKindLeavesNoDaysOrOldColumns() = runTest {
        val db = open()
        try {
            val dao = db.programDao()
            val repository = ProgramRepository(db)
            val color = ProgramColor(0xC4232A)
            val id = repository.create(
                NewProgram(
                    name = "Push",
                    color = color,
                    schedule = Schedule(
                        Repeat.Weekly(
                            mapOf(
                                DayOfWeek.MONDAY to LocalTime(8, 0),
                                DayOfWeek.FRIDAY to LocalTime(10, 0),
                            ),
                        ),
                        Reminder.Before(30),
                    ),
                    items = emptyList(),
                ),
            )
            repository.rename(id, "Push hard", ProgramColor(0xFFC61A))
            val positionBefore = dao.byId(id)!!.position

            repository.setSchedule(id, Schedule(Repeat.EveryDays(4), Reminder.At(LocalTime(9, 0))))
            var entity = assertNotNull(dao.byId(id))
            assertEquals("Push hard", entity.name)
            assertEquals(ProgramColor(0xFFC61A).rgb, entity.color)
            assertEquals(positionBefore, entity.position)
            assertEquals(RepeatKind.EVERY_DAYS, entity.repeatKind)
            assertEquals(4, entity.everyDays)
            assertNull(entity.startMinutes)
            assertEquals(ReminderKind.AT, entity.reminderKind)
            assertEquals(540, entity.reminderAtMinutes)
            assertNull(entity.reminderBeforeMinutes)
            assertTrue(dao.weekdays(id).first().isEmpty())
            assertTrue(dao.monthDays(id).first().isEmpty())

            repository.setSchedule(id, Schedule(Repeat.Monthly(setOf(10, 20))))
            entity = assertNotNull(dao.byId(id))
            assertEquals(RepeatKind.MONTHLY, entity.repeatKind)
            assertNull(entity.everyDays)
            assertNull(entity.startMinutes)
            assertNull(entity.reminderKind)
            assertNull(entity.reminderBeforeMinutes)
            assertNull(entity.reminderAtMinutes)
            assertEquals(listOf(10, 20), dao.monthDays(id).first().map { it.monthDay })
            assertTrue(dao.weekdays(id).first().isEmpty())

            repository.setSchedule(id, null)
            entity = assertNotNull(dao.byId(id))
            assertNull(entity.repeatKind)
            assertNull(entity.everyDays)
            assertNull(entity.startMinutes)
            assertNull(entity.reminderKind)
            assertNull(entity.reminderBeforeMinutes)
            assertNull(entity.reminderAtMinutes)
            assertTrue(dao.weekdays(id).first().isEmpty())
            assertTrue(dao.monthDays(id).first().isEmpty())
            assertNull(repository.program(id).first()?.schedule)
        } finally {
            db.close()
        }
    }

    @Test
    fun brokenScheduleColumnsGiveNullScheduleAndKeepProgramVisible() = runTest {
        val db = open()
        try {
            val dao = db.programDao()
            val repository = ProgramRepository(db)
            val broken = listOf(
                ProgramEntity(id = "weekly-no-days", name = "A", color = 1, position = 0, repeatKindText = "WEEKLY"),
                ProgramEntity(id = "monthly-no-days", name = "B", color = 1, position = 1, repeatKindText = "MONTHLY"),
                ProgramEntity(
                    id = "every-no-count",
                    name = "C",
                    color = 1,
                    position = 2,
                    repeatKindText = "EVERY_DAYS",
                ),
                ProgramEntity(
                    id = "weekly-mixed-time",
                    name = "D",
                    color = 1,
                    position = 3,
                    repeatKindText = "WEEKLY",
                ),
                ProgramEntity(
                    id = "before-day-only",
                    name = "E",
                    color = 1,
                    position = 4,
                    repeatKindText = "MONTHLY",
                    reminderKindText = "BEFORE",
                    reminderBeforeMinutes = 30,
                ),
                ProgramEntity(
                    id = "at-without-time",
                    name = "F",
                    color = 1,
                    position = 5,
                    repeatKindText = "EVERY_DAYS",
                    everyDays = 2,
                    reminderKindText = "AT",
                ),
            )
            broken.forEach { dao.insert(it) }
            dao.insertWeekdays(
                listOf(
                    ProgramWeekdayEntity("weekly-mixed-time", weekday = 1, startMinutes = 480),
                    ProgramWeekdayEntity("weekly-mixed-time", weekday = 2, startMinutes = null),
                ),
            )
            dao.insertMonthDays(
                listOf(ProgramMonthDayEntity("before-day-only", monthDay = 5)),
            )

            val programs = repository.programs.first()
            assertEquals(broken.map { it.id }.toSet(), programs.map { it.id }.toSet())
            assertTrue(programs.all { it.schedule == null })
        } finally {
            db.close()
        }
    }

    @Test
    fun createOrdersProgramsAndItemsAndIgnoresGivenItemIds() = runTest {
        val db = open()
        try {
            val dao = db.programDao()
            val repository = ProgramRepository(db)
            val color = ProgramColor(0x1F3FD6)

            val first = repository.create(
                NewProgram(
                    name = "  Push  ",
                    color = color,
                    schedule = null,
                    items = listOf(
                        item(id = "given-1", exerciseId = "e1", restSeconds = 60),
                        item(id = "given-2", exerciseId = "e2", weightStepGrams = 2_500, prepSeconds = 30),
                        item(id = "given-3", exerciseId = "e3", plannedMinutes = 45),
                    ),
                ),
            )
            val second = repository.create(NewProgram("Pull", color, null, emptyList()))
            val third = repository.create(NewProgram("Legs", color, null, emptyList()))
            assertEquals(listOf(0, -1, -2), listOf(first, second, third).map { dao.byId(it)!!.position })
            assertEquals(listOf(third, second, first), repository.programs.first().map { it.id })

            repository.delete(second)
            val fourth = repository.create(NewProgram("Core", color, null, emptyList()))
            assertEquals(-3, dao.byId(fourth)!!.position)
            assertEquals(listOf(fourth, third, first), repository.programs.first().map { it.id })

            val push = assertNotNull(repository.program(first).first())
            assertEquals("Push", push.name)
            assertEquals(color, push.color)
            assertEquals(listOf("e1", "e2", "e3"), push.items.map { it.exerciseId })
            assertTrue(push.items.none { it.id.startsWith("given-") })
            assertEquals(3, push.items.map { it.id }.toSet().size)
            assertEquals(60, push.items[0].restSeconds)
            assertEquals(2_500, push.items[1].weightStepGrams)
            assertEquals(30, push.items[1].prepSeconds)
            assertEquals(45, push.items[2].plannedMinutes)
            assertNull(push.lastWorkout)
        } finally {
            db.close()
        }
    }

    @Test
    fun blankNamesAreRejected() = runTest {
        val db = open()
        try {
            val repository = ProgramRepository(db)
            val color = ProgramColor(0x1F3FD6)
            assertFailsWith<IllegalArgumentException> {
                repository.create(NewProgram("   ", color, null, emptyList()))
            }
            assertTrue(repository.programs.first().isEmpty())

            val id = repository.create(NewProgram("Push", color, null, emptyList()))
            assertFailsWith<IllegalArgumentException> { repository.rename(id, " \t ", color) }
            assertEquals("Push", repository.program(id).first()?.name)

            repository.rename(id, "  Pull  ", ProgramColor(0x0B7A53))
            val renamed = assertNotNull(repository.program(id).first())
            assertEquals("Pull", renamed.name)
            assertEquals(ProgramColor(0x0B7A53), renamed.color)

            assertFailsWith<IllegalArgumentException> { repository.copy(id, "   ") }
            assertFailsWith<IllegalArgumentException> { repository.rename("missing", "X", color) }
            assertFailsWith<IllegalArgumentException> { repository.setSchedule("missing", null) }
            assertFailsWith<IllegalArgumentException> { repository.copy("missing", "X") }
            repository.delete("missing")
            assertEquals(1, repository.programs.first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun copyCreatesIndependentCopyWithoutWorkouts() = runTest {
        val db = open()
        try {
            val dao = db.programDao()
            val workoutDao = db.workoutDao()
            val repository = ProgramRepository(db)
            val color = ProgramColor(0xC4232A)
            val schedule = Schedule(
                Repeat.Weekly(mapOf(DayOfWeek.TUESDAY to LocalTime(8, 0), DayOfWeek.THURSDAY to LocalTime(9, 30))),
                Reminder.Before(15),
            )
            val sourceId = repository.create(
                NewProgram(
                    name = "Push",
                    color = color,
                    schedule = schedule,
                    items = listOf(
                        item(exerciseId = "e1", restSeconds = 90, weightStepGrams = 1_000),
                        item(exerciseId = "e2", prepSeconds = 20, plannedMinutes = 30),
                    ),
                ),
            )
            workoutDao.insert(
                workout(
                    id = "w1",
                    programId = sourceId,
                    startedAt = Instant.parse("2026-03-10T10:00:00Z").toEpochMilliseconds(),
                    finishedAt = Instant.parse("2026-03-10T11:00:00Z").toEpochMilliseconds(),
                    offsetSeconds = 0,
                ),
            )
            val source = assertNotNull(repository.program(sourceId).first())
            assertNotNull(source.lastWorkout)

            val copyId = repository.copy(sourceId, "Push copy")
            assertNotEquals(sourceId, copyId)
            val copy = assertNotNull(repository.program(copyId).first())
            assertEquals("Push copy", copy.name)
            assertEquals(color, copy.color)
            assertEquals(schedule, copy.schedule)
            assertEquals(source.items.map { it.exerciseId }, copy.items.map { it.exerciseId })
            assertEquals(source.items.map { it.restSeconds }, copy.items.map { it.restSeconds })
            assertEquals(source.items.map { it.weightStepGrams }, copy.items.map { it.weightStepGrams })
            assertEquals(source.items.map { it.prepSeconds }, copy.items.map { it.prepSeconds })
            assertEquals(source.items.map { it.plannedMinutes }, copy.items.map { it.plannedMinutes })
            assertTrue(copy.items.zip(source.items).all { (a, b) -> a.id != b.id })
            assertEquals(2, copy.items.map { it.id }.toSet().size)
            assertNull(copy.lastWorkout)
            assertEquals(listOf(sourceId, copyId), repository.programs.first().map { it.id })
            assertEquals(0, dao.byId(sourceId)!!.position)
            assertEquals(1, dao.byId(copyId)!!.position)

            repository.delete(sourceId)
            val kept = assertNotNull(workoutDao.byId("w1"))
            assertNull(kept.programId)
            assertNotNull(repository.program(copyId).first())
        } finally {
            db.close()
        }
    }

    @Test
    fun lastWorkoutUsesStoredOffsetRatherThanUtcOrDeviceZone() = runTest {
        val db = open()
        try {
            val repository = ProgramRepository(db)
            val color = ProgramColor(0x1F3FD6)
            val east = repository.create(NewProgram("East", color, null, emptyList()))
            val west = repository.create(NewProgram("West", color, null, emptyList()))
            val workoutDao = db.workoutDao()

            // 2026-03-10T23:00Z is 2026-03-11 02:00 at +10800.
            workoutDao.insert(
                workout(
                    id = "east-1",
                    programId = east,
                    startedAt = Instant.parse("2026-03-10T23:00:00Z").toEpochMilliseconds(),
                    finishedAt = Instant.parse("2026-03-10T23:30:00Z").toEpochMilliseconds(),
                    offsetSeconds = 10_800,
                ),
            )
            // 2026-03-11T02:00Z is 2026-03-10 21:00 at -18000.
            workoutDao.insert(
                workout(
                    id = "west-1",
                    programId = west,
                    startedAt = Instant.parse("2026-03-11T02:00:00Z").toEpochMilliseconds(),
                    finishedAt = Instant.parse("2026-03-11T02:30:00Z").toEpochMilliseconds(),
                    offsetSeconds = -18_000,
                ),
            )

            assertEquals(LocalDate(2026, 3, 11), repository.program(east).first()?.lastWorkout)
            assertEquals(LocalDate(2026, 3, 10), repository.program(west).first()?.lastWorkout)
        } finally {
            db.close()
        }
    }

    @Test
    fun lastWorkoutTakesLatestFinishedAndIgnoresUnfinished() = runTest {
        val db = open()
        try {
            val repository = ProgramRepository(db)
            val workoutDao = db.workoutDao()
            val color = ProgramColor(0x1F3FD6)
            val id = repository.create(NewProgram("Push", color, null, emptyList()))

            workoutDao.insert(workout("unfinished", programId = id, startedAt = 5_000, finishedAt = null))
            assertNull(repository.program(id).first()?.lastWorkout)
            assertTrue(workoutDao.lastFinishedByProgram().first().isEmpty())

            val older = Instant.parse("2026-03-09T12:00:00Z").toEpochMilliseconds()
            val newer = Instant.parse("2026-03-10T12:00:00Z").toEpochMilliseconds()
            workoutDao.insert(workout("w-old", programId = id, startedAt = older, finishedAt = older + 1_000))
            workoutDao.insert(workout("w-new", programId = id, startedAt = newer, finishedAt = newer + 1_000))
            assertEquals(LocalDate(2026, 3, 10), repository.program(id).first()?.lastWorkout)

            // Two finished workouts starting at the same moment still give one row per program.
            workoutDao.insert(workout("w-tie", programId = id, startedAt = newer, finishedAt = newer + 2_000))
            val rows = workoutDao.lastFinishedByProgram().first()
            assertEquals(1, rows.size)
            assertEquals(id, rows.single().programId)
            assertEquals(1, repository.programs.first().count { it.id == id })
        } finally {
            db.close()
        }
    }

    @Test
    fun programsEmitsAgainAfterReorderAndFinishedWorkout() = runTest {
        val db = open()
        val repository = ProgramRepository(db)
        val emissions = collectInBackground(repository.programs)
        try {
            val workoutDao = db.workoutDao()
            val color = ProgramColor(0x1F3FD6)
            val flow = emissions.channel.receiveAsFlow()

            val id = repository.create(
                NewProgram(
                    name = "Push",
                    color = color,
                    schedule = null,
                    items = listOf(item(exerciseId = "e1"), item(exerciseId = "e2")),
                ),
            )
            val initial = flow.first { list -> list.any { it.id == id } }.single { it.id == id }
            assertEquals(listOf("e1", "e2"), initial.items.map { it.exerciseId })
            assertNull(initial.lastWorkout)

            val ids = initial.items.map { it.id }
            repository.reorderItems(id, ids.reversed())
            val reordered = flow.first { list ->
                list.singleOrNull { it.id == id }?.items?.map { it.exerciseId } == listOf("e2", "e1")
            }.single { it.id == id }
            assertEquals(listOf("e2", "e1"), reordered.items.map { it.exerciseId })
            assertNull(reordered.lastWorkout)

            val started = Instant.parse("2026-03-10T12:00:00Z").toEpochMilliseconds()
            workoutDao.insert(workout("w1", programId = id, startedAt = started, finishedAt = null, offsetSeconds = 0))
            workoutDao.update(
                workout(
                    id = "w1",
                    programId = id,
                    startedAt = started,
                    finishedAt = started + 60_000,
                    offsetSeconds = 0,
                ),
            )
            val finished = flow.first { list ->
                list.singleOrNull { it.id == id }?.lastWorkout == LocalDate(2026, 3, 10)
            }.single { it.id == id }
            assertEquals(LocalDate(2026, 3, 10), finished.lastWorkout)
        } finally {
            emissions.stop()
            db.close()
        }
    }

    @Test
    fun editRenamesRecolorsReordersAddsRemovesAndChangesFieldsInOneStep() = runTest {
        val db = open()
        try {
            val dao = db.programDao()
            val workoutDao = db.workoutDao()
            var counter = 0
            val repository = ProgramRepository(db) { "gen-${counter++}" }
            val oldColor = ProgramColor(0x1F3FD6)
            val newColor = ProgramColor(0xC4232A)
            val schedule = Schedule(Repeat.EveryDays(2, LocalTime(9, 0)), Reminder.Before(30))
            val id = repository.create(
                NewProgram(
                    name = "Push",
                    color = oldColor,
                    schedule = schedule,
                    items = listOf(
                        item(exerciseId = "e1", restSeconds = 60),
                        item(exerciseId = "e2", weightStepGrams = 1_000),
                        item(exerciseId = "e3", prepSeconds = 15, plannedMinutes = 30),
                    ),
                ),
            )
            val started = Instant.parse("2026-03-10T12:00:00Z").toEpochMilliseconds()
            workoutDao.insert(
                workout(id = "w1", programId = id, startedAt = started, finishedAt = started + 60_000),
            )
            val before = assertNotNull(repository.program(id).first())
            val (first, second, third) = before.items
            val keptBefore = dao.itemsNow(id)
            val otherId = repository.create(
                NewProgram(
                    name = "Pull",
                    color = oldColor,
                    schedule = null,
                    items = listOf(item(exerciseId = "e9")),
                ),
            )
            val otherBefore = assertNotNull(repository.program(otherId).first())
            val idBefore = dao.byId(id)!!.position
            counter = 100

            repository.edit(
                id = id,
                name = "  Push hard  ",
                color = newColor,
                items = listOf(
                    first.copy(
                        restSeconds = 120,
                        weightStepGrams = 2_500,
                        prepSeconds = 30,
                        plannedMinutes = 45,
                    ),
                    item(id = "new-placeholder", exerciseId = "e4", plannedMinutes = 20),
                    third.copy(exerciseId = "e3b", restSeconds = null),
                ),
            )

            val after = assertNotNull(repository.program(id).first())
            assertEquals("Push hard", after.name)
            assertEquals(newColor, after.color)
            assertEquals(schedule, after.schedule)
            assertEquals(LocalDate(2026, 3, 10), after.lastWorkout)
            assertEquals(idBefore, dao.byId(id)!!.position)
            assertEquals(listOf("e1", "e4", "e3b"), after.items.map { it.exerciseId })
            assertEquals(listOf(0, 1, 2), dao.itemsNow(id).map { it.position })

            val keptFirst = after.items[0]
            assertEquals(first.id, keptFirst.id)
            assertEquals(120, keptFirst.restSeconds)
            assertEquals(2_500, keptFirst.weightStepGrams)
            assertEquals(30, keptFirst.prepSeconds)
            assertEquals(45, keptFirst.plannedMinutes)

            val added = after.items[1]
            assertNotEquals(first.id, added.id)
            assertNotEquals(second.id, added.id)
            assertNotEquals(third.id, added.id)
            assertNotEquals("new-placeholder", added.id)
            assertEquals("gen-100", added.id)
            assertEquals(20, added.plannedMinutes)

            val keptThird = after.items[2]
            assertEquals(third.id, keptThird.id)
            assertEquals("e3b", keptThird.exerciseId)
            assertNull(keptThird.restSeconds)
            assertEquals(15, keptThird.prepSeconds)
            assertEquals(30, keptThird.plannedMinutes)

            assertNull(dao.item(second.id))
            // Kept rows were updated in place, not deleted and re-inserted.
            assertEquals(
                keptBefore.filter { it.id == first.id || it.id == third.id }.map { it.id }.toSet(),
                dao.itemsNow(id).map { it.id }.toSet() - added.id,
            )
            assertTrue(dao.itemsNow(id).size == 3)

            val otherAfter = assertNotNull(repository.program(otherId).first())
            assertEquals(otherBefore, otherAfter)
            assertEquals(listOf(otherBefore.items.single().id), dao.itemsNow(otherId).map { it.id })
        } finally {
            db.close()
        }
    }

    @Test
    fun editRenamesAndRecolorsOnly() = runTest {
        val db = open()
        try {
            val repository = ProgramRepository(db)
            val color = ProgramColor(0x1F3FD6)
            val id = repository.create(
                NewProgram(
                    name = "Push",
                    color = color,
                    schedule = null,
                    items = listOf(item(exerciseId = "e1", restSeconds = 60), item(exerciseId = "e2")),
                ),
            )
            val before = assertNotNull(repository.program(id).first())
            repository.edit(id, "Pull", ProgramColor(0x0B7A53), before.items)
            val after = assertNotNull(repository.program(id).first())
            assertEquals("Pull", after.name)
            assertEquals(ProgramColor(0x0B7A53), after.color)
            assertEquals(before.items, after.items)
        } finally {
            db.close()
        }
    }

    @Test
    fun editReordersAndRemovesAndAddsSeparately() = runTest {
        val db = open()
        try {
            val repository = ProgramRepository(db)
            val color = ProgramColor(0x1F3FD6)
            val id = repository.create(
                NewProgram(
                    name = "Push",
                    color = color,
                    schedule = null,
                    items = listOf(item(exerciseId = "e1"), item(exerciseId = "e2"), item(exerciseId = "e3")),
                ),
            )
            val initial = assertNotNull(repository.program(id).first())
            val (a, b, c) = initial.items

            repository.edit(id, "Push", color, listOf(c, a, b))
            val reordered = assertNotNull(repository.program(id).first())
            assertEquals(listOf(c.id, a.id, b.id), reordered.items.map { it.id })
            assertEquals(listOf("e3", "e1", "e2"), reordered.items.map { it.exerciseId })

            repository.edit(id, "Push", color, listOf(b))
            val removed = assertNotNull(repository.program(id).first())
            assertEquals(listOf(b.id), removed.items.map { it.id })

            repository.edit(
                id,
                "Push",
                color,
                listOf(
                    b,
                    item(
                        exerciseId = "new",
                        restSeconds = 45,
                        weightStepGrams = 1_500,
                        prepSeconds = 10,
                        plannedMinutes = 25,
                    ),
                ),
            )
            val added = assertNotNull(repository.program(id).first())
            assertEquals(b.id, added.items[0].id)
            assertNotEquals(b.id, added.items[1].id)
            assertEquals("new", added.items[1].exerciseId)
            assertEquals(45, added.items[1].restSeconds)
            assertEquals(1_500, added.items[1].weightStepGrams)
            assertEquals(10, added.items[1].prepSeconds)
            assertEquals(25, added.items[1].plannedMinutes)
        } finally {
            db.close()
        }
    }

    @Test
    fun editRejectsRepeatedStoredIdBlankNameAndUnknownProgramAtomically() = runTest {
        val db = open()
        try {
            val dao = db.programDao()
            val repository = ProgramRepository(db)
            val color = ProgramColor(0x1F3FD6)
            val otherColor = ProgramColor(0x0B7A53)
            val schedule = Schedule(Repeat.Weekly(mapOf(DayOfWeek.MONDAY to LocalTime(8, 0))), Reminder.Before(0))
            val id = repository.create(
                NewProgram(
                    name = "Push",
                    color = color,
                    schedule = schedule,
                    items = listOf(
                        item(exerciseId = "e1", restSeconds = 60),
                        item(exerciseId = "e2", weightStepGrams = 1_000),
                    ),
                ),
            )
            val before = assertNotNull(repository.program(id).first())
            val entityBefore = dao.byId(id)
            val rowsBefore = dao.itemsNow(id)
            val (a, b) = before.items

            assertFailsWith<IllegalArgumentException> {
                repository.edit(
                    id,
                    "Changed",
                    otherColor,
                    listOf(a.copy(exerciseId = "x"), a.copy(exerciseId = "y"), item(exerciseId = "n")),
                )
            }
            assertFailsWith<IllegalArgumentException> {
                repository.edit(id, "   ", otherColor, listOf(a.copy(exerciseId = "x")))
            }
            assertFailsWith<IllegalArgumentException> {
                repository.edit("missing", "Name", otherColor, listOf(item(exerciseId = "x")))
            }

            assertEquals(before, repository.program(id).first())
            assertEquals(entityBefore, dao.byId(id))
            assertEquals(rowsBefore, dao.itemsNow(id))
            assertTrue(repository.programs.first().none { it.name == "Name" })
            assertTrue(dao.itemsNow(id).none { it.exerciseId == "n" || it.exerciseId == "x" })
            assertNotNull(b.id)
        } finally {
            db.close()
        }
    }

    @Test
    fun changeItemsKeepsTwoChangesInARowAndUntouchedIds() = runTest {
        val db = open()
        try {
            val dao = db.programDao()
            val repository = ProgramRepository(db)
            val color = ProgramColor(0x1F3FD6)
            val id = repository.create(
                NewProgram(
                    name = "Push",
                    color = color,
                    schedule = null,
                    items = listOf(
                        item(exerciseId = "e1", restSeconds = 60),
                        item(exerciseId = "e2", restSeconds = 90),
                    ),
                ),
            )
            val before = assertNotNull(repository.program(id).first())
            val firstId = before.items[0].id
            val secondId = before.items[1].id

            repository.changeItems(id) { items ->
                items.map { if (it.exerciseId == "e1") it.copy(restSeconds = 105) else it }
            }
            repository.changeItems(id) { items ->
                items.filterNot { it.exerciseId == "e2" } +
                    item(exerciseId = "e3", restSeconds = 45, weightStepGrams = 1_500)
            }

            val after = assertNotNull(repository.program(id).first())
            assertEquals("Push", after.name)
            assertEquals(color, after.color)
            assertEquals(listOf("e1", "e3"), after.items.map { it.exerciseId })
            assertEquals(firstId, after.items[0].id)
            assertEquals(105, after.items[0].restSeconds)
            assertEquals(45, after.items[1].restSeconds)
            assertEquals(1_500, after.items[1].weightStepGrams)
            assertNotEquals(secondId, after.items[1].id)
            assertNull(dao.item(secondId))

            assertFailsWith<IllegalArgumentException> {
                repository.changeItems("missing") { it }
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun changeUpdatesNameColorAndItemsInOneTransaction() = runTest {
        val db = open()
        try {
            val dao = db.programDao()
            var counter = 0
            val repository = ProgramRepository(db) { "gen-${counter++}" }
            val oldColor = ProgramColor(0x1F3FD6)
            val newColor = ProgramColor(0xC4232A)
            val schedule = Schedule(Repeat.Weekly(mapOf(DayOfWeek.MONDAY to LocalTime(8, 0))), Reminder.Before(30))
            val id = repository.create(
                NewProgram(
                    name = "Push",
                    color = oldColor,
                    schedule = schedule,
                    items = listOf(
                        item(exerciseId = "e1", restSeconds = 60),
                        item(exerciseId = "e2", weightStepGrams = 1_000),
                        item(exerciseId = "e3", prepSeconds = 10),
                    ),
                ),
            )
            val otherId = repository.create(
                NewProgram(name = "Pull", color = oldColor, schedule = null, items = listOf(item(exerciseId = "e9"))),
            )
            val otherBefore = assertNotNull(repository.program(otherId).first())
            val before = assertNotNull(repository.program(id).first())
            val positionBefore = dao.byId(id)!!.position
            val (first, second, third) = before.items
            counter = 100

            repository.change(id, "  Push hard  ", newColor) { items ->
                listOf(
                    items[2].copy(prepSeconds = 15),
                    item(exerciseId = "e4", restSeconds = 45),
                    items[0],
                )
            }

            val after = assertNotNull(repository.program(id).first())
            assertEquals("Push hard", after.name)
            assertEquals(newColor, after.color)
            assertEquals(schedule, after.schedule)
            assertEquals(positionBefore, dao.byId(id)!!.position)
            assertEquals(listOf("e3", "e4", "e1"), after.items.map { it.exerciseId })
            assertEquals(listOf(third.id, "gen-100", first.id), after.items.map { it.id })
            assertEquals(15, after.items[0].prepSeconds)
            assertEquals(45, after.items[1].restSeconds)
            assertEquals(60, after.items[2].restSeconds)
            assertEquals(listOf(0, 1, 2), dao.itemsNow(id).map { it.position })
            assertNull(dao.item(second.id))
            assertEquals(otherBefore, repository.program(otherId).first())
        } finally {
            db.close()
        }
    }

    @Test
    fun changeRejectsBlankNameAndUnknownProgramWithoutWriting() = runTest {
        val db = open()
        try {
            val dao = db.programDao()
            val repository = ProgramRepository(db)
            val color = ProgramColor(0x1F3FD6)
            val schedule = Schedule(Repeat.EveryDays(2, LocalTime(9, 0)), Reminder.Before(0))
            val id = repository.create(
                NewProgram(
                    name = "Push",
                    color = color,
                    schedule = schedule,
                    items = listOf(item(exerciseId = "e1", restSeconds = 60), item(exerciseId = "e2")),
                ),
            )
            val before = assertNotNull(repository.program(id).first())
            val entityBefore = dao.byId(id)
            val rowsBefore = dao.itemsNow(id)
            var called = false

            assertFailsWith<IllegalArgumentException> {
                repository.change(id, "  ", ProgramColor(0xC4232A)) {
                    called = true
                    it.take(1)
                }
            }
            assertFalse(called, "The change lambda ran for a blank name")
            assertFailsWith<IllegalArgumentException> {
                repository.change("missing", "Name", ProgramColor(0xC4232A)) {
                    error("Must not run for an unknown program")
                }
            }

            assertEquals(before, repository.program(id).first())
            assertEquals(entityBefore, dao.byId(id))
            assertEquals(rowsBefore, dao.itemsNow(id))
        } finally {
            db.close()
        }
    }

    @Test
    fun editTreatsIdOfAnotherProgramAsNewAndLeavesOtherProgramUnchanged() = runTest {
        val db = open()
        try {
            val dao = db.programDao()
            var counter = 0
            val repository = ProgramRepository(db) { "gen-${counter++}" }
            val color = ProgramColor(0x1F3FD6)
            val first = repository.create(
                NewProgram(
                    name = "Push",
                    color = color,
                    schedule = null,
                    items = listOf(item(exerciseId = "e1", restSeconds = 60)),
                ),
            )
            val second = repository.create(
                NewProgram(
                    name = "Pull",
                    color = ProgramColor(0xC4232A),
                    schedule = null,
                    items = listOf(item(exerciseId = "e2", prepSeconds = 15)),
                ),
            )
            val firstProgram = assertNotNull(repository.program(first).first())
            val secondProgram = assertNotNull(repository.program(second).first())
            val otherItem = secondProgram.items.single()
            counter = 100

            repository.edit(
                first,
                "Push",
                color,
                listOf(
                    firstProgram.items.single(),
                    ProgramItem(
                        id = otherItem.id,
                        exerciseId = "stolen",
                        restSeconds = 90,
                        weightStepGrams = 500,
                        prepSeconds = 5,
                        plannedMinutes = 10,
                    ),
                ),
            )

            val edited = assertNotNull(repository.program(first).first())
            assertEquals(listOf(firstProgram.items.single().id), edited.items.take(1).map { it.id })
            val copied = edited.items[1]
            assertNotEquals(otherItem.id, copied.id)
            assertEquals("gen-100", copied.id)
            assertEquals("stolen", copied.exerciseId)
            assertEquals(90, copied.restSeconds)
            assertEquals(500, copied.weightStepGrams)
            assertEquals(5, copied.prepSeconds)
            assertEquals(10, copied.plannedMinutes)
            assertEquals(listOf(0, 1), dao.itemsNow(first).map { it.position })

            assertEquals(secondProgram, repository.program(second).first())
            val otherRows = dao.itemsNow(second)
            assertEquals(1, otherRows.size)
            assertEquals(otherItem.id, otherRows.single().id)
            assertEquals("e2", otherRows.single().exerciseId)
            assertEquals(15, otherRows.single().prepSeconds)
        } finally {
            db.close()
        }
    }

    @Test
    fun everyEmissionIsACompleteProgramSnapshot() = runTest {
        val db = open()
        val repository = ProgramRepository(db)
        val seen = mutableListOf<List<Program>>()
        val tick = Channel<Unit>(Channel.UNLIMITED)
        val collector = backgroundScope.launch {
            repository.programs.collect { list ->
                seen += list
                tick.send(Unit)
            }
        }
        try {
            val color = ProgramColor(0x1F3FD6)
            val schedule = Schedule(
                Repeat.Weekly(mapOf(DayOfWeek.MONDAY to LocalTime(8, 0), DayOfWeek.THURSDAY to LocalTime(18, 30))),
                Reminder.Before(30),
            )
            val exercises = listOf("e1", "e2", "e3")
            val items = exercises.map { item(exerciseId = it, restSeconds = 60) }

            tick.receive()
            suspend fun awaitState(predicate: (List<Program>) -> Boolean) {
                while (!predicate(seen.lastOrNull().orEmpty())) {
                    tick.receive()
                }
            }

            repeat(50) { round ->
                val id = repository.create(
                    NewProgram(name = "P$round", color = color, schedule = schedule, items = items),
                )
                awaitState { list -> list.any { it.id == id } }
                awaitState { list -> list.any { it.id == id && it.items.size == 3 } }
                val initial = assertNotNull(seen.last().firstOrNull { it.id == id })
                val kept = initial.items

                val editedName = "P$round edited"
                repository.edit(
                    id,
                    editedName,
                    color,
                    listOf(
                        kept[0].copy(restSeconds = 90),
                        kept[2].copy(exerciseId = "e4"),
                        item(exerciseId = "e5", plannedMinutes = 20),
                    ),
                )
                awaitState { list -> list.any { it.id == id && it.name == editedName } }

                repository.changeItems(id) { current ->
                    current.map { it.copy(prepSeconds = 15) }
                }
                awaitState { list ->
                    list.any { program ->
                        program.id == id && program.items.size == 3 && program.items.all { it.prepSeconds == 15 }
                    }
                }

                val copyId = repository.copy(id, "P$round copy")
                awaitState { list -> list.any { it.id == copyId } }
                repository.delete(id)
                awaitState { list -> list.none { it.id == id } }
                repository.delete(copyId)
                awaitState { list -> list.none { it.id == copyId } }
            }

            val markerId = repository.create(
                NewProgram(name = "Marker", color = color, schedule = schedule, items = items),
            )
            awaitState { list -> list.any { it.id == markerId } }

            assertTrue(seen.size > 1)
            seen.forEach { emission ->
                assertEquals(emission.map { it.id }.size, emission.map { it.id }.toSet().size)
                emission.forEach { program ->
                    assertEquals(schedule, program.schedule, "schedule of ${program.name}")
                    assertEquals(3, program.items.size, "items of ${program.name}")
                    assertTrue(program.items.all { it.exerciseId in setOf("e1", "e2", "e3", "e4", "e5") })
                }
            }
        } finally {
            collector.cancelAndJoin()
            db.close()
        }
    }

    @Test
    fun figureRoundTripsCopiesAndKeepsUnknownKey() = runTest {
        val db = open()
        try {
            val repository = ProgramRepository(db)
            val color = ProgramColor(0x1F3FD6)
            val plainId = repository.create(
                NewProgram(name = "Plain", color = color, schedule = null, items = emptyList()),
            )
            assertNull(repository.program(plainId).first()?.figure)

            val chosenId = repository.create(
                NewProgram(
                    name = "Chosen",
                    color = color,
                    schedule = null,
                    items = listOf(item(exerciseId = "squat")),
                    figure = "curl",
                ),
            )
            assertEquals("curl", repository.program(chosenId).first()?.figure)

            val copyId = repository.copy(chosenId, "Copy")
            assertEquals("curl", repository.program(copyId).first()?.figure)

            repository.setFigure(chosenId, "row")
            assertEquals("row", repository.program(chosenId).first()?.figure)
            repository.change(chosenId, "Chosen", color) { it }
            assertEquals("row", repository.program(chosenId).first()?.figure)
            repository.changeItems(chosenId) { it }
            assertEquals("row", repository.program(chosenId).first()?.figure)

            repository.setFigure(chosenId, null)
            assertNull(repository.program(chosenId).first()?.figure)

            // An unknown key from a newer version reads as automatic and stays
            // until another picture is chosen.
            repository.setFigure(chosenId, "future_move")
            assertEquals("future_move", repository.program(chosenId).first()?.figure)
            repository.edit(chosenId, "Chosen", color, repository.program(chosenId).first()!!.items)
            assertEquals("future_move", repository.program(chosenId).first()?.figure)
            repository.rename(chosenId, "Renamed", color)
            assertEquals("future_move", repository.program(chosenId).first()?.figure)
            repository.change(chosenId, "Renamed", color) { it }
            assertEquals("future_move", repository.program(chosenId).first()?.figure)
            repository.changeItems(chosenId) { it }
            assertEquals("future_move", repository.program(chosenId).first()?.figure)
            repository.setFigure(chosenId, "squat")
            assertEquals("squat", repository.program(chosenId).first()?.figure)
        } finally {
            db.close()
        }
    }

    @Test
    fun createWithTheSameIdTwiceCreatesOneProgram() = databaseTest {
        val db = open()
        try {
            val dao = db.programDao()
            val repository = ProgramRepository(db)
            val id = "fixed-id"
            val new = NewProgram(
                name = "Push",
                color = ProgramColor(0x1F3FD6),
                schedule = Schedule(Repeat.Weekly(mapOf(DayOfWeek.MONDAY to null))),
                items = listOf(item(exerciseId = "e1")),
                id = id,
            )

            assertEquals(id, repository.create(new))
            val first = assertNotNull(repository.program(id).first())
            assertEquals(id, repository.create(new.copy(name = "Changed")))
            val after = assertNotNull(repository.program(id).first())

            assertEquals(first, after)
            assertEquals("Push", after.name)
            assertEquals(listOf("e1"), after.items.map { it.exerciseId })
            assertEquals(1, dao.allNow().size)
            assertEquals(1, dao.itemsNow(id).size)
            assertEquals(1, dao.weekdaysNow(id).size)
            assertEquals(0, dao.monthDaysNow(id).size)
        } finally {
            db.close()
        }
    }

    @Test
    fun saveChangesNameColorItemsFigureAndNotifyDuringTogetherAndFailureLeavesProgram() = runTest {
        val db = open()
        try {
            val dao = db.programDao()
            val repository = ProgramRepository(db)
            val oldColor = ProgramColor(0x1F3FD6)
            val newColor = ProgramColor(0xC4232A)
            val id = repository.create(
                NewProgram(
                    name = "Push",
                    color = oldColor,
                    schedule = null,
                    items = listOf(item(exerciseId = "e1"), item(exerciseId = "e2")),
                    figure = "curl",
                    notifyDuring = false,
                ),
            )
            val before = assertNotNull(repository.program(id).first())
            val firstId = before.items[0].id

            repository.save(id, "  Pull  ", newColor, figure = "squat", notifyDuring = true) { items ->
                listOf(items[0].copy(restSeconds = 90), item(exerciseId = "e3"))
            }

            val after = assertNotNull(repository.program(id).first())
            assertEquals("Pull", after.name)
            assertEquals(newColor, after.color)
            assertEquals("squat", after.figure)
            assertEquals(true, after.notifyDuring)
            assertEquals(listOf("e1", "e3"), after.items.map { it.exerciseId })
            assertEquals(firstId, after.items[0].id)
            assertEquals(90, after.items[0].restSeconds)

            val entityBefore = dao.byId(id)
            val rowsBefore = dao.itemsNow(id)
            assertFailsWith<IllegalArgumentException> {
                repository.save(id, "Other", oldColor, figure = "row", notifyDuring = false) { items ->
                    listOf(items[0], items[0])
                }
            }
            assertFailsWith<IllegalArgumentException> {
                repository.save(id, "   ", oldColor, figure = "row", notifyDuring = false) { it }
            }
            assertFailsWith<IllegalArgumentException> {
                repository.save("missing", "Other", oldColor, figure = "row", notifyDuring = false) { it }
            }
            assertEquals(after, repository.program(id).first())
            assertEquals(entityBefore, dao.byId(id))
            assertEquals(rowsBefore, dao.itemsNow(id))
        } finally {
            db.close()
        }
    }

    @Test
    fun editAndChangeKeepTheChosenFigure() = runTest {
        val db = open()
        try {
            val repository = ProgramRepository(db)
            val color = ProgramColor(0x1F3FD6)
            val id = repository.create(
                NewProgram(
                    name = "Legs",
                    color = color,
                    schedule = null,
                    items = listOf(item(exerciseId = "squat")),
                    figure = "curl",
                ),
            )
            val items = repository.program(id).first()!!.items
            repository.edit(id, "Legs edited", color, items)
            assertEquals("curl", repository.program(id).first()?.figure)
            repository.change(id, "Legs changed", color) { it }
            assertEquals("curl", repository.program(id).first()?.figure)
            repository.changeItems(id) { it }
            assertEquals("curl", repository.program(id).first()?.figure)
        } finally {
            db.close()
        }
    }
}
