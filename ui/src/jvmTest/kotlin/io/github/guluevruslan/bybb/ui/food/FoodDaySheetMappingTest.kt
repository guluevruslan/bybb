package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.SavedDay
import io.github.guluevruslan.bybb.core.food.SavedNorm
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodLogEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

class FoodDaySheetMappingTest {
    private val today = LocalDate(2026, 12, 24)
    private val yesterday = LocalDate(2026, 12, 23)

    private val usual = Norm(
        id = "n1",
        name = "Обычная",
        color = 0x1F3FD6,
        macros = Macros(140, 70, 230),
        mealListId = "ml1",
        days = NormDays.EveryDay,
        taken = 1L,
    )
    private val carbs = Norm(
        id = "n2",
        name = "Высокие углеводы",
        color = 0xFFC61A,
        macros = Macros(140, 55, 320),
        mealListId = "ml2",
        days = NormDays.None,
        taken = 2L,
    )
    private val training = Norm(
        id = "n3",
        name = "Тренировочная",
        color = 0x0B7A4B,
        macros = Macros(160, 60, 300),
        mealListId = "ml1",
        days = NormDays.ByTraining(training = true, rest = false),
        taken = 3L,
    )
    private val mealLists = listOf(
        MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус")),
        MealList("ml2", "Два обеда", listOf("Завтрак", "Обед", "Второй обед", "Ужин", "Перекус")),
    )
    private val noTraining: (LocalDate) -> Boolean = { false }

    private fun entry(day: LocalDate = today): FoodLogEntry = FoodLogEntry(
        id = "e1",
        day = day,
        meal = "Завтрак",
        position = 0,
        foodRef = null,
        name = "Каша",
        state = null,
        amount = 2000,
        nutrients = Nutrients(1000, 100, 50, 100),
        totals = null,
        createdAt = 0L,
    )

    private fun day(
        day: LocalDate = today,
        entries: List<FoodLogEntry> = listOf(entry(day)),
        meals: List<String>? = null,
        choice: DayChoice? = null,
        saved: SavedDay? = null,
    ): FoodDay = FoodDay(
        day = day,
        entries = entries,
        choice = choice,
        meals = meals,
        skippedMeals = emptyList(),
        saved = saved,
    )

    @Test
    fun sheetRowsShowRemainingCaloriesAndScheduleNorm() {
        val view = daySheetView(
            day = today,
            today = today,
            data = day(),
            norms = listOf(usual, carbs),
            mealLists = mealLists,
            trainingDays = noTraining,
            counting = true,
            draftChoice = null,
            draftListId = "ml1",
            trainingInfo = DayTrainingInfo(),
            language = "ru",
        )
        assertEquals("Сегодня", view.title)
        assertEquals(listOf("none", "n1", "n2"), view.normRows.map { it.key })
        val none = view.normRows[0]
        assertEquals("Без нормы", none.title)
        assertEquals("Только сколько съедено", none.subtitle)
        assertFalse(none.selected)
        assertEquals(DayChoice.WithoutNorm, none.choice)
        assertNull(none.color)

        val usualRow = view.normRows[1]
        assertEquals("Обычная", usualRow.title)
        assertEquals("2\u00A0110\u00A0ккал, останется 1\u00A0910, по расписанию", usualRow.subtitle)
        assertTrue(usualRow.selected)
        assertNull(usualRow.choice)
        assertEquals(0x1F3FD6, usualRow.color)

        val carbsRow = view.normRows[2]
        assertEquals("Высокие углеводы", carbsRow.title)
        assertEquals("2\u00A0335\u00A0ккал, останется 2\u00A0135", carbsRow.subtitle)
        assertFalse(carbsRow.selected)
        assertEquals(DayChoice.Norm("n2"), carbsRow.choice)
        assertEquals(0xFFC61A, carbsRow.color)

        assertEquals("Новая норма", view.newNormText)
        assertEquals("Приёмы пищи", view.mealsTitle)
        assertEquals(listOf("Обычный", "Два обеда"), view.mealChips.map { it.label })
        assertEquals(listOf(true, false), view.mealChips.map { it.selected })
        assertEquals("Новый", view.newMealText)
        assertEquals("Изменится только этот день. На каждый день – в настройке питания.", view.note)
        assertEquals("Готово", view.doneText)

        // An own choice selects its norm, while the schedule norm stays marked.
        val chosen = daySheetView(
            day = today,
            today = today,
            data = day(choice = DayChoice.Norm("n2")),
            norms = listOf(usual, carbs),
            mealLists = mealLists,
            trainingDays = noTraining,
            counting = true,
            draftChoice = DayChoice.Norm("n2"),
            draftListId = "ml2",
            trainingInfo = DayTrainingInfo(),
            language = "ru",
        )
        assertFalse(chosen.normRows[0].selected)
        assertFalse(chosen.normRows[1].selected)
        assertTrue(chosen.normRows[1].subtitle.endsWith(", по расписанию"))
        assertNull(chosen.normRows[1].choice)
        assertTrue(chosen.normRows[2].selected)
        assertEquals(DayChoice.Norm("n2"), chosen.normRows[2].choice)
        assertEquals(listOf(false, true), chosen.mealChips.map { it.selected })

        val without = daySheetView(
            day = today,
            today = today,
            data = day(choice = DayChoice.WithoutNorm),
            norms = listOf(usual, carbs),
            mealLists = mealLists,
            trainingDays = noTraining,
            counting = true,
            draftChoice = DayChoice.WithoutNorm,
            draftListId = null,
            trainingInfo = DayTrainingInfo(),
            language = "ru",
        )
        assertTrue(without.normRows[0].selected)
        assertTrue(without.normRows.drop(1).none { it.selected })
    }

