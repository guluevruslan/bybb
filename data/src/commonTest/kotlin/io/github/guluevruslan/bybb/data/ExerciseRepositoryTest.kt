package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.catalog.Equipment
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExerciseRepositoryTest {
    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private fun exercise(
        name: String = "Своя тяга",
        group: MuscleGroup? = MuscleGroup.BACK,
        kind: SetKind = SetKind.WEIGHT_REPS,
        move: String? = null,
        color: ProgramColor? = null,
    ) = NewExercise(
        name = name,
        section = CatalogSection.EXERCISE,
        group = group,
        kind = kind,
        move = move,
        color = color,
    )

    private fun activity(
        name: String = "Дыхание",
        group: MuscleGroup? = null,
        kind: SetKind = SetKind.WEIGHT_REPS,
        move: String? = null,
        color: ProgramColor? = null,
    ) = NewExercise(
        name = name,
        section = CatalogSection.ACTIVITY,
        group = group,
        kind = kind,
        move = move,
        color = color,
    )

    @Test
    fun createOwnExerciseTrimsNameAndMapsEveryField() = runTest {
        val db = open()
        try {
            val dao = db.exerciseDao()
            val repository = ExerciseRepository(db) { "e1" }
            val color = ProgramColor(0xC4232A)

            val id = repository.create(
                exercise(
                    name = "  Своя тяга  ",
                    group = MuscleGroup.ARMS,
                    kind = SetKind.REPS,
                    move = "curl",
                    color = color,
                ),
            )

            assertEquals("own:e1", id)
            val entity = assertNotNull(dao.byId(id))
            assertEquals("Своя тяга", entity.name)
            assertEquals(CatalogSection.EXERCISE, entity.section)
            assertEquals(MuscleGroup.ARMS, entity.muscleGroup)
            assertEquals(SetKind.REPS, entity.kind)
            assertEquals("curl", entity.figure)
            assertEquals(color.rgb, entity.color)
            assertEquals(false, entity.archived)

            val own = repository.own.first().single()
            assertEquals(id, own.id)
            assertEquals("Своя тяга", own.nameEn)
            assertEquals("Своя тяга", own.nameRu)
            assertEquals("Своя тяга", own.name("ru"))
            assertEquals("Своя тяга", own.name("en"))
            assertEquals(CatalogSection.EXERCISE, own.section)
            assertEquals(MuscleGroup.ARMS, own.group)
            assertEquals(SetKind.REPS, own.kind)
            assertEquals(Equipment.NONE, own.equipment)
            assertEquals("curl", own.move)
            assertEquals(emptyList(), own.synonyms)
            assertEquals(color, own.color)
            assertTrue(own.own)
        } finally {
            db.close()
        }
    }

    @Test
    fun glutesGroupRoundTripsThroughTheDatabase() = runTest {
        val db = open()
        try {
            val dao = db.exerciseDao()
            val repository = ExerciseRepository(db) { "g1" }
            val id = repository.create(exercise(name = "Ягодичный мост", group = MuscleGroup.GLUTES))

            val entity = assertNotNull(dao.byId(id))
            assertEquals(MuscleGroup.GLUTES, entity.muscleGroup)
            val own = repository.own.first().single()
            assertEquals(MuscleGroup.GLUTES, own.group)
        } finally {
            db.close()
        }
    }

    @Test
    fun createOwnActivityStoresNoGroupAndAlwaysTime() = runTest {
        val db = open()
        try {
            val dao = db.exerciseDao()
            var counter = 0
            val repository = ExerciseRepository(db) { "a${counter++}" }

            val first = repository.create(
                activity(name = "Дыхание", group = MuscleGroup.CHEST, kind = SetKind.WEIGHT_REPS),
            )
            val second = repository.create(
                activity(name = "Растяжка", move = "stretch", color = ProgramColor(0x0B7A53)),
            )

            val stored = assertNotNull(dao.byId(first))
            assertNull(stored.muscleGroup)
            assertEquals(SetKind.TIME, stored.kind)
            assertEquals(CatalogSection.ACTIVITY, stored.section)
            assertNull(stored.figure)
            assertNull(stored.color)

            val firstItem = repository.own.first().first { it.id == first }
            assertNull(firstItem.group)
            assertEquals(SetKind.TIME, firstItem.kind)
            assertEquals("none", firstItem.move)
            assertTrue(firstItem.own)

            val secondItem = repository.own.first().first { it.id == second }
            assertNull(secondItem.group)
            assertEquals(SetKind.TIME, secondItem.kind)
            assertEquals("stretch", secondItem.move)
            assertEquals(ProgramColor(0x0B7A53), secondItem.color)
        } finally {
            db.close()
        }
    }

    @Test
    fun moveIsNoneWithoutFigureForEveryGroupAndActivity() = runTest {
        val db = open()
        try {
            val repository = ExerciseRepository(db)
            val ids = mutableListOf<String>()
            for (group in MuscleGroup.entries) {
                val id = repository.create(exercise(name = "Своё ${group.name}", group = group))
                ids += id
                val item = repository.own.first().first { it.id == id }
                assertEquals("none", item.move, group.name)
                assertEquals(SetKind.WEIGHT_REPS, item.kind, group.name)
                assertNull(db.exerciseDao().byId(id)?.figure, group.name)
            }
            val activityId = repository.create(activity(name = "Своё занятие"))
            ids += activityId
            val own = repository.own.first().associateBy { it.id }
            assertEquals("none", own.getValue(activityId).move)
            assertEquals(listOf("none"), ids.map { own.getValue(it).move }.distinct())
            assertNull(db.exerciseDao().byId(activityId)?.figure)
        } finally {
            db.close()
        }
    }

    @Test
    fun exerciseWithoutGroupAndBlankNameAreRejected() = runTest {
        val db = open()
        try {
            val repository = ExerciseRepository(db)

            assertFailsWith<IllegalArgumentException> { repository.create(exercise(group = null)) }
            assertFailsWith<IllegalArgumentException> { repository.create(exercise(name = "   ")) }
            assertFailsWith<IllegalArgumentException> { repository.create(activity(name = " \t ")) }
            assertTrue(repository.own.first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun storedRowsWithNullKindAndFigureGetDefaults() = runTest {
        val db = open()
        try {
            val dao = db.exerciseDao()
            dao.insertAll(
                listOf(
                    ExerciseEntity(
                        id = "own:exercise",
                        name = "Без вида",
                        sectionText = CatalogSection.EXERCISE.name,
                        muscleGroupText = null,
                        kindText = null,
                        figure = null,
                        color = null,
                    ),
                    ExerciseEntity(
                        id = "own:activity",
                        name = "Без вида",
                        sectionText = CatalogSection.ACTIVITY.name,
                        muscleGroupText = MuscleGroup.BACK.name,
                        kindText = SetKind.REPS.name,
                        figure = null,
                        color = 0x1F3FD6,
                    ),
                ),
            )

            val repository = ExerciseRepository(db)
            val own = repository.own.first().associateBy { it.id }
            val exercise = assertNotNull(own["own:exercise"])
            assertEquals(SetKind.WEIGHT_REPS, exercise.kind)
            assertEquals("none", exercise.move)
            assertNull(exercise.group)
            assertNull(exercise.color)

            val activity = assertNotNull(own["own:activity"])
            assertEquals(SetKind.TIME, activity.kind)
            assertEquals("none", activity.move)
            assertEquals(MuscleGroup.BACK, activity.group)
            assertEquals(ProgramColor(0x1F3FD6), activity.color)
        } finally {
            db.close()
        }
    }
}
