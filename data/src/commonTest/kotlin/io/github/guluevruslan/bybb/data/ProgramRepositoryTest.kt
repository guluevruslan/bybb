package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.schedule.Reminder
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber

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
                Schedule(Repeat.EveryDays(2, LocalTime(18, 30)), Reminder.AtStart),
                Schedule(Repeat.EveryDays(1, LocalTime(6, 0))),
                Schedule(Repeat.Monthly(setOf(1, 15, 31)), Reminder.At(LocalTime(20, 0), dayBefore = true)),
                Schedule(Repeat.Monthly(setOf(5, 20), LocalTime(12, 45)), Reminder.HourBefore),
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
                        assertEquals(null, entity.timeMinutes)
                        assertEquals(null, entity.reminderKind)
                        assertEquals(null, entity.reminderMinutes)
                        assertEquals(false, entity.reminderDayBefore)
                        assertTrue(dao.days(id).first().isEmpty())
                    }
                    is Repeat.Weekly -> {
                        assertEquals(RepeatKind.WEEKLY, entity.repeatKind)
                        assertEquals(null, entity.everyDays)
                        assertEquals(null, entity.timeMinutes)
                        val rows = dao.days(id).first()
                        assertEquals(
                            repeat.days.entries.sortedBy { it.key.isoDayNumber }.map { entry ->
                                entry.key.isoDayNumber to entry.value?.let { it.hour * 60 + it.minute }
                            },
                            rows.map { it.day to it.timeMinutes },
                        )
                    }
                    is Repeat.EveryDays -> {
                        assertEquals(RepeatKind.EVERY_DAYS, entity.repeatKind)
                        assertEquals(repeat.n, entity.everyDays)
                        assertEquals(repeat.time?.let { it.hour * 60 + it.minute }, entity.timeMinutes)
                        assertTrue(dao.days(id).first().isEmpty())
                    }
                    is Repeat.Monthly -> {
                        assertEquals(RepeatKind.MONTHLY, entity.repeatKind)
                        assertEquals(null, entity.everyDays)
                        assertEquals(repeat.time?.let { it.hour * 60 + it.minute }, entity.timeMinutes)
                        val rows = dao.days(id).first()
                        assertEquals(repeat.dates.sorted(), rows.map { it.day })
                        assertTrue(rows.all { it.timeMinutes == null })
                    }
                }
                when (val reminder = schedule?.reminder) {
                    null, Reminder.None -> {
                        assertEquals(null, entity.reminderKind)
                        assertEquals(null, entity.reminderMinutes)
                        assertEquals(false, entity.reminderDayBefore)
                    }
                    is Reminder.Before -> {
                        assertEquals(ReminderKind.BEFORE, entity.reminderKind)
                        assertEquals(reminder.minutes, entity.reminderMinutes)
                        assertEquals(false, entity.reminderDayBefore)
                    }
                    is Reminder.At -> {
                        assertEquals(ReminderKind.AT, entity.reminderKind)
                        assertEquals(reminder.time.hour * 60 + reminder.time.minute, entity.reminderMinutes)
                        assertEquals(reminder.dayBefore, entity.reminderDayBefore)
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
            assertNull(entity.timeMinutes)
            assertEquals(ReminderKind.AT, entity.reminderKind)
            assertEquals(540, entity.reminderMinutes)
            assertEquals(false, entity.reminderDayBefore)
            assertTrue(dao.days(id).first().isEmpty())

            repository.setSchedule(id, Schedule(Repeat.Monthly(setOf(10, 20))))
            entity = assertNotNull(dao.byId(id))
            assertEquals(RepeatKind.MONTHLY, entity.repeatKind)
            assertNull(entity.everyDays)
            assertNull(entity.timeMinutes)
            assertNull(entity.reminderKind)
            assertNull(entity.reminderMinutes)
            assertEquals(false, entity.reminderDayBefore)
            assertEquals(listOf(10, 20), dao.days(id).first().map { it.day })
            assertTrue(dao.days(id).first().all { it.timeMinutes == null })

            repository.setSchedule(id, null)
            entity = assertNotNull(dao.byId(id))
            assertNull(entity.repeatKind)
            assertNull(entity.everyDays)
            assertNull(entity.timeMinutes)
            assertNull(entity.reminderKind)
            assertNull(entity.reminderMinutes)
            assertEquals(false, entity.reminderDayBefore)
            assertTrue(dao.days(id).first().isEmpty())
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
                ProgramEntity(id = "weekly-no-days", name = "A", color = 1, position = 0, repeatKind = RepeatKind.WEEKLY),
                ProgramEntity(id = "monthly-no-days", name = "B", color = 1, position = 1, repeatKind = RepeatKind.MONTHLY),
                ProgramEntity(id = "every-no-count", name = "C", color = 1, position = 2, repeatKind = RepeatKind.EVERY_DAYS),
                ProgramEntity(
                    id = "weekly-mixed-time",
                    name = "D",
                    color = 1,
                    position = 3,
                    repeatKind = RepeatKind.WEEKLY,
                ),
                ProgramEntity(
                    id = "before-day-only",
                    name = "E",
                    color = 1,
                    position = 4,
                    repeatKind = RepeatKind.MONTHLY,
                    reminderKind = ReminderKind.BEFORE,
                    reminderMinutes = 30,
                ),
                ProgramEntity(
                    id = "at-without-time",
                    name = "F",
                    color = 1,
                    position = 5,
                    repeatKind = RepeatKind.EVERY_DAYS,
                    everyDays = 2,
                    reminderKind = ReminderKind.AT,
                ),
            )
            broken.forEach { dao.insert(it) }
            dao.insertDays(
                listOf(
                    ProgramDayEntity("weekly-mixed-time", day = 1, timeMinutes = 480),
                    ProgramDayEntity("weekly-mixed-time", day = 2, timeMinutes = null),
                    ProgramDayEntity("before-day-only", day = 5, timeMinutes = null),
                ),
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
            assertEquals(listOf(0, 1, 2), listOf(first, second, third).map { dao.byId(it)!!.position })

            repository.delete(second)
            val fourth = repository.create(NewProgram("Core", color, null, emptyList()))
            assertEquals(3, dao.byId(fourth)!!.position)
            assertEquals(listOf(first, third, fourth), repository.programs.first().map { it.id })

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
        try {
            val repository = ProgramRepository(db)
            val workoutDao = db.workoutDao()
            val color = ProgramColor(0x1F3FD6)
            val id = repository.create(
                NewProgram(
                    name = "Push",
                    color = color,
                    schedule = null,
                    items = listOf(item(exerciseId = "e1"), item(exerciseId = "e2")),
                ),
            )
            val initial = assertNotNull(repository.program(id).first())
            assertEquals(listOf("e1", "e2"), initial.items.map { it.exerciseId })
            assertNull(initial.lastWorkout)

            val ids = initial.items.map { it.id }
            repository.reorderItems(id, ids.reversed())
            assertEquals(
                listOf("e2", "e1"),
                assertNotNull(repository.program(id).first()).items.map { it.exerciseId },
            )

            val started = Instant.parse("2026-03-10T12:00:00Z").toEpochMilliseconds()
            workoutDao.insert(workout("w1", programId = id, startedAt = started, finishedAt = null, offsetSeconds = 0))
            assertNull(repository.program(id).first()?.lastWorkout)

            workoutDao.update(
                workout(
                    id = "w1",
                    programId = id,
                    startedAt = started,
                    finishedAt = started + 60_000,
                    offsetSeconds = 0,
                ),
            )
            assertEquals(LocalDate(2026, 3, 10), repository.program(id).first()?.lastWorkout)
        } finally {
            db.close()
        }
    }
}