    @Test
    fun sheetWithoutNormsOffersCreatingOneAndPlainModeHasNoSchedule() {
        val empty = daySheetView(
            day = today,
            today = today,
            data = day(),
            norms = emptyList(),
            mealLists = emptyList(),
            trainingDays = noTraining,
            counting = false,
            draftChoice = null,
            draftListId = null,
            trainingInfo = DayTrainingInfo(),
            language = "ru",
        )
        assertEquals(listOf("Без нормы"), empty.normRows.map { it.title })
        assertTrue(empty.normRows.single().selected)
        assertEquals("Создать норму", empty.newNormText)
        assertTrue(empty.mealChips.isEmpty())

        // In plain mode the schedule norm is not marked and choosing it is an own choice.
        val plain = daySheetView(
            day = today,
            today = today,
            data = day(),
            norms = listOf(usual),
            mealLists = mealLists,
            trainingDays = noTraining,
            counting = false,
            draftChoice = null,
            draftListId = null,
            trainingInfo = DayTrainingInfo(),
            language = "en",
        )
        assertEquals("Without norm", plain.normRows[0].title)
        assertEquals("Only what was eaten", plain.normRows[0].subtitle)
        assertTrue(plain.normRows[0].selected)
        assertEquals("2,110\u00A0kcal, 1,910 left", plain.normRows[1].subtitle)
        assertFalse(plain.normRows[1].selected)
        assertEquals(DayChoice.Norm("n1"), plain.normRows[1].choice)
        assertEquals("New norm", plain.newNormText)
        assertEquals("New", plain.newMealText)
        assertEquals("Done", plain.doneText)
    }

