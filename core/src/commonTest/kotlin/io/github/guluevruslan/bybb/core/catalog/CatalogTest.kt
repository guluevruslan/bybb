package io.github.guluevruslan.bybb.core.catalog

import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CatalogTest {
    private val oldIds = listOf(
        "row", "squat", "bench", "pullup", "deadlift",
        "press", "curl", "pulldown", "cablerow", "plank",
        "yoga", "meditation", "stretch", "run", "walk", "bike", "swim",
    )

    private val search = ExerciseLibrary().search

    @Test
    fun idsAreUniqueAndInOrder() {
        val ids = Catalog.all.map { it.id }
        assertEquals(152, ids.size)
        assertEquals(ids.size, ids.toSet().size)
        for (id in ids) {
            assertEquals(id, Catalog.byId(id)?.id)
        }
        assertEquals(null, Catalog.byId("unknown"))
        for (id in oldIds) {
            assertNotNull(Catalog.byId(id), "Old id $id is missing")
        }
    }

    @Test
    fun namesAreNotBlankInBothLanguages() {
        for (item in Catalog.all) {
            assertTrue(item.nameEn.isNotBlank(), "${item.id} nameEn")
            assertTrue(item.nameRu.isNotBlank(), "${item.id} nameRu")
            assertEquals(item.nameRu, item.name("ru"))
            assertEquals(item.nameEn, item.name("en"))
            assertEquals(item.nameEn, item.name("de"))
            assertTrue(item.move.isNotBlank(), "${item.id} move")
            assertTrue(FigureMove.byKey(item.move) != FigureMove.NONE, "${item.id} figure")
        }
    }

    @Test
    fun activitiesHaveNoGroupAndExercisesHaveOne() {
        val exercises = Catalog.all.filter { it.section == CatalogSection.EXERCISE }
        val activities = Catalog.all.filter { it.section == CatalogSection.ACTIVITY }
        assertEquals(120, exercises.size)
        assertEquals(32, activities.size)
        for (item in exercises) {
            assertTrue(item.group != null, "${item.id} group")
            assertNull(item.activityGroup, "${item.id} activityGroup")
        }
        for (item in activities) {
            assertNull(item.group, "${item.id} group")
            assertNotNull(item.activityGroup, "${item.id} activityGroup")
        }
        assertTrue(activities.all { it.kind == SetKind.TIME && it.equipment == Equipment.NONE })
    }

    @Test
    fun countsPerGroup() {
        val exercises = Catalog.all.filter { it.section == CatalogSection.EXERCISE }
        val expected = mapOf(
            MuscleGroup.BACK to 20,
            MuscleGroup.LEGS to 22,
            MuscleGroup.GLUTES to 16,
            MuscleGroup.CHEST to 16,
            MuscleGroup.SHOULDERS to 14,
            MuscleGroup.ARMS to 18,
            MuscleGroup.ABS to 14,
        )
        for ((group, count) in expected) {
            assertEquals(count, exercises.count { it.group == group }, "$group")
        }
        val activities = Catalog.all.filter { it.section == CatalogSection.ACTIVITY }
        val expectedActivities = mapOf(
            ActivityGroup.GYM_CARDIO to 6,
            ActivityGroup.OUTDOORS to 8,
            ActivityGroup.WATER to 2,
            ActivityGroup.CALM to 7,
            ActivityGroup.GROUPS_AND_GAMES to 9,
        )
        for ((group, count) in expectedActivities) {
            assertEquals(count, activities.count { it.activityGroup == group }, "$group")
        }
    }

    @Test
    fun hasWeightStepOnlyForWeightReps() {
        for (item in Catalog.all) {
            assertEquals(item.kind == SetKind.WEIGHT_REPS, item.hasWeightStep, item.id)
        }
        assertTrue(Catalog.byId("bench")!!.hasWeightStep)
        assertFalse(Catalog.byId("plank")!!.hasWeightStep)
        assertFalse(Catalog.byId("yoga")!!.hasWeightStep)
    }

    @Test
    fun searchFindsPresses() {
        val ru = search.search("жим").toSet()
        assertTrue("bench" in ru && "press" in ru)
        val en = search.search("prees").toSet()
        assertTrue("bench" in en && "press" in en)
    }

    @Test
    fun searchFindsSquatFirst() {
        val hits = search.search("присед")
        assertEquals(
            setOf("squat", "front_squat", "smith_squat", "goblet_squat", "sumo_squat", "air_squat", "hack_squat"),
            hits.toSet(),
        )
        assertEquals("squat", hits.first())
    }

    @Test
    fun searchFindsAllRowsInWrongLayout() {
        val hits = search.search("nzuf")
        assertTrue(setOf("row", "deadlift", "pulldown", "cablerow").all { it in hits })
    }

    @Test
    fun searchFindsBridgeSquatBarAndPadel() {
        val bridge = search.search("мост").toSet()
        assertTrue(
            setOf("hip_thrust", "hip_thrust_machine", "glute_bridge", "single_leg_bridge").all { it in bridge },
            "мост: $bridge",
        )
        val bar = search.search("турник").toSet()
        assertTrue(
            setOf("pullup", "chinup", "inverted_row", "hanging_leg_raise", "hanging_knee_raise").all { it in bar },
            "турник: $bar",
        )
        assertTrue("tennis" in search.search("падел"), "падел: ${search.search("падел")}")
        val lunge = search.search("lunge").toSet()
        assertEquals(
            setOf("dumbbell_lunge", "reverse_lunge", "walking_lunge", "barbell_lunge"),
            lunge,
        )
    }

    @Test
    fun searchFindsYogaInBothLanguages() {
        assertTrue("yoga" in search.search("йога"))
        assertTrue("yoga" in search.search("yoga"))
    }

    @Test
    fun emptyQueryFiltersByGroupAndSection() {
        val back = search.search("", group = MuscleGroup.BACK)
        assertEquals(20, back.size)
        assertTrue(setOf("row", "pullup", "deadlift", "pulldown", "cablerow").all { it in back })
        val activities = search.search("", section = CatalogSection.ACTIVITY)
        assertEquals(32, activities.size)
        assertTrue(oldIds.takeLast(7).all { it in activities })
    }
}
