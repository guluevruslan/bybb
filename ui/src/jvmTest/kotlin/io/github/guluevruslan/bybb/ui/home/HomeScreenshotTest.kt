package io.github.guluevruslan.bybb.ui.home

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.ui.figure.FigureMove
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertTrue

class HomeScreenshotTest {
    private val today = LocalDate(2026, 12, 24)

    private fun programs(withRunningStatus: Boolean): List<ProgramCard> = listOf(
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
            status = if (withRunningStatus) {
                ProgramStatus.Running
            } else {
                ProgramStatus.Planned(LocalDate(2026, 12, 28), null)
            },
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
        programs = programs(withRunningStatus = true),
    )

    private val idleState = HomeState(
        today = today,
        running = null,
        programs = programs(withRunningStatus = false),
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
            ),
            ProgramCard(
                id = "legs",
                name = "Ноги",
                color = ProgramColor(0xFFC61A),
                move = FigureMove.SQUAT,
                status = ProgramStatus.Planned(LocalDate(2026, 12, 26), LocalTime(11, 0)),
            ),
            ProgramCard(
                id = "recovery",
                name = "Восстановительная",
                color = ProgramColor(0x17181A),
                move = FigureMove.CURL,
                status = ProgramStatus.Planned(LocalDate(2026, 12, 27), LocalTime(11, 0)),
            ),
            ProgramCard(
                id = "long",
                name = "Очень длинное название программы на понедельник и четверг",
                color = ProgramColor(0x1F3FD6),
                move = FigureMove.PULLUP,
                status = ProgramStatus.Planned(LocalDate(2026, 12, 27), LocalTime(11, 0)),
            ),
        ),
    )

    @Test
    fun homeRunningRu() = screenshot(
        dark = false,
        locale = Locale.forLanguageTag("ru"),
        state = runningState,
        fileName = "home-running-ru.png",
    )

    @Test
    fun homeRunningRuDark() = screenshot(
        dark = true,
        locale = Locale.forLanguageTag("ru"),
        state = runningState,
        fileName = "home-running-ru-dark.png",
    )

    @Test
    fun homeIdleRu() = screenshot(
        dark = false,
        locale = Locale.forLanguageTag("ru"),
        state = idleState,
        fileName = "home-idle-ru.png",
    )

    @Test
    fun homeFirstRu() = screenshot(
        dark = false,
        locale = Locale.forLanguageTag("ru"),
        state = firstState,
        fileName = "home-first-ru.png",
    )

    @Test
    fun homeFirstRuDark() = screenshot(
        dark = true,
        locale = Locale.forLanguageTag("ru"),
        state = firstState,
        fileName = "home-first-ru-dark.png",
    )

    @Test
    fun homeRunningEn() = screenshot(
        dark = false,
        locale = Locale.ENGLISH,
        state = runningState,
        fileName = "home-running-en.png",
    )

    @Test
    fun homeLongRu() = screenshot(
        dark = false,
        locale = Locale.forLanguageTag("ru"),
        state = longState,
        fileName = "home-long-ru.png",
        fontScale = 1.5f,
    )

    @Test
    fun homeLongNormalRu() = screenshot(
        dark = false,
        locale = Locale.forLanguageTag("ru"),
        state = longState,
        fileName = "home-long-normal-ru.png",
        fontScale = 1f,
    )

    @Test
    fun homeLongMaxRu() = screenshot(
        dark = false,
        locale = Locale.forLanguageTag("ru"),
        state = longState,
        fileName = "home-long-max-ru.png",
        fontScale = 2f,
    )

    @Test
    fun callbacksFire() = withLocale(Locale.forLanguageTag("ru")) {
        val fired = mutableSetOf<String>()
        val scene = ImageComposeScene(width = 390, height = 844, density = Density(1f)) {
            BybbTheme(dark = false) {
                HomeScreen(
                    state = runningState,
                    onSettings = { fired += "settings" },
                    onResume = { fired += "resume" },
                    onCreate = { fired += "create" },
                    onRestore = { fired += "restore" },
                    onProgram = { fired += "program:$it" },
                    onHistory = { fired += "history" },
                )
            }
        }
        try {
            scene.render(FRAME_NANO)
            scene.render(FRAME_NANO)
            scene.click(358f, 40f)
            scene.click(120f, 120f)
            scene.click(340f, 348f)
            scene.click(100f, 460f)
            scene.click(286f, 802f)
        } finally {
            scene.close()
        }
        assertTrue("settings" in fired, "Settings did not fire: $fired")
        assertTrue("resume" in fired, "Resume did not fire: $fired")
        assertTrue("create" in fired, "Create did not fire: $fired")
        assertTrue("program:legs" in fired, "Program did not fire: $fired")
        assertTrue("history" in fired, "History did not fire: $fired")

        val firstFired = mutableSetOf<String>()
        val firstScene = ImageComposeScene(width = 390, height = 844, density = Density(1f)) {
            BybbTheme(dark = false) {
                HomeScreen(
                    state = firstState,
                    onSettings = {},
                    onResume = {},
                    onCreate = { firstFired += "create" },
                    onRestore = { firstFired += "restore" },
                    onProgram = {},
                    onHistory = {},
                )
            }
        }
        try {
            firstScene.render(FRAME_NANO)
            firstScene.render(FRAME_NANO)
            firstScene.click(195f, 492f)
            firstScene.click(195f, 559f)
        } finally {
            firstScene.close()
        }
        assertTrue("create" in firstFired, "First-launch create did not fire: $firstFired")
        assertTrue("restore" in firstFired, "Restore did not fire: $firstFired")
    }

    private fun screenshot(
        dark: Boolean,
        locale: Locale,
        state: HomeState,
        fileName: String,
        fontScale: Float = 1f,
    ) = withLocale(locale) {
        val scene = ImageComposeScene(
            width = 390,
            height = 844,
            density = Density(1f, fontScale),
        ) {
            BybbTheme(dark = dark) {
                HomeScreen(
                    state = state,
                    onSettings = {},
                    onResume = {},
                    onCreate = {},
                    onRestore = {},
                    onProgram = {},
                    onHistory = {},
                )
            }
        }
        var last: ByteArray? = null
        var bytes: ByteArray? = null
        var stable = false
        var colored = false
        try {
            for (frameIndex in 1..50) {
                val image = scene.render(FRAME_NANO)
                val data = requireNotNull(image.encodeToData(EncodedImageFormat.PNG)) {
                    "Failed to encode the image to PNG"
                }
                val frameBytes = data.bytes
                colored = hasManyColors(image)
                if (colored && last != null && frameBytes.contentEquals(last)) {
                    stable = true
                    bytes = frameBytes
                    break
                }
                last = frameBytes
                bytes = frameBytes
            }
        } finally {
            scene.close()
        }
        assertTrue(
            stable,
            "Screenshot $fileName did not finish loading after 50 frames (has content: $colored)",
        )
        val data = requireNotNull(bytes) { "No frame was rendered for $fileName" }
        val file = File("build/screenshots/$fileName")
        file.parentFile.mkdirs()
        file.writeBytes(data)
        assertTrue(file.length() > 0, "Screenshot file is empty")
    }

    private fun hasManyColors(image: Image): Boolean {
        val bitmap = Bitmap.makeFromImage(image)
        val colors = mutableSetOf<Int>()
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                colors += bitmap.getColor(x, y)
                if (colors.size > 10) return true
                x += 4
            }
            y += 4
        }
        return false
    }

    private fun ImageComposeScene.click(x: Float, y: Float) {
        sendPointerEvent(PointerEventType.Press, Offset(x, y))
        render(FRAME_NANO)
        sendPointerEvent(PointerEventType.Release, Offset(x, y))
        render(FRAME_NANO)
    }

    private fun <T> withLocale(locale: Locale, block: () -> T): T {
        val previous = Locale.getDefault()
        Locale.setDefault(locale)
        return try {
            block()
        } finally {
            Locale.setDefault(previous)
        }
    }

    private companion object {
        const val FRAME_NANO = 1_000_000_000L
    }
}
