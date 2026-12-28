package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeReminder
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.ui.common.savedMap
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

class IntakeStateSaverTest {
    private val day = LocalDate(2026, 12, 24)
    private val yesterday = LocalDate(2026, 12, 23)

    private fun save(state: IntakeState): Any? =
        with(IntakeState.Saver) {
            with(SaverScope { true }) { save(state) }
        }

    private fun restore(value: Any): IntakeState =
        assertNotNull(IntakeState.Saver.restore(value))

    private fun editedDraft(
        itemId: String? = "i0",
        unit: DoseUnit = DoseUnit.MG,
        repeat: IntakeRepeat = IntakeRepeat.Breaks(10, 5, PeriodUnit.MONTH),
        start: LocalDate = LocalDate(2026, 12, 20),
        end: CourseEnd = CourseEnd.Length(30, PeriodUnit.DAY),
        reminder: IntakeReminder = IntakeReminder(
            on = true,
            mode = ReminderMode.Repeat(60),
            nightRepeats = true,
            showName = true,
        ),
        beforeMinutes: Int? = null,
    ): IntakeDraft {
        val base = IntakeDraft(
            itemId = itemId,
            name = "Витамин D3",
            unit = unit,
            times = listOf(
                DraftTime(1, LocalTime(8, 0), "2,5", MealRelation.BEFORE),
                DraftTime(2, LocalTime(14, 30), "1", MealRelation.WITH),
                DraftTime(3, LocalTime(20, 0), "3", MealRelation.AFTER),
                DraftTime(4, LocalTime(22, 15), "4", MealRelation.ANY),
            ),
            repeat = repeat,
            start = start,
            end = end,
            reminder = reminder.copy(beforeMinutes = beforeMinutes),
        )
        return base.copy(
            initial = base.copy(initial = null),
            editedTimes = setOf(1, 3),
            restartOnSave = true,
        )
    }

    private fun editorState(
        draft: IntakeDraft = editedDraft(),
        repeatSheet: RepeatSheetDraft? = null,
        courseSheet: CourseSheetDraft? = null,
        leadSheet: LeadSheetDraft? = null,
    ): IntakeState = IntakeState(
        selectedDay = yesterday,
        pages = listOf(IntakePage.DAY, IntakePage.ITEM("i0"), IntakePage.EDITOR),
        addQuery = "вит",
        editor = draft,
        editorTimeId = 1,
        editorTimeError = true,
        editorMealId = 2,
        editorAsk = true,
        editorReminders = true,
        repeatSheet = repeatSheet,
        courseSheet = courseSheet,
        leadSheet = leadSheet,
        itemMonth = YearMonth(2026, 11),
        rootDay = LocalDate(2026, 12, 10),
        itemFromCalendar = true,
    )

    private fun sheetState(takenAt: LocalTime?, timeOpen: Boolean): IntakeState = IntakeState(
        selectedDay = yesterday,
        sheet = IntakeSheetDraft(
            itemId = "i1",
            day = yesterday,
            time = LocalTime(8, 30),
            amount = "1,5",
            takenAt = takenAt,
            timeOpen = timeOpen,
        ),
    )

    private fun addState(): IntakeState = IntakeState(
        pages = listOf(IntakePage.DAY, IntakePage.ADD),
        addQuery = "омега",
    )

    private fun itemState(ask: IntakeItemAsk): IntakeState = IntakeState(
        selectedDay = yesterday,
        pages = listOf(IntakePage.DAY, IntakePage.ITEM("i1")),
        itemMonth = YearMonth(2026, 11),
        itemAsk = ask,
        rootDay = LocalDate(2026, 12, 10),
    )

    private fun calendarState(): IntakeState = IntakeState(
        calendarMonth = YearMonth(2026, 11),
        calendarDay = LocalDate(2026, 11, 18),
        hasCalendarReturn = true,
        returnSelectedDay = yesterday,
        returnPages = listOf(IntakePage.DAY, IntakePage.LIST),
        returnRootDay = LocalDate(2026, 12, 10),
    )

