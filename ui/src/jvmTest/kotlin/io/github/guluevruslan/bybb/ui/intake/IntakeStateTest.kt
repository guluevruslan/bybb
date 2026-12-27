package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IntakeStateTest {
    private val today = LocalDate(2026, 12, 24)
    private val yesterday = LocalDate(2026, 12, 23)

    @Test
    fun dayFollowsTodayAndMovesByDays() {
        val state = IntakeState()
        assertEquals(today, state.day(today))
        state.previous(today)
        assertEquals(yesterday, state.day(today))
        state.previous(today)
        assertEquals(LocalDate(2026, 12, 22), state.day(today))
        state.next(today)
        assertEquals(yesterday, state.day(today))
        state.next(today)
        assertEquals(today, state.day(today))
        assertNull(state.selectedDay)
        state.next(today)
        assertEquals(LocalDate(2026, 12, 25), state.day(today))
        assertEquals(LocalDate(2026, 12, 25), state.selectedDay)
        state.next(today)
        assertEquals(LocalDate(2026, 12, 26), state.day(today))
        state.backToToday()
        assertEquals(today, state.day(today))
        assertNull(state.selectedDay)
    }

    @Test
    fun dayArrowsStopAtFirstFoodDayAndTwelveMonthsAhead() {
        val state = IntakeState(selectedDay = io.github.guluevruslan.bybb.ui.food.FIRST_FOOD_DAY)
        state.previous(today)
        assertEquals(io.github.guluevruslan.bybb.ui.food.FIRST_FOOD_DAY, state.day(today))
        val limit = intakeFutureDayLimit(today)
        val future = IntakeState(selectedDay = limit)
        future.next(today)
        assertEquals(limit, future.day(today))
        assertEquals(LocalDate(2027, 12, 24), limit)
        future.previous(today)
        assertEquals(LocalDate(2027, 12, 23), future.day(today))
    }

    @Test
    fun sheetBackOrderCloseAndLeave() {
        val state = IntakeState()
        assertFalse(state.canGoBack())
        assertFalse(state.back())
        assertTrue(state.canLeaveByBar())

        state.openSheet(
            itemId = "i1",
            day = today,
            time = LocalTime(8, 0),
            amount = "1",
            takenAt = LocalTime(9, 0),
        )
        val sheet = assertNotNull(state.sheet)
        assertEquals("i1", sheet.itemId)
        assertEquals(today, sheet.day)
        assertEquals(LocalTime(8, 0), sheet.time)
        assertEquals("1", sheet.amount)
        assertEquals(LocalTime(9, 0), sheet.takenAt)
        assertFalse(sheet.timeOpen)
        assertTrue(state.canGoBack())
        assertFalse(state.canLeaveByBar())

        // A second open keeps the draft.
        state.changeAmount("2")
        state.openSheet("other", today, LocalTime(10, 0), "5", null)
        assertEquals("i1", state.sheet?.itemId)
        assertEquals("2", state.sheet?.amount)

        state.openTime()
        assertEquals(true, state.sheet?.timeOpen)
        assertTrue(state.back())
        assertEquals(false, state.sheet?.timeOpen)
        assertNotNull(state.sheet)

        state.setTakenAt(LocalTime(11, 30))
        assertEquals(LocalTime(11, 30), state.sheet?.takenAt)
        assertEquals(false, state.sheet?.timeOpen)

        assertTrue(state.back())
        assertNull(state.sheet)
        assertFalse(state.canGoBack())
        assertTrue(state.canLeaveByBar())
        assertFalse(state.back())

        state.previous(today)
        state.openSheet("i1", yesterday, LocalTime(8, 0), "1", LocalTime(7, 0))
        state.openTime()
        state.leave()
        assertNull(state.selectedDay)
        assertNull(state.sheet)
        assertEquals(today, state.day(today))
        assertTrue(state.canLeaveByBar())
    }

    @Test
    fun changeAmountCleansInput() {
        val state = IntakeState()
        state.openSheet("i1", today, LocalTime(8, 0), "1", null)
        state.changeAmount(" 12,3456 кг")
        assertEquals("12,345", state.sheet?.amount)
        state.changeAmount("")
        assertEquals("", state.sheet?.amount)
    }

    @Test
    fun saveAndRestore() {
        val state = IntakeState()
        state.previous(today)
        state.openSheet("i1", yesterday, LocalTime(8, 30), "1,5", LocalTime(9, 45))
        state.openTime()
        state.changeAmount("2,25")
        val saved = with(IntakeState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(IntakeState.Saver.restore(assertNotNull(saved)))
        assertEquals(yesterday, restored.selectedDay)
        val sheet = assertNotNull(restored.sheet)
        assertEquals("i1", sheet.itemId)
        assertEquals(yesterday, sheet.day)
        assertEquals(LocalTime(8, 30), sheet.time)
        assertEquals("2,25", sheet.amount)
        assertEquals(LocalTime(9, 45), sheet.takenAt)
        assertTrue(sheet.timeOpen)
        assertFalse(restored.saving)
    }

    @Test
    fun oldAppStateListWithoutIntakeGivesNewIntakeState() {
        val state = AppState()
        state.openMenu()
        state.openIntakes()
        assertEquals(AppScreen.Intakes, state.screen)
        assertEquals(listOf("Home", "Home/Menu", "Home/Menu/Intakes"), state.screenPaths)
        state.intake.previous(today)
        state.intake.openSheet("i1", yesterday, LocalTime(8, 0), "1", null)
        state.intake.openTime()

        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val savedMap = assertNotNull(saved) as Map<String, Any>
        val restored = assertNotNull(AppState.Saver.restore(savedMap))
        assertEquals(AppScreen.Intakes, restored.screen)
        assertEquals(yesterday, restored.intake.day(today))
        assertEquals("i1", restored.intake.sheet?.itemId)
        assertEquals(true, restored.intake.sheet?.timeOpen)

        // An older state without the intake key gives a new intake state.
        val older = assertNotNull(AppState.Saver.restore(savedMap - "intake"))
        assertEquals(AppScreen.Intakes, older.screen)
        assertNull(older.intake.selectedDay)
        assertNull(older.intake.sheet)
        assertEquals(today, older.intake.day(today))
    }

    @Test
    fun appStateNavigationFromMenuHomeAndBar() {
        val state = AppState()
        state.openIntakes()
        assertEquals(AppScreen.Intakes, state.screen)
        assertEquals(listOf("Home", "Home/Intakes"), state.screenPaths)

        state.openIntakeSheetForTest()
        assertFalse(state.openHistoryAllowed())
        state.back()
        assertNull(state.intake.sheet)
        state.openHistory()
        assertEquals(AppScreen.History, state.screen)
        state.back()
        assertEquals(AppScreen.Intakes, state.screen)

        state.openMenu()
        assertEquals(AppScreen.Menu, state.screen)
        assertEquals(listOf("Home", "Home/Menu"), state.screenPaths)
        assertNull(state.intake.selectedDay)

        state.openIntakes()
        state.intake.previous(today)
        state.goHome()
        assertEquals(AppScreen.Home, state.screen)
        assertNull(state.intake.selectedDay)
        assertNull(state.intake.sheet)
    }

    private fun AppState.openIntakeSheetForTest() {
        intake.openSheet("i1", today, LocalTime(8, 0), "1", null)
    }

    private fun AppState.openHistoryAllowed(): Boolean {
        openHistory()
        return screen == AppScreen.History
    }

    private fun storedItem(): IntakeItem = IntakeItem(
        id = "i1",
        name = "Железо",
        unit = DoseUnit.TABLET,
        plans = listOf(
            IntakePlan(
                from = today,
                start = today,
                repeat = IntakeRepeat.EveryDay,
                end = CourseEnd.Never,
                times = listOf(IntakeTime(LocalTime(8, 0), 1000)),
            ),
        ),
    )

    private fun savedValues(state: IntakeState): Map<String, Any> {
        val saved = with(IntakeState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        @Suppress("UNCHECKED_CAST")
        return assertNotNull(saved) as Map<String, Any>
    }

    @Test
    fun addAndEditorPagesBackOrder() {
        val state = IntakeState()
        assertTrue(state.canLeaveByBar())
        assertFalse(state.canGoBack())
        assertFalse(state.back())

        state.openAdd()
        assertEquals(IntakePage.ADD, state.page)
        assertEquals(listOf(IntakePage.DAY, IntakePage.ADD), state.pages)
        assertFalse(state.canLeaveByBar())
        assertTrue(state.canGoBack())
        state.changeAddQuery("омега")

        state.openEditor(newIntakeDraft("Омега-3", today))
        assertEquals(IntakePage.EDITOR, state.page)
        assertFalse(state.canLeaveByBar())
        assertTrue(state.canGoBack())
        // A second open keeps the current draft.
        state.openEditor(newIntakeDraft("Другое", today))
        assertEquals("Омега-3", state.editor?.name)

        // A new draft without changes leaves the editor at once, the query is kept.
        assertTrue(state.back())
        assertEquals(IntakePage.ADD, state.page)
        assertNull(state.editor)
        assertEquals("омега", state.addQuery)

        // Changes ask first; Back on the sheet stays; discard returns to the add page.
        state.openEditor(newIntakeDraft("Омега-3", today))
        state.changeEditorName("Омега-3 новая")
        assertTrue(state.back())
        assertTrue(state.editorAsk)
        assertEquals(IntakePage.EDITOR, state.page)
        assertTrue(state.back())
        assertFalse(state.editorAsk)
        assertEquals(IntakePage.EDITOR, state.page)
        assertTrue(state.back())
        assertTrue(state.editorAsk)
        state.discardEditor()
        assertEquals(IntakePage.ADD, state.page)
        assertNull(state.editor)
        assertFalse(state.editorAsk)

        // Back from the add page returns to the day and clears the query.
        assertTrue(state.back())
        assertEquals(IntakePage.DAY, state.page)
        assertEquals("", state.addQuery)
        assertTrue(state.canLeaveByBar())
        assertFalse(state.back())
    }

    @Test
    fun editorFinishReturnsToDayForNewAndBackForStored() {
        val state = IntakeState()
        state.openAdd()
        state.openEditor(newIntakeDraft("Омега-3", today))
        state.finishEditor()
        assertEquals(listOf(IntakePage.DAY), state.pages)
        assertNull(state.editor)

        state.openAdd()
        state.openEditor(intakeDraftFromItem(storedItem(), today, "ru"))
        state.changeEditorName("Железо новое")
        state.finishEditor()
        assertEquals(listOf(IntakePage.DAY, IntakePage.ADD), state.pages)
        assertNull(state.editor)

        // Leaving the section drops everything.
        state.openEditor(intakeDraftFromItem(storedItem(), today, "ru"))
        state.changeEditorName("Черновик")
        state.askEditorLeave()
        state.previous(today)
        state.leave()
        assertEquals(IntakePage.DAY, state.page)
        assertEquals(listOf(IntakePage.DAY), state.pages)
        assertEquals("", state.addQuery)
        assertNull(state.editor)
        assertNull(state.selectedDay)
        assertFalse(state.editorAsk)
        assertTrue(state.canLeaveByBar())
        assertFalse(state.canGoBack())
    }

    @Test
    fun editorTimeSheetChecksDuplicatesAndRemoves() {
        val state = IntakeState()
        state.openAdd()
        state.openEditor(newIntakeDraft("Омега-3", today))
        assertEquals(1, state.editor?.times?.size)
        state.addEditorTime()
        val draft = assertNotNull(state.editor)
        assertEquals(listOf(LocalTime(8, 0), LocalTime(14, 0)), draft.times.map { it.time })
        val first = draft.times.first().id
        val second = draft.times.last().id

        state.openEditorTime(first)
        assertEquals(first, state.editorTimeId)
        assertTrue(state.canGoBack())
        assertTrue(state.back())
        assertNull(state.editorTimeId)
        assertEquals(IntakePage.EDITOR, state.page)

        state.openEditorTime(first)
        assertFalse(state.setEditorTime(14, 0))
        assertTrue(state.editorTimeError)
        assertEquals(first, state.editorTimeId)
        assertTrue(state.setEditorTime(9, 30))
        assertNull(state.editorTimeId)
        assertFalse(state.editorTimeError)
        assertEquals(
            listOf(LocalTime(9, 30), LocalTime(14, 0)),
            state.editor?.times?.map { it.time },
        )

        // With two or more times a time can be removed; the last one stays.
        state.openEditorTime(first)
        state.removeEditorTime(first)
        assertEquals(listOf(LocalTime(14, 0)), state.editor?.times?.map { it.time })
        assertNull(state.editorTimeId)
        state.removeEditorTime(second)
        assertEquals(listOf(LocalTime(14, 0)), state.editor?.times?.map { it.time })

        state.addEditorTime()
        assertEquals(
            listOf(LocalTime(14, 0), LocalTime(20, 0)),
            state.editor?.times?.map { it.time },
        )
        repeat(20) { state.addEditorTime() }
        assertEquals(INTAKE_MAX_TIMES, state.editor?.times?.size)
        assertEquals(
            INTAKE_MAX_TIMES,
            state.editor?.times?.map { it.time }?.toSet()?.size,
        )
    }

    @Test
    fun editorMealSheetSurvivesStateAndOldShapeFallsBackToAny() {
        val state = IntakeState()
        state.openAdd()
        state.openEditor(newIntakeDraft("Омега-3", today))
        state.addEditorTime()
        val first = state.editor!!.times.first().id
        val second = state.editor!!.times.last().id

        state.openEditorMeal(first)
        assertEquals(first, state.editorMealId)
        assertTrue(state.canGoBack())
        val restored = IntakeState.Saver.restore(savedValues(state))
        assertNotNull(restored)
        assertEquals(first, restored.editorMealId)
        restored.setEditorMeal(MealRelation.BEFORE)
        assertNull(restored.editorMealId)
        assertEquals(MealRelation.BEFORE, restored.editor?.times?.first()?.meal)
        assertEquals(MealRelation.ANY, restored.editor?.times?.last()?.meal)

        // Back closes the sheet without changing the draft.
        restored.openEditorMeal(second)
        assertTrue(restored.back())
        assertNull(restored.editorMealId)
        assertEquals(MealRelation.ANY, restored.editor?.times?.last()?.meal)
        // The time sheet does not open over the meal sheet and vice versa.
        restored.openEditorMeal(second)
        restored.openEditorTime(first)
        assertNull(restored.editorTimeId)
        restored.closeEditorMeal()
        restored.openEditorTime(first)
        restored.openEditorMeal(second)
        assertNull(restored.editorMealId)
        restored.closeEditorTime()

        // A missing or broken meal of a time reads as ANY.
        val saved = savedValues(restored)
        val editor = HashMap(saved["editor"] as Map<*, *>)
        val times = (editor["times"] as List<*>).toMutableList()
        val missingMeal = HashMap(times[0] as Map<*, *>).also { it.remove("meal") }
        val unknownMeal = HashMap(times[1] as Map<*, *>).also { it["meal"] = "NOPE" }
        times[0] = missingMeal
        times[1] = unknownMeal
        editor["times"] = times
        val fallback = IntakeState.Saver.restore(HashMap(saved).also { it["editor"] = editor })
        assertNotNull(fallback)
        assertEquals(
            listOf(MealRelation.ANY, MealRelation.ANY),
            fallback.editor?.times?.map { it.meal },
        )

        val wrongType = HashMap(times[1] as Map<*, *>).also { it["meal"] = 42 }
        times[1] = wrongType
        editor["times"] = times
        val withWrongType = IntakeState.Saver.restore(HashMap(saved).also { it["editor"] = editor })
        assertEquals(
            listOf(MealRelation.ANY, MealRelation.ANY),
            assertNotNull(withWrongType).editor?.times?.map { it.meal },
        )
    }

    @Test
    fun saveAndRestorePagesQueryAndEditorDraft() {
        val state = IntakeState()
        state.openAdd()
        state.changeAddQuery("  вит ")
        val draft = newIntakeDraft("Витамин D3", today)
        val two = assertNotNull(addDraftTime(draft))
        val edited = changeDraftAmount(two, two.times.first().id, "2,5")
        val changed = changeIntakeUnit(edited, DoseUnit.MG)
        state.openEditor(changed)
        val firstId = state.editor!!.times.first().id
        state.changeEditorMeal(firstId, MealRelation.AFTER)
        state.changeEditorAmount(firstId, "3,25")
        state.addEditorTime()
        state.openEditorTime(firstId)
        assertFalse(state.setEditorTime(14, 0))
        assertTrue(state.editorTimeError)

        val restored = IntakeState.Saver.restore(savedValues(state))
        assertNotNull(restored)
        assertEquals(listOf(IntakePage.DAY, IntakePage.ADD, IntakePage.EDITOR), restored.pages)
        assertEquals("  вит ", restored.addQuery)
        val editor = assertNotNull(restored.editor)
        assertEquals("Витамин D3", editor.name)
        assertEquals(DoseUnit.MG, editor.unit)
        assertEquals(
            listOf(MealRelation.AFTER, MealRelation.ANY, MealRelation.ANY),
            editor.times.map { it.meal },
        )
        assertEquals(listOf("3,25", "100", "100"), editor.times.map { it.amount })
        assertEquals(setOf(firstId), editor.editedTimes)
        assertTrue(editor.changed)
        assertNotNull(editor.initial)
        assertEquals(firstId, restored.editorTimeId)
        assertTrue(restored.editorTimeError)
        assertFalse(restored.editorAsk)
        assertFalse(restored.saving)
        assertEquals(today, restored.day(today))

        // The restored draft still compares against its initial copy.
        restored.changeEditorName("Витамин D3 новый")
        assertTrue(restored.back())
        assertNull(restored.editorTimeId)
        assertFalse(restored.editorTimeError)
        assertFalse(restored.editorAsk)
        assertTrue(restored.back())
        assertTrue(restored.editorAsk)
        restored.discardEditor()
        assertEquals(IntakePage.ADD, restored.page)
        assertEquals("  вит ", restored.addQuery)
        assertNull(restored.editor)

        val asking = IntakeState()
        asking.openAdd()
        asking.openEditor(newIntakeDraft("Омега-3", today))
        asking.changeEditorName("Другое")
        asking.askEditorLeave()
        val restoredAsk = IntakeState.Saver.restore(savedValues(asking))
        assertNotNull(restoredAsk)
        assertTrue(restoredAsk.editorAsk)
        assertEquals("Другое", restoredAsk.editor?.name)
        assertTrue(restoredAsk.back())
        assertFalse(restoredAsk.editorAsk)
        assertEquals(IntakePage.EDITOR, restoredAsk.page)
    }

    @Test
    fun missingKeysOpenOnTheDay() {
        val old = IntakeState.restore(mapOf("selectedDay" to "2026-12-24"))
        assertEquals(IntakePage.DAY, old.page)
        assertEquals(listOf(IntakePage.DAY), old.pages)
        assertEquals("", old.addQuery)
        assertNull(old.editor)
        assertNull(old.editorTimeId)
        assertFalse(old.editorTimeError)
        assertFalse(old.editorAsk)

        val state = IntakeState()
        state.openAdd()
        state.changeAddQuery("вит")
        state.openEditor(newIntakeDraft("Витамин D3", today))
        val oldIntake = state.saveValues()
            .filterKeys { it == "selectedDay" || it == "sheet" }
        val restored = IntakeState.restore(oldIntake)
        assertEquals(IntakePage.DAY, restored.page)
        assertNull(restored.editor)
        assertEquals("", restored.addQuery)

        val app = AppState()
        app.openIntakes()
        app.intake.openAdd()
        app.intake.openEditor(newIntakeDraft("Витамин D3", today))
        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(app) }
        }
        val savedMap = assertNotNull(saved) as Map<String, Any>
        val olderIntake = app.intake.saveValues()
            .filterKeys { it == "selectedDay" || it == "sheet" }
        val olderMap = savedMap + ("intake" to olderIntake)
        val older = assertNotNull(AppState.Saver.restore(olderMap))
        assertEquals(AppScreen.Intakes, older.screen)
        assertEquals(IntakePage.DAY, older.intake.page)
        assertNull(older.intake.editor)
    }

    @Test
    fun barCannotLeaveOnAddOrEditor() {
        val state = AppState()
        state.openIntakes()
        state.intake.openAdd()
        assertFalse(state.intake.canLeaveByBar())
        state.openHistory()
        assertEquals(AppScreen.Intakes, state.screen)
        state.intake.openEditor(newIntakeDraft("Омега-3", today))
        state.openMenu()
        assertEquals(AppScreen.Intakes, state.screen)
        state.intake.discardEditor()
        state.intake.back()
        assertTrue(state.intake.canLeaveByBar())
        state.openHistory()
        assertEquals(AppScreen.History, state.screen)
    }
}
