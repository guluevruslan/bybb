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
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class ProgramRepositorySkipTest {
    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private fun date(year: Int, month: Int, day: Int) = LocalDate(year, month, day)

    private val color = ProgramColor(0x1F3FD6)

    @Test
    fun skipAndRestoreDayEmitProgramChanges() = runTest {
        val db = open()
        val repository = ProgramRepository(db)
        try {
            val today = date(2026, 1, 1)
            val tomorrow = date(2026, 1, 2)
            val id = repository.create(
                NewProgram(
                    name = "Push",
                    color = color,
                    schedule = Schedule(
                        Repeat.Weekly(
                            mapOf(
                                DayOfWeek.MONDAY to LocalTime(8, 0),
                                DayOfWeek.THURSDAY to LocalTime(10, 0),
                            ),
                        ),
                        Reminder.HourBefore,
                    ),
                    items = emptyList(),
                ),
            )
            val emissions = collectInBackground(repository.programs)
            try {
                val flow = emissions.channel.receiveAsFlow()
                val initial = flow.first { list -> list.any { it.id == id } }
                    .single { it.id == id }
                assertTrue(initial.skippedDays.isEmpty())

                repository.skipDay(id, today, today)
                repository.skipDay(id, tomorrow, today)
                repository.skipDay(id, tomorrow, today)
                val skipped = flow.first { list ->
                    list.singleOrNull { it.id == id }?.skippedDays == setOf(today, tomorrow)
                }.single { it.id == id }
                assertEquals(setOf(today, tomorrow), skipped.skippedDays)

                repository.restoreDay(id, today)
                val restored = flow.first { list ->
                    list.singleOrNull { it.id == id }?.skippedDays == setOf(tomorrow)
                }.single { it.id == id }
                assertEquals(setOf(tomorrow), restored.skippedDays)
            } finally {
                emissions.stop()
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun skipDayRejectsPastDayAndMissingProgram() = runTest {
        val db = open()
        try {
            val repository = ProgramRepository(db)
            val today = date(2026, 1, 10)
            val id = repository.create(
                NewProgram("Push", color, Schedule(Repeat.EveryDays(2)), emptyList()),
            )
            assertFailsWith<IllegalArgumentException> {
                repository.skipDay(id, date(2026, 1, 9), today)
            }
            assertFailsWith<IllegalArgumentException> {
                repository.skipDay("missing", today, today)
            }
            assertTrue(assertNotNull(repository.program(id).first()).skippedDays.isEmpty())

            repository.skipDay(id, today, today)
            assertEquals(setOf(today), repository.program(id).first()?.skippedDays)
        } finally {
            db.close()
        }
    }

    @Test
    fun deletingProgramCascadesSkippedDays() = runTest {
        val db = open()
        try {
            val repository = ProgramRepository(db)
            val dao = db.programDao()
            val today = date(2026, 1, 1)
            val id = repository.create(
                NewProgram("Push", color, Schedule(Repeat.EveryDays(2)), emptyList()),
            )
            repository.skipDay(id, today, today)
            assertEquals(listOf(ProgramSkipEntity(id, today.toEpochDays().toInt())), dao.allSkipsNow())

            repository.delete(id)
            assertTrue(dao.allSkipsNow().isEmpty())
            assertTrue(dao.allNow().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun sameScheduleKeepsSkippedDaysAndDifferentScheduleClearsThem() = runTest {
        val db = open()
        try {
            val repository = ProgramRepository(db)
            val today = date(2026, 1, 1)
            val schedule = Schedule(
                Repeat.Weekly(
                    mapOf(
                        DayOfWeek.MONDAY to LocalTime(8, 0),
                        DayOfWeek.THURSDAY to LocalTime(10, 0),
                    ),
                ),
                Reminder.HourBefore,
            )
            val id = repository.create(NewProgram("Push", color, schedule, emptyList()))
            repository.skipDay(id, today, today)

            val same = Schedule(
                Repeat.Weekly(
                    mapOf(
                        DayOfWeek.THURSDAY to LocalTime(10, 0),
                        DayOfWeek.MONDAY to LocalTime(8, 0),
                    ),
                ),
                Reminder.HourBefore,
            )
            repository.setSchedule(id, same)
            assertEquals(setOf(today), repository.program(id).first()?.skippedDays)

            val otherTime = Schedule(
                Repeat.Weekly(
                    mapOf(
                        DayOfWeek.MONDAY to LocalTime(9, 0),
                        DayOfWeek.THURSDAY to LocalTime(10, 0),
                    ),
                ),
                Reminder.HourBefore,
            )
            repository.setSchedule(id, otherTime)
            assertEquals(setOf(today), repository.program(id).first()?.skippedDays)

            val otherReminder = otherTime.copy(reminder = Reminder.HalfHourBefore)
            repository.setSchedule(id, otherReminder)
            assertEquals(setOf(today), repository.program(id).first()?.skippedDays)

            val otherWeekdays = Schedule(
                Repeat.Weekly(
                    mapOf(
                        DayOfWeek.MONDAY to LocalTime(9, 0),
                        DayOfWeek.FRIDAY to LocalTime(10, 0),
                    ),
                ),
                Reminder.HalfHourBefore,
            )
            repository.setSchedule(id, otherWeekdays)
            assertTrue(assertNotNull(repository.program(id).first()).skippedDays.isEmpty())

            val everyTwo = Schedule(Repeat.EveryDays(2, LocalTime(9, 0)), Reminder.HourBefore)
            repository.setSchedule(id, everyTwo)
            repository.skipDay(id, today, today)
            assertEquals(setOf(today), repository.program(id).first()?.skippedDays)

            repository.setSchedule(
                id,
                Schedule(Repeat.EveryDays(3, LocalTime(9, 0)), Reminder.HourBefore),
            )
            assertTrue(assertNotNull(repository.program(id).first()).skippedDays.isEmpty())

            repository.skipDay(id, today, today)
            repository.setSchedule(
                id,
                Schedule(Repeat.Monthly(setOf(1), LocalTime(9, 0)), Reminder.HourBefore),
            )
            assertTrue(assertNotNull(repository.program(id).first()).skippedDays.isEmpty())
        } finally {
            db.close()
        }
    }
}
