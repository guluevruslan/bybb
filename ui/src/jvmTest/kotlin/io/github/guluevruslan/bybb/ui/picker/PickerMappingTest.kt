package io.github.guluevruslan.bybb.ui.picker

import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.Equipment
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PickerMappingTest {
    private val library = ExerciseLibrary()

    @Test
    fun groupsAreInOrder() {
        assertEquals(
            listOf("ALL", "BACK", "CHEST", "LEGS", "GLUTES", "SHOULDERS", "ARMS", "ABS", "CARDIO"),
            PickerGroup.entries.map { it.name },
        )
        assertEquals(MuscleGroup.GLUTES, PickerGroup.GLUTES.muscle)
    }

    @Test
    fun glutesFilterSearchAndEmptyGroup() {
        val own = CatalogExercise(
            id = "own:glutes",
            section = CatalogSection.EXERCISE,
            group = MuscleGroup.GLUTES,
            kind = SetKind.WEIGHT_REPS,
            equipment = Equipment.NONE,
            move = "none",
            nameEn = "Мост",
            nameRu = "Мост",
            synonyms = emptyList(),
            own = true,
        )
        val withOwn = ExerciseLibrary(listOf(own))

        assertEquals("own:glutes", pickerIds(withOwn, "", CatalogSection.EXERCISE, PickerGroup.GLUTES).first())
        assertTrue("hip_thrust" in pickerIds(withOwn, "", CatalogSection.EXERCISE, PickerGroup.GLUTES))
        assertFalse("own:glutes" in pickerIds(withOwn, "", CatalogSection.EXERCISE, PickerGroup.LEGS))
        for (query in listOf("ягодицы", "ягодичные", "попа", "glutes", "butt")) {
            assertTrue(
                "own:glutes" in pickerIds(withOwn, query, CatalogSection.EXERCISE, PickerGroup.GLUTES),
                "GLUTES exercise not found by '$query'",
            )
        }
        assertTrue("squat" in pickerIds(library, "", CatalogSection.EXERCISE, PickerGroup.LEGS))
    }

    @Test
    fun sectionListsExercisesAndActivities() {
        val exercises = pickerIds(library, "", CatalogSection.EXERCISE, PickerGroup.ALL)
        assertTrue("row" in exercises)
        assertTrue("plank" in exercises)
        assertFalse("yoga" in exercises)

        val activities = pickerIds(library, "", CatalogSection.ACTIVITY, PickerGroup.ALL)
        assertTrue("yoga" in activities)
        assertTrue("run" in activities)
        assertFalse("row" in activities)
    }

    @Test
    fun exerciseGroupFiltersOnlyExercises() {
        val back = pickerIds(library, "", CatalogSection.EXERCISE, PickerGroup.BACK)
        assertEquals(20, back.size)
        assertTrue(setOf("row", "pullup", "deadlift", "pulldown", "cablerow").all { it in back })

        val legs = pickerIds(library, "", CatalogSection.EXERCISE, PickerGroup.LEGS)
        assertEquals(22, legs.size)
        assertTrue("squat" in legs)

        val activities = pickerIds(library, "", CatalogSection.ACTIVITY, PickerGroup.BACK)
        assertTrue("yoga" in activities)
    }

    @Test
    fun searchLooksInBothSectionsAndAllGroups() {
        val found = pickerIds(library, "yoga", CatalogSection.EXERCISE, PickerGroup.BACK)
        assertEquals(listOf("yoga"), found)

        val press = pickerIds(library, "жим", CatalogSection.ACTIVITY, PickerGroup.LEGS)
        assertTrue("bench" in press)
        assertTrue("press" in press)

        val none = pickerIds(library, "щщщщ", CatalogSection.EXERCISE, PickerGroup.ALL)
        assertTrue(none.isEmpty())
    }

    @Test
    fun queryWithoutLettersOrDigitsShowsTheList() {
        val ids = pickerIds(library, " - ", CatalogSection.EXERCISE, PickerGroup.LEGS)
        assertEquals(22, ids.size)
        assertTrue("squat" in ids)
    }

    @Test
    fun ownExerciseIsListedFirstAndFoundBySearch() {
        val own = CatalogExercise(
            id = "own:1",
            section = CatalogSection.EXERCISE,
            group = MuscleGroup.BACK,
            kind = SetKind.WEIGHT_REPS,
            equipment = Equipment.NONE,
            move = "row",
            nameEn = "Своя тяга",
            nameRu = "Своя тяга",
            synonyms = emptyList(),
            own = true,
        )
        val withOwn = ExerciseLibrary(listOf(own))

        val back = pickerIds(withOwn, "", CatalogSection.EXERCISE, PickerGroup.BACK)
        assertEquals("own:1", back.first())
        assertTrue("row" in back)
        assertFalse("own:1" in pickerIds(withOwn, "", CatalogSection.EXERCISE, PickerGroup.LEGS))

        val searchHits = pickerIds(withOwn, "своя", CatalogSection.ACTIVITY, PickerGroup.LEGS)
        assertEquals("own:1", searchHits.first())
        assertEquals("own:1", pickerIds(withOwn, "тяга", CatalogSection.EXERCISE, PickerGroup.ALL).first())
    }
}
