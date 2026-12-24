package io.github.guluevruslan.bybb.core.catalog

import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CatalogTest {
    private val expectedIds = listOf(
        "row", "squat", "bench", "pullup", "deadlift",
        "press", "curl", "pulldown", "cablerow", "plank",
        "yoga", "meditation", "stretch", "run", "walk", "bike", "swim",
    )

    private val search = ExerciseLibrary().search

    @Test
    fun idsAreUniqueAndInOrder() {
        val ids = Catalog.all.map { it.id }
        assertEquals(expectedIds, ids)
        assertEquals(ids.size, ids.toSet().size)
        for (id in ids) {
            assertEquals(id, Catalog.byId(id)?.id)
        }
        assertEquals(null, Catalog.byId("unknown"))
    }

    @Test
    fun namesAreNotBlankInBothLanguages() {
        for (item in Catalog.all) {
            assertTrue(item.nameEn.isNotBlank(), "${item.id} nameEn")
            assertTrue(item.nameRu.isNotBlank(), "${item.id} nameRu")
            assertEquals(item.nameRu, item.name("ru"))
            assertEquals(item.nameEn, item.name("en"))
            assertEquals(item.nameEn, item.name("de"))
            assertEquals(item.id, item.move)
        }
    }

    @Test
    fun activitiesHaveNoGroupAndExercisesHaveOne() {
        val exercises = Catalog.all.filter { it.section == CatalogSection.EXERCISE }
        val activities = Catalog.all.filter { it.section == CatalogSection.ACTIVITY }
        assertEquals(10, exercises.size)
        assertEquals(7, activities.size)
        for (item in exercises) {
            assertTrue(item.group != null, "${item.id} group")
        }
        for (item in activities) {
            assertEquals(null, item.group, "${item.id} group")
        }
    }

    @Test
    fun hasWeightStepOnlyForWeightReps() {
        for (item in Catalog.all) {
            assertEquals(item.kind == io.github.guluevruslan.bybb.core.model.SetKind.WEIGHT_REPS, item.hasWeightStep, item.id)
        }
        assertTrue(Catalog.byId("bench")!!.hasWeightStep)
        assertFalse(Catalog.byId("plank")!!.hasWeightStep)
        assertFalse(Catalog.byId("yoga")!!.hasWeightStep)
    }

    @Test
    fun searchFindsPresses() {
        assertEquals(setOf("bench", "press"), search.search("жим").toSet())
        assertEquals(setOf("bench", "press"), search.search("prees").toSet())
    }

    @Test
    fun searchFindsSquatFirst() {
        assertEquals("squat", search.search("присед").first())
    }

    @Test
    fun searchFindsAllRowsInWrongLayout() {
        val hits = search.search("nzuf")
        assertEquals(setOf("row", "deadlift", "pulldown", "cablerow"), hits.toSet())
        assertEquals(4, hits.size)
    }

    @Test
    fun searchFindsYogaInBothLanguages() {
        assertEquals(listOf("yoga"), search.search("йога"))
        assertEquals(listOf("yoga"), search.search("yoga"))
    }

    @Test
    fun emptyQueryFiltersByGroupAndSection() {
        assertEquals(
            setOf("row", "pullup", "deadlift", "pulldown", "cablerow"),
            search.search("", group = MuscleGroup.BACK).toSet(),
        )
        assertEquals(5, search.search("", group = MuscleGroup.BACK).size)
        val activities = search.search("", section = CatalogSection.ACTIVITY)
        assertEquals(expectedIds.takeLast(7), activities)
    }
}
