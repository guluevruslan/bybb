package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.guluevruslan.bybb.core.intake.IntakeKind
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import java.util.Locale
import kotlin.test.Test
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class IntakeSheetsScreenshotTest {
    private val today = LocalDate(2026, 12, 24)

    private val sheetScreens = listOf(
        TestScreen.NORMAL,
        TestScreen.NORMAL_DARK,
        TestScreen.NARROW,
        TestScreen.BIG_FONT,
        TestScreen.LANDSCAPE,
    )

    @Composable
    private fun SheetContent(
        language: String = "ru",
        stateFactory: () -> IntakeState,
    ) {
        val state = remember { stateFactory() }
        val source = remember { IntakeSource(items = flowOf(emptyList())) }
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
        configure: IntakeState.() -> Unit,
    ): IntakeState {
        val draft = newIntakeDraft(IntakeKind.SUPPLEMENT, name, today)
        return IntakeState().apply {
            openAdd()
            openEditor(draft)
            configure()
        }
    }

    private fun repeatState(kind: RepeatKind): IntakeState = editorState {
        openRepeatSheet()
        changeRepeatKind(kind)
        when (kind) {
            RepeatKind.WEEKDAYS -> toggleRepeatWeekday(DayOfWeek.TUESDAY)
            RepeatKind.EVERY_DAYS -> changeRepeatEveryDays("3")
            RepeatKind.BREAKS -> {
                changeRepeatBreakOn("10")
                changeRepeatBreakOff("5")
            }
            else -> Unit
        }
    }

    @Test
    fun intakeRepeatEveryDay(): Unit = screenshots(
        name = "intake-repeat-every-day",
        screens = sheetScreens,
    ) {
        SheetContent { repeatState(RepeatKind.EVERY_DAY) }
    }

    @Test
    fun intakeRepeatWeekdays(): Unit = screenshots(
        name = "intake-repeat-weekdays",
        screens = sheetScreens,
    ) {
        SheetContent { repeatState(RepeatKind.WEEKDAYS) }
    }

    @Test
    fun intakeRepeatEveryDays(): Unit = screenshots(
        name = "intake-repeat-every-days",
        screens = sheetScreens,
    ) {
        SheetContent { repeatState(RepeatKind.EVERY_DAYS) }
    }

    @Test
    fun intakeRepeatBreaks(): Unit = screenshots(
        name = "intake-repeat-breaks",
        screens = sheetScreens,
    ) {
        SheetContent { repeatState(RepeatKind.BREAKS) }
    }

    @Test
    fun intakeRepeatBreaksEnglish(): Unit = screenshots(
        name = "intake-repeat-breaks-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent(language = "en") { repeatState(RepeatKind.BREAKS) }
    }

    @Test
    fun intakeCourseNoEnd(): Unit = screenshots(
        name = "intake-course-no-end",
        screens = sheetScreens,
    ) {
        SheetContent { editorState { openCourseSheet() } }
    }

    @Test
    fun intakeCourseLength(): Unit = screenshots(
        name = "intake-course-length",
        screens = sheetScreens,
    ) {
        SheetContent {
            editorState {
                openCourseSheet()
                changeCourseKind(CourseKind.LENGTH)
                changeCourseLength("2")
                selectCourseUnit(PeriodUnit.MONTH)
            }
        }
    }

    @Test
    fun intakeCourseUntil(): Unit = screenshots(
        name = "intake-course-until",
        screens = sheetScreens,
    ) {
        SheetContent {
            editorState {
                openCourseSheet()
                changeCourseKind(CourseKind.UNTIL)
            }
        }
    }

    @Test
    fun intakeCourseCalendar(): Unit = screenshots(
        name = "intake-course-calendar",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK, TestScreen.NARROW),
    ) {
        SheetContent {
            editorState {
                openCourseSheet()
                openCourseCalendar(CourseCalendar.START)
            }
        }
    }

    @Test
    fun intakeCourseLengthEnglish(): Unit = screenshots(
        name = "intake-course-length-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent(language = "en") {
            editorState(name = "Omega-3") {
                openCourseSheet()
                changeCourseKind(CourseKind.LENGTH)
                changeCourseLength("2")
                selectCourseUnit(PeriodUnit.MONTH)
            }
        }
    }
}
