package io.github.guluevruslan.bybb.ui.feedback

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.ProgramActions
import io.github.guluevruslan.bybb.ui.WorkoutActions
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

class FeedbackAppTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)
    private val info = FeedbackAppInfo(
        version = "1.0 (123)",
        phone = "Google Pixel 8",
        system = "17",
    )

    private data class SentMail(
        val to: String,
        val subject: String,
        val body: String,
    )

    private class FakeFeedbackActions(
        override val appInfo: FeedbackAppInfo,
        var sendMailResult: Boolean = true,
        var openLinkResult: Boolean = true,
        var copyResult: Boolean = true,
    ) : FeedbackActions {
        val mails = mutableListOf<SentMail>()
        val links = mutableListOf<String>()
        val copies = mutableListOf<String>()

        override fun sendMail(to: String, subject: String, body: String): Boolean {
            mails += SentMail(to, subject, body)
            return sendMailResult
        }

        override fun openLink(url: String): Boolean {
            links += url
            return openLinkResult
        }

        override fun copy(text: String): Boolean {
            copies += text
            return copyResult
        }
    }

    private object NoProgramActions : ProgramActions {
        override suspend fun create(new: NewProgram): String = error("Not used")
        override suspend fun changeItems(
            id: String,
            change: (List<ProgramItem>) -> List<ProgramItem>,
        ) = error("Not used")
        override suspend fun change(
            id: String,
            name: String,
            color: ProgramColor,
            change: (List<ProgramItem>) -> List<ProgramItem>,
        ) = error("Not used")
        override suspend fun setFigure(id: String, figure: String?) = Unit
        override suspend fun setNotifyDuring(id: String, notifyDuring: Boolean?) = Unit
        override suspend fun setSchedule(id: String, schedule: Schedule?) = error("Not used")
        override suspend fun copy(id: String, name: String): String = error("Not used")
        override suspend fun delete(id: String) = error("Not used")
        override suspend fun skipDay(programId: String, day: LocalDate, today: LocalDate) =
            error("Not used")
        override suspend fun restoreDay(programId: String, day: LocalDate) = error("Not used")
    }

    private object NoWorkoutActions : WorkoutActions {
        override suspend fun start(programId: String): String = error("Not used")
        override suspend fun finish(id: String) = error("Not used")
        override suspend fun cancel(id: String) = error("Not used")
        override suspend fun logSet(
            itemId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ): String = error("Not used")
        override suspend fun correctSet(
            setId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ) = error("Not used")
        override suspend fun deleteSet(setId: String) = error("Not used")
        override suspend fun setDone(itemId: String, done: Boolean) = error("Not used")
        override suspend fun extendRest(workoutId: String) = error("Not used")
        override suspend fun skipRest(workoutId: String) = error("Not used")
        override suspend fun startTimer(
            itemId: String,
            goalSeconds: Int,
            meters: Int?,
            warmUp: Boolean,
        ) = error("Not used")
        override suspend fun skipTimerPrep(itemId: String) = error("Not used")
        override suspend fun cancelTimer(itemId: String) = error("Not used")
        override suspend fun stopTimer(itemId: String): WorkoutSet? = error("Not used")
        override suspend fun setPrep(itemId: String, seconds: Int) = error("Not used")
        override suspend fun setExerciseNote(exerciseId: String, note: String) = error("Not used")
        override suspend fun startActivity(itemId: String) = error("Not used")
        override suspend fun pauseActivity(itemId: String) = error("Not used")
        override suspend fun addActivityMinutes(itemId: String, minutes: Int) = error("Not used")
        override suspend fun logActivity(itemId: String): WorkoutSet? = error("Not used")
        override suspend fun setStart(workoutId: String, at: Instant) = error("Not used")
        override suspend fun addItem(
            workoutId: String,
            exerciseId: String,
            restSeconds: Int?,
            weightStepGrams: Int?,
            prepSeconds: Int?,
            plannedMinutes: Int?,
        ): String = error("Not used")
        override suspend fun removeItem(itemId: String) = error("Not used")
        override suspend fun moveItem(itemId: String, toIndex: Int) = error("Not used")
        override suspend fun setNote(workoutId: String, note: String) = error("Not used")
        override suspend fun deleteFinished(id: String) = error("Not used")
        override suspend fun setFinishedMinutes(workoutId: String, minutes: Int) = error("Not used")
        override suspend fun addFinishedItem(workoutId: String, exerciseId: String): String =
            error("Not used")
        override suspend fun addFinishedSet(
            itemId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ): String = error("Not used")
        override suspend fun correctFinishedSet(
            setId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ) = error("Not used")
        override suspend fun setFinishedActivity(itemId: String, seconds: Int) = error("Not used")
        override suspend fun deleteFinishedSet(setId: String): Boolean = error("Not used")
    }

    private class Clock {
        private var time = 0L

        fun render(scene: ImageComposeScene) {
            time += 16_000_000L
            scene.frame(time)
        }

        fun settle(scene: ImageComposeScene) = repeat(20) { render(scene) }

        fun click(scene: ImageComposeScene, x: Float, y: Float) {
            scene.click(x, y) { render(it) }
        }
    }

    private inner class Harness(
        val state: AppState,
        val feedback: FakeFeedbackActions = FakeFeedbackActions(info),
    ) {
        val clock = Clock()
        val scene: ImageComposeScene = testScene(
            width = 390,
            height = 1800,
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

        fun clickDescription(description: String) =
            clickNode(scene.nodeByDescription(description))

        fun close() = scene.closeFrames()
    }

    private fun openFeedback(): Harness {
        val h = Harness(AppState().apply { openMenu() })
        h.waitUntil { h.scene.hasClickableTextPrefix("Обратная связь") }
        h.settle()
        h.clickRow("Обратная связь")
        h.waitUntil { h.state.screen == AppScreen.Feedback }
        h.settle()
        return h
    }

    @Test
    fun menuRowOpensFeedbackScreenAndBackReturnsToMenu(): Unit = withLocale(ru) {
        val h = openFeedback()
        try {
            assertEquals(
                listOf("Home", "Home/Menu", "Home/Menu/Feedback"),
                h.state.screenPaths,
            )
            assertTrue(h.scene.hasText("Обратная связь"))
            assertTrue(
                h.scene.hasText(
                    "Нашли ошибку или есть идея? Напишите, мы читаем все письма.",
                ),
            )
            assertTrue(h.scene.hasClickableText("Написать письмо Откроется ваша почта"))
            assertTrue(
                h.scene.hasClickableText(
                    "Сообщить на GitHub Нужен аккаунт, сообщение увидят все",
                ),
            )
            assertTrue(h.scene.hasText("Что будет в письме"))
            assertTrue(h.scene.hasText("Версия приложения 1.0 (123)"))
            assertTrue(h.scene.hasText("Телефон Google Pixel 8"))
            assertTrue(h.scene.hasText("Android 17"))
            assertTrue(
                h.scene.hasText(
                    "Эти строки уже будут в тексте, их можно стереть. " +
                        "Ваши записи не отправляются.",
                ),
            )
            assertTrue(h.scene.hasText("Адрес guluevruslan@yandex.ru"))
            assertTrue(h.scene.nodeByDescription("Копировать адрес").boundsInRoot.width > 0f)
            assertTrue(h.scene.hasClickableText("Меню"))

            h.clickText("Меню")
            h.settle()
            assertEquals(AppScreen.Menu, h.state.screen)
        } finally {
            h.close()
        }
    }

    @Test
    fun letterHasAddressSubjectAndOnlyTheExpectedText(): Unit = withLocale(ru) {
        val h = openFeedback()
        try {
            h.clickText("Написать письмо Откроется ваша почта")
            h.settle()
            val mail = h.feedback.mails.single()
            assertEquals(FEEDBACK_ADDRESS, mail.to)
            assertEquals("bybb: обратная связь", mail.subject)
            assertEquals(
                "\n\nВерсия приложения: 1.0 (123)\n" +
                    "Телефон: Google Pixel 8\n" +
                    "Android: 17",
                mail.body,
            )
            assertEquals(5, mail.body.split("\n").size)
        } finally {
            h.close()
        }
    }

    @Test
    fun failingMailAppShowsMessageAndStays(): Unit = withLocale(ru) {
        val feedback = FakeFeedbackActions(info, sendMailResult = false)
        val h = Harness(AppState().apply { openMenu() }, feedback)
        try {
            h.waitUntil { h.scene.hasClickableTextPrefix("Обратная связь") }
            h.settle()
            h.clickRow("Обратная связь")
            h.waitUntil { h.state.screen == AppScreen.Feedback }
            h.settle()

            h.clickText("Написать письмо Откроется ваша почта")
            h.settle()
            assertEquals(1, feedback.mails.size)
            assertEquals(AppScreen.Feedback, h.state.screen)
            assertTrue(
                h.scene.hasText("Почта не найдена. Адрес можно скопировать ниже."),
            )
        } finally {
            h.close()
        }
    }

    @Test
    fun githubLinkOpensIssuesWithoutPhoneData(): Unit = withLocale(ru) {
        val h = openFeedback()
        try {
            h.clickText("Сообщить на GitHub Нужен аккаунт, сообщение увидят все")
            h.settle()
            assertEquals(listOf(FEEDBACK_GITHUB_URL), h.feedback.links)
            assertEquals(
                "https://github.com/guluevruslan/bybb/issues/new",
                h.feedback.links.single(),
            )
            assertTrue(info.phone !in h.feedback.links.single())
            assertTrue("?" !in h.feedback.links.single())
        } finally {
            h.close()
        }
    }

    @Test
    fun failingLinkShowsMessage(): Unit = withLocale(ru) {
        val feedback = FakeFeedbackActions(info, openLinkResult = false)
        val h = Harness(AppState().apply { openMenu(); openFeedback() }, feedback)
        try {
            h.waitUntil { h.scene.hasClickableText("Написать письмо Откроется ваша почта") }
            h.settle()
            h.clickText("Сообщить на GitHub Нужен аккаунт, сообщение увидят все")
            h.settle()
            assertEquals(1, feedback.links.size)
            assertTrue(h.scene.hasText("Не получилось открыть ссылку"))
        } finally {
            h.close()
        }
    }

    @Test
    fun copyAddressShowsMessageBelowAndroid13(): Unit = withLocale(ru) {
        val h = openFeedback()
        try {
            h.clickDescription("Копировать адрес")
            h.settle()
            assertEquals(listOf(FEEDBACK_ADDRESS), h.feedback.copies)
            assertTrue(h.scene.hasText("Адрес скопирован"))
        } finally {
            h.close()
        }
    }

    @Test
    fun copyAddressWithoutOwnMessageOnAndroid13(): Unit = withLocale(ru) {
        val feedback = FakeFeedbackActions(info, copyResult = false)
        val h = Harness(AppState().apply { openMenu(); openFeedback() }, feedback)
        try {
            h.waitUntil { h.scene.hasClickableText("Написать письмо Откроется ваша почта") }
            h.settle()
            h.clickDescription("Копировать адрес")
            h.settle()
            assertEquals(listOf(FEEDBACK_ADDRESS), feedback.copies)
            assertTrue(!h.scene.hasText("Адрес скопирован"))
        } finally {
            h.close()
        }
    }

    @Test
    fun quickDoubleTapOpensMailOnlyOnce(): Unit = withLocale(ru) {
        val h = openFeedback()
        try {
            val node = h.scene.nodeByText("Написать письмо Откроется ваша почта")
            val center = node.boundsInRoot.center
            h.clock.click(h.scene, center.x, center.y)
            h.clock.render(h.scene)
            h.clock.click(h.scene, center.x, center.y)
            h.clock.render(h.scene)
            assertEquals(1, h.feedback.mails.size)
        } finally {
            h.close()
        }
    }

    @Test
    fun savingAndRestoringKeepsFeedbackScreen(): Unit = withLocale(ru) {
        val state = AppState().apply {
            openMenu()
            openFeedback()
        }
        assertEquals(AppScreen.Feedback, state.screen)
        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals(AppScreen.Feedback, restored.screen)
        assertEquals(
            listOf("Home", "Home/Menu", "Home/Menu/Feedback"),
            restored.screenPaths,
        )
        val h = Harness(restored)
        try {
            h.waitUntil { h.scene.hasText("Обратная связь") }
            h.settle()
            assertTrue(h.scene.hasClickableText("Написать письмо Откроется ваша почта"))
            h.clickText("Меню")
            h.settle()
            assertEquals(AppScreen.Menu, restored.screen)
            restored.back()
            assertEquals(AppScreen.Home, restored.screen)
        } finally {
            h.close()
        }
    }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        val result = mutableListOf<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            result += node
            node.children.forEach(::visit)
        }
        semanticsOwners.forEach { visit(it.rootSemanticsNode) }
        return result
    }

    private fun SemanticsNode.text(): String =
        if (SemanticsProperties.Text in config) {
            config[SemanticsProperties.Text].joinToString(" ") { it.text }
        } else {
            ""
        }

    private fun SemanticsNode.description(): String =
        if (SemanticsProperties.ContentDescription in config) {
            config[SemanticsProperties.ContentDescription].joinToString(" ")
        } else {
            ""
        }

    private fun ImageComposeScene.nodeByText(text: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.text() == text &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Node '$text' was not found")

    private fun ImageComposeScene.nodeByClickableTextPrefix(title: String): SemanticsNode =
        nodes().firstOrNull { node ->
            SemanticsActions.OnClick in node.config &&
                node.text().startsWith(title) &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Clickable node '$title' was not found")

    private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.description() == description &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Node with description '$description' was not found")

    private fun ImageComposeScene.hasText(text: String): Boolean =
        nodes().any { node ->
            node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.hasClickableText(text: String): Boolean =
        nodes().any { node ->
            node.text() == text &&
                SemanticsActions.OnClick in node.config &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.hasClickableTextPrefix(prefix: String): Boolean =
        nodes().any { node ->
            node.text().startsWith(prefix) &&
                SemanticsActions.OnClick in node.config &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        }
}