    private fun repeatStates(): List<IntakeState> = listOf(
        editorState(
            repeatSheet = RepeatSheetDraft(kind = RepeatKind.EVERY_DAY),
        ),
        editorState(
            repeatSheet = RepeatSheetDraft(
                kind = RepeatKind.WEEKDAYS,
                weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY),
            ),
        ),
        editorState(
            repeatSheet = RepeatSheetDraft(
                kind = RepeatKind.EVERY_DAYS,
                everyDays = "9",
                breakUnit = PeriodUnit.WEEK,
            ),
        ),
        editorState(
            repeatSheet = RepeatSheetDraft(
                kind = RepeatKind.BREAKS,
                breakOn = "4",
                breakOff = "6",
                breakUnit = PeriodUnit.MONTH,
            ),
        ),
    )

    private fun courseStates(): List<IntakeState> = listOf(
        editorState(
            courseSheet = CourseSheetDraft(
                kind = CourseKind.NO_END,
                start = day,
                until = LocalDate(2027, 1, 23),
            ),
        ),
        editorState(
            courseSheet = CourseSheetDraft(
                kind = CourseKind.LENGTH,
                start = day,
                length = "3",
                unit = PeriodUnit.WEEK,
                until = LocalDate(2027, 1, 23),
                calendar = null,
            ),
        ),
        editorState(
            courseSheet = CourseSheetDraft(
                kind = CourseKind.UNTIL,
                start = day,
                until = LocalDate(2027, 3, 4),
                calendar = CourseCalendar.UNTIL,
            ),
        ),
    )

    private fun leadStates(): List<IntakeState> = listOf(
        editorState(leadSheet = LeadSheetDraft(minutes = 15)),
        editorState(leadSheet = LeadSheetDraft(minutes = 30, own = true)),
        editorState(leadSheet = LeadSheetDraft(minutes = 1440, own = true, ownOpen = true)),
    )

    private fun states(): List<IntakeState> = listOf(
        editorState(),
        editorState(
            draft = editedDraft(
                itemId = null,
                unit = DoseUnit.TABLET,
                repeat = IntakeRepeat.EveryDay,
                end = CourseEnd.Never,
                reminder = IntakeReminder(),
            ),
        ),
        editorState(
            draft = editedDraft(
                repeat = IntakeRepeat.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)),
                end = CourseEnd.Until(LocalDate(2027, 2, 1)),
                reminder = IntakeReminder(on = true, mode = ReminderMode.Once),
            ),
        ),
        editorState(
            draft = editedDraft(
                repeat = IntakeRepeat.EveryDays(3),
                reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(720)),
            ),
        ),
        editorState(
            draft = editedDraft(beforeMinutes = 15),
        ),
        editorState(
            draft = editedDraft(beforeMinutes = 1440),
        ),
        sheetState(takenAt = LocalTime(9, 45), timeOpen = true),
        sheetState(takenAt = null, timeOpen = false),
        addState(),
        itemState(IntakeItemAsk.FINISH),
        itemState(IntakeItemAsk.DELETE),
        calendarState(),
    ) + repeatStates() + courseStates() + leadStates()

    private fun assertSameIntakeFields(expected: IntakeState, actual: IntakeState) {
        assertEquals(expected.selectedDay, actual.selectedDay)
        assertEquals(expected.sheet, actual.sheet)
        assertEquals(expected.pages, actual.pages)
        assertEquals(expected.addQuery, actual.addQuery)
        assertEquals(expected.editor, actual.editor)
        assertEquals(expected.editorTimeId, actual.editorTimeId)
        assertEquals(expected.editorTimeError, actual.editorTimeError)
        assertEquals(expected.editorMealId, actual.editorMealId)
        assertEquals(expected.editorAsk, actual.editorAsk)
        assertEquals(expected.editorStartCalendar, actual.editorStartCalendar)
        assertEquals(expected.repeatSheet, actual.repeatSheet)
        assertEquals(expected.courseSheet, actual.courseSheet)
        assertEquals(expected.leadSheet, actual.leadSheet)
        assertEquals(expected.itemMonth, actual.itemMonth)
        assertEquals(expected.itemAsk, actual.itemAsk)
        assertEquals(expected.rootDay, actual.rootDay)
        assertEquals(expected.editorReminders, actual.editorReminders)
        assertEquals(expected.calendarMonth, actual.calendarMonth)
        assertEquals(expected.calendarDay, actual.calendarDay)
        assertEquals(expected.hasCalendarReturn, actual.hasCalendarReturn)
        assertEquals(expected.returnSelectedDay, actual.returnSelectedDay)
        assertEquals(expected.returnPages, actual.returnPages)
        assertEquals(expected.returnRootDay, actual.returnRootDay)
        assertEquals(expected.itemFromCalendar, actual.itemFromCalendar)
        assertFalse(actual.saving)
    }

    @Test
    fun everySavedFieldRoundTrips() {
        for (state in states()) {
            val saved = assertNotNull(save(state))
            val restored = restore(saved)
            assertSameIntakeFields(state, restored)
            assertEquals(saved, save(restored))
        }
    }

    // Keys whose value depends on the broken top-level key by the restore rules.
    private val dependentKeys: Map<String, Set<String>> = mapOf(
        "pages" to setOf(
            "editor", "addQuery", "editorTimeId", "editorTimeError", "editorMealId",
            "editorAsk", "editorReminders", "repeatSheet", "courseSheet", "leadSheet",
            "itemMonth", "itemAsk", "itemFromCalendar",
        ),
        "editor" to setOf(
            "pages", "addQuery", "editorTimeId", "editorTimeError", "editorMealId",
            "editorAsk", "editorReminders", "repeatSheet", "courseSheet", "leadSheet",
        ),
        "editorReminders" to setOf("leadSheet"),
        "editorTimeId" to setOf("editorTimeError"),
        "repeatSheet" to setOf("courseSheet"),
    )

    @Test
    fun missingOrWrongTypedTopLevelKeyDoesNotThrowAndKeepsOtherFields() {
        for (state in states()) {
            val saved = assertNotNull(save(state)) as HashMap<String, Any>
            for (key in saved.keys.toList()) {
                val missing = HashMap(saved).also { it.remove(key) }
                assertOtherKeysKept(saved, restore(missing), key)

                val wrong = HashMap(saved).also { it[key] = wrongTypeFor(saved.getValue(key)) }
                assertOtherKeysKept(saved, restore(wrong), key)
            }
        }
    }

    private fun assertOtherKeysKept(
        original: Map<String, Any>,
        restored: IntakeState,
        brokenKey: String,
    ) {
        val resaved = assertNotNull(save(restored)) as Map<*, *>
        val derived = buildSet {
            add(brokenKey)
            addAll(dependentKeys[brokenKey].orEmpty())
        }
        for ((key, value) in original) {
            if (key in derived) continue
            assertEquals(value, resaved[key], "key $key changed after breaking $brokenKey")
        }
    }

    @Test
    fun missingOrWrongTypedKeyOfEditorMapDoesNotThrow() {
        val state = editorState()
        val saved = assertNotNull(save(state)) as HashMap<String, Any>
        val paths = listOf(listOf("editor"), listOf("editor", "reminder"))
        for (path in paths) {
            val nested = nestedMap(saved, path)
            for (key in nested.keys.toList()) {
                assertNotNull(restore(mutateNested(saved, path, key, null, remove = true)))
                assertNotNull(
                    restore(
                        mutateNested(
                            saved,
                            path,
                            key,
                            wrongTypeFor(nested.getValue(key)),
                            remove = false,
                        ),
                    ),
                )
            }
        }
    }

    @Test
    fun restoreRulesKeepDefaultsAndRanges() {
        val saved = assertNotNull(save(states().first())) as HashMap<String, Any>
        val editor = HashMap(saved["editor"] as Map<*, *>)

        // A time out of 0..1439, no times, an unknown unit, an unreadable start or end
        // make the draft null.
        val badMinuteTimes = (editor["times"] as List<*>).map { item ->
            HashMap(item as Map<*, *>)
        }.toMutableList().also { it[0]["minutes"] = 1440 }
        assertNull(
            restore(
                HashMap(saved).also {
                    it["editor"] = HashMap(editor).also { draft -> draft["times"] = badMinuteTimes }
                },
            ).editor,
        )
        assertNull(
            restore(
                HashMap(saved).also {
                    it["editor"] = HashMap(editor).also { draft -> draft["times"] = emptyList<Any>() }
                },
            ).editor,
        )
        assertNull(
            restore(
                HashMap(saved).also {
                    it["editor"] = HashMap(editor).also { draft -> draft["unit"] = "NOPE" }
                },
            ).editor,
        )
        assertNull(
            restore(
                HashMap(saved).also {
                    it["editor"] = HashMap(editor).also { draft -> draft["start"] = "2026-13-40" }
                },
            ).editor,
        )
        assertNull(
            restore(
                HashMap(saved).also {
                    it["editor"] = HashMap(editor).also { draft -> draft["end"] = "NOPE" }
                },
            ).editor,
        )

        // The reminder is on by default and an unreadable mode gives null.
        val reminder = HashMap(editor["reminder"] as Map<*, *>).also {
            it.remove("on")
            it["mode"] = "NOPE"
        }
        val restoredReminder = restore(
            HashMap(saved).also {
                it["editor"] = HashMap(editor).also { draft -> draft["reminder"] = reminder }
            },
        ).editor?.reminder
        assertEquals(true, restoredReminder?.on)
        assertNull(restoredReminder?.mode)

        // A time sheet with takenAt out of range keeps the sheet without takenAt.
        val sheet = HashMap<String, Any>(
            mapOf("itemId" to "i1", "day" to day.toString(), "time" to 480),
        ).also { it["takenAt"] = 2000 }
        val restoredSheet = restore(HashMap(saved).also { it["sheet"] = sheet }).sheet
        assertNotNull(restoredSheet)
        assertNull(restoredSheet.takenAt)

        // The first page is always DAY and an EDITOR page without an editor is dropped.
        val pages = HashMap(saved).also {
            it["pages"] = arrayListOf<Any>("LIST", "EDITOR")
            it.remove("editor")
        }
        val restoredPages = restore(pages)
        assertEquals(listOf(IntakePage.DAY, IntakePage.LIST), restoredPages.pages)

        // A default repeat sheet keeps the defaults.
        val repeatSheetState = repeatStates().first()
        val repeatSaved = assertNotNull(save(repeatSheetState)) as HashMap<String, Any>
        val repeatSheet = HashMap(repeatSaved["repeatSheet"] as Map<*, *>).also {
            it.remove("everyDays")
            it.remove("breakOn")
            it.remove("breakOff")
            it.remove("breakUnit")
        }
        val restoredRepeat = restore(HashMap(repeatSaved).also { it["repeatSheet"] = repeatSheet })
            .repeatSheet
        assertEquals("2", restoredRepeat?.everyDays)
        assertEquals("10", restoredRepeat?.breakOn)
        assertEquals("5", restoredRepeat?.breakOff)
        assertEquals(PeriodUnit.DAY, restoredRepeat?.breakUnit)

        // A corrupt repeat sheet falls back alone and keeps the rest.
        val corruptRepeat = restore(
            HashMap(repeatSaved).also { it["repeatSheet"] = savedMap("kind" to "NOPE") },
        )
        assertNull(corruptRepeat.repeatSheet)
        assertNotNull(corruptRepeat.editor)

        // A course sheet with until before start moves until to start; defaults fill in.
        val courseState = courseStates()[2]
        val courseSaved = assertNotNull(save(courseState)) as HashMap<String, Any>
        val courseSheet = HashMap(courseSaved["courseSheet"] as Map<*, *>).also {
            it["start"] = "2026-12-24"
            it["until"] = "2026-12-01"
            it.remove("length")
            it.remove("unit")
        }
        val restoredCourse = restore(HashMap(courseSaved).also { it["courseSheet"] = courseSheet })
            .courseSheet
        assertEquals(LocalDate(2026, 12, 24), restoredCourse?.until)
        assertEquals("30", restoredCourse?.length)
        assertEquals(PeriodUnit.DAY, restoredCourse?.unit)

        // repeatSheet wins over courseSheet on the editor page.
        val bothSheets = HashMap(courseSaved).also {
            it["repeatSheet"] = repeatSaved["repeatSheet"]
        }
        val restoredBoth = restore(bothSheets)
        assertNotNull(restoredBoth.repeatSheet)
        assertNull(restoredBoth.courseSheet)

        // An invalid month gives null.
        val badMonth = HashMap(saved).also {
            it["calendar"] = savedMap("month" to "0-11")
        }
        assertNull(restore(badMonth).calendarMonth)
        val badMonthNumber = HashMap(saved).also {
            it["calendar"] = savedMap("month" to "2026-13")
        }
        assertNull(restore(badMonthNumber).calendarMonth)
    }

    @Test
    fun savedValueContainsOnlyPlainAndroidTypes() {
        for (state in states()) {
            assertPlain(requireNotNull(save(state)))
        }
    }

    private fun assertPlain(value: Any?) {
        when (value) {
            is String, is Int, is Boolean -> Unit
            is Map<*, *> -> {
                assertTrue(value is HashMap<*, *>, "map is ${value::class}")
                for ((key, item) in value) {
                    assertTrue(key is String, "key is $key")
                    assertPlain(item)
                }
            }
            is List<*> -> {
                assertTrue(value is ArrayList<*>, "list is ${value::class}")
                for (item in value) assertPlain(item)
            }
            else -> fail("unexpected saved value: $value")
        }
    }

    @Test
    fun savedTopLevelNamesAreTheFullNamedSet() {
        val union = states()
            .flatMap { state -> (assertNotNull(save(state)) as Map<*, *>).keys }
            .toSet()
        assertEquals(
            setOf(
                "selectedDay", "sheet", "pages", "addQuery", "editor",
                "editorTimeId", "editorTimeError", "editorMealId", "editorAsk",
                "editorReminders", "editorStartCalendar", "repeatSheet", "courseSheet", "leadSheet", "itemMonth",
                "itemAsk", "rootDay", "itemFromCalendar", "calendar",
            ),
            union,
        )
    }

    @Test
    fun defaultIntakeStateRoundTripsToTheSameDefaults() {
        val state = IntakeState()
        val restored = restore(assertNotNull(save(state)))
        assertSameIntakeFields(state, restored)
        assertEquals(save(state), save(restored))
    }

    @Test
    fun openStartCalendarSurvivesRotationAndOldStartValueIsSafe() {
        val state = IntakeState(
            pages = listOf(IntakePage.DAY, IntakePage.EDITOR),
            editor = editedDraft(),
        )
        state.openEditorStartCalendar()
        assertTrue(state.editorStartCalendar)
        val restored = restore(assertNotNull(save(state)))
        assertTrue(restored.editorStartCalendar)
        assertTrue(restored.back())
        assertFalse(restored.editorStartCalendar)
        assertNotNull(restored.editor)

        // An old saved value of the removed START enum entry must not crash the saver.
        val withCalendar = editorState(
            courseSheet = CourseSheetDraft(
                kind = CourseKind.UNTIL,
                start = day,
                until = LocalDate(2027, 3, 4),
                calendar = CourseCalendar.UNTIL,
            ),
        )
        val saved = assertNotNull(save(withCalendar)) as HashMap<String, Any>
        val broken = HashMap(saved)
        val course = HashMap(saved["courseSheet"] as Map<*, *>)
        course["calendar"] = "START"
        broken["courseSheet"] = course
        val restoredCalendar = restore(broken)
        assertNotNull(restoredCalendar.courseSheet)
        assertNull(restoredCalendar.courseSheet?.calendar)
    }

    @Test
    fun emptyWeekdaysSurviveRotation() {
        val state = editorState(
            repeatSheet = RepeatSheetDraft(kind = RepeatKind.WEEKDAYS, weekdays = emptySet()),
        )
        val restored = restore(assertNotNull(save(state)))
        assertEquals(emptySet(), restored.repeatSheet?.weekdays)
    }

    @Test
    fun missingOrWrongShapeGivesNewState() {
        val oldList = listOf("2026-12-24", arrayListOf<Any>())
        assertSameIntakeFields(IntakeState(), restore(oldList))
        assertSameIntakeFields(IntakeState(), IntakeState.restore(null))
        assertSameIntakeFields(IntakeState(), IntakeState.restore(emptyMap<String, Any>()))
    }

    private fun wrongTypeFor(value: Any): Any = when (value) {
        is String -> 42
        is Int -> "wrong"
        is Boolean -> 42
        is Map<*, *> -> "wrong"
        is List<*> -> "wrong"
        else -> 42
    }

    private fun deepCopy(value: Any?): Any? = when (value) {
        is Map<*, *> -> HashMap<String, Any>().also { copy ->
            for ((key, item) in value) {
                if (key is String && item != null) copy[key] = deepCopy(item)!!
            }
        }
        is List<*> -> ArrayList<Any>().also { copy ->
            for (item in value) if (item != null) copy.add(deepCopy(item)!!)
        }
        else -> value
    }

    @Suppress("UNCHECKED_CAST")
    private fun nestedMap(root: Map<String, Any>, path: List<String>): MutableMap<String, Any> {
        var current = root as MutableMap<String, Any>
        for (key in path) current = current[key] as MutableMap<String, Any>
        return current
    }

    private fun mutateNested(
        root: Map<String, Any>,
        path: List<String>,
        key: String,
        replacement: Any?,
        remove: Boolean,
    ): Map<String, Any> {
        val copy = deepCopy(root) as MutableMap<String, Any>
        val nested = nestedMap(copy, path)
        if (remove) nested.remove(key) else nested[key] = replacement ?: "wrong"
        return copy
    }
}