    @Test
    fun trainingCardsExplainPlannedDoneAndRemovedWorkouts() {
        val trainingDay: (LocalDate) -> Boolean = { it == today }
        val planned = daySheetView(
            day = today,
            today = today,
            data = day(),
            norms = listOf(usual, training),
            mealLists = mealLists,
            trainingDays = trainingDay,
            counting = true,
            draftChoice = null,
            draftListId = "ml1",
            trainingInfo = DayTrainingInfo(planned = listOf(TrainingProgram("p1", "Ноги"))),
            language = "ru",
        )
        val trainingRow = planned.normRows.first { it.key == "n3" }
        assertEquals(0x0B7A4B, trainingRow.color)
        assertTrue(trainingRow.selected)
        assertTrue(trainingRow.subtitle.endsWith(", по расписанию"))
        val planCard = planned.cards.single()
        assertEquals("Тренировка по плану", planCard.title)
        assertEquals("Ноги, поэтому такая норма", planCard.subtitle)
        assertEquals("Убрать", planCard.actionText)
        assertEquals(DayTrainingAction.REMOVE, planCard.action)
        assertEquals("p1", planCard.programId)

        val done = daySheetView(
            day = today,
            today = today,
            data = day(),
            norms = listOf(usual, training),
            mealLists = mealLists,
            trainingDays = trainingDay,
            counting = true,
            draftChoice = null,
            draftListId = "ml1",
            trainingInfo = DayTrainingInfo(done = listOf("Ноги")),
            language = "ru",
        )
        val doneCard = done.cards.single()
        assertEquals("Сегодня тренировка: Ноги", doneCard.title)
        assertEquals("поэтому такая норма", doneCard.subtitle)
        assertNull(doneCard.actionText)
        assertNull(doneCard.action)

        // A removed planned day stays visible for returning even after the norm changed.
        val removed = daySheetView(
            day = today,
            today = today,
            data = day(),
            norms = listOf(usual, training),
            mealLists = mealLists,
            trainingDays = noTraining,
            counting = true,
            draftChoice = null,
            draftListId = "ml1",
            trainingInfo = DayTrainingInfo(removed = listOf(TrainingProgram("p1", "Ноги"))),
            language = "ru",
        )
        val removedCard = removed.cards.single()
        assertEquals("Тренировка убрана из плана", removedCard.title)
        assertEquals("Ноги", removedCard.subtitle)
        assertEquals("Вернуть", removedCard.actionText)
        assertEquals(DayTrainingAction.RESTORE, removedCard.action)
        assertEquals("p1", removedCard.programId)
        assertTrue(removed.normRows[1].selected)

        // A past training day names the finished workout.
        val past = daySheetView(
            day = yesterday,
            today = today,
            data = day(yesterday),
            norms = listOf(usual, training),
            mealLists = mealLists,
            trainingDays = { it == yesterday },
            counting = true,
            draftChoice = null,
            draftListId = "ml1",
            trainingInfo = DayTrainingInfo(done = listOf("Ноги")),
            language = "ru",
        )
        assertEquals("Тренировка: Ноги", past.cards.single().title)

        // An own norm choice means the norm is not chosen by the training day.
        val own = daySheetView(
            day = today,
            today = today,
            data = day(choice = DayChoice.Norm("n1")),
            norms = listOf(usual, training),
            mealLists = mealLists,
            trainingDays = trainingDay,
            counting = true,
            draftChoice = DayChoice.Norm("n1"),
            draftListId = "ml1",
            trainingInfo = DayTrainingInfo(planned = listOf(TrainingProgram("p1", "Ноги"))),
            language = "ru",
        )
        assertTrue(own.cards.isEmpty())

        // A weekday norm by schedule is not explained as a training day.
        val weekday = training.copy(days = NormDays.Weekdays(setOf(DayOfWeek.THURSDAY)))
        val noReason = daySheetView(
            day = today,
            today = today,
            data = day(),
            norms = listOf(usual, weekday),
            mealLists = mealLists,
            trainingDays = trainingDay,
            counting = true,
            draftChoice = null,
            draftListId = "ml1",
            trainingInfo = DayTrainingInfo(planned = listOf(TrainingProgram("p1", "Ноги"))),
            language = "ru",
        )
        assertTrue(noReason.cards.isEmpty())
    }

    @Test
    fun initialMealListMatchesOwnOrNormList() {
        assertEquals(
            "ml2",
            daySheetInitialListId(
                data = day(meals = mealLists[1].meals),
                normId = "n1",
                norms = listOf(usual, carbs),
                mealLists = mealLists,
            ),
        )
        assertNull(
            daySheetInitialListId(
                data = day(meals = listOf("Своё")),
                normId = "n1",
                norms = listOf(usual, carbs),
                mealLists = mealLists,
            ),
        )
        assertEquals(
            "ml2",
            daySheetInitialListId(
                data = day(),
                normId = "n2",
                norms = listOf(usual, carbs),
                mealLists = mealLists,
            ),
        )
        assertNull(
            daySheetInitialListId(
                data = day(),
                normId = "missing",
                norms = listOf(usual, carbs),
                mealLists = mealLists,
            ),
        )
        assertNull(
            daySheetInitialListId(
                data = day(),
                normId = "n1",
                norms = listOf(usual),
                mealLists = emptyList(),
            ),
        )
    }

