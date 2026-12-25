package io.github.guluevruslan.bybb.core.catalog

import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExerciseLibraryTest {
    private fun ownExercise(
        id: String = "own:1",
        name: String = "Своя тяга",
        section: CatalogSection = CatalogSection.EXERCISE,
        group: MuscleGroup? = MuscleGroup.BACK,
    ) = CatalogExercise(
        id = id,
        section = section,
        group = group,
        kind = if (section == CatalogSection.ACTIVITY) SetKind.TIME else SetKind.WEIGHT_REPS,
        equipment = Equipment.NONE,
        move = "row",
        nameEn = name,
        nameRu = name,
        synonyms = emptyList(),
        own = true,
    )

    @Test
    fun emptyLibraryIsTheBuiltInCatalogue() {
        val library = ExerciseLibrary()
        assertEquals(Catalog.all, library.all)
        assertEquals(Catalog.byId("row"), library.byId("row"))
        assertNull(library.byId("unknown"))
    }

    @Test
    fun ownExercisesComeFirstAndAreFoundById() {
        val first = ownExercise(id = "own:1", name = "Своя тяга")
        val second = ownExercise(
            id = "own:2",
            name = "Своя йога",
            section = CatalogSection.ACTIVITY,
            group = null,
        )
        val library = ExerciseLibrary(listOf(first, second))

        assertEquals(listOf(first, second) + Catalog.all, library.all)
        assertEquals(first, library.byId("own:1"))
        assertEquals(second, library.byId("own:2"))
        assertEquals(Catalog.all.size + 2, library.all.size)
    }

    @Test
    fun builtInExerciseWinsOverOwnWithTheSameId() {
        val duplicate = ownExercise(id = "squat", name = "Conflicting squat")
        val extra = ownExercise(id = "own:1", name = "Своя тяга")
        val library = ExerciseLibrary(listOf(duplicate, extra))

        assertEquals(Catalog.byId("squat"), library.byId("squat"))
        assertEquals(Catalog.all.size + 1, library.all.size)
        assertEquals(1, library.all.count { it.id == "squat" })
        assertTrue(library.all.first() == extra)
    }

    @Test
    fun searchFindsOwnExerciseByNameInBothInterfaces() {
        val own = ownExercise(name = "Своя тяга")
        val library = ExerciseLibrary(listOf(own))

        assertTrue("own:1" in library.search.search("своя"))
        assertTrue("own:1" in library.search.search("тяга"))
        assertEquals(1, library.search.search("своя тяга").count { it == "own:1" })

        val latin = ownExercise(id = "own:2", name = "My cable row")
        val mixed = ExerciseLibrary(listOf(latin))
        assertEquals(listOf("own:2"), mixed.search.search("my cable"))
        assertEquals("own:2", mixed.search.search("cable").first())
        // A Russian interface also finds English names through the same single name.
        assertEquals("own:2", mixed.search.search("row").first())
    }

    @Test
    fun searchFindsOwnExerciseByItsGroupName() {
        val glutes = ownExercise(id = "own:g", name = "Мост", group = MuscleGroup.GLUTES)
        val legs = ownExercise(id = "own:l", name = "Выпад", group = MuscleGroup.LEGS)
        val library = ExerciseLibrary(listOf(glutes, legs))

        for (query in listOf("ягодицы", "ягодичные", "попа", "glutes", "butt")) {
            assertTrue("own:g" in library.search.search(query), "GLUTES not found by '$query'")
        }
        assertTrue("own:l" in library.search.search("ноги"), "LEGS not found by 'ноги'")
        assertTrue("own:l" in library.search.search("legs"), "LEGS not found by 'legs'")
        assertTrue("own:g" !in library.search.search("ноги"))
    }

    @Test
    fun searchFiltersOwnByGroupAndSection() {
        val exercise = ownExercise(id = "own:1", group = MuscleGroup.CHEST)
        val activity = ownExercise(
            id = "own:2",
            name = "Дыхание",
            section = CatalogSection.ACTIVITY,
            group = null,
        )
        val library = ExerciseLibrary(listOf(exercise, activity))

        assertTrue("own:1" in library.search.search("", group = MuscleGroup.CHEST))
        assertTrue("own:1" !in library.search.search("", group = MuscleGroup.BACK))
        assertTrue("own:2" in library.search.search("", section = CatalogSection.ACTIVITY))
        assertTrue("own:2" !in library.search.search("", section = CatalogSection.EXERCISE))
    }
}
