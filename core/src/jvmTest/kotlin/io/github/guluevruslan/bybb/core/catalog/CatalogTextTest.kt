package io.github.guluevruslan.bybb.core.catalog

import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CatalogTextTest {
    private fun read(name: String): List<String> =
        checkNotNull(javaClass.classLoader.getResourceAsStream(name)) { "Missing resource $name" }
            .bufferedReader(Charsets.UTF_8)
            .readLines()
            .filter { it.isNotBlank() }

    private fun equipment(text: String): Equipment = when (text) {
        "barbell" -> Equipment.BARBELL
        "dumbbells" -> Equipment.DUMBBELL
        "machine" -> Equipment.MACHINE
        "body weight" -> Equipment.BODYWEIGHT
        "cable" -> Equipment.CABLE
        "kettlebell" -> Equipment.KETTLEBELL
        "pull-up bar" -> Equipment.PULLUP_BAR
        "ab wheel" -> Equipment.AB_WHEEL
        else -> error("Unknown equipment $text")
    }

    private fun kind(text: String): SetKind = when (text) {
        "weight and reps" -> SetKind.WEIGHT_REPS
        "reps" -> SetKind.REPS
        "time" -> SetKind.TIME
        else -> error("Unknown logged kind $text")
    }

    private fun synonyms(text: String): List<String> =
        if (text.isEmpty()) emptyList() else text.split(", ")

    @Test
    fun catalogKeepsTheOrderOfTheFiles() {
        val exerciseIds = read("catalog-exercises.txt").drop(1).map { it.substringBefore("|") }
        val activityIds = read("catalog-activities.txt").drop(1).map { it.substringBefore("|") }
        assertEquals(exerciseIds + activityIds, Catalog.all.map { it.id })
    }

    @Test
    fun exercisesMatchTheApprovedFile() {
        val lines = read("catalog-exercises.txt").drop(1)
        assertEquals(120, lines.size)
        for (line in lines) {
            val columns = line.split("|")
            assertEquals(12, columns.size, line)
            val id = columns[0]
            val entry = assertNotNull(Catalog.byId(id), "Missing exercise $id")
            assertEquals(CatalogSection.EXERCISE, entry.section, id)
            assertEquals(MuscleGroup.valueOf(columns[1]), entry.group, id)
            assertEquals(kind(columns[2]), entry.kind, id)
            assertEquals(equipment(columns[3]), entry.equipment, id)
            assertEquals(columns[4], entry.move, id)
            assertEquals(columns[5], entry.nameEn, id)
            assertEquals(columns[6], entry.nameRu, id)
            assertEquals(null, entry.activityGroup, id)
            if (columns[7] == "EXISTING") {
                continue
            }
            val guide = assertNotNull(ExerciseGuides.byId(id), "Missing guide for $id")
            assertEquals(columns[7], guide.musclesEn, id)
            assertEquals(columns[8], guide.musclesRu, id)
            assertEquals(synonyms(columns[9]), entry.synonyms, id)
            assertEquals(columns[10].split(";"), guide.stepsEn, id)
            assertEquals(columns[11].split(";"), guide.stepsRu, id)
        }
    }

    @Test
    fun activitiesMatchTheApprovedFile() {
        val lines = read("catalog-activities.txt").drop(1)
        assertEquals(32, lines.size)
        for (line in lines) {
            val columns = line.split("|")
            assertEquals(6, columns.size, line)
            val id = columns[0]
            val entry = assertNotNull(Catalog.byId(id), "Missing activity $id")
            assertEquals(CatalogSection.ACTIVITY, entry.section, id)
            assertNull(entry.group, id)
            assertEquals(ActivityGroup.valueOf(columns[1]), entry.activityGroup, id)
            assertEquals(columns[2], entry.move, id)
            assertEquals(columns[3], entry.nameEn, id)
            assertEquals(columns[4], entry.nameRu, id)
            assertEquals(synonyms(columns[5]), entry.synonyms, id)
            assertEquals(SetKind.TIME, entry.kind, id)
            assertEquals(Equipment.NONE, entry.equipment, id)
            assertNull(ExerciseGuides.byId(id), "Activity $id must have no guide")
        }
    }
}
