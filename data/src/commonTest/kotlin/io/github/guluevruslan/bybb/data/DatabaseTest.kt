package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DatabaseTest {
    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private fun program(
        id: String = "p1",
        name: String = "Push",
        position: Int = 0,
    ) = ProgramEntity(id = id, name = name, color = 0x1F3FD6, position = position)

    private fun workout(
        id: String,
        programId: String? = null,
        startedAt: Long = 1_000,
        finishedAt: Long? = null,
        name: String = "Push",
    ) = WorkoutEntity(
        id = id,
        programId = programId,
        name = name,
        color = 0x1F3FD6,
        startedAt = startedAt,
        offsetSeconds = 10_800,
        finishedAt = finishedAt,
    )

    private fun item(
        id: String,
        workoutId: String,
        exerciseId: String = "e1",
        position: Int = 0,
    ) = WorkoutItemEntity(
        id = id,
        workoutId = workoutId,
        exerciseId = exerciseId,
        position = position,
    )

    private fun set(
        id: String,
        itemId: String,
        position: Int = 0,
        weight: Int? = 60_000,
    ) = WorkoutSetEntity(
        id = id,
        workoutItemId = itemId,
        position = position,
        weightGrams = weight,
        reps = 8,
        loggedAt = 1_000,
    )

    @Test
    fun exerciseRoundTripStoresEnumsByName() = runTest {
        val db = open()
        try {
            val dao = db.exerciseDao()
            val exercise = ExerciseEntity(
                id = "e1",
                name = "Bench press",
                sectionText = CatalogSection.EXERCISE.name,
                muscleGroupText = MuscleGroup.CHEST.name,
                kindText = SetKind.WEIGHT_REPS.name,
                figure = "bench",
                color = 0x1F3FD6,
                archived = false,
            )
            dao.insert(exercise)
            assertEquals(exercise, dao.byId("e1"))

            dao.update(exercise.copy(name = "Incline press", archived = true))
            assertEquals("Incline press", dao.byId("e1")?.name)
            assertTrue(dao.byId("e1")!!.archived)

            dao.putNote(ExerciseNoteEntity("e1", "Elbows in"))
            assertEquals("Elbows in", dao.note("e1")?.note)
            dao.deleteNote("e1")
            assertNull(dao.note("e1"))

            dao.delete(exercise)
            assertNull(dao.byId("e1"))
            assertTrue(dao.all().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun settingsRoundTrip() = runTest {
        val db = open()
        try {
            val dao = db.settingDao()
            dao.put(SettingEntity("rest", "90"))
            dao.put(SettingEntity("units", "kg"))
            dao.put(SettingEntity("rest", "120"))
            assertEquals("120", dao.value("rest"))
            assertEquals(2, dao.all().first().size)
            dao.delete("rest")
            assertNull(dao.get("rest"))
            assertEquals("kg", dao.value("units"))
        } finally {
            db.close()
        }
    }

    @Test
    fun programsAndItemsAreOrdered() = runTest {
        val db = open()
        try {
            val dao = db.programDao()
            dao.insert(program("p2", "Pull", position = 1))
            dao.insert(program("p1", "Push", position = 0))
            dao.insertItem(ProgramItemEntity("i2", "p1", "e2", position = 1))
            dao.insertItem(ProgramItemEntity("i1", "p1", "e1", position = 0))

            assertEquals(listOf("p1", "p2"), dao.all().first().map { it.id })
            assertEquals(listOf("i1", "i2"), dao.items("p1").first().map { it.id })
        } finally {
            db.close()
        }
    }

    @Test
    fun deletingProgramKeepsWorkoutAndSetsProgramIdToNull() = runTest {
        val db = open()
        try {
            val programDao = db.programDao()
            val workoutDao = db.workoutDao()
            programDao.insert(program())
            programDao.insertItem(ProgramItemEntity("pi1", "p1", "e1", position = 0))
            workoutDao.insert(workout("w1", programId = "p1", startedAt = 1_000))
            workoutDao.insertItem(item("wi1", "w1"))
            workoutDao.insertSet(set("s1", "wi1"))

            programDao.delete(program())

            assertNull(programDao.byId("p1"))
            assertTrue(programDao.items("p1").first().isEmpty())
            val kept = assertNotNull(workoutDao.byId("w1"))
            assertNull(kept.programId)
            assertNotNull(workoutDao.item("wi1"))
            assertNotNull(workoutDao.set("s1"))
        } finally {
            db.close()
        }
    }

    @Test
    fun deletingWorkoutDeletesItemsAndSets() = runTest {
        val db = open()
        try {
            val dao = db.workoutDao()
            dao.start(workout("w1"), listOf(item("wi1", "w1"), item("wi2", "w1", position = 1)))
            dao.insertSets(listOf(set("s1", "wi1"), set("s2", "wi1", position = 1)))

            dao.delete(workout("w1"))

            assertNull(dao.byId("w1"))
            assertNull(dao.item("wi1"))
            assertNull(dao.item("wi2"))
            assertNull(dao.set("s1"))
            assertNull(dao.set("s2"))
            assertTrue(dao.sets("wi1").first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun changingProgramDoesNotChangeStartedWorkout() = runTest {
        val db = open()
        try {
            val programDao = db.programDao()
            val workoutDao = db.workoutDao()
            programDao.insert(program())
            programDao.insertItem(
                ProgramItemEntity(
                    id = "pi1",
                    programId = "p1",
                    exerciseId = "e1",
                    position = 0,
                    restSeconds = 60,
                    weightStepGrams = 1_000,
                ),
            )
            val copied = item("wi1", "w1").copy(restSeconds = 60, weightStepGrams = 1_000)
            workoutDao.start(workout("w1", programId = "p1", name = "Push"), listOf(copied))

            programDao.update(program(name = "Push 2"))
            programDao.updateItem(
                ProgramItemEntity(
                    id = "pi1",
                    programId = "p1",
                    exerciseId = "e2",
                    position = 0,
                    restSeconds = 120,
                    weightStepGrams = 2_500,
                ),
            )

            assertEquals("Push", workoutDao.byId("w1")?.name)
            assertEquals("e1", workoutDao.item("wi1")?.exerciseId)
            assertEquals(60, workoutDao.item("wi1")?.restSeconds)
            assertEquals(1_000, workoutDao.item("wi1")?.weightStepGrams)
        } finally {
            db.close()
        }
    }

    @Test
    fun previousSetsReturnsLatestEarlierFinishedWorkoutSetsForExercise() = runTest {
        val db = open()
        try {
            val dao = db.workoutDao()
            // Older finished workout.
            dao.insert(workout("w1", startedAt = 1_000, finishedAt = 1_500))
            dao.insertItem(item("wi11", "w1", exerciseId = "e1"))
            dao.insertSet(set("old", "wi11", weight = 50_000))

            // Latest finished workout before the current one.
            dao.insert(workout("w2", startedAt = 2_000, finishedAt = 2_500))
            dao.insertItem(item("wi21", "w2", exerciseId = "e1"))
            dao.insertSet(set("b", "wi21", position = 1, weight = 62_500))
            dao.insertSet(set("a", "wi21", position = 0, weight = 60_000))
            dao.insertItem(item("wi22", "w2", exerciseId = "e2", position = 1))
            dao.insertSet(set("other", "wi22", weight = 99_000))

            // Active workout after w2 but before the current one: must be ignored.
            dao.insert(workout("w3", startedAt = 3_000, finishedAt = null))
            dao.insertItem(item("wi31", "w3", exerciseId = "e1"))
            dao.insertSet(set("active", "wi31", weight = 70_000))

            // Current workout.
            dao.insert(workout("w4", startedAt = 4_000, finishedAt = null))

            val previous = dao.previousSets("e1", "w4")
            assertEquals(listOf("a", "b"), previous.map { it.id })
            assertEquals(listOf(60_000, 62_500), previous.map { it.weightGrams })
        } finally {
            db.close()
        }
    }

    @Test
    fun previousSetsIsEmptyWithoutEarlierFinishedWorkout() = runTest {
        val db = open()
        try {
            val dao = db.workoutDao()
            dao.insert(workout("w1", startedAt = 1_000, finishedAt = null))
            dao.insertItem(item("wi1", "w1", exerciseId = "e1"))
            dao.insertSet(set("s1", "wi1"))

            assertTrue(dao.previousSets("e1", "w1").isEmpty())
            assertTrue(dao.previousSets("e1", "missing").isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun previousSetsSkipsFinishedWorkoutWithoutSets() = runTest {
        val db = open()
        try {
            val dao = db.workoutDao()
            dao.insert(workout("w1", startedAt = 1_000, finishedAt = 1_500))
            dao.insertItem(item("wi11", "w1", exerciseId = "e1"))
            dao.insertSet(set("old", "wi11", weight = 50_000))

            // Later finished workout that contains the exercise but has no sets.
            dao.insert(workout("w2", startedAt = 2_000, finishedAt = 2_500))
            dao.insertItem(item("wi21", "w2", exerciseId = "e1"))

            dao.insert(workout("w3", startedAt = 3_000, finishedAt = null))

            assertEquals(listOf("old"), dao.previousSets("e1", "w3").map { it.id })
        } finally {
            db.close()
        }
    }

    @Test
    fun previousSetsIgnoresFinishedWorkoutWithOnlyWarmUpSetsOfExercise() = runTest {
        val db = open()
        try {
            val dao = db.workoutDao()
            dao.insert(workout("w1", startedAt = 1_000, finishedAt = 1_500))
            dao.insertItem(item("wi11", "w1", exerciseId = "e1"))
            dao.insertSet(set("old", "wi11", weight = 50_000))

            // Later finished workout with only a warm-up set of e1.
            dao.insert(workout("w2", startedAt = 2_000, finishedAt = 2_500))
            dao.insertItem(item("wi21", "w2", exerciseId = "e1"))
            dao.insertSet(set("warm", "wi21", weight = 40_000).copy(warmUp = true))
            // Warm-up set of another exercise does not make this workout count for e1 either.
            dao.insertItem(item("wi22", "w2", exerciseId = "e2", position = 1))
            dao.insertSet(set("other", "wi22", weight = 30_000).copy(warmUp = true))

            dao.insert(workout("w3", startedAt = 3_000, finishedAt = null))

            val previous = dao.previousSets("e1", "w3")
            assertEquals(listOf("old"), previous.map { it.id })
            assertEquals("w1", dao.previousWorkout("e1", "w3")?.id)
            assertNull(dao.previousWorkout("missing", "w3"))
            assertNull(dao.previousWorkout("e1", "missing"))
        } finally {
            db.close()
        }
    }

    @Test
    fun previousSetsOfChosenWorkoutKeepItsWarmUpAndWorkingSets() = runTest {
        val db = open()
        try {
            val dao = db.workoutDao()
            dao.insert(workout("w1", startedAt = 1_000, finishedAt = 1_500))
            dao.insertItem(item("wi11", "w1", exerciseId = "e1"))
            dao.insertSet(set("warm", "wi11", position = 0, weight = 40_000).copy(warmUp = true))
            dao.insertSet(set("work", "wi11", position = 1, weight = 60_000))

            dao.insert(workout("w2", startedAt = 2_000, finishedAt = null))

            val previous = dao.previousSets("e1", "w2")
            assertEquals(listOf("warm", "work"), previous.map { it.id })
            assertTrue(previous.first().warmUp)
            assertEquals("w1", dao.previousWorkout("e1", "w2")?.id)
        } finally {
            db.close()
        }
    }

    @Test
    fun lastResultRowsMatchPreviousWorkoutAndSetsForEachExercise() = databaseTest {
        val db = open()
        try {
            val dao = db.workoutDao()
            // Earlier finished workout with two exercises.
            dao.insert(workout("w1", startedAt = 1_000, finishedAt = 1_500).copy(offsetSeconds = 3_600))
            dao.insertItem(item("wi11", "w1", exerciseId = "e1", position = 0))
            dao.insertSet(set("warm", "wi11", position = 0, weight = 40_000).copy(warmUp = true))
            dao.insertSet(set("work", "wi11", position = 1, weight = 60_000))
            dao.insertItem(item("wi12", "w1", exerciseId = "e2", position = 1))
            dao.insertSet(set("work2", "wi12", position = 0, weight = 30_000))

            // A later finished workout with only a warm-up set of e1: skipped for e1.
            dao.insert(workout("w2", startedAt = 2_000, finishedAt = 2_500))
            dao.insertItem(item("wi21", "w2", exerciseId = "e1"))
            dao.insertSet(set("warm2", "wi21", weight = 35_000).copy(warmUp = true))

            // A later finished workout for e2 becomes e2's last result.
            dao.insert(workout("w3", startedAt = 3_000, finishedAt = 3_500).copy(offsetSeconds = 7_200))
            dao.insertItem(item("wi31", "w3", exerciseId = "e2"))
            dao.insertSet(set("work3", "wi31", weight = 32_500))

            // A finished workout after the running one is ignored.
            dao.insert(workout("w4", startedAt = 5_000, finishedAt = 5_500))
            dao.insertItem(item("wi41", "w4", exerciseId = "e1"))
            dao.insertSet(set("later", "wi41", weight = 70_000))

            dao.insert(workout("run", startedAt = 4_000, finishedAt = null))
            dao.insertItem(item("run1", "run", exerciseId = "e1", position = 0))
            dao.insertItem(item("run2", "run", exerciseId = "e2", position = 1))
            dao.insertItem(item("run3", "run", exerciseId = "e3", position = 2))

            val rows = dao.lastResultRows()
            assertEquals(setOf("e1", "e2"), rows.map { it.exerciseId }.toSet())
            for (exerciseId in listOf("e1", "e2", "e3")) {
                val previousWorkout = dao.previousWorkout(exerciseId, "run")
                val previousSets = dao.previousSets(exerciseId, "run")
                val group = rows.filter { it.exerciseId == exerciseId }
                if (previousWorkout == null) {
                    assertTrue(previousSets.isEmpty())
                    assertTrue(group.isEmpty())
                } else {
                    assertEquals(previousWorkout.startedAt, group.first().startedAt)
                    assertEquals(previousWorkout.offsetSeconds, group.first().offsetSeconds)
                    assertEquals(previousSets.map { it.id }, group.map { it.setId })
                    assertEquals(previousSets.map { it.warmUp }, group.map { it.warmUp })
                    assertEquals(previousSets.map { it.weightGrams }, group.map { it.weightGrams })
                    assertEquals(previousSets.map { it.reps }, group.map { it.reps })
                    assertEquals(previousSets.map { it.seconds }, group.map { it.seconds })
                    assertEquals(previousSets.map { it.meters }, group.map { it.meters })
                }
            }
            assertEquals(listOf("warm", "work"), rows.filter { it.exerciseId == "e1" }.map { it.setId })
            assertEquals(listOf("work3"), rows.filter { it.exerciseId == "e2" }.map { it.setId })
        } finally {
            db.close()
        }
    }

    @Test
    fun insertingWorkoutWithExistingIdFailsAndKeepsSets() = runTest {
        val db = open()
        try {
            val dao = db.workoutDao()
            dao.start(workout("w1"), listOf(item("wi1", "w1")))
            dao.insertSet(set("s1", "wi1"))

            assertFails {
                dao.insert(workout("w1", name = "Other"))
            }
            assertEquals("Push", dao.byId("w1")?.name)
            assertEquals("wi1", dao.item("wi1")?.id)
            assertEquals("s1", dao.set("s1")?.id)
        } finally {
            db.close()
        }
    }

    @Test
    fun startFailsWhileAnotherWorkoutIsActive() = runTest {
        val db = open()
        try {
            val dao = db.workoutDao()
            dao.start(workout("w1", startedAt = 1_000), listOf(item("wi1", "w1")))
            assertEquals("w1", dao.active().first()?.id)
            assertEquals(1, dao.activeCount())

            assertFailsWith<IllegalStateException> {
                dao.start(workout("w2", startedAt = 2_000), listOf(item("wi2", "w2")))
            }
            assertNull(dao.byId("w2"))
            assertNull(dao.item("wi2"))
            assertEquals("w1", dao.active().first()?.id)

            dao.update(workout("w1", startedAt = 1_000, finishedAt = 1_500))
            assertNull(dao.active().first())

            dao.start(workout("w2", startedAt = 2_000), listOf(item("wi2", "w2")))
            assertEquals("w2", dao.active().first()?.id)
        } finally {
            db.close()
        }
    }

    @Test
    fun replaceScheduleLeavesNoOldDays() = runTest {
        val db = open()
        try {
            val dao = db.programDao()
            dao.insert(program())
            dao.replaceSchedule(
                program(),
                listOf(
                    ProgramWeekdayEntity("p1", weekday = 1, startMinutes = 480),
                    ProgramWeekdayEntity("p1", weekday = 3, startMinutes = 600),
                ),
                emptyList(),
            )
            assertEquals(listOf(1, 3), dao.weekdays("p1").first().map { it.weekday })

            dao.replaceSchedule(
                program(name = "Push 2"),
                listOf(ProgramWeekdayEntity("p1", weekday = 5, startMinutes = null)),
                emptyList(),
            )

            val days = dao.weekdays("p1").first()
            assertEquals(listOf(5), days.map { it.weekday })
            assertNull(days.single().startMinutes)
            assertEquals("Push 2", dao.byId("p1")?.name)
        } finally {
            db.close()
        }
    }

    @Test
    fun replaceScheduleWithNoDaysClearsSchedule() = runTest {
        val db = open()
        try {
            val dao = db.programDao()
            dao.insert(program())
            dao.replaceSchedule(
                program(),
                listOf(ProgramWeekdayEntity("p1", weekday = 2)),
                emptyList(),
            )
            dao.replaceSchedule(program(), emptyList(), emptyList())
            assertTrue(dao.weekdays("p1").first().isEmpty())
            assertNotNull(dao.byId("p1"))
        } finally {
            db.close()
        }
    }

    @Test
    fun replaceScheduleKeepsItemsAndLinkedWorkout() = runTest {
        val db = open()
        try {
            val programDao = db.programDao()
            val workoutDao = db.workoutDao()
            programDao.insert(program())
            programDao.insertItem(ProgramItemEntity("pi1", "p1", "e1", position = 0))
            programDao.insertItem(ProgramItemEntity("pi2", "p1", "e2", position = 1))
            workoutDao.insert(workout("w1", programId = "p1", startedAt = 1_000, finishedAt = 1_500))

            programDao.replaceSchedule(
                program(name = "Push 2"),
                listOf(ProgramWeekdayEntity("p1", weekday = 1, startMinutes = 480)),
                emptyList(),
            )

            assertEquals(listOf("pi1", "pi2"), programDao.items("p1").first().map { it.id })
            assertEquals("p1", workoutDao.byId("w1")?.programId)
        } finally {
            db.close()
        }
    }

    @Test
    fun finishedWorkoutsAreNewestFirstAndLastFinishedByProgram() = runTest {
        val db = open()
        try {
            val dao = db.workoutDao()
            db.programDao().insert(program("p1", "Push"))
            db.programDao().insert(program("p2", "Pull", position = 1))
            dao.insert(workout("w1", programId = "p1", startedAt = 1_000, finishedAt = 1_500))
            dao.insert(workout("w2", programId = "p1", startedAt = 2_000, finishedAt = 2_500))
            dao.insert(workout("w3", programId = "p2", startedAt = 2_100, finishedAt = 2_400))
            dao.insert(workout("w4", startedAt = 3_000, finishedAt = null))

            assertEquals(listOf("w3", "w2", "w1"), dao.finished().first().map { it.id })
            assertEquals("w2", dao.lastFinished("p1")?.id)
            assertEquals("w3", dao.lastFinished("p2")?.id)
            assertNull(dao.lastFinished("missing"))
        } finally {
            db.close()
        }
    }

    @Test
    fun prepSecondsRoundTripsInProgramAndWorkoutItems() = runTest {
        val db = open()
        try {
            val programDao = db.programDao()
            val workoutDao = db.workoutDao()
            programDao.insert(program())
            workoutDao.insert(workout("w1"))

            listOf<Int?>(null, 0, 30).forEachIndexed { index, prep ->
                val programItem = ProgramItemEntity(
                    id = "pi$index",
                    programId = "p1",
                    exerciseId = "e1",
                    position = index,
                    prepSeconds = prep,
                )
                programDao.insertItem(programItem)
                assertEquals(prep, programDao.item("pi$index")?.prepSeconds)

                val workoutItem = WorkoutItemEntity(
                    id = "wi$index",
                    workoutId = "w1",
                    exerciseId = "e1",
                    position = index,
                    prepSeconds = prep,
                )
                workoutDao.insertItem(workoutItem)
                assertEquals(prep, workoutDao.item("wi$index")?.prepSeconds)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun workoutNoteDefaultsToEmptyAndSurvivesUpdate() = runTest {
        val db = open()
        try {
            val dao = db.workoutDao()
            dao.insert(workout("w1"))
            assertEquals("", dao.byId("w1")?.note)

            val noted = workout("w1", name = "Push").copy(note = "Elbows in")
            dao.update(noted)
            assertEquals("Elbows in", dao.byId("w1")?.note)
        } finally {
            db.close()
        }
    }

    @Test
    fun reorderProgramItemsWritesNewPositions() = runTest {
        val db = open()
        try {
            val dao = db.programDao()
            dao.insert(program())
            dao.insertItem(ProgramItemEntity("i1", "p1", "e1", position = 0))
            dao.insertItem(ProgramItemEntity("i2", "p1", "e2", position = 1))
            dao.insertItem(ProgramItemEntity("i3", "p1", "e3", position = 2))
            assertEquals(listOf("i1", "i2", "i3"), dao.itemIds("p1"))

            dao.reorderItems("p1", listOf("i3", "i1", "i2"), nowMillis = 1)

            assertEquals(listOf("i3", "i1", "i2"), dao.itemIds("p1"))
            val items = dao.items("p1").first()
            assertEquals(listOf("i3", "i1", "i2"), items.map { it.id })
            assertEquals(listOf(0, 1, 2), items.map { it.position })
            assertEquals(listOf("e3", "e1", "e2"), items.map { it.exerciseId })
        } finally {
            db.close()
        }
    }

    @Test
    fun reorderWorkoutItemsKeepsSetsAndOtherColumns() = runTest {
        val db = open()
        try {
            val dao = db.workoutDao()
            dao.insert(workout("w1"))
            dao.insertItems(
                listOf(
                    WorkoutItemEntity(
                        id = "wi1",
                        workoutId = "w1",
                        exerciseId = "e1",
                        position = 0,
                        restSeconds = 60,
                        weightStepGrams = 1_000,
                        prepSeconds = 30,
                        activitySeconds = 90,
                        done = true,
                    ),
                    WorkoutItemEntity(
                        id = "wi2",
                        workoutId = "w1",
                        exerciseId = "e2",
                        position = 1,
                        restSeconds = 120,
                        weightStepGrams = 2_500,
                        prepSeconds = 0,
                        activitySeconds = 45,
                        done = false,
                    ),
                ),
            )
            dao.insertSet(set("s1", "wi1"))
            dao.insertSet(set("s2", "wi1", position = 1))

            dao.reorderItems("w1", listOf("wi2", "wi1"))

            assertEquals(listOf("wi2", "wi1"), dao.itemIds("w1"))
            val reordered = dao.items("w1").first()
            assertEquals(listOf(0, 1), reordered.map { it.position })
            assertEquals(listOf("s1", "s2"), dao.sets("wi1").first().map { it.id })

            val first = dao.item("wi1")!!
            assertEquals("e1", first.exerciseId)
            assertEquals(60, first.restSeconds)
            assertEquals(1_000, first.weightStepGrams)
            assertEquals(30, first.prepSeconds)
            assertEquals(90, first.activitySeconds)
            assertTrue(first.done)

            val second = dao.item("wi2")!!
            assertEquals("e2", second.exerciseId)
            assertEquals(120, second.restSeconds)
            assertEquals(2_500, second.weightStepGrams)
            assertEquals(0, second.prepSeconds)
            assertEquals(45, second.activitySeconds)
            assertEquals(false, second.done)
        } finally {
            db.close()
        }
    }

    @Test
    fun reorderProgramItemsRejectsWrongList() = runTest {
        val db = open()
        try {
            val dao = db.programDao()
            dao.insert(program())
            dao.insert(program("p2", "Pull", position = 1))
            dao.insertItem(ProgramItemEntity("i1", "p1", "e1", position = 0))
            dao.insertItem(ProgramItemEntity("i2", "p1", "e2", position = 1))
            dao.insertItem(ProgramItemEntity("other", "p2", "e3", position = 0))

            assertFailsWith<IllegalArgumentException> { dao.reorderItems("p1", listOf("i1"), nowMillis = 1) }
            assertFailsWith<IllegalArgumentException> { dao.reorderItems("p1", listOf("i1", "other"), nowMillis = 1) }
            assertFailsWith<IllegalArgumentException> { dao.reorderItems("p1", listOf("i1", "i1"), nowMillis = 1) }
            assertEquals(listOf("i1", "i2"), dao.itemIds("p1"))
            assertEquals(listOf(0, 1), dao.items("p1").first().map { it.position })
        } finally {
            db.close()
        }
    }

    @Test
    fun reorderWorkoutItemsRejectsWrongList() = runTest {
        val db = open()
        try {
            val dao = db.workoutDao()
            dao.insert(workout("w1"))
            dao.insert(workout("w2", startedAt = 2_000))
            dao.insertItems(
                listOf(
                    item("wi1", "w1", position = 0),
                    item("wi2", "w1", position = 1),
                    item("other", "w2", position = 0),
                ),
            )

            assertFailsWith<IllegalArgumentException> { dao.reorderItems("w1", listOf("wi1")) }
            assertFailsWith<IllegalArgumentException> { dao.reorderItems("w1", listOf("wi1", "other")) }
            assertFailsWith<IllegalArgumentException> { dao.reorderItems("w1", listOf("wi1", "wi1")) }
            assertEquals(listOf("wi1", "wi2"), dao.itemIds("w1"))
            assertEquals(listOf(0, 1), dao.items("w1").first().map { it.position })
        } finally {
            db.close()
        }
    }

    @Test
    fun deletingIntakeItemDeletesPlansTimesPausesAndRecords() = runTest {
        val db = open()
        try {
            val dao = db.intakeDao()
            dao.insertItem(
                IntakeItemEntity(
                    id = "i1",
                    name = "Magnesium",
                    unit = "TABLET",
                    position = 0,
                    remind = true,
                    nightRepeats = false,
                    showName = false,
                ),
            )
            dao.insertPlans(
                listOf(
                    IntakePlanEntity(
                        itemId = "i1",
                        fromDay = 100,
                        startDay = 100,
                        repeatKind = "EVERY_DAY",
                        weekdays = 0,
                        everyDays = null,
                        breaksOn = null,
                        breaksOff = null,
                        repeatUnit = null,
                        endKind = "NEVER",
                        endCount = null,
                        endUnit = null,
                        endDay = null,
                    ),
                ),
            )
            dao.insertTimes(
                listOf(IntakeTimeEntity("i1", fromDay = 100, timeMinutes = 480, amountMilli = 1000, meal = "ANY")),
            )
            dao.insertPauses(listOf(IntakePauseEntity("i1", fromDay = 101, toDay = null)))
            dao.putRecord(
                IntakeRecordEntity(
                    itemId = "i1",
                    day = 100,
                    timeMinutes = 480,
                    status = "TAKEN",
                    amountMilli = 1000,
                ),
            )
            assertEquals(1, dao.recordsBetween(100, 100).first().size)
            assertEquals(1, dao.plansNow().size)
            assertEquals(1, dao.timesNow().size)
            assertEquals(1, dao.pausesNow().size)

            dao.deleteItemRow("i1")

            assertTrue(dao.itemsNow().isEmpty())
            assertTrue(dao.plansNow().isEmpty())
            assertTrue(dao.timesNow().isEmpty())
            assertTrue(dao.pausesNow().isEmpty())
            assertTrue(dao.recordsBetween(100, 100).first().isEmpty())
        } finally {
            db.close()
        }
    }
}
