package io.github.guluevruslan.bybb.ui.picker

import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.model.CatalogSection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PickerMappingTest {
    private val search = Catalog.search()

    @Test
    fun sectionListsExercisesAndActivities() {
        val exercises = pickerIds(search, "", CatalogSection.EXERCISE, PickerGroup.ALL)
        assertTrue("row" in exercises)
        assertTrue("plank" in exercises)
        assertFalse("yoga" in exercises)

        val activities = pickerIds(search, "", CatalogSection.ACTIVITY, PickerGroup.ALL)
        assertTrue("yoga" in activities)
        assertTrue("run" in activities)
        assertFalse("row" in activities)
    }

    @Test
    fun exerciseGroupFiltersOnlyExercises() {
        val back = pickerIds(search, "", CatalogSection.EXERCISE, PickerGroup.BACK)
        assertEquals(listOf("row", "pullup", "deadlift", "pulldown", "cablerow"), back)

        val legs = pickerIds(search, "", CatalogSection.EXERCISE, PickerGroup.LEGS)
        assertEquals(listOf("squat"), legs)

        val activities = pickerIds(search, "", CatalogSection.ACTIVITY, PickerGroup.BACK)
        assertTrue("yoga" in activities)
    }

    @Test
    fun searchLooksInBothSectionsAndAllGroups() {
        val found = pickerIds(search, "yoga", CatalogSection.EXERCISE, PickerGroup.BACK)
        assertEquals(listOf("yoga"), found)

        val press = pickerIds(search, "жим", CatalogSection.ACTIVITY, PickerGroup.LEGS)
        assertTrue("bench" in press)
        assertTrue("press" in press)

        val none = pickerIds(search, "абв", CatalogSection.EXERCISE, PickerGroup.ALL)
        assertTrue(none.isEmpty())
    }

    @Test
    fun queryWithoutLettersOrDigitsShowsTheList() {
        val ids = pickerIds(search, " - ", CatalogSection.EXERCISE, PickerGroup.LEGS)
        assertEquals(listOf("squat"), ids)
    }
}
