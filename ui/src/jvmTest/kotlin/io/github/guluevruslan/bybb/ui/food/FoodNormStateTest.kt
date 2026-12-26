package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

class FoodNormStateTest {
    private val norm = Norm(
        id = "n1",
        name = "Обычная",
        color = 0xFFC61A,
        macros = Macros(140, 70, 230),
        mealListId = "ml1",
        days = NormDays.EveryDay,
        taken = 1L,
    )

    private val mealList = MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус"))

    @Test
    fun gramsInputAcceptsOnlyThreeDigitsAndStepsByOne() {
        assertEquals("123", cleanNormGramsInput("12a34"))
        assertEquals("42", cleanNormGramsInput(" 4 2 "))
        assertEquals(0, parseNormGrams(""))
        assertEquals(999, parseNormGrams("999"))
        assertEquals(140, parseNormGrams("140"))
        assertNull(parseNormGrams("1000"))
        assertNull(parseNormGrams("x"))
        assertEquals("1", stepNormGrams("", 1))
        assertEquals("", stepNormGrams("", -1))
        assertEquals("141", stepNormGrams("140", 1))
        assertEquals("139", stepNormGrams("140", -1))
        assertEquals("0", stepNormGrams("0", -1))
        assertEquals("999", stepNormGrams("999", 1))
    }

    @Test
    fun firstNormGetsEveryDayAndOthersNoSchedule() {
        assertEquals(NormDays.EveryDay, newNormEditor(NormOrigin.SETUP, "ml1", true, emptyList()).days)
        assertEquals(NormDays.None, newNormEditor(NormOrigin.SETTINGS, "ml1", false, emptyList()).days)
        val editor = newNormEditor(NormOrigin.SETTINGS, "ml1", true, emptyList())
        assertFalse(normEditorDirty(editor))
        assertEquals(Macros.ZERO, normMacros(editor))
        assertEquals("Укажите название", normProblem(editor, "ru"))
        assertEquals("Enter a name", normProblem(editor.copy(name = " "), "en"))
        val named = editor.copy(name = "Обычная")
        assertEquals("Укажите белки, жиры или углеводы", normProblem(named, "ru"))
        assertEquals("Enter protein, fat or carbs", normProblem(named.copy(carbsText = "0"), "en"))
        assertNull(normProblem(named.copy(fatText = "1"), "ru"))
        assertNull(normProblem(named.copy(proteinText = "140"), "ru"))
    }

    @Test
    fun newNormTakesFirstUnusedColorAndFallsBackToFirst() {
        assertEquals(NORM_COLORS[0], newNormEditor(NormOrigin.SETUP, "ml1", true, emptyList()).color)
        assertEquals(
            NORM_COLORS[2],
            newNormEditor(NormOrigin.SETTINGS, "ml1", false, listOf(NORM_COLORS[0], NORM_COLORS[1])).color,
        )
        assertEquals(NORM_COLORS[1], newNormEditor(NormOrigin.SETTINGS, "ml1", false, listOf(NORM_COLORS[0])).color)
        assertEquals(NORM_COLORS[0], newNormEditor(NormOrigin.SETTINGS, "ml1", false, NORM_COLORS).color)
        val editor = newNormEditor(NormOrigin.SETTINGS, "ml1", false, listOf(NORM_COLORS[0]))
        assertFalse(normEditorDirty(editor))
    }

    @Test
    fun normEditorDirtyTracksFieldsColorMealsAndDays() {
        val editor = newNormEditor(NormOrigin.SETUP, "ml1", true, emptyList())
        assertFalse(normEditorDirty(editor))
        val named = editor.copy(name = "Обычная")
        assertTrue(normEditorDirty(named))
        assertEquals("", named.baseline.name)
        assertFalse(normEditorDirty(editor.copy(name = "  ")))
        assertTrue(normEditorDirty(editor.copy(proteinText = "140")))
        assertFalse(normEditorDirty(editor.copy(proteinText = "0")))
        assertTrue(normEditorDirty(editor.copy(color = 0xE0651A)))
        assertTrue(normEditorDirty(editor.copy(mealListId = "ml2")))
        assertTrue(normEditorDirty(editor.copy(days = NormDays.None)))

        val saved = normEditorOf(norm, NormOrigin.SETTINGS)
        assertFalse(normEditorDirty(saved))
        assertEquals("140", saved.proteinText)
        assertEquals("70", saved.fatText)
        assertEquals("230", saved.carbsText)
        assertTrue(normEditorDirty(saved.copy(proteinText = "141")))
        assertTrue(normEditorDirty(saved.copy(days = NormDays.None)))
    }

