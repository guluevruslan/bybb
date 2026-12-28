package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshot
import io.github.guluevruslan.bybb.ui.testing.screenshots
import java.util.Locale
import kotlin.test.Test
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

class IntakeScreensTest {
    private val today = LocalDate(2026, 12, 24)
    private val starter = LocalDate(2026, 12, 1)

    private fun plan(
        from: LocalDate = starter,
        start: LocalDate = from,
        repeat: IntakeRepeat = IntakeRepeat.EveryDay,
        end: CourseEnd = CourseEnd.Never,
        time: LocalTime = LocalTime(8, 0),
        amountMilli: Int = 1000,
    ) = IntakePlan(
        from = from,
        start = start,
        repeat = repeat,
        end = end,
        times = listOf(IntakeTime(time, amountMilli)),
    )

    private fun item(
        id: String,
        name: String,
        unit: DoseUnit,
        meal: MealRelation,
        plans: List<IntakePlan>,
    ) = IntakeItem(
        id = id,
        name = name,
        unit = unit,
        plans = plans.map { plan ->
            plan.copy(times = plan.times.map { time -> time.copy(meal = meal) })
        },
    )

    private fun dayItems(english: Boolean = false): List<IntakeItem> = listOf(
        item(
            id = "i1",
            name = if (english) "Iron" else "Железо",
            unit = DoseUnit.TABLET,
            meal = MealRelation.BEFORE,
            plans = listOf(plan(time = LocalTime(8, 0), amountMilli = 1000)),
        ),
        item(
            id = "i2",
            name = if (english) "Magnesium" else "Магний",
            unit = DoseUnit.TABLET,
            meal = MealRelation.AFTER,
            plans = listOf(plan(time = LocalTime(8, 0), amountMilli = 2000)),
        ),
        item(
            id = "i3",
            name = if (english) "Vitamin D3" else "Витамин D3",
            unit = DoseUnit.CAPSULE,
            meal = MealRelation.WITH,
            plans = listOf(plan(time = LocalTime(13, 0), amountMilli = 1000)),
        ),
        item(
            id = "i4",
            name = if (english) "Omega-3" else "Омега-3",
            unit = DoseUnit.CAPSULE,
            meal = MealRelation.ANY,
            plans = listOf(plan(time = LocalTime(13, 0), amountMilli = 2000)),
        ),
        item(
            id = "i5",
            name = if (english) "Curcumin" else "Куркумин",
            unit = DoseUnit.TABLET,
            meal = MealRelation.ANY,
            plans = listOf(
                plan(
                    from = starter,
                    start = LocalDate(2026, 12, 13),
                    repeat = IntakeRepeat.Breaks(21, 7, PeriodUnit.DAY),
                    time = LocalTime(21, 0),
                    amountMilli = 1000,
                ),
            ),
        ),
    )

    private fun dayRecords(): List<IntakeRecord> = listOf(
        IntakeRecord(
            itemId = "i1",
            day = today,
            time = LocalTime(8, 0),
            status = IntakeStatus.TAKEN,
            amountMilli = 1000,
            takenAt = LocalDateTime(today, LocalTime(8, 12)),
        ),
        IntakeRecord(
            itemId = "i2",
            day = today,
            time = LocalTime(8, 0),
            status = IntakeStatus.TAKEN,
            amountMilli = 2000,
            takenAt = null,
        ),
    )

    @Composable
    private fun DayContent(
        items: List<IntakeItem>,
        records: List<IntakeRecord> = emptyList(),
        language: String = "ru",
        stateFactory: () -> IntakeState = { IntakeState() },
    ) {
        val state = remember { stateFactory() }
        val source = remember(items, records) {
            IntakeSource(
                items = flowOf(items),
                records = { _, _ -> flowOf(records) },
            )
        }
        IntakeHost(
            state = state,
            source = source,
            language = language,
            today = today,
            currentTime = { LocalTime(10, 15) },
            onMessage = {},
            onCalendar = {},
        )
    }

    @Test
    fun intakeDay() = screenshots("intake-day") {
        DayContent(items = dayItems(), records = dayRecords())
    }

    @Test
    fun intakeEmpty() = screenshots("intake-empty") {
        DayContent(items = emptyList())
    }

    @Test
    fun intakeDayWithoutIntakes() = screenshots(
        name = "intake-day-empty",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK, TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        val next = LocalDate(2026, 12, 28)
        DayContent(
            items = listOf(
                item(
                    id = "i1",
                    name = "Железо",
                    unit = DoseUnit.TABLET,
                    meal = MealRelation.BEFORE,
                    plans = listOf(plan(from = next, start = next)),
                ),
            ),
        )
    }