    @Test
    fun pastSavedDaysUseExplicitChoicesAndSavedSelection() {
        val savedNoNorm = daySheetView(
            day = yesterday,
            today = today,
            data = day(yesterday, saved = SavedDay.NoNorm),
            norms = listOf(usual, carbs),
            mealLists = mealLists,
            trainingDays = noTraining,
            counting = true,
            draftChoice = null,
            draftListId = null,
            trainingInfo = DayTrainingInfo(),
            language = "ru",
        )
        assertEquals(listOf("none", "n1", "n2"), savedNoNorm.normRows.map { it.key })
        assertTrue(savedNoNorm.normRows[0].selected)
        assertFalse(savedNoNorm.normRows[1].selected)
        assertFalse(savedNoNorm.normRows[2].selected)
        assertEquals(DayChoice.WithoutNorm, savedNoNorm.normRows[0].choice)
        assertEquals(DayChoice.Norm("n1"), savedNoNorm.normRows[1].choice)
        assertEquals(DayChoice.Norm("n2"), savedNoNorm.normRows[2].choice)
        assertTrue(savedNoNorm.normRows.none { it.subtitle.contains("по расписанию") })
        assertEquals(listOf(false, false), savedNoNorm.mealChips.map { it.selected })

        val matching = daySheetView(
            day = yesterday,
            today = today,
            data = day(
                yesterday,
                saved = SavedDay.WithNorm(SavedNorm(usual.name, usual.color, usual.macros)),
            ),
            norms = listOf(usual, carbs),
            mealLists = mealLists,
            trainingDays = noTraining,
            counting = true,
            draftChoice = null,
            draftListId = null,
            trainingInfo = DayTrainingInfo(),
            language = "ru",
        )
        assertEquals(listOf("none", "n1", "n2"), matching.normRows.map { it.key })
        assertFalse(matching.normRows[0].selected)
        assertTrue(matching.normRows[1].selected)
        assertFalse(matching.normRows[2].selected)
        assertEquals(DayChoice.Norm("n1"), matching.normRows[1].choice)
        assertEquals(DayChoice.Norm("n2"), matching.normRows[2].choice)
        assertTrue(matching.normRows.none { it.subtitle.contains("по расписанию") })
        assertEquals(listOf(true, false), matching.mealChips.map { it.selected })

        val changed = daySheetView(
            day = yesterday,
            today = today,
            data = day(
                yesterday,
                saved = SavedDay.WithNorm(
                    SavedNorm(usual.name, usual.color, Macros(150, 70, 230)),
                ),
            ),
            norms = listOf(usual, carbs),
            mealLists = mealLists,
            trainingDays = noTraining,
            counting = true,
            draftChoice = null,
            draftListId = null,
            trainingInfo = DayTrainingInfo(),
            language = "ru",
        )
        assertEquals(listOf("none", "saved", "n1", "n2"), changed.normRows.map { it.key })
        val savedRow = changed.normRows[1]
        assertEquals("Обычная", savedRow.title)
        assertEquals("2\u00A0150\u00A0ккал, останется 1\u00A0950", savedRow.subtitle)
        assertEquals(usual.color, savedRow.color)
        assertTrue(savedRow.selected)
        assertNull(savedRow.choice)
        assertFalse(changed.normRows[0].selected)
        assertFalse(changed.normRows[2].selected)
        assertFalse(changed.normRows[3].selected)
        assertTrue(changed.normRows.none { it.subtitle.contains("по расписанию") })

        // Until a row is tapped the saved norm stays selected even with a draft choice.
        val untouched = daySheetView(
            day = yesterday,
            today = today,
            data = day(
                yesterday,
                saved = SavedDay.WithNorm(
                    SavedNorm(usual.name, usual.color, Macros(150, 70, 230)),
                ),
            ),
            norms = listOf(usual, carbs),
            mealLists = mealLists,
            trainingDays = noTraining,
            counting = true,
            draftChoice = DayChoice.Norm("n1"),
            draftListId = null,
            trainingInfo = DayTrainingInfo(),
            language = "ru",
        )
        assertTrue(untouched.normRows[1].selected)
        assertFalse(untouched.normRows[2].selected)

        val tapped = daySheetView(
            day = yesterday,
            today = today,
            data = day(
                yesterday,
                saved = SavedDay.WithNorm(
                    SavedNorm(usual.name, usual.color, Macros(150, 70, 230)),
                ),
            ),
            norms = listOf(usual, carbs),
            mealLists = mealLists,
            trainingDays = noTraining,
            counting = true,
            draftChoice = DayChoice.Norm("n1"),
            draftListId = null,
            trainingInfo = DayTrainingInfo(),
            language = "ru",
            choiceTouched = true,
        )
        assertFalse(tapped.normRows[1].selected)
        assertTrue(tapped.normRows[2].selected)
        assertFalse(tapped.normRows[0].selected)
        assertEquals(DayChoice.Norm("n1"), tapped.normRows[2].choice)
        assertEquals(listOf(true, false), tapped.mealChips.map { it.selected })
    }

