package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePause
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeReminder
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IntakeRepositoryTest {
    private val day1 = LocalDate(2026, 1, 1)
    private val day2 = LocalDate(2026, 1, 2)
    private val day3 = LocalDate(2026, 1, 3)
    private val day5 = LocalDate(2026, 1, 5)
    private val day10 = LocalDate(2026, 1, 10)
    private val day20 = LocalDate(2026, 1, 20)

    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private fun plan(
        from: LocalDate,
        start: LocalDate = from,
        repeat: IntakeRepeat = IntakeRepeat.EveryDay,
        end: CourseEnd = CourseEnd.Never,
        times: List<IntakeTime> = listOf(IntakeTime(LocalTime(8, 0), 1000)),
    ) = IntakePlan(from, start, repeat, end, times)

    private fun item(
        id: String = "",
        name: String = "Item",
        unit: DoseUnit = DoseUnit.TABLET,
        plans: List<IntakePlan>,
        pauses: List<IntakePause> = emptyList(),
        finishedOn: LocalDate? = null,
        reminder: IntakeReminder = IntakeReminder(),
    ) = IntakeItem(id, name, unit, plans, pauses, finishedOn, reminder)

    private fun record(
        itemId: String,
        day: LocalDate,
        time: LocalTime = LocalTime(8, 0),
        status: IntakeStatus = IntakeStatus.TAKEN,
        amount: Int = 1000,
        takenAt: LocalDateTime? = LocalDateTime(day, LocalTime(8, 5)),
    ) = IntakeRecord(itemId, day, time, status, amount, takenAt)

    @Test
    fun roundTripStoresEveryRepeatEndReminderPlanAndPause() = runTest {
        val db = open()
        try {
            val repo = IntakeRepository(db)
            val first = item(
                id = "a",
                name = "Magnesium",
                unit = DoseUnit.ML,
                plans = listOf(
                    plan(
                        from = LocalDate(2026, 1, 1),
                        repeat = IntakeRepeat.EveryDay,
                        end = CourseEnd.Never,
                        times = listOf(
                            IntakeTime(LocalTime(8, 0), 500, MealRelation.BEFORE),
                            IntakeTime(LocalTime(20, 0), 1000, MealRelation.AFTER),
                        ),
                    ),
                    plan(
                        from = LocalDate(2026, 1, 10),
                        repeat = IntakeRepeat.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)),
                        end = CourseEnd.Length(10, PeriodUnit.DAY),
                        times = listOf(IntakeTime(LocalTime(9, 15), 250)),
                    ),
                    plan(
                        from = LocalDate(2026, 1, 20),
                        start = LocalDate(2026, 1, 15),
                        repeat = IntakeRepeat.EveryDays(3),
                        end = CourseEnd.Length(2, PeriodUnit.WEEK),
                        times = listOf(
                            IntakeTime(LocalTime(7, 30), 1),
                            IntakeTime(LocalTime(19, 30), 2),
                        ),
                    ),
                    plan(
                        from = LocalDate(2026, 2, 1),
                        repeat = IntakeRepeat.Breaks(2, 1, PeriodUnit.DAY),
                        end = CourseEnd.Until(LocalDate(2026, 6, 1)),
                    ),
                    plan(
                        from = LocalDate(2026, 3, 1),
                        repeat = IntakeRepeat.Breaks(2, 1, PeriodUnit.WEEK),
                        end = CourseEnd.Length(6, PeriodUnit.MONTH),
                    ),
                    plan(
                        from = LocalDate(2026, 4, 1),
                        repeat = IntakeRepeat.Breaks(2, 1, PeriodUnit.MONTH),
                        end = CourseEnd.Until(LocalDate(2026, 12, 31)),
                    ),
                    plan(
                        from = LocalDate(2026, 5, 1),
                        repeat = IntakeRepeat.Breaks(21, 7, PeriodUnit.DAY),
                        end = CourseEnd.Never,
                        times = listOf(IntakeTime(LocalTime(21, 0), 100000000)),
                    ),
                ),
                pauses = listOf(
                    IntakePause(LocalDate(2026, 1, 3), LocalDate(2026, 1, 4)),
                    IntakePause(LocalDate(2026, 2, 1), null),
                ),
                finishedOn = LocalDate(2026, 12, 31),
                reminder = IntakeReminder(
                    on = true,
                    mode = ReminderMode.Repeat(90),
                    nightRepeats = true,
                    showName = true,
                    beforeMinutes = 15,
                ),
            )
            val second = item(
                id = "b",
                name = "Zinc",
                unit = DoseUnit.TABLET,
                plans = listOf(
                    plan(
                        LocalDate(2026, 1, 1),
                        times = listOf(IntakeTime(LocalTime(8, 0), 1000, MealRelation.BEFORE)),
                    ),
                ),
                reminder = IntakeReminder(on = false, mode = null),
            )
            val third = item(
                id = "c",
                name = "Drops",
                unit = DoseUnit.DROP,
                plans = listOf(
                    plan(
                        LocalDate(2026, 2, 2),
                        times = listOf(IntakeTime(LocalTime(8, 0), 1000, MealRelation.WITH)),
                    ),
                ),
                reminder = IntakeReminder(on = true, mode = ReminderMode.Once),
            )
            assertEquals("a", repo.saveItem(first))
            assertEquals("b", repo.saveItem(second))
            assertEquals("c", repo.saveItem(third))

            assertEquals(listOf(first, second, third), repo.items.first())
        } finally {
            db.close()
        }
    }

    @Test
    fun invalidStoredRemindBeforeMinutesReadsAsNullAndKeepsTheRow() = runTest {
        val db = open()
        try {
            val dao = db.intakeDao()
            val repo = IntakeRepository(db)
            val fromDay = day1.toEpochDays().toInt()
            val rows = listOf(
                validItemRow("minus", fromDay, 0).copy(remindBeforeMinutes = -1),
                validItemRow("zero", fromDay, 1).copy(remindBeforeMinutes = 0),
                validItemRow("too-big", fromDay, 2).copy(remindBeforeMinutes = 1441),
                validItemRow("one", fromDay, 3).copy(remindBeforeMinutes = 1),
                validItemRow("max", fromDay, 4).copy(remindBeforeMinutes = 1440),
            )
            for (row in rows) dao.insertItem(row)
            dao.insertPlans(rows.map { validPlanRow(it.id, fromDay) })
            dao.insertTimes(
                rows.map {
                    IntakeTimeEntity(it.id, fromDay, timeMinutes = 8 * 60, amountMilli = 1000, meal = "ANY")
                },
            )
            val items = repo.items.first().associateBy { it.id }
            assertEquals(listOf("minus", "zero", "too-big", "one", "max"), items.keys.toList())
            assertEquals(null, items.getValue("minus").reminder.beforeMinutes)
            assertEquals(null, items.getValue("zero").reminder.beforeMinutes)
            assertEquals(null, items.getValue("too-big").reminder.beforeMinutes)
            assertEquals(1, items.getValue("one").reminder.beforeMinutes)
            assertEquals(1440, items.getValue("max").reminder.beforeMinutes)
            assertEquals(-1, dao.itemById("minus")?.remindBeforeMinutes)
            assertEquals(1441, dao.itemById("too-big")?.remindBeforeMinutes)
        } finally {
            db.close()
        }
    }

    @Test
    fun secondsOfTimesAreCut() = runTest {
        val db = open()
        try {
            val repo = IntakeRepository(db)
            val saved = item(
                id = "a",
                plans = listOf(
                    plan(
                        day1,
                        times = listOf(IntakeTime(LocalTime(8, 15, 45), 1000)),
                    ),
                ),
            )
            repo.saveItem(saved)
            val read = repo.items.first().single()
            assertEquals(LocalTime(8, 15), read.plans.single().times.single().time)

            repo.mark(
                record(
                    "a",
                    day1,
                    time = LocalTime(8, 15, 30),
                    takenAt = LocalDateTime(day1, LocalTime(9, 30, 50)),
                ),
            )
            val mark = repo.records(day1, day1).first().single()
            assertEquals(LocalTime(8, 15), mark.time)
            assertEquals(LocalDateTime(day1, LocalTime(9, 30)), mark.takenAt)

            repo.clearMark("a", day1, LocalTime(8, 15, 59))
            assertTrue(repo.records(day1, day1).first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun blankIdGetsNewIdAndPositionStaysOnUpdate() = runTest {
        val db = open()
        try {
            val repo = IntakeRepository(db)
            val firstId = repo.saveItem(item(name = "First", plans = listOf(plan(day1))))
            val secondId = repo.saveItem(item(name = "Second", plans = listOf(plan(day1))))
            assertTrue(firstId.isNotBlank())
            assertTrue(secondId.isNotBlank())
            assertTrue(firstId != secondId)

            repo.saveItem(
                item(
                    id = firstId,
                    name = "First updated",
                    plans = listOf(plan(day1), plan(day10, times = listOf(IntakeTime(LocalTime(12, 0), 500)))),
                ),
            )
            val thirdId = repo.saveItem(item(name = "Third", plans = listOf(plan(day1))))

            val items = repo.items.first()
            assertEquals(listOf(firstId, secondId, thirdId), items.map { it.id })
            assertEquals("First updated", items[0].name)
            assertEquals(2, items[0].plans.size)
            assertEquals("Second", items[1].name)
            assertEquals("Third", items[2].name)
        } finally {
            db.close()
        }
    }

    @Test
    fun recordsSurviveSaveItemAndDeleteItemRemovesThem() = runTest {
        val db = open()
        try {
            val repo = IntakeRepository(db)
            repo.saveItem(item(id = "a", plans = listOf(plan(day1))))
            val marked = record("a", day1)
            repo.mark(marked)

            repo.saveItem(
                item(
                    id = "a",
                    name = "Renamed",
                    plans = listOf(plan(day1), plan(day5)),
                    pauses = listOf(IntakePause(day2, day3)),
                ),
            )
            assertEquals(listOf(marked), repo.records(day1, day1).first())

            repo.deleteItem("a")
            assertTrue(repo.items.first().isEmpty())
            assertTrue(repo.records(day1, day1).first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun markTwiceKeepsTheLastOne() = runTest {
        val db = open()
        try {
            val repo = IntakeRepository(db)
            repo.saveItem(item(id = "a", plans = listOf(plan(day1))))
            repo.mark(
                record(
                    "a",
                    day1,
                    status = IntakeStatus.TAKEN,
                    amount = 1000,
                    takenAt = LocalDateTime(day1, LocalTime(8, 5)),
                ),
            )
            val last = record("a", day1, status = IntakeStatus.SKIPPED, amount = 500, takenAt = null)
            repo.mark(last)
            assertEquals(listOf(last), repo.records(day1, day1).first())
        } finally {
            db.close()
        }
    }

    @Test
    fun markAllStoresKnownItemsAndIgnoresUnknownOnes() = runTest {
        val db = open()
        try {
            val repo = IntakeRepository(db)
            repo.saveItem(item(id = "a", plans = listOf(plan(day1))))
            val first = record("a", day1, time = LocalTime(8, 0))
            val second = record("a", day1, time = LocalTime(20, 0), amount = 500)
            repo.markAll(
                listOf(
                    first,
                    record("missing", day1),
                    second,
                ),
            )
            repo.mark(record("missing", day1))
            assertEquals(listOf(first, second), repo.records(day1, day1).first())
        } finally {
            db.close()
        }
    }

    @Test
    fun clearMarkRemovesOnlyThatTime() = runTest {
        val db = open()
        try {
            val repo = IntakeRepository(db)
            repo.saveItem(item(id = "a", plans = listOf(plan(day1))))
            val morning = record("a", day1, time = LocalTime(8, 0))
            val evening = record("a", day1, time = LocalTime(20, 0))
            repo.markAll(listOf(morning, evening))
            repo.clearMark("a", day1, LocalTime(8, 0))
            assertEquals(listOf(evening), repo.records(day1, day1).first())
            repo.clearMark("missing", day1, LocalTime(8, 0))
            assertEquals(listOf(evening), repo.records(day1, day1).first())
        } finally {
            db.close()
        }
    }

    @Test
    fun recordsAreOrderedAndRangeIncludesBothBorders() = runTest {
        val db = open()
        try {
            val repo = IntakeRepository(db)
            repo.saveItem(item(id = "b", plans = listOf(plan(day1))))
            repo.saveItem(item(id = "a", plans = listOf(plan(day1))))
            val before = record("a", day1, time = LocalTime(8, 0))
            val firstDayLate = record("a", day2, time = LocalTime(20, 0))
            val firstDayEarly = record("b", day2, time = LocalTime(8, 0))
            val firstDayEarlyOther = record("a", day2, time = LocalTime(8, 0))
            val lastDay = record("a", day3, time = LocalTime(8, 0))
            val after = record("a", day5, time = LocalTime(8, 0))
            repo.markAll(listOf(after, lastDay, firstDayLate, firstDayEarly, firstDayEarlyOther, before))

            assertEquals(
                listOf(before, firstDayEarlyOther, firstDayEarly, firstDayLate),
                repo.records(day1, day2).first(),
            )
            assertEquals(
                listOf(firstDayEarlyOther, firstDayEarly, firstDayLate, lastDay),
                repo.records(day2, day3).first(),
            )
            assertEquals(listOf(lastDay), repo.records(day3, day3).first())
            assertTrue(repo.records(day10, day10).first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun brokenRowsAreLeftOutAndTheRestIsStillRead() = runTest {
        val db = open()
        try {
            val dao = db.intakeDao()
            val repo = IntakeRepository(db)
            val fromDay = day1.toEpochDays().toInt()
            dao.insertItem(validItemRow("ok", fromDay, position = 0))
            dao.insertItem(validItemRow("bad-repeat", fromDay, position = 7))
            dao.insertItem(validItemRow("bad-end", fromDay, position = 8))
            dao.insertItem(validItemRow("bad-unit-plan", fromDay, position = 9))
            dao.insertPlans(
                listOf(
                    validPlanRow("ok", fromDay),
                    validPlanRow("bad-repeat", fromDay).copy(repeatKind = REPEAT_EVERY_DAYS, everyDays = 1),
                    validPlanRow("bad-end", fromDay).copy(endKind = END_LENGTH, endUnit = null),
                    validPlanRow("bad-unit-plan", fromDay).copy(
                        repeatKind = REPEAT_BREAKS,
                        breaksOn = 1,
                        breaksOff = 1,
                        repeatUnit = "NOPE",
                    ),
                ),
            )
            dao.insertTimes(
                listOf(
                    IntakeTimeEntity("ok", fromDay, timeMinutes = 8 * 60, amountMilli = 1000, meal = "ANY"),
                    IntakeTimeEntity("ok", fromDay, timeMinutes = 9 * 60, amountMilli = 0, meal = "ANY"),
                    IntakeTimeEntity("bad-repeat", fromDay, timeMinutes = 8 * 60, amountMilli = 1000, meal = "ANY"),
                    IntakeTimeEntity("bad-end", fromDay, timeMinutes = 8 * 60, amountMilli = 1000, meal = "ANY"),
                    IntakeTimeEntity("bad-unit-plan", fromDay, timeMinutes = 8 * 60, amountMilli = 1000, meal = "ANY"),
                ),
            )
            dao.insertPauses(
                listOf(
                    IntakePauseEntity("ok", fromDay = day2.toEpochDays().toInt(), toDay = day3.toEpochDays().toInt()),
                    IntakePauseEntity("ok", fromDay = day5.toEpochDays().toInt(), toDay = day3.toEpochDays().toInt()),
                ),
            )
            dao.insertItem(validItemRow("bad-unit", fromDay, position = 2).copy(unit = "NOPE"))
            dao.insertPlans(listOf(validPlanRow("bad-unit", fromDay)))
            // An unknown stored relation reads as ANY and does not hide the item.
            dao.insertItem(validItemRow("bad-meal", fromDay, position = 3))
            dao.insertPlans(listOf(validPlanRow("bad-meal", fromDay)))
            dao.insertTimes(
                listOf(IntakeTimeEntity("bad-meal", fromDay, timeMinutes = 8 * 60, amountMilli = 1000, meal = "NOPE")),
            )
            dao.insertItem(validItemRow("no-plan", fromDay, position = 4))
            dao.insertItem(validItemRow("bad-plan", fromDay, position = 5))
            dao.insertPlans(listOf(validPlanRow("bad-plan", fromDay)))
            dao.insertTimes(
                listOf(IntakeTimeEntity("bad-plan", fromDay, timeMinutes = 8 * 60, amountMilli = 0, meal = "ANY")),
            )
            dao.insertItem(validItemRow("bad-hours", fromDay, position = 6))
            dao.insertPlans(listOf(validPlanRow("bad-hours", fromDay)))
            dao.insertTimes(
                listOf(IntakeTimeEntity("bad-hours", fromDay, timeMinutes = 2000, amountMilli = 1000, meal = "ANY")),
            )

            val items = repo.items.first()
            assertEquals(listOf("ok", "bad-meal"), items.map { it.id })
            val ok = items.first()
            assertEquals("Ok", ok.name)
            assertEquals(1, ok.plans.single().times.size)
            assertEquals(IntakeTime(LocalTime(8, 0), 1000), ok.plans.single().times.single())
            assertEquals(listOf(IntakePause(day2, day3)), ok.pauses)
            val badMeal = items.last()
            assertEquals(
                IntakeTime(LocalTime(8, 0), 1000, MealRelation.ANY),
                badMeal.plans.single().times.single(),
            )

            dao.putRecord(
                IntakeRecordEntity(
                    itemId = "ok",
                    day = fromDay,
                    timeMinutes = 8 * 60,
                    status = IntakeStatus.TAKEN.name,
                    amountMilli = 1000,
                ),
            )
            dao.putRecord(
                IntakeRecordEntity(
                    itemId = "ok",
                    day = fromDay,
                    timeMinutes = 9 * 60,
                    status = "NOPE",
                    amountMilli = 1000,
                ),
            )
            dao.putRecord(
                IntakeRecordEntity(
                    itemId = "ok",
                    day = fromDay,
                    timeMinutes = 10 * 60,
                    status = IntakeStatus.TAKEN.name,
                    amountMilli = 0,
                ),
            )
            val records = repo.records(day1, day1).first()
            assertEquals(1, records.size)
            assertEquals(8 * 60, records.single().time.hour * 60 + records.single().time.minute)
            assertEquals("ok", records.single().itemId)
        } finally {
            db.close()
        }
    }

    @Test
    fun recordsFlowEmitsAfterMark() = runTest {
        val db = open()
        try {
            val repo = IntakeRepository(db)
            repo.saveItem(item(id = "a", plans = listOf(plan(day1))))
            val collected = collectInBackground(repo.records(day1, day1))
            try {
                assertTrue(collected.channel.receive().isEmpty())
                val marked = record("a", day1)
                repo.mark(marked)
                assertEquals(listOf(marked), collected.channel.receive())
            } finally {
                collected.stop()
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun roundTripKeepsTakenMomentWithOffsetAcrossMidnight() = runTest {
        val db = open()
        try {
            val zone = TimeZone.of("Europe/Moscow")
            val repo = IntakeRepository(db, zone = { zone })
            repo.saveItem(
                item(id = "a", plans = listOf(plan(day1, times = listOf(IntakeTime(LocalTime(23, 0), 1000))))),
            )
            val takenAt = LocalDateTime(day2, LocalTime(0, 30))
            repo.mark(record("a", day1, time = LocalTime(23, 0), takenAt = takenAt))
            val row = db.intakeDao().recordsBetween(
                day1.toEpochDays().toInt(),
                day1.toEpochDays().toInt(),
            ).first().single()
            assertEquals(takenAt.toInstant(zone).toEpochMilliseconds(), row.takenAt)
            assertEquals(zone.offsetAt(takenAt.toInstant(zone)).totalSeconds, row.takenOffsetSeconds)
            assertEquals(takenAt, repo.records(day1, day1).first().single().takenAt)
        } finally {
            db.close()
        }
    }

    @Test
    fun readingUsesStoredOffsetAndRewritingKeepsIt() = runTest {
        val db = open()
        try {
            val moscow = TimeZone.of("Europe/Moscow")
            val newYork = TimeZone.of("America/New_York")
            val repoMoscow = IntakeRepository(db, zone = { moscow })
            repoMoscow.saveItem(item(id = "a", plans = listOf(plan(day1))))
            val takenAt = LocalDateTime(day1, LocalTime(8, 5))
            repoMoscow.mark(record("a", day1, takenAt = takenAt))

            // A journey must not change the shown time: the stored offset is used.
            val repoNewYork = IntakeRepository(db, zone = { newYork })
            assertEquals(takenAt, repoNewYork.records(day1, day1).first().single().takenAt)
            val before = db.intakeDao().record("a", day1.toEpochDays().toInt(), 8 * 60)!!
            assertEquals(3 * 3600, before.takenOffsetSeconds)

            // Writing the same moment again keeps the stored offset.
            repoNewYork.mark(record("a", day1, takenAt = takenAt))
            val kept = db.intakeDao().record("a", day1.toEpochDays().toInt(), 8 * 60)!!
            assertEquals(before.takenAt, kept.takenAt)
            assertEquals(before.takenOffsetSeconds, kept.takenOffsetSeconds)

            // A changed moment uses the repository's time zone.
            val changed = LocalDateTime(day1, LocalTime(9, 0))
            repoNewYork.mark(record("a", day1, takenAt = changed))
            val rewritten = db.intakeDao().record("a", day1.toEpochDays().toInt(), 8 * 60)!!
            assertEquals(-5 * 3600, rewritten.takenOffsetSeconds)
            assertEquals(changed, repoNewYork.records(day1, day1).first().single().takenAt)
        } finally {
            db.close()
        }
    }

    @Test
    fun zoneIsReadAtEveryWrite() = runTest {
        val db = open()
        try {
            var zone = TimeZone.of("Europe/Moscow")
            val repo = IntakeRepository(db, zone = { zone })
            repo.saveItem(
                item(
                    id = "a",
                    plans = listOf(
                        plan(
                            day1,
                            times = listOf(
                                IntakeTime(LocalTime(8, 0), 1000),
                                IntakeTime(LocalTime(9, 0), 1000),
                            ),
                        ),
                    ),
                ),
            )
            val morning = LocalDateTime(day1, LocalTime(8, 5))
            repo.mark(record("a", day1, time = LocalTime(8, 0), takenAt = morning))

            // The phone travels between two marks of the same repository.
            zone = TimeZone.of("America/New_York")
            val later = LocalDateTime(day1, LocalTime(9, 5))
            repo.mark(record("a", day1, time = LocalTime(9, 0), takenAt = later))

            val day = day1.toEpochDays().toInt()
            assertEquals(3 * 3600, db.intakeDao().record("a", day, 8 * 60)!!.takenOffsetSeconds)
            assertEquals(-5 * 3600, db.intakeDao().record("a", day, 9 * 60)!!.takenOffsetSeconds)
            assertEquals(listOf(morning, later), repo.records(day1, day1).first().map { it.takenAt })
        } finally {
            db.close()
        }
    }

    @Test
    fun nonexistentLocalTimeAtSummerTimeStartDoesNotThrow() = runTest {
        val db = open()
        try {
            val zone = TimeZone.of("America/New_York")
            val repo = IntakeRepository(db, zone = { zone })
            repo.saveItem(item(id = "a", plans = listOf(plan(LocalDate(2026, 3, 8)))))
            val gap = LocalDateTime(LocalDate(2026, 3, 8), LocalTime(2, 30))
            val marked = record("a", LocalDate(2026, 3, 8), takenAt = gap)
            repo.mark(marked)
            val row = db.intakeDao().recordsBetween(
                LocalDate(2026, 3, 8).toEpochDays().toInt(),
                LocalDate(2026, 3, 8).toEpochDays().toInt(),
            ).first().single()
            assertTrue(row.takenAt != null && row.takenOffsetSeconds != null)
            assertEquals(1, repo.records(LocalDate(2026, 3, 8), LocalDate(2026, 3, 8)).first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun skippedRecordWithStoredMomentReadsWithoutMoment() = runTest {
        val db = open()
        try {
            val repo = IntakeRepository(db)
            repo.saveItem(item(id = "a", plans = listOf(plan(day1))))
            val dayEpoch = day1.toEpochDays().toInt()
            db.intakeDao().putRecord(
                IntakeRecordEntity(
                    itemId = "a",
                    day = dayEpoch,
                    timeMinutes = 8 * 60,
                    status = IntakeStatus.SKIPPED.name,
                    amountMilli = 1000,
                    takenAt = 1_700_000_000_000L,
                    takenOffsetSeconds = 3_600,
                ),
            )
            val skipped = repo.records(day1, day1).first().single()
            assertEquals(IntakeStatus.SKIPPED, skipped.status)
            assertTrue(skipped.takenAt == null)
        } finally {
            db.close()
        }
    }

    @Test
    fun brokenTakenPairReadsAsNoTimeAndKeepsTheRecord() = runTest {
        val db = open()
        try {
            val repo = IntakeRepository(db)
            repo.saveItem(
                item(
                    id = "a",
                    plans = listOf(
                        plan(
                            day1,
                            times = listOf(
                                IntakeTime(LocalTime(8, 0), 1000),
                                IntakeTime(LocalTime(9, 0), 1000),
                                IntakeTime(LocalTime(10, 0), 1000),
                                IntakeTime(LocalTime(11, 0), 1000),
                            ),
                        ),
                    ),
                ),
            )
            val dayEpoch = day1.toEpochDays().toInt()
            val rows = listOf(
                IntakeRecordEntity(
                    "a",
                    dayEpoch,
                    8 * 60,
                    "TAKEN",
                    1000,
                    takenAt = 1_700_000_000_000L,
                    takenOffsetSeconds = null,
                ),
                IntakeRecordEntity("a", dayEpoch, 9 * 60, "TAKEN", 1000, takenAt = null, takenOffsetSeconds = 30),
                IntakeRecordEntity(
                    "a",
                    dayEpoch,
                    10 * 60,
                    "TAKEN",
                    1000,
                    takenAt = 1_700_000_000_000L,
                    takenOffsetSeconds = 100_000,
                ),
                IntakeRecordEntity("a", dayEpoch, 11 * 60, "TAKEN", 1000, takenAt = null, takenOffsetSeconds = null),
            )
            for (row in rows) db.intakeDao().putRecord(row)

            val records = repo.records(day1, day1).first()
            assertEquals(4, records.size)
            assertTrue(records.all { it.takenAt == null })
            assertEquals(listOf(8, 9, 10, 11), records.map { it.time.hour })
            assertEquals(listOf(IntakeStatus.TAKEN), records.map { it.status }.distinct())
        } finally {
            db.close()
        }
    }

    @Test
    fun itemsFlowNeverShowsAnItemWithoutItsPlanWhileSavedRepeatedly() = runTest {
        val db = open()
        try {
            val repo = IntakeRepository(db)
            repo.saveItem(
                item(
                    id = "a",
                    name = "Item 0",
                    plans = listOf(plan(day1, times = listOf(IntakeTime(LocalTime(8, 0), 1000)))),
                ),
            )
            val collected = collectInBackground(repo.items)
            try {
                val seen = mutableListOf<List<IntakeItem>>()
                for (version in 1..8) {
                    repo.saveItem(
                        item(
                            id = "a",
                            name = "Item $version",
                            plans = listOf(
                                plan(
                                    day1,
                                    times = listOf(IntakeTime(LocalTime(8, version), 1000)),
                                ),
                            ),
                            pauses = if (version % 2 == 0) listOf(IntakePause(day2, day3)) else emptyList(),
                        ),
                    )
                }
                val first = collected.channel.receive()
                seen.add(first)
                while (true) {
                    val next = collected.channel.tryReceive().getOrNull() ?: break
                    seen.add(next)
                }
                assertTrue(seen.isNotEmpty())
                for (emission in seen) {
                    val saved = emission.singleOrNull()
                        ?: if (emission.isEmpty()) continue else error("Unexpected items")
                    val plan = saved.plans.singleOrNull() ?: error("Item without its plan")
                    assertEquals(1, plan.times.size)
                    assertEquals(saved.name.removePrefix("Item ").toInt(), plan.times.single().time.minute)
                }
            } finally {
                collected.stop()
            }
        } finally {
            db.close()
        }
    }

    private fun validItemRow(id: String, fromDay: Int, position: Int) = IntakeItemEntity(
        id = id,
        name = "Ok",
        unit = DoseUnit.TABLET.name,
        finishedFromDay = null,
        position = position,
        remind = true,
        remindEveryMinutes = null,
        remindMode = null,
        nightRepeats = false,
        showName = false,
    )

    private fun validPlanRow(itemId: String, fromDay: Int) = IntakePlanEntity(
        itemId = itemId,
        fromDay = fromDay,
        startDay = fromDay,
        repeatKind = REPEAT_EVERY_DAY,
        weekdays = 0,
        everyDays = null,
        breaksOn = null,
        breaksOff = null,
        repeatUnit = null,
        endKind = END_NEVER,
        endCount = null,
        endUnit = null,
        endDay = null,
    )
}