    @Test
    fun intakeSheet() = screenshots(
        name = "intake-sheet",
        screens = listOf(
            TestScreen.NORMAL,
            TestScreen.NORMAL_DARK,
            TestScreen.NARROW,
            TestScreen.PHONE360,
            TestScreen.BIG_FONT,
            TestScreen.LANDSCAPE,
        ),
    ) {
        DayContent(
            items = dayItems(),
            records = dayRecords(),
            stateFactory = {
                IntakeState().apply {
                    openSheet(
                        itemId = "i1",
                        day = today,
                        time = LocalTime(8, 0),
                        amount = "1",
                        takenAt = LocalTime(8, 12),
                    )
                }
            },
        )
    }

    @Test
    fun intakeSheetLongName() = screenshots(
        name = "intake-sheet-long-name",
        screens = listOf(TestScreen.PHONE360),
    ) {
        DayContent(
            items = listOf(
                item(
                    id = "i1",
                    name = "Омега-3 с витамином E и магнием",
                    unit = DoseUnit.CAPSULE,
                    meal = MealRelation.ANY,
                    plans = listOf(plan(time = LocalTime(8, 0), amountMilli = 1000)),
                ),
            ),
            stateFactory = {
                IntakeState().apply {
                    openSheet(
                        itemId = "i1",
                        day = today,
                        time = LocalTime(8, 0),
                        amount = "1",
                        takenAt = LocalTime(8, 12),
                    )
                }
            },
        )
    }

    @Test
    fun intakeDayEnglish() = screenshots(
        name = "intake-day-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        DayContent(items = dayItems(english = true), records = dayRecords(), language = "en")
    }

    @Composable
    private fun AddContent(
        items: List<IntakeItem> = emptyList(),
        language: String = "ru",
        stateFactory: () -> IntakeState,
    ) {
        val state = remember { stateFactory() }
        val source = remember(items) {
            IntakeSource(items = flowOf(items))
        }
        IntakeHost(
            state = state,
            source = source,
            language = language,
            today = today,
            currentTime = { LocalTime(10, 15) },
            onMessage = {},
            onCalendar = {},
        )
    }

    private fun editorState(
        name: String = "Омега-3",
        secondAmount: String = "2",
    ): IntakeState {
        val draft = newIntakeDraft(name, today)
        val twoTimes = addDraftTime(draft)!!
        val edited = changeDraftAmount(twoTimes, twoTimes.times.last().id, secondAmount)
        val withMeals = changeDraftMeal(
            changeDraftMeal(edited, edited.times.first().id, MealRelation.BEFORE),
            edited.times.last().id,
            MealRelation.AFTER,
        )
        return IntakeState().apply {
            openAdd()
            openEditor(withMeals)
        }
    }

    private val addScreens = listOf(
        TestScreen.NORMAL,
        TestScreen.NORMAL_DARK,
        TestScreen.NARROW,
        TestScreen.PHONE360,
        TestScreen.BIG_FONT,
        TestScreen.LANDSCAPE,
    )

    @Test
    fun intakeAddEmpty() = screenshots(
        name = "intake-add-empty",
        screens = addScreens,
    ) {
        AddContent(stateFactory = {
            IntakeState().apply { openAdd() }
        })
    }

    @Test
    fun intakeAddWithResults() = screenshots(
        name = "intake-add-results",
        screens = addScreens,
    ) {
        AddContent(
            items = listOf(
                item(
                    id = "i1",
                    name = "Витамин D3",
                    unit = DoseUnit.CAPSULE,
                    meal = MealRelation.ANY,
                    plans = listOf(plan()),
                ),
            ),
            stateFactory = {
                IntakeState().apply {
                    openAdd()
                    changeAddQuery("вит")
                }
            },
        )
    }

    @Test
    fun intakeAddNothing() = screenshots(
        name = "intake-add-nothing",
        screens = addScreens,
    ) {
        AddContent(stateFactory = {
            IntakeState().apply {
                openAdd()
                changeAddQuery("аспирин")
            }
        })
    }

    @Test
    fun intakeEditorTwoTimes() = screenshots(
        name = "intake-editor",
        screens = addScreens,
    ) {
        AddContent(stateFactory = { editorState() })
    }

    @Test
    fun intakeEditorNarrowBigFont(): Unit {
        val screens = listOf(
            Triple("intake-editor-320-big-font", 320, 640),
            Triple("intake-editor-360-big-font", 360, 800),
        )
        for ((name, width, height) in screens) {
            screenshot(
                fileName = "$name.png",
                width = width,
                height = height,
                fontScale = 1.5f,
            ) {
                AddContent(stateFactory = { editorState() })
            }
        }
    }

    @Test
    fun intakeEditorEnglish() = screenshots(
        name = "intake-editor-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        AddContent(
            language = "en",
            stateFactory = { editorState(name = "Omega-3", secondAmount = "2.5") },
        )
    }
}
