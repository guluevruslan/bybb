package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
        val saved = mealListToSave(
            mealListWithAddedRow(editor).let {
                mealListWithRowText(it, it.rows.last().id, " Второй обед ")
            },
        )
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
        state.norm.changeName("Высокие углеводы")
        state.norm.changeProtein("150")
        state.norm.selectColor(0xFFC61A)
        state.norm.selectMealList("ml2")
        state.norm.selectDays(NormDays.None)
        state.norm.openScheduleSheet()
        state.norm.askDelete()
        state.openMealListEdit(mealList, MealListOrigin.NORM)
        state.mealList.changeName("Мой список")
        state.mealList.changeRow("m1", "Второй обед")
        state.mealList.removeRow("m2")
        state.mealList.moveRowById("m0", 1)
        state.mealList.addRow()
        state.mealList.askDelete()
        state.mealList.openUnsaved()

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        assertEquals(state.screen, restored.screen)
        assertEquals(state.norm.editor, restored.norm.editor)
        assertEquals(state.mealList.editor, restored.mealList.editor)
        assertEquals(state.setupFromSettings, restored.setupFromSettings)
        assertEquals("Высокие углеводы", restored.norm.editor?.name)
        assertEquals("150", restored.norm.editor?.proteinText)
        assertEquals(0xFFC61A, restored.norm.editor?.color)
        assertEquals("ml2", restored.norm.editor?.mealListId)
        assertEquals(NormDays.None, restored.norm.editor?.days)
        assertTrue(assertNotNull(restored.norm.editor).scheduleSheet)
        assertTrue(assertNotNull(restored.norm.editor).deleteAsk)
        val meal = assertNotNull(restored.mealList.editor)
        assertEquals("Мой список", meal.name)
        assertEquals(
            listOf("Второй обед", "Завтрак", "Перекус", ""),
            meal.rows.map { it.text },
        )
        assertTrue(meal.deleteAsk)
        assertTrue(meal.unsavedAsk)
    }

    @Test
    fun setupStateRoundTripsThroughAppState() {
        val state = AppState()
        state.openFood()
        state.food.openSetup(fromSettings = true)

        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val values = assertNotNull(saved) as Map<*, *>
        assertTrue(values["food"] is Map<*, *>)
        val restored = assertNotNull(AppState.Saver.restore(saved))
        assertEquals(AppScreen.Food, restored.screen)
        assertTrue(restored.food.setupFromSettings)

        val setup = FoodState()
        setup.openSetup(fromSettings = true)
        val savedSetup = with(FoodState.Saver) {
            with(SaverScope { true }) { save(setup) }
        }
        val restoredSetup = assertNotNull(FoodState.Saver.restore(assertNotNull(savedSetup)))
        assertEquals(FoodScreen.SETUP, restoredSetup.screen)
        assertTrue(restoredSetup.setupFromSettings)
        assertTrue(restoredSetup.back())
        assertEquals(FoodScreen.SETTINGS, restoredSetup.screen)
    }

    @Test
    fun missingOrBrokenNormUiGivesDefault() {
        val state = FoodState(screen = FoodScreen.NORM)
        state.openNormEdit(norm, NormOrigin.SETTINGS)
        state.norm.changeName("Новое имя")
        val saved = state.saveValues()

        val missing = HashMap(saved).also { it.remove("normUi") }
        val restoredMissing = FoodState.restore(missing)
        assertEquals(FoodScreen.NORM, restoredMissing.screen)
        assertNull(restoredMissing.norm.editor)
        assertNull(restoredMissing.mealList.editor)
        assertFalse(restoredMissing.setupFromSettings)

        val broken = HashMap(saved).also { it["normUi"] = "broken" }
        val restoredBroken = FoodState.restore(broken)
        assertEquals(FoodScreen.NORM, restoredBroken.screen)
        assertNull(restoredBroken.norm.editor)
        assertNull(restoredBroken.mealList.editor)
        assertFalse(restoredBroken.setupFromSettings)
    }

    @Test
    fun scheduleDraftChangesOnlyWithDoneAndDatesRespectToday() {
        val today = LocalDate(2026, 12, 24)
        val state = FoodState()
        state.openNormEdit(norm, NormOrigin.SETTINGS)
        state.norm.openScheduleSheet()
        assertEquals(NormDays.EveryDay, state.norm.editor?.days)
        assertEquals(ScheduleOptionKind.EVERY_DAY, state.norm.editor?.scheduleDraft?.kind)

        state.norm.selectScheduleKind(ScheduleOptionKind.WEEKDAYS)
        state.norm.toggleScheduleWeekday(DayOfWeek.MONDAY)
        state.norm.toggleScheduleWeekday(DayOfWeek.WEDNESDAY)
        // The days of the editor stay unchanged before Готово.
        assertEquals(NormDays.EveryDay, state.norm.editor?.days)
        state.norm.finishSchedule()
        assertEquals(NormDays.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)), state.norm.editor?.days)
        assertFalse(assertNotNull(state.norm.editor).scheduleSheet)
        assertNull(state.norm.editor?.scheduleDraft)

        state.norm.openScheduleSheet()
        state.norm.selectScheduleKind(ScheduleOptionKind.BY_TRAINING)
        state.norm.toggleScheduleTraining()
        state.norm.finishSchedule()
        assertEquals(NormDays.ByTraining(training = true, rest = false), state.norm.editor?.days)

        state.norm.openScheduleSheet()
        state.norm.selectScheduleKind(ScheduleOptionKind.DATES)
        state.norm.toggleScheduleDate(LocalDate(2026, 12, 23), today)
        assertEquals(ScheduleOptionKind.DATES, state.norm.editor?.scheduleDraft?.kind)
        assertTrue(assertNotNull(state.norm.editor?.scheduleDraft).dates.isEmpty())
        state.norm.toggleScheduleDate(today, today)
        state.norm.toggleScheduleDate(LocalDate(2027, 1, 7), today)
        assertEquals(
            setOf(today, LocalDate(2027, 1, 7)),
            state.norm.editor?.scheduleDraft?.dates,
        )
        // The calendar follows the earliest chosen date.
        assertEquals(
            io.github.guluevruslan.bybb.core.history.YearMonth(2026, 12),
            scheduleMonthOf(assertNotNull(state.norm.editor), today),
        )
        state.norm.shiftScheduleMonth(1, today)
        assertEquals(
            io.github.guluevruslan.bybb.core.history.YearMonth(2027, 1),
            scheduleMonthOf(assertNotNull(state.norm.editor), today),
        )
        state.norm.shiftScheduleMonth(-1, today)
        assertEquals(
            io.github.guluevruslan.bybb.core.history.YearMonth(2026, 12),
            scheduleMonthOf(assertNotNull(state.norm.editor), today),
        )
        // Going to a past month is not allowed: it stops at the month of today.
        state.norm.shiftScheduleMonth(-5, today)
        assertEquals(
            io.github.guluevruslan.bybb.core.history.YearMonth(2026, 12),
            scheduleMonthOf(assertNotNull(state.norm.editor), today),
        )
        state.norm.finishSchedule()
        assertEquals(NormDays.Dates(setOf(today, LocalDate(2027, 1, 7))), state.norm.editor?.days)

        // Closing the sheet discards the draft.
        state.norm.openScheduleSheet()
        state.norm.selectScheduleKind(ScheduleOptionKind.NONE)
        state.norm.closeScheduleSheet()
        assertEquals(NormDays.Dates(setOf(today, LocalDate(2027, 1, 7))), state.norm.editor?.days)
        assertNull(state.norm.editor?.scheduleDraft)
    }

    @Test
    fun clashQuestionStateAndScheduleDraftSurviveSaver() {
        val state = FoodState()
        state.openNormEdit(norm, NormOrigin.SETTINGS)
        state.norm.openScheduleSheet()
        state.norm.selectScheduleKind(ScheduleOptionKind.WEEKDAYS)
        state.norm.toggleScheduleWeekday(DayOfWeek.FRIDAY)
        state.norm.openClash()
        assertTrue(assertNotNull(state.norm.editor).clashAsk)
        // Back closes the question first.
        assertTrue(state.back())
        assertFalse(assertNotNull(state.norm.editor).clashAsk)
        assertTrue(assertNotNull(state.norm.editor).scheduleSheet)

        state.norm.openClash()
        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        val editor = assertNotNull(restored.norm.editor)
        assertTrue(editor.scheduleSheet)
        assertTrue(editor.clashAsk)
        assertEquals(ScheduleOptionKind.WEEKDAYS, editor.scheduleDraft?.kind)
        assertEquals(setOf(DayOfWeek.FRIDAY), editor.scheduleDraft?.weekdays)

        // Choosing other days closes the question and opens the schedule sheet.
        restored.norm.chooseOtherDays()
        val choosing = assertNotNull(restored.norm.editor)
        assertFalse(choosing.clashAsk)
        assertTrue(choosing.scheduleSheet)
        assertEquals(scheduleDraftOf(choosing.days), choosing.scheduleDraft)
    }

    @Test
    fun brokenNormUiIsIgnoredOnRestore() {
        val state = FoodState(screen = FoodScreen.SETUP)
        val values = state.saveValues().toMutableMap()
        values["normUi"] = "broken"
        val restored = FoodState.restore(values)
        assertEquals(FoodScreen.SETUP, restored.screen)
        assertNull(restored.norm.editor)
        assertNull(restored.mealList.editor)
        assertFalse(restored.setupFromSettings)
    }

    @Test
    fun normDraftMovesBetweenSetupStepsAndSettings() {
        val state = FoodState()
        state.openNewNorm(NormOrigin.SETUP, "ml1", true, emptyList())
        assertEquals(FoodScreen.NORM, state.screen)
        state.norm.changeName("Обычная")
        state.finishNormSave("n1")
        assertEquals(FoodScreen.SETUP_CHECK, state.screen)
        assertNull(state.norm.editor)

        state.openNormEdit(norm, NormOrigin.SETUP_CHECK)
        assertEquals(FoodScreen.NORM, state.screen)
        state.normEditorDone()
        assertEquals(FoodScreen.SETUP_CHECK, state.screen)

        state.openSetup(fromSettings = false)
        state.openNewNorm(NormOrigin.SETUP, "ml1", true, emptyList())
        assertEquals(FoodScreen.NORM, state.screen)
        assertFalse(assertNotNull(state.norm.editor).unsavedAsk)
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
