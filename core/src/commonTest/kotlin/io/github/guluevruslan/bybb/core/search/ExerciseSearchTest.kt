package io.github.guluevruslan.bybb.core.search

import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExerciseSearchTest {
    private val entries = listOf(
        SearchEntry(
            "row",
            listOf("Тяга штанги в наклоне", "Bent-over barbell row"),
            listOf("штанга", "back", "спина"),
            MuscleGroup.BACK,
        ),
        SearchEntry(
            "squat",
            listOf("Приседание со штангой", "Barbell squat"),
            listOf("штанга", "legs", "присед", "ноги"),
            MuscleGroup.LEGS,
        ),
        SearchEntry(
            "bench",
            listOf("Жим лёжа", "Barbell bench press"),
            listOf("штанга", "chest", "грудь"),
            MuscleGroup.CHEST,
        ),
        SearchEntry(
            "pullup",
            listOf("Подтягивания", "Pull-up"),
            listOf("свой вес", "back", "pullup", "chin-up", "турник", "спина"),
            MuscleGroup.BACK,
        ),
        SearchEntry(
            "deadlift",
            listOf("Становая тяга", "Barbell deadlift"),
            listOf("штанга", "back", "спина"),
            MuscleGroup.BACK,
        ),
        SearchEntry(
            "press",
            listOf("Жим стоя", "Overhead press"),
            listOf("штанга", "shoulders", "армейский", "military", "плечи"),
            MuscleGroup.SHOULDERS,
        ),
        SearchEntry(
            "curl",
            listOf("Сгибание рук с гантелями", "Dumbbell biceps curl"),
            listOf("гантели", "arms", "бицепс", "руки"),
            MuscleGroup.ARMS,
        ),
        SearchEntry(
            "pulldown",
            listOf("Тяга верхнего блока", "Lat pulldown"),
            listOf("тренажёр", "back", "cable", "спина"),
            MuscleGroup.BACK,
        ),
        SearchEntry(
            "cablerow",
            listOf("Тяга нижнего блока", "Seated cable row"),
            listOf("тренажёр", "back", "спина"),
            MuscleGroup.BACK,
        ),
        SearchEntry("plank", listOf("Планка", "Plank"), listOf("на время", "abs", "core", "пресс"), MuscleGroup.ABS),
    )

    private val search = ExerciseSearch(entries)

    @Test
    fun typoAndWrongLayoutFindSquat() {
        assertEquals(listOf("squat"), search.search("присид"))
        assertEquals(listOf("squat"), search.search("ghbctl"))
        assertEquals(listOf("squat"), search.search("ПРИСИД"))
    }

    @Test
    fun transpositionFindsDeadlift() {
        assertEquals(listOf("deadlift"), search.search("deadlfit"))
    }

    @Test
    fun preesFindsBothPresses() {
        assertEquals(listOf("bench", "press"), search.search("prees"))
    }

    @Test
    fun synonymFindsPullUp() {
        assertEquals(listOf("pullup"), search.search("турник"))
    }

    @Test
    fun unknownQueryFindsNothing() {
        assertEquals(emptyList(), search.search("xyzxyz"))
    }

    @Test
    fun emptyQueryReturnsEverythingInGroupOrder() {
        assertEquals(entries.map { it.id }, search.search(""))
        assertEquals(listOf("row", "pullup", "deadlift", "pulldown", "cablerow"), search.search("", MuscleGroup.BACK))
        assertEquals(listOf("squat"), search.search("  ", MuscleGroup.LEGS))
    }

    @Test
    fun groupFiltersResults() {
        assertEquals(emptyList(), search.search("squat", MuscleGroup.BACK))
        assertEquals(listOf("squat"), search.search("присед", MuscleGroup.LEGS))
        assertEquals(listOf("bench"), search.search("press", MuscleGroup.CHEST).take(1))
        assertTrue(search.search("press", MuscleGroup.SHOULDERS).contains("press"))
    }

    @Test
    fun everyQueryWordMustMatch() {
        assertEquals(listOf("deadlift"), search.search("barbell deadlift"))
        assertEquals(emptyList(), search.search("barbell xyzxyz"))
    }

    @Test
    fun yoEqualsE() {
        assertEquals(search.search("лёжа"), search.search("лежа"))
        assertTrue(search.search("лежа").contains("bench"))
    }

    @Test
    fun sectionFiltersSearch() {
        val withActivities = ExerciseSearch(
            entries + listOf(
                SearchEntry(
                    "yoga",
                    listOf("Йога", "Yoga"),
                    listOf("асаны", "yoga"),
                    null,
                    CatalogSection.ACTIVITY,
                ),
                SearchEntry(
                    "run",
                    listOf("Бег", "Running"),
                    listOf("пробежка", "run"),
                    null,
                    CatalogSection.ACTIVITY,
                ),
            ),
        )

        assertEquals(entries.map { it.id }, withActivities.search("", section = CatalogSection.EXERCISE))
        assertEquals(listOf("yoga", "run"), withActivities.search("", section = CatalogSection.ACTIVITY))
        assertEquals(withActivities.search(""), withActivities.search("", section = null))
        assertEquals(listOf("yoga"), withActivities.search("yoag", section = null))
        assertEquals(emptyList(), withActivities.search("yoga", section = CatalogSection.EXERCISE))
        assertEquals(emptyList(), withActivities.search("squat", section = CatalogSection.ACTIVITY))
    }
}
