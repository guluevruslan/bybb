package io.github.guluevruslan.bybb.ui.picker

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.catalog.Equipment
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import java.util.Locale
import kotlin.test.Test

class WorkoutPickerScreenshotTest {
    private fun details(entryId: String, language: String, chosen: Boolean): String {
        if (chosen) {
            return when (entryId) {
                "row" -> if (language == "ru") "Отдых 1:30, шаг 2,5 кг" else "Rest 1:30, step 2.5 kg"
                else -> if (language == "ru") "План: 30 минут" else "Plan: 30 minutes"
            }
        }
        val entry = requireNotNull(Catalog.byId(entryId))
        if (entry.section == CatalogSection.ACTIVITY) {
            return if (language == "ru") "Занятие, по времени" else "Activity, by time"
        }
        val group = when (entry.group) {
            MuscleGroup.BACK -> if (language == "ru") "Спина" else "Back"
            MuscleGroup.CHEST -> if (language == "ru") "Грудь" else "Chest"
            MuscleGroup.LEGS -> if (language == "ru") "Ноги" else "Legs"
            MuscleGroup.GLUTES -> if (language == "ru") "Ягодицы" else "Glutes"
            MuscleGroup.SHOULDERS -> if (language == "ru") "Плечи" else "Shoulders"
            MuscleGroup.ARMS -> if (language == "ru") "Руки" else "Arms"
            MuscleGroup.ABS -> if (language == "ru") "Пресс" else "Abs"
            MuscleGroup.CARDIO -> if (language == "ru") "Кардио" else "Cardio"
            null -> null
        }
        val equipment = when (entry.equipment) {
            Equipment.BARBELL -> if (language == "ru") "штанга" else "barbell"
            Equipment.DUMBBELL -> if (language == "ru") "гантели" else "dumbbells"
            Equipment.MACHINE -> if (language == "ru") "тренажёр" else "machine"
            Equipment.BODYWEIGHT -> if (language == "ru") "свой вес" else "bodyweight"
            Equipment.CABLE -> if (language == "ru") "блок" else "cable"
            Equipment.KETTLEBELL -> if (language == "ru") "гиря" else "kettlebell"
            Equipment.PULLUP_BAR -> if (language == "ru") "турник" else "pull-up bar"
            Equipment.AB_WHEEL -> if (language == "ru") "ролик для пресса" else "ab wheel"
            Equipment.NONE -> if (language == "ru") "без оборудования" else "no equipment"
        }
        return listOfNotNull(group, equipment).joinToString(", ")
    }

    private fun pickerState(language: String): PickerState {
        val chosen = setOf("row", "yoga")
        val found = Catalog.all.filter { entry ->
            entry.section == CatalogSection.EXERCISE || entry.id == "yoga"
        }
        return PickerState(
            backTitle = if (language == "ru") "Спина" else "Back",
            purpose = if (language == "ru") {
                "Для тренировки «Спина»"
            } else {
                "For the workout “Back”"
            },
            query = "",
            section = CatalogSection.EXERCISE,
            group = PickerGroup.ALL,
            items = found.map { entry ->
                PickerItem(
                    id = entry.id,
                    name = entry.name(language),
                    details = details(entry.id, language, entry.id in chosen),
                    move = FigureMove.entries.first { it.key == entry.move },
                    chosen = entry.id in chosen,
                )
            },
            chosenCount = chosen.size,
        )
    }

    @Composable
    private fun Content(state: PickerState) {
        PickerScreen(
            state = state,
            onBack = {},
            onQuery = {},
            onSection = {},
            onGroup = {},
            onOpen = {},
            onToggle = {},
            onCreateOwn = {},
        )
    }

    @Test
    fun workoutPickerRu() = screenshots(
        name = "workout-picker-ru",
        screens = listOf(TestScreen.NARROW, TestScreen.NORMAL, TestScreen.LANDSCAPE),
    ) {
        Content(pickerState("ru"))
    }

    @Test
    fun workoutPickerEn() = screenshots(
        name = "workout-picker-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        Content(pickerState("en"))
    }
}
