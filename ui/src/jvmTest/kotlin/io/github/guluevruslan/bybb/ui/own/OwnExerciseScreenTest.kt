package io.github.guluevruslan.bybb.ui.own

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.home.figureMove
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OwnExerciseScreenTest {
    private val ru = Locale.forLanguageTag("ru")

    private val filled = OwnDraft(
        name = "Тяга гантели",
        move = "pullup",
        group = MuscleGroup.BACK,
        kind = SetKind.WEIGHT_REPS,
        color = ProgramColor(0x0B7A53),
    )

    private val empty = OwnDraft()

    private val activity = OwnDraft(
        activity = true,
        name = "Растяжка",
        move = "stretch",
    )

    @Composable
    private fun Content(
        draft: OwnDraft,
        colorSheet: Boolean = false,
        fired: MutableList<String>? = null,
    ) {
        OwnExerciseScreen(
            draft = draft,
            colorSheet = colorSheet,
            onBack = { fired?.add("back") },
            onName = { fired?.add("name:$it") },
            onMove = { fired?.add("move:$it") },
            onGroup = { fired?.add("group:$it") },
            onKind = { fired?.add("kind:$it") },
            onColor = { fired?.add("color:${it.rgb}") },
            onColorSheet = { fired?.add("sheet:$it") },
            onCreate = { fired?.add("create") },
        )
    }

    @Test
    fun ownExerciseRu() = screenshots("own-exercise-ru") {
        Content(
            OwnDraft(
                name = "Приседания",
                move = "squat",
                group = MuscleGroup.LEGS,
                kind = SetKind.WEIGHT_REPS,
                color = ProgramColor(0x0B7A53),
            ),
        )
    }

    @Test
    fun ownExerciseGlutesRu() = screenshots(
        name = "own-exercise-glutes-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.BIG_FONT),
    ) {
        Content(
            OwnDraft(
                name = "Ягодичный мост",
                move = "row",
                group = MuscleGroup.GLUTES,
                kind = SetKind.WEIGHT_REPS,
                color = ProgramColor(0x0B7A53),
            ),
        )
    }

    @Test
    fun groupChipsAreInOrderWithGlutes(): Unit = withLocale(ru) {
        val scene = scene(empty, mutableListOf())
        try {
            val order = listOf("Спина", "Грудь", "Ноги", "Ягодицы", "Плечи", "Руки", "Пресс", "Кардио")
            val nodes = scene.nodes()
            val found = order.mapNotNull { label ->
                nodes.firstOrNull { it.text() == label && it.boundsInRoot.width > 0f }
                    ?.let { label to it }
            }
            assertEquals(order, found.map { it.first })
            val sorted = found.sortedWith(
                compareBy({ it.second.boundsInRoot.top.toInt() }, { it.second.boundsInRoot.left.toInt() }),
            )
            assertEquals(order, sorted.map { it.first })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun glutesGroupLabelEn(): Unit = withLocale(Locale.ENGLISH) {
        val scene = scene(empty, mutableListOf())
        try {
            assertTrue(scene.nodes().any { it.text() == "Glutes" })
            assertTrue(scene.nodes().any { it.text() == "Legs" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun ownExerciseEmptyRu() = screenshots(
        name = "own-exercise-empty-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.NARROW),
    ) {
        Content(empty)
    }

    @Test
    fun ownExerciseEn() = screenshots(
        name = "own-exercise-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        Content(filled)
    }

    @Test
    fun ownExerciseHintEn() = screenshots(
        name = "own-exercise-hint-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        Content(empty)
    }

    @Test
    fun ownActivityRu() = screenshots(
        name = "own-activity-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        Content(activity)
    }

    @Test
    fun exerciseFormShowsTitleFieldsAndHints() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val scene = scene(empty, fired)
        try {
            assertTrue(scene.nodes().any { it.text() == "Новое упражнение" })
            assertTrue(scene.nodes().any { it.text() == "Упражнения" })
            assertTrue(scene.nodes().any { it.text() == "Например, тяга гантели" })
            assertTrue(scene.nodes().any { it.text() == "Похожее движение для картинки" })
            assertTrue(scene.nodes().any { it.text() == "Группа мышц" })
            assertTrue(scene.nodes().any { it.text() == "Что записывать в подходе" })
            assertTrue(scene.nodes().any { it.text() == "Вес и повторы" })
            assertTrue(scene.nodes().any { it.text() == "Только повторы" })
            assertTrue(scene.nodes().any { it.text() == "Время" })
            assertTrue(scene.nodes().any { it.text() == "Дистанция и время" })
            assertTrue(scene.nodes().any { it.text() == "Создать упражнение" })
            assertTrue(scene.nodes().any { it.text() == "Введите название и выберите группу мышц" })
            assertFalse(
                scene.nodes().any { it.text() == "Этим цветом тренировки отмечены в календаре." },
                "The program color hint is shown on the exercise form",
            )
            val back = scene.nodes().first { it.text() == "Упражнения" }
            scene.click(back.center().x, back.center().y)
            assertTrue("back" in fired)

            val create = scene.nodeByText("Создать упражнение")
            scene.click(create.center().x, create.center().y)
            assertFalse("create" in fired, "Create fired without a name and a group")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun similarMoveChoicesNeverContainNone() {
        for (section in CatalogSection.entries) {
            val choices = similarMoveChoices(section)
            assertTrue(choices.isNotEmpty(), "No move choices for $section")
            assertTrue(
                choices.none { it.move == FigureMove.NONE.key || figureMove(it.move) == FigureMove.NONE },
                "A move choice for $section is NONE",
            )
        }
    }

    @Test
    fun backChoicesContainOnlyBackFiguresWithoutDuplicates() {
        val choices = similarMoveChoices(CatalogSection.EXERCISE, MuscleGroup.BACK)
        val backMoves = Catalog.all
            .filter { it.section == CatalogSection.EXERCISE && it.group == MuscleGroup.BACK }
            .map { it.move }
            .toSet()
        assertTrue(choices.isNotEmpty(), "No back figures")
        assertTrue(choices.all { it.group == MuscleGroup.BACK }, "A choice is not a back exercise")
        assertEquals(choices.size, choices.map { it.move }.distinct().size, "Duplicate back figures")
        assertEquals(backMoves, choices.map { it.move }.toSet())
    }

    @Test
    fun cardioShowsAllExerciseFigures() {
        val choices = similarMoveChoices(CatalogSection.EXERCISE, MuscleGroup.CARDIO)
        val allMoves = Catalog.all
            .filter { it.section == CatalogSection.EXERCISE && figureMove(it.move) != FigureMove.NONE }
            .map { it.move }
            .distinct()
        assertEquals(allMoves, choices.map { it.move })
    }

    @Test
    fun choosingTreadmillStoresRun() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val scene = scene(OwnDraft(activity = true, name = "Бег"), fired)
        try {
            val treadmill = scene.nodeByDescription("Беговая дорожка")
            scene.click(treadmill.center().x, treadmill.center().y)
            assertTrue("move:run" in fired, "Treadmill did not store the figure key: $fired")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun figureChosenBeforeGroupChangeStaysSelectedAndFirst() = withLocale(ru) {
        var draft by mutableStateOf(
            OwnDraft(name = "Приседания", move = "pullup", group = MuscleGroup.BACK),
        )
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbTheme(dark = false) {
                OwnExerciseScreen(
                    draft = draft,
                    colorSheet = false,
                    onBack = {},
                    onName = { draft = draft.copy(name = it) },
                    onMove = { draft = draft.copy(move = it) },
                    onGroup = { draft = draft.copy(group = it) },
                    onKind = { draft = draft.copy(kind = it) },
                    onColor = { draft = draft.copy(color = it) },
                    onColorSheet = {},
                    onCreate = {},
                )
            }
        }
        scene.frame(FRAME_NANO)
        scene.frame(FRAME_NANO)
        try {
            val legs = scene.nodeByText("Ноги")
            scene.click(legs.center().x, legs.center().y)
            scene.frame(FRAME_NANO)
            assertEquals(MuscleGroup.LEGS, draft.group)
            val moveNames = (Catalog.all.map { it.name("ru") } + "Подтягивания").toSet()
            val tiles = scene.nodes()
                .filter {
                    it.description() in moveNames && it.boundsInRoot.width > 0f
                }
                .sortedBy { it.boundsInRoot.left }
            assertTrue(tiles.isNotEmpty(), "No move tiles")
            assertEquals("Подтягивания", tiles.first().description())
            assertEquals(
                true,
                tiles.first().config.valueOrNull(SemanticsProperties.Selected),
                "The previously chosen figure is not selected",
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun moveTilesToggleAndDescribeThemselves() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val scene = scene(filled, fired)
        try {
            assertFalse(scene.nodes().any { it.description() == "none" }, "The move picker offers NONE")
            val pullup = scene.nodeByDescription("Подтягивания")
            assertEquals(true, pullup.config.valueOrNull(SemanticsProperties.Selected))
            scene.click(pullup.center().x, pullup.center().y)
            assertTrue("move:null" in fired, "Tapping the chosen move did not clear it: $fired")

            val chinup = scene.nodeByDescription("Подтягивания обратным хватом")
            assertEquals(false, chinup.config.valueOrNull(SemanticsProperties.Selected))
            scene.click(chinup.center().x, chinup.center().y)
            assertTrue("move:chinup" in fired, "Tapping another move did not choose it: $fired")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun groupAndKindCallbacksFire() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val scene = scene(empty, fired)
        try {
            val back = scene.nodeByText("Спина")
            scene.click(back.center().x, back.center().y)
            assertTrue("group:BACK" in fired, "Group did not fire: $fired")

            val reps = scene.nodeByText("Только повторы")
            scene.click(reps.center().x, reps.center().y)
            assertTrue("kind:REPS" in fired, "Kind did not fire: $fired")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun hintsFollowWhatIsMissing() = withLocale(ru) {
        val nameOnly = scene(empty.copy(name = "Тяга"), mutableListOf())
        try {
            assertTrue(nameOnly.nodes().any { it.text() == "Выберите группу мышц" })
        } finally {
            nameOnly.closeFrames()
        }
        val groupOnly = scene(empty.copy(group = MuscleGroup.BACK), mutableListOf())
        try {
            assertTrue(groupOnly.nodes().any { it.text() == "Введите название" })
        } finally {
            groupOnly.closeFrames()
        }
        val readyFired = mutableListOf<String>()
        val ready = scene(filled, readyFired)
        try {
            assertFalse(
                ready.nodes().any {
                    it.text() == "Введите название" ||
                        it.text() == "Выберите группу мышц" ||
                        it.text() == "Введите название и выберите группу мышц"
                },
                "A hint is shown for a ready form",
            )
            val create = ready.nodeByText("Создать упражнение")
            ready.click(create.center().x, create.center().y)
            assertTrue("create" in readyFired)
        } finally {
            ready.closeFrames()
        }
    }

    @Test
    fun activityFormHasOnlyTheNameAndMove() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val emptyScene = scene(OwnDraft(activity = true), fired)
        try {
            assertTrue(emptyScene.nodes().any { it.text() == "Новое занятие" })
            assertTrue(emptyScene.nodes().any { it.text() == "Например, растяжка" })
            assertTrue(emptyScene.nodes().any { it.text() == "Создать занятие" })
            assertTrue(emptyScene.nodes().any { it.text() == "Введите название" })
            assertFalse(emptyScene.nodes().any { it.text() == "Группа мышц" })
            assertFalse(emptyScene.nodes().any { it.text() == "Что записывать в подходе" })
            val create = emptyScene.nodeByText("Создать занятие")
            emptyScene.click(create.center().x, create.center().y)
            assertFalse("create" in fired, "Create fired for an empty activity")
        } finally {
            emptyScene.closeFrames()
        }

        val readyFired = mutableListOf<String>()
        val ready = scene(activity, readyFired)
        try {
            assertFalse(ready.nodes().any { it.text() == "Введите название" })
            val create = ready.nodeByText("Создать занятие")
            ready.click(create.center().x, create.center().y)
            assertTrue("create" in readyFired)
        } finally {
            ready.closeFrames()
        }
    }

    @Test
    fun moveAndColorCallbacksFire() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val scene = scene(filled, fired)
        try {
            val name = scene.nodes().first { it.config.valueOrNull(SemanticsProperties.ContentDescription)?.contains("Название") == true }
            assertTrue(name.boundsInRoot.width > 0f)
            val another = scene.nodes().first { it.text() == "Цвет" }
            assertTrue(another.boundsInRoot.width > 0f)
            val firstColor = scene.nodes().first { it.description() == "Цвет 2" }
            scene.click(firstColor.center().x, firstColor.center().y)
            assertTrue("color:${ProgramColor(0xC4232A).rgb}" in fired, "Color did not fire: $fired")
            val more = scene.nodes().first { it.description() == "Другой цвет" }
            scene.click(more.center().x, more.center().y)
            assertTrue("sheet:true" in fired, "Color sheet did not open: $fired")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun colorSheetShowsSwatches() = withLocale(ru) {
        val scene = scene(filled, mutableListOf(), colorSheet = true)
        try {
            assertTrue(scene.nodes().any { it.text() == "Другой цвет" })
            val color = scene.nodes().first { it.description() == "Цвет 7" }
            assertTrue(color.boundsInRoot.width > 0f)
        } finally {
            scene.closeFrames()
        }
    }

    private fun scene(
        draft: OwnDraft,
        fired: MutableList<String>,
        colorSheet: Boolean = false,
    ): ImageComposeScene = testScene(width = 390, height = 844, density = Density(1f)) {
        BybbTheme(dark = false) {
            Content(draft = draft, colorSheet = colorSheet, fired = fired)
        }
    }.also { scene ->
        scene.frame(FRAME_NANO)
        scene.frame(FRAME_NANO)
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

    private fun SemanticsNode.description(): String =
        config.valueOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: ""

    private fun SemanticsNode.text(): String =
        config.valueOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: ""

    private fun <T> SemanticsConfiguration.valueOrNull(key: SemanticsPropertyKey<T>): T? =
        if (key in this) this[key] else null

    private fun SemanticsNode.center(): Offset = boundsInRoot.center

    private fun ImageComposeScene.nodeByText(text: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node '$text' was not found")

    private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.description() == description && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node with description '$description' was not found")
}
