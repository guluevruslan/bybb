package io.github.guluevruslan.bybb.core.catalog

import io.github.guluevruslan.bybb.core.model.CatalogSection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExerciseGuidesTest {
    @Test
    fun everyExerciseHasAGuideWithThreeStepsInBothLanguages() {
        val exercises = Catalog.all.filter { it.section == CatalogSection.EXERCISE }
        assertTrue(exercises.isNotEmpty())
        exercises.forEach { entry ->
            val guide = assertNotNull(ExerciseGuides.byId(entry.id), "No guide for ${entry.id}")
            assertTrue(guide.muscles("ru").isNotBlank(), "Empty Russian muscles for ${entry.id}")
            assertTrue(guide.muscles("en").isNotBlank(), "Empty English muscles for ${entry.id}")
            for (language in listOf("ru", "en")) {
                val steps = guide.steps(language)
                assertEquals(3, steps.size, "Expected three steps for ${entry.id} in $language")
                assertTrue(steps.all { it.isNotBlank() }, "Empty step for ${entry.id} in $language")
            }
        }
    }

    @Test
    fun languageSelectionFallsBackToEnglish() {
        val row = assertNotNull(ExerciseGuides.byId("row"))
        assertEquals("Широчайшие, середина спины", row.muscles("ru"))
        assertEquals("Lats, mid back", row.muscles("en"))
        assertEquals("Lats, mid back", row.muscles("de"))
        assertEquals(row.stepsRu, row.steps("ru"))
        assertEquals(row.stepsEn, row.steps("en"))
        assertEquals(row.stepsEn, row.steps(""))
    }

    @Test
    fun activitiesAndUnknownIdsHaveNoGuide() {
        val activities = Catalog.all.filter { it.section == CatalogSection.ACTIVITY }
        assertTrue(activities.isNotEmpty())
        activities.forEach { entry ->
            assertNull(ExerciseGuides.byId(entry.id), "Activity ${entry.id} must have no guide")
        }
        assertNull(ExerciseGuides.byId("missing"))
        assertNull(ExerciseGuides.byId(""))
    }

    @Test
    fun guideTextsAreExact() {
        val row = assertNotNull(ExerciseGuides.byId("row"))
        assertEquals(
            listOf(
                "Наклонитесь, спина прямая, колени чуть согнуты.",
                "Тяните штангу к животу, локти идут назад.",
                "Опускайте медленно, спину не округляйте.",
            ),
            row.stepsRu,
        )
        val plank = assertNotNull(ExerciseGuides.byId("plank"))
        assertEquals("Abs", plank.musclesEn)
        assertEquals("Пресс", plank.musclesRu)
        assertEquals(
            listOf(
                "Stand on your forearms and toes.",
                "Keep your body in a straight line.",
                "Do not lift your hips and breathe evenly.",
            ),
            plank.stepsEn,
        )
    }
}
