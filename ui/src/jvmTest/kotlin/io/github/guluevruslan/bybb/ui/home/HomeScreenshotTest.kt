package io.github.guluevruslan.bybb.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.HomeScreenshotContent
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.center
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.screenshot
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertTrue

class HomeScreenshotTest {
    private val today = LocalDate(2026, 12, 24)

    private fun programs(): List<ProgramCard> = listOf(
        ProgramCard(
            id = "legs",
            name = "Ноги",
            color = ProgramColor(0xFFC61A),
            move = FigureMove.SQUAT,
            status = ProgramStatus.Planned(
                date = LocalDate(2026, 12, 26),
                time = LocalTime(11, 0),
            ),
        ),
        ProgramCard(
            id = "chest",
            name = "Грудь и плечи",
            color = ProgramColor(0xC4232A),
            move = FigureMove.BENCH,
            status = ProgramStatus.Last(LocalDate(2026, 12, 20)),
        ),
        ProgramCard(
            id = "arms",
            name = "Руки",
            color = ProgramColor(0x17181A),
            move = FigureMove.CURL,
            status = ProgramStatus.Last(LocalDate(2026, 12, 15)),
        ),
        ProgramCard(
            id = "back",
            name = "Спина",
            color = ProgramColor(0x1F3FD6),
            move = FigureMove.PULLUP,
            status = ProgramStatus.Running,
        ),
    )

    private val running = RunningWorkout(
        name = "Спина",
        minutes = 24,
        done = 1,
        total = 5,
        move = FigureMove.ROW,
    )

    private val runningState = HomeState(
        today = today,
        running = running,
        programs = programs(),
    )

    private val firstState = HomeState(
        today = today,
        running = null,
        programs = emptyList(),
    )

    private val longState = HomeState(
        today = today,
        running = null,
        programs = listOf(
            ProgramCard(
                id = "chest",
                name = "Грудь, плечи и трицепс",
                color = ProgramColor(0xC4232A),
                move = FigureMove.BENCH,
                status = ProgramStatus.Last(LocalDate(2026, 12, 20)),
                canStart = true,
            ),
            ProgramCard(
                id = "legs",
                name = "Ноги",
                color = ProgramColor(0xFFC61A),
                move = FigureMove.SQUAT,
                status = ProgramStatus.Planned(LocalDate(2026, 12, 26), LocalTime(11, 0)),
                canStart = true,
            ),
            ProgramCard(
                id = "recovery",
                name = "Восстановительная",
                color = ProgramColor(0x17181A),
                move = FigureMove.CURL,
                status = ProgramStatus.Planned(LocalDate(2026, 12, 27), LocalTime(11, 0)),
                canStart = true,
            ),
            ProgramCard(
                id = "long",
                name = "Очень длинное название программы на понедельник и четверг",
                color = ProgramColor(0x1F3FD6),
                move = FigureMove.PULLUP,
                status = ProgramStatus.Planned(LocalDate(2026, 12, 27), LocalTime(11, 0)),
                canStart = true,
            ),
        ),
    )

    @Composable
    private fun HomeContent(state: HomeState) {
        HomeScreenshotContent(state)
    }

    @Test
    fun homeRunningRu() = screenshots("home-running-ru") {
        HomeContent(runningState)
    }

    @Test
    fun runningCardHasTheColorOfItsProgram() = ProgramColor.MAIN.drop(1).forEachIndexed { index, color ->
        screenshots(
            name = "home-running-color-${index + 2}-ru",
            screens = listOf(TestScreen.PHONE360, TestScreen.NORMAL_DARK),
        ) {
            HomeContent(runningState.copy(running = running.copy(color = color)))
        }
    }

    @Test
    fun homeFirstRu() = screenshots("home-first-ru") {
        HomeContent(firstState)
    }

    @Test
    fun homeLongRu() = screenshots("home-long-ru") {
        HomeContent(longState)
    }

    @Test
    fun homeLongFont2Ru() = screenshot(
        fileName = "home-long-ru-font-2.png",
        width = 390,
        height = 844,
        fontScale = 2f,
    ) {
        HomeContent(longState)
    }

    @Test
    fun homeRunningEn() = screenshots(
        name = "home-running-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL, TestScreen.PHONE360),
    ) {
        HomeContent(runningState)
    }

    @Test
    fun callbacksFire() = withLocale(Locale.forLanguageTag("ru")) {
        val fired = mutableSetOf<String>()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbTheme(dark = false) {
                HomeScreen(
                    state = runningState,
                    onResume = { fired += "resume" },
                    onCreate = { fired += "create" },
                    onRestore = { fired += "restore" },
                    onProgram = { fired += "program:$it" },
                    onStart = { fired += "start:$it" },
                    onHistory = { fired += "history" },
                )
            }
        }
        try {
            scene.frame(FRAME_NANO)
            scene.frame(FRAME_NANO)
            scene.click(358f, 40f)
            scene.click(120f, 120f)
            val create = scene.nodeByDescription("Новая программа")
            scene.click(create.center().x, create.center().y)
            scene.click(100f, 460f)
            scene.click(286f, 802f)
        } finally {
            scene.closeFrames()
        }
        assertTrue("resume" in fired, "Resume did not fire: $fired")
        assertTrue("create" in fired, "Create did not fire: $fired")
        assertTrue("program:legs" in fired, "Program did not fire: $fired")
        assertTrue("history" in fired, "History did not fire: $fired")

        val firstFired = mutableSetOf<String>()
        val firstScene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbTheme(dark = false) {
                HomeScreen(
                    state = firstState,
                    onResume = {},
                    onCreate = { firstFired += "create" },
                    onRestore = { firstFired += "restore" },
                    onProgram = {},
                    onStart = {},
                    onHistory = {},
                )
            }
        }
        try {
            firstScene.frame(FRAME_NANO)
            firstScene.frame(FRAME_NANO)
            firstScene.click(195f, 492f)
            firstScene.click(195f, 559f)
        } finally {
            firstScene.closeFrames()
        }
        assertTrue("create" in firstFired, "First-launch create did not fire: $firstFired")
        assertTrue("restore" in firstFired, "Restore did not fire: $firstFired")
    }
}