    @Test
    fun mealListRowsRenameMoveAddRemoveAndPresets() {
        val editor = newMealListEditor(MealListOrigin.SETTINGS, "ru")
        assertEquals(listOf("Завтрак", "Обед", "Ужин", "Перекус"), editor.rows.map { it.text })
        assertFalse(mealListDirty(editor))
        assertEquals(4, editor.rows.size)

        val moved = mealListWithMovedRow(editor, 0, 2)
        assertEquals(listOf("Обед", "Ужин", "Завтрак", "Перекус"), moved.rows.map { it.text })
        assertEquals(
            listOf("Обед", "Завтрак", "Ужин", "Перекус"),
            mealListWithMovedRowById(moved, "m0", -1).rows.map { it.text },
        )
        assertTrue(mealListDirty(moved))

        val renamed = mealListWithRowText(editor, "m1", "Второй обед")
        assertEquals(listOf("Завтрак", "Второй обед", "Ужин", "Перекус"), renamed.rows.map { it.text })
        assertEquals(
            listOf("Завтрак", "Обед", "Ужин", "Перекус"),
            mealListWithRowText(renamed, "m1", "Обед").rows.map { it.text },
        )
        assertFalse(mealListDirty(mealListWithRowText(renamed, "m1", "Обед")))

        val added = mealListWithAddedRow(editor)
        assertEquals(5, added.rows.size)
        assertEquals("", added.rows.last().text)
        assertEquals(4, mealListWithoutRow(added, added.rows.last().id).rows.size)
        assertEquals(3, mealListWithoutRow(editor, "m0").rows.size)
        // The last meal cannot be removed.
        val single = MealListEditorState(
            rows = listOf(MealDraftRow("m0", "Завтрак")),
            baseline = MealListBaseline("", listOf("Завтрак")),
        )
        assertEquals(1, mealListWithoutRow(single, "m0").rows.size)

        val three = mealListWithPreset(editor, 3, "ru")
        assertEquals(listOf("Завтрак", "Обед", "Ужин"), three.rows.map { it.text })
        val six = mealListWithPreset(editor, 6, "ru")
        assertEquals(
            listOf("Завтрак", "Второй завтрак", "Обед", "Полдник", "Ужин", "Перекус"),
            six.rows.map { it.text },
        )
        assertEquals(
            listOf("Breakfast", "Lunch", "Dinner", "Snack"),
            newMealListEditor(MealListOrigin.SETTINGS, "en").rows.map { it.text },
        )

        var full = editor
        repeat(10) { full = mealListWithAddedRow(full) }
        assertEquals(MealList.MAX_MEALS, full.rows.size)
    }

    @Test
    fun mealListSaveValidatesAndTrims() {
        val editor = newMealListEditor(MealListOrigin.SETTINGS, "ru").copy(name = "  Два обеда  ")
        val saved = mealListToSave(mealListWithAddedRow(editor).let {
            mealListWithRowText(it, it.rows.last().id, " Второй обед ")
        })
        assertNotNull(saved)
        assertEquals("Два обеда", saved.name)
        assertEquals(
            listOf("Завтрак", "Обед", "Ужин", "Перекус", "Второй обед"),
            saved.meals,
        )
        assertNull(mealListToSave(editor.copy(name = "")))
        assertEquals(
            "Укажите название",
            mealListProblem(editor.copy(name = ""), "ru"),
        )
        assertEquals(
            "Введите названия приёмов пищи",
            mealListProblem(mealListWithAddedRow(editor), "ru"),
        )
        val duplicate = mealListWithRowText(editor, "m1", "завтрак")
        assertEquals("Названия не должны повторяться", mealListProblem(duplicate, "ru"))
        assertEquals("Meal names must be different", mealListProblem(duplicate, "en"))
    }

