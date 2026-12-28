package io.github.guluevruslan.bybb.ui.privacy

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.lock.AppLockChoice
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.feedback.FeedbackActions
import io.github.guluevruslan.bybb.ui.feedback.FeedbackAppInfo
import io.github.guluevruslan.bybb.ui.lock.LockActions
import io.github.guluevruslan.bybb.ui.lock.NoLockActions
import io.github.guluevruslan.bybb.ui.testing.Clock
import io.github.guluevruslan.bybb.ui.testing.NoProgramActions
import io.github.guluevruslan.bybb.ui.testing.NoWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.hasClickableText
import io.github.guluevruslan.bybb.ui.testing.hasClickableTextPrefix
import io.github.guluevruslan.bybb.ui.testing.hasText
import io.github.guluevruslan.bybb.ui.testing.nodeByClickableTextPrefix
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.valueOrNull
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class PrivacyAppTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)
    private val info = FeedbackAppInfo(version = "", phone = "", system = "")
    private val lockedMessage = "Дневник закрыт. Откройте его отпечатком, лицом или кодом телефона."

    private class FakeFeedbackActions(
        override val appInfo: FeedbackAppInfo,
        var openLinkResult: Boolean = true,
    ) : FeedbackActions {
        val links = mutableListOf<String>()

        override fun sendMail(to: String, subject: String, body: String): Boolean = true

        override fun openLink(url: String): Boolean {
            links += url
            return openLinkResult
        }

        override fun copy(text: String): Boolean = true
    }

    private class FakeLockActions(
        override val locked: Boolean = true,
    ) : LockActions {
        override val choice: AppLockChoice = AppLockChoice.EVERY

        override val deviceSecure: Boolean = true

        override suspend fun change(choice: AppLockChoice): Boolean = true

        override fun open() = Unit
    }

    private inner class Harness(
        val state: AppState,
        val feedback: FakeFeedbackActions = FakeFeedbackActions(info),
        lock: LockActions = NoLockActions,
    ) {
        val clock = Clock()
        val scene: ImageComposeScene = testScene(
            width = 390,
            height = 4000,
            density = Density(1f),
        ) {
            BybbApp(
                state = state,
                programs = MutableStateFlow(emptyList<Program>()),
                ownExercises = MutableStateFlow(emptyList<CatalogExercise>()),
                workout = MutableStateFlow<Workout?>(null),
                exerciseNotes = flowOf(emptyMap()),
                actions = NoProgramActions,
                createExercise = { error("Not used") },
                workoutActions = NoWorkoutActions,
                today = today,
                dark = false,
                now = { Instant.parse("2026-12-24T18:24:00Z") },
                feedbackActions = feedback,
                lock = lock,
            )
        }

        fun settle() = clock.settle(scene)

        fun waitUntil(condition: () -> Boolean) {
            repeat(120) {
                if (condition()) return
                clock.render(scene)
            }
            assertTrue(condition(), "Condition did not become true")
        }

        fun clickNode(node: SemanticsNode) {
            val center = node.boundsInRoot.center
            clock.click(scene, center.x, center.y)
        }

        fun clickText(text: String) = clickNode(scene.nodeByText(text))

        fun clickRow(title: String) = clickNode(scene.nodeByClickableTextPrefix(title))

        fun close() = scene.closeFrames()
    }

    private fun openPrivacy(): Harness {
        val h = Harness(AppState().apply { openMenu() })
        h.waitUntil { h.scene.hasClickableTextPrefix("Конфиденциальность") }
        h.settle()
        h.clickRow("Конфиденциальность")
        h.waitUntil { h.state.screen == AppScreen.Privacy }
        h.settle()
        return h
    }

    @Test
    fun menuRowOpensPrivacyScreenAndBackReturnsToMenu(): Unit = withLocale(ru) {
        val h = openPrivacy()
        try {
            assertEquals(
                listOf("Home", "Home/Menu", "Home/Menu/Privacy"),
                h.state.screenPaths,
            )
            assertTrue(h.scene.hasText("Политика конфиденциальности bybb"))
            assertTrue(h.scene.hasText("Действует с 28 декабря 2026 года."))
            assertTrue(
                h.scene.hasText(
                    "bybb (Build Your Beautiful Body): дневник тренировок, " +
                        "измерений тела, питания, БАДов и витаминов для Android.",
                ),
            )
            assertTrue(
                h.scene.hasText(
                    "Коротко: ваши записи остаются на телефоне. В приложении нет " +
                        "учётной записи, сервера, рекламы и аналитики. У него нет " +
                        "разрешения на доступ в интернет.",
                ),
            )
            assertTrue(h.scene.hasText("Что хранит приложение"))
            assertTrue(h.scene.hasText("Резервные копии"))
            assertTrue(h.scene.hasText("Разрешения"))
            assertTrue(h.scene.hasText("Обратная связь"))
            assertTrue(h.scene.hasText("Удаление данных"))
            assertTrue(h.scene.hasText("Дети"))
            assertTrue(h.scene.hasText("Изменения и связь"))
            assertTrue(h.scene.hasText("Вопросы: guluevruslan@yandex.ru"))
            assertTrue(h.scene.hasClickableText("Открыть в браузере"))
            assertTrue(h.scene.hasClickableText("Меню"))

            h.clickText("Меню")
            h.settle()
            assertEquals(AppScreen.Menu, h.state.screen)
        } finally {
            h.close()
        }
    }

    @Test
    fun englishLanguageShowsEnglishPolicy(): Unit = withLocale(Locale.ENGLISH) {
        val h = Harness(AppState().apply { openMenu(); openPrivacy() })
        try {
            h.waitUntil { h.scene.hasText("Privacy policy of bybb") }
            h.settle()
            assertTrue(h.scene.hasText("Effective from 28 December 2026."))
            assertTrue(
                h.scene.hasText(
                    "bybb (Build Your Beautiful Body) is a diary of workouts, " +
                        "body measurements, food, supplements and vitamins for Android.",
                ),
            )
            assertTrue(
                h.scene.hasText(
                    "In short: your records stay on your phone. The app has no account, " +
                        "no server, no advertising and no analytics. It has no permission " +
                        "to use the internet.",
                ),
            )
            assertTrue(h.scene.hasText("What the app stores"))
            assertTrue(h.scene.hasText("Permissions"))
            assertTrue(h.scene.hasText("Changes and contact"))
            assertTrue(h.scene.hasText("Questions: guluevruslan@yandex.ru"))
            assertTrue(h.scene.hasClickableText("Open in the browser"))
            assertTrue(h.scene.hasClickableText("Menu"))
        } finally {
            h.close()
        }
    }

    @Test
    fun russianPolicyHasNoLongDash(): Unit = withLocale(ru) {
        val h = openPrivacy()
        try {
            assertTrue(
                h.scene.nodes().none { '\u2014' in it.text() || '\u2013' in it.text() },
            )
        } finally {
            h.close()
        }
    }

    @Test
    fun headingsAreMarkedForScreenReaders(): Unit = withLocale(ru) {
        val h = openPrivacy()
        try {
            val headings = listOf(
                "Политика конфиденциальности bybb",
                "Что хранит приложение",
                "Резервные копии",
                "Разрешения",
                "Обратная связь",
                "Удаление данных",
                "Дети",
                "Изменения и связь",
            )
            for (heading in headings) {
                val node = h.scene.nodeByText(heading)
                assertNotNull(
                    node.config.valueOrNull(SemanticsProperties.Heading),
                    "'$heading' is not a heading",
                )
            }
            val paragraph = h.scene.nodeByText("Действует с 28 декабря 2026 года.")
            assertTrue(SemanticsProperties.Heading !in paragraph.config)
        } finally {
            h.close()
        }
    }

    @Test
    fun openInBrowserButtonUsesThePublishedLink(): Unit = withLocale(ru) {
        val h = openPrivacy()
        try {
            h.clickText("Открыть в браузере")
            h.settle()
            assertEquals(listOf(PRIVACY_URL), h.feedback.links)
            assertEquals(
                "https://guluevruslan.github.io/bybb/PRIVACY.html",
                h.feedback.links.single(),
            )
            assertEquals(AppScreen.Privacy, h.state.screen)
        } finally {
            h.close()
        }
    }

    @Test
    fun failingBrowserShowsMessageAndStays(): Unit = withLocale(ru) {
        val feedback = FakeFeedbackActions(info, openLinkResult = false)
        val h = Harness(AppState().apply { openMenu(); openPrivacy() }, feedback)
        try {
            h.waitUntil { h.scene.hasClickableText("Открыть в браузере") }
            h.settle()
            h.clickText("Открыть в браузере")
            h.settle()
            assertEquals(1, feedback.links.size)
            assertEquals(AppScreen.Privacy, h.state.screen)
            assertTrue(h.scene.hasText("Не получилось открыть ссылку"))
        } finally {
            h.close()
        }
    }

    @Test
    fun savingAndRestoringKeepsPrivacyScreen(): Unit = withLocale(ru) {
        val state = AppState().apply {
            openMenu()
            openPrivacy()
        }
        assertEquals(AppScreen.Privacy, state.screen)
        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals(AppScreen.Privacy, restored.screen)
        assertEquals(
            listOf("Home", "Home/Menu", "Home/Menu/Privacy"),
            restored.screenPaths,
        )
        val h = Harness(restored)
        try {
            h.waitUntil { h.scene.hasText("Политика конфиденциальности bybb") }
            h.settle()
            assertTrue(h.scene.hasClickableText("Открыть в браузере"))
            h.clickText("Меню")
            h.settle()
            assertEquals(AppScreen.Menu, restored.screen)
            restored.back()
            assertEquals(AppScreen.Home, restored.screen)
        } finally {
            h.close()
        }
    }

    @Test
    fun lockCoversPrivacyScreen(): Unit = withLocale(ru) {
        val h = Harness(
            AppState().apply { openMenu(); openPrivacy() },
            lock = FakeLockActions(locked = true),
        )
        try {
            h.waitUntil { h.scene.hasText(lockedMessage) }
            h.settle()
            assertTrue(h.scene.hasText(lockedMessage))
            assertTrue(!h.scene.hasText("Политика конфиденциальности bybb"))
            assertEquals(AppScreen.Privacy, h.state.screen)
        } finally {
            h.close()
        }
    }
}