    @Test
    fun overNormAndZeroAndDeletedChoice() {
        val low = Norm(
            id = "nlow",
            name = "Малая",
            color = 0x1F3FD6,
            macros = Macros(40, 0, 0),
            mealListId = "ml1",
            days = NormDays.None,
            taken = 1L,
        )
        val exact = Norm(
            id = "nexact",
            name = "Ровно",
            color = 0xFFC61A,
            macros = Macros(50, 0, 0),
            mealListId = "ml1",
            days = NormDays.None,
            taken = 2L,
        )
        val ru = daySheetView(
            day = today,
            today = today,
            data = day(),
            norms = listOf(low, exact),
            mealLists = mealLists,
            trainingDays = noTraining,
            counting = false,
            draftChoice = null,
            draftListId = null,
            trainingInfo = DayTrainingInfo(),
            language = "ru",
        )
        assertEquals("160\u00A0ккал, больше на 40", ru.normRows[1].subtitle)
        assertEquals("200\u00A0ккал, останется 0", ru.normRows[2].subtitle)

        val en = daySheetView(
            day = today,
            today = today,
            data = day(),
            norms = listOf(low, exact),
            mealLists = mealLists,
            trainingDays = noTraining,
            counting = false,
            draftChoice = null,
            draftListId = null,
            trainingInfo = DayTrainingInfo(),
            language = "en",
        )
        assertEquals("160\u00A0kcal, 40 over", en.normRows[1].subtitle)
        assertEquals("200\u00A0kcal, 0 left", en.normRows[2].subtitle)

        // A choice of a deleted norm is no choice: the schedule norm applies.
        val deleted = daySheetView(
            day = today,
            today = today,
            data = day(),
            norms = listOf(usual),
            mealLists = mealLists,
            trainingDays = noTraining,
            counting = true,
            draftChoice = DayChoice.Norm("gone"),
            draftListId = null,
            trainingInfo = DayTrainingInfo(),
            language = "ru",
        )
        assertFalse(deleted.normRows[0].selected)
        assertTrue(deleted.normRows[1].selected)
        assertTrue(deleted.normRows[1].subtitle.endsWith(", по расписанию"))
        assertNull(deleted.normRows[1].choice)

        val deletedPlain = daySheetView(
            day = today,
            today = today,
            data = day(),
            norms = listOf(usual),
            mealLists = mealLists,
            trainingDays = noTraining,
            counting = false,
            draftChoice = DayChoice.Norm("gone"),
            draftListId = null,
            trainingInfo = DayTrainingInfo(),
            language = "ru",
        )
        assertTrue(deletedPlain.normRows[0].selected)
        assertFalse(deletedPlain.normRows[1].selected)
    }

    @Test
    fun mealChipsFollowSelectedNormWithoutOwnMeals() {
        fun chips(
            draftChoice: DayChoice?,
            draftListId: String?,
            draftMeals: List<String>?,
            counting: Boolean = true,
        ): List<Boolean> = daySheetView(
            day = today,
            today = today,
            data = day(),
            norms = listOf(usual, carbs),
            mealLists = mealLists,
            trainingDays = noTraining,
            counting = counting,
            draftChoice = draftChoice,
            draftListId = draftListId,
            trainingInfo = DayTrainingInfo(),
            language = "ru",
            draftMeals = draftMeals,
        ).mealChips.map { it.selected }

        assertEquals(listOf(true, false), chips(null, "ml1", null))
        assertEquals(listOf(false, true), chips(DayChoice.Norm("n2"), "ml1", null))
        assertEquals(
            listOf(true, false),
            chips(DayChoice.Norm("n2"), "ml1", mealLists[0].meals),
        )
        assertEquals(listOf(false, false), chips(DayChoice.WithoutNorm, "ml1", null))
        assertEquals(listOf(false, false), chips(null, "ml1", null, counting = false))
    }
}