    @Test
    fun daysRuleIsSavedAndRestored() {
        val rules = listOf(
            NormDays.EveryDay,
            NormDays.None,
            NormDays.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)),
            NormDays.ByTraining(training = true, rest = false),
            NormDays.ByTraining(training = false, rest = true),
            NormDays.Dates(setOf(LocalDate(2026, 12, 24), LocalDate(2027, 1, 3))),
        )
        for (rule in rules) {
            assertEquals(rule, restoreNormDays(saveNormDays(rule)))
        }
        assertNull(restoreNormDays(arrayListOf("WEEKDAYS", arrayListOf(99))))
        assertNull(restoreNormDays(arrayListOf("NOPE")))
    }

    @Test
    fun normUiRoundTripsThroughTheFoodStateSaver() {
        val state = FoodState(screen = FoodScreen.NORM)
        state.openNormEdit(norm, NormOrigin.SETTINGS)
        state.changeNormName("Высокие углеводы")
        state.changeNormProtein("150")
        state.selectNormColor(0xFFC61A)
        state.selectNormMealList("ml2")
        state.selectNormDays(NormDays.None)
        state.openNormScheduleSheet()
        state.askNormDelete()
        state.openMealListEdit(mealList, MealListOrigin.NORM)
        state.changeMealListName("Мой список")
        state.changeMealListRow("m1", "Второй обед")
        state.removeMealListRow("m2")
        state.moveMealListRowById("m0", 1)
        state.addMealListRow()
        state.askMealListDelete()
        state.openMealListUnsaved()

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        assertEquals(state.screen, restored.screen)
        assertEquals(state.normUi, restored.normUi)
        assertEquals("Высокие углеводы", restored.normUi.editor?.name)
        assertEquals("150", restored.normUi.editor?.proteinText)
        assertEquals(0xFFC61A, restored.normUi.editor?.color)
        assertEquals("ml2", restored.normUi.editor?.mealListId)
        assertEquals(NormDays.None, restored.normUi.editor?.days)
        assertTrue(assertNotNull(restored.normUi.editor).scheduleSheet)
        assertTrue(assertNotNull(restored.normUi.editor).deleteAsk)
        val meal = assertNotNull(restored.normUi.mealEditor)
        assertEquals("Мой список", meal.name)
        assertEquals(
            listOf("Второй обед", "Завтрак", "Перекус", ""),
            meal.rows.map { it.text },
        )
        assertTrue(meal.deleteAsk)
        assertTrue(meal.unsavedAsk)
    }

    @Test
    fun pickSheetAndSetupStateRoundTripThroughAppState() {
        val state = AppState()
        state.openFood()
        state.food.openSetup(fromSettings = true)

        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val values = assertNotNull(saved) as List<*>
        assertTrue(values[values.lastIndex - 1] is List<*>)
        val restored = assertNotNull(AppState.Saver.restore(saved))
        assertEquals(AppScreen.Food, restored.screen)
        assertTrue(restored.food.normUi.setupFromSettings)

        val setup = FoodState()
        setup.openSetup(fromSettings = true)
        val savedSetup = with(FoodState.Saver) {
            with(SaverScope { true }) { save(setup) }
        }
        val restoredSetup = assertNotNull(FoodState.Saver.restore(assertNotNull(savedSetup)))
        assertEquals(FoodScreen.SETUP, restoredSetup.screen)
        assertTrue(restoredSetup.normUi.setupFromSettings)
        assertTrue(restoredSetup.back())
        assertEquals(FoodScreen.SETTINGS, restoredSetup.screen)
    }

    @Test
    fun removedPickSheetKeepsItsPlacesAndOlderListsRestoreClosed() {
        val state = FoodState(screen = FoodScreen.NORM)
        state.openNormEdit(norm, NormOrigin.SETTINGS)
        state.changeNormName("Новое имя")
        val saved = saveNormUi(state.normUi)
        assertEquals(7, saved.size)
        assertFalse(saved[0] as Boolean)
        assertEquals("", saved[1] as String)
        assertEquals("", saved[2] as String)
        assertFalse(saved[3] as Boolean)
        assertTrue(saved[4] as Boolean == state.normUi.setupFromSettings)

        // An older list with an open picker sheet restores with the picker closed.
        val old = saved.toMutableList()
        old[0] = true
        old[1] = "SETTINGS"
        old[2] = "n1"
        old[3] = true
        assertEquals(state.normUi, restoreNormUi(old))

        // An older editor opened from the picker returns to the settings.
        val oldEditor = ArrayList(saved[5] as List<*>)
        oldEditor[1] = "PICK"
        old[5] = oldEditor
        val restored = restoreNormUi(old)
        assertEquals(NormOrigin.SETTINGS, restored.editor?.origin)
        assertEquals("Новое имя", restored.editor?.name)
    }

    @Test
    fun scheduleDraftChangesOnlyWithDoneAndDatesRespectToday() {
        val today = LocalDate(2026, 12, 24)
        val state = FoodState()
        state.openNormEdit(norm, NormOrigin.SETTINGS)
        state.openNormScheduleSheet()
        assertEquals(NormDays.EveryDay, state.normUi.editor?.days)
        assertEquals(ScheduleOptionKind.EVERY_DAY, state.normUi.editor?.scheduleDraft?.kind)

        state.selectScheduleKind(ScheduleOptionKind.WEEKDAYS)
        state.toggleScheduleWeekday(DayOfWeek.MONDAY)
        state.toggleScheduleWeekday(DayOfWeek.WEDNESDAY)
        // The days of the editor stay unchanged before Готово.
        assertEquals(NormDays.EveryDay, state.normUi.editor?.days)
        state.finishNormSchedule()
        assertEquals(NormDays.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)), state.normUi.editor?.days)
        assertFalse(assertNotNull(state.normUi.editor).scheduleSheet)
        assertNull(state.normUi.editor?.scheduleDraft)

        state.openNormScheduleSheet()
        state.selectScheduleKind(ScheduleOptionKind.BY_TRAINING)
        state.toggleScheduleTraining()
        state.finishNormSchedule()
        assertEquals(NormDays.ByTraining(training = true, rest = false), state.normUi.editor?.days)

        state.openNormScheduleSheet()
        state.selectScheduleKind(ScheduleOptionKind.DATES)
        state.toggleScheduleDate(LocalDate(2026, 12, 23), today)
        assertEquals(ScheduleOptionKind.DATES, state.normUi.editor?.scheduleDraft?.kind)
        assertTrue(assertNotNull(state.normUi.editor?.scheduleDraft).dates.isEmpty())
        state.toggleScheduleDate(today, today)
        state.toggleScheduleDate(LocalDate(2027, 1, 7), today)
        assertEquals(
            setOf(today, LocalDate(2027, 1, 7)),
            state.normUi.editor?.scheduleDraft?.dates,
        )
        // The calendar follows the earliest chosen date.
        assertEquals(
            io.github.guluevruslan.bybb.core.history.YearMonth(2026, 12),
            scheduleMonthOf(assertNotNull(state.normUi.editor), today),
        )
        state.shiftScheduleMonth(1, today)
        assertEquals(
            io.github.guluevruslan.bybb.core.history.YearMonth(2027, 1),
            scheduleMonthOf(assertNotNull(state.normUi.editor), today),
        )
        state.shiftScheduleMonth(-1, today)
        assertEquals(
            io.github.guluevruslan.bybb.core.history.YearMonth(2026, 12),
            scheduleMonthOf(assertNotNull(state.normUi.editor), today),
        )
        // Going to a past month is not allowed: it stops at the month of today.
        state.shiftScheduleMonth(-5, today)
        assertEquals(
            io.github.guluevruslan.bybb.core.history.YearMonth(2026, 12),
            scheduleMonthOf(assertNotNull(state.normUi.editor), today),
        )
        state.finishNormSchedule()
        assertEquals(NormDays.Dates(setOf(today, LocalDate(2027, 1, 7))), state.normUi.editor?.days)

        // Closing the sheet discards the draft.
        state.openNormScheduleSheet()
        state.selectScheduleKind(ScheduleOptionKind.NONE)
        state.closeNormScheduleSheet()
        assertEquals(NormDays.Dates(setOf(today, LocalDate(2027, 1, 7))), state.normUi.editor?.days)
        assertNull(state.normUi.editor?.scheduleDraft)
    }

    @Test
    fun clashQuestionStateAndScheduleDraftSurviveSaver() {
        val state = FoodState()
        state.openNormEdit(norm, NormOrigin.SETTINGS)
        state.openNormScheduleSheet()
        state.selectScheduleKind(ScheduleOptionKind.WEEKDAYS)
        state.toggleScheduleWeekday(DayOfWeek.FRIDAY)
        state.openNormClash()
        assertTrue(assertNotNull(state.normUi.editor).clashAsk)
        // Back closes the question first.
        assertTrue(state.back())
        assertFalse(assertNotNull(state.normUi.editor).clashAsk)
        assertTrue(assertNotNull(state.normUi.editor).scheduleSheet)

        state.openNormClash()
        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        val editor = assertNotNull(restored.normUi.editor)
        assertTrue(editor.scheduleSheet)
        assertTrue(editor.clashAsk)
        assertEquals(ScheduleOptionKind.WEEKDAYS, editor.scheduleDraft?.kind)
        assertEquals(setOf(DayOfWeek.FRIDAY), editor.scheduleDraft?.weekdays)

        // Choosing other days closes the question and opens the schedule sheet.
        restored.chooseOtherNormDays()
        val choosing = assertNotNull(restored.normUi.editor)
        assertFalse(choosing.clashAsk)
        assertTrue(choosing.scheduleSheet)
        assertEquals(scheduleDraftOf(choosing.days), choosing.scheduleDraft)
    }

    @Test
    fun brokenNormUiIsIgnoredOnRestore() {
        val state = FoodState(screen = FoodScreen.SETUP)
        val values = state.saveValues().toMutableList()
        values[20] = "broken"
        val restored = FoodState.restore(values)
        assertEquals(FoodScreen.SETUP, restored.screen)
        assertEquals(NormUi(), restored.normUi)
    }

    @Test
    fun normDraftMovesBetweenSetupStepsAndSettings() {
        val state = FoodState()
        state.openNewNorm(NormOrigin.SETUP, "ml1", true, emptyList())
        assertEquals(FoodScreen.NORM, state.screen)
        state.changeNormName("Обычная")
        state.finishNormSave("n1")
        assertEquals(FoodScreen.SETUP_CHECK, state.screen)
        assertNull(state.normUi.editor)

        state.openNormEdit(norm, NormOrigin.SETUP_CHECK)
        assertEquals(FoodScreen.NORM, state.screen)
        state.normEditorDone()
        assertEquals(FoodScreen.SETUP_CHECK, state.screen)

        state.openSetup(fromSettings = false)
        state.openNewNorm(NormOrigin.SETUP, "ml1", true, emptyList())
        assertEquals(FoodScreen.NORM, state.screen)
        assertFalse(assertNotNull(state.normUi.editor).unsavedAsk)
        // A clean editor leaves without asking.
        assertTrue(state.back())
        assertEquals(FoodScreen.SETUP, state.screen)
        assertTrue(state.back())
        assertEquals(FoodScreen.FIRST, state.screen)

        state.openNewNorm(NormOrigin.SETTINGS, "ml1", true, emptyList())
        state.finishNormSave("n1")
        assertEquals(FoodScreen.SETTINGS, state.screen)
    }
}
