package io.github.guluevruslan.bybb.ui.picker

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.Equipment
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.screenshot
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.tab
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.valueOrNull
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.LightBybbColors
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PickerScreenshotTest {
    private val ru = Locale.forLanguageTag("ru")

    private val chosenDetails = mapOf(
        "row" to "Отдых 1:30, шаг 2,5 кг",
        "squat" to "Отдых 1:30, шаг 2,5 кг",
    )

    private fun buildState(
        language: String = "ru",
        section: CatalogSection = CatalogSection.EXERCISE,
        group: PickerGroup = PickerGroup.ALL,
        query: String = "",
        chosen: Set<String> = emptySet(),
        detailsOverride: Map<String, String> = emptyMap(),
    ): PickerState {
        val draft = PickerState(
            backTitle = if (language == "ru") "Новая программа" else "New program",
            purpose = if (language == "ru") {
                "Выберите упражнения для новой программы"
            } else {
                "Choose exercises for a new program"
            },
            query = query,
            section = section,
            group = group,
            items = emptyList(),
            chosenCount = chosen.size,
        )
        val found: List<CatalogExercise> = if (draft.searching) {
            ExerciseLibrary().search
                .search(query, group = group.muscle, section = section)
                .mapNotNull { Catalog.byId(it) }
        } else {
            Catalog.all.filter {
                it.section == section && (group.muscle == null || it.group == group.muscle)
            }
        }
        val items = found.map { entry ->
            PickerItem(
                id = entry.id,
                name = entry.name(language),
                details = detailsOverride[entry.id] ?: details(entry, language),
                move = FigureMove.entries.first { it.key == entry.move },
                chosen = entry.id in chosen,
                activityGroup = entry.activityGroup,
            )
        }
        return draft.copy(items = items)
    }

    private fun details(entry: CatalogExercise, language: String): String {
        if (entry.section == CatalogSection.ACTIVITY) {
            return if (language == "ru") "Занятие, по времени" else "Activity, by time"
        }
        val group = when (entry.group) {
            MuscleGroup.BACK -> if (language == "ru") "Спина" else "Back"
            MuscleGroup.CHEST -> if (language == "ru") "Грудь" else "Chest"
            MuscleGroup.LEGS -> if (language == "ru") "Ноги" else "Legs"
            MuscleGroup.GLUTES -> if (language == "ru") "Ягодицы" else "Glutes"
            MuscleGroup.SHOULDERS -> if (language == "ru") "Плечи" else "Shoulders"
            MuscleGroup.ARMS -> if (language == "ru") "Руки" else "Arms"
            MuscleGroup.ABS -> if (language == "ru") "Пресс" else "Abs"
            MuscleGroup.CARDIO -> if (language == "ru") "Кардио" else "Cardio"
            null -> null
        }
        val equipment = when (entry.equipment) {
            Equipment.BARBELL -> if (language == "ru") "штанга" else "barbell"
            Equipment.DUMBBELL -> if (language == "ru") "гантели" else "dumbbells"
            Equipment.MACHINE -> if (language == "ru") "тренажёр" else "machine"
            Equipment.BODYWEIGHT -> if (language == "ru") "свой вес" else "bodyweight"
            Equipment.CABLE -> if (language == "ru") "блок" else "cable"
            Equipment.KETTLEBELL -> if (language == "ru") "гиря" else "kettlebell"
            Equipment.PULLUP_BAR -> if (language == "ru") "турник" else "pull-up bar"
            Equipment.AB_WHEEL -> if (language == "ru") "ролик для пресса" else "ab wheel"
            Equipment.NONE -> if (language == "ru") "без оборудования" else "no equipment"
        }
        return listOfNotNull(group, equipment).joinToString(", ")
    }

    @Composable
    private fun PickerContent(state: PickerState) {
        PickerScreen(
            state = state,
            onBack = {},
            onQuery = {},
            onSection = {},
            onGroup = {},
            onOpen = {},
            onToggle = {},
            onCreateOwn = {},
        )
    }

    @Test
    fun pickerRu() = screenshots("picker-ru") {
        PickerContent(buildState())
    }

    private fun glutesState(): PickerState = PickerState(
        backTitle = "Новая программа",
        purpose = "Выберите упражнения для новой программы",
        query = "",
        section = CatalogSection.EXERCISE,
        group = PickerGroup.GLUTES,
        items = listOf(
            PickerItem(
                id = "own:glutes",
                name = "Ягодичный мост",
                details = "Ягодицы, своё",
                move = FigureMove.NONE,
                chosen = false,
            ),
        ),
        chosenCount = 0,
    )

    @Test
    fun pickerGlutesRu() = screenshots(
        name = "picker-glutes-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.NARROW),
    ) {
        PickerContent(glutesState())
    }

    @Test
    fun pickerChosenRu() = screenshots("picker-chosen-ru") {
        PickerContent(
            buildState(
                chosen = setOf("row", "squat"),
                detailsOverride = chosenDetails,
            ),
        )
    }

    @Test
    fun pickerActivitiesRu() = screenshots("picker-activities-ru") {
        PickerContent(buildState(section = CatalogSection.ACTIVITY))
    }

    @Test
    fun pickerActivitiesEn() = screenshots(
        name = "picker-activities-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        PickerContent(buildState(language = "en", section = CatalogSection.ACTIVITY))
    }

    @Test
    fun pickerActivitiesDark() = screenshot(
        fileName = "picker-activities-dark.png",
        width = 390,
        height = 844,
        dark = true,
    ) {
        PickerContent(buildState(section = CatalogSection.ACTIVITY))
    }

    @Test
    fun pickerActivitiesNarrow() = screenshot(
        fileName = "picker-activities-narrow.png",
        width = 320,
        height = 693,
    ) {
        PickerContent(buildState(section = CatalogSection.ACTIVITY))
    }

    @Test
    fun activityHeadingsAppearInOrderInActivitySection(): Unit = withLocale(ru) {
        val scene = scene(
            buildState(section = CatalogSection.ACTIVITY),
            mutableListOf(),
            height = 4000,
        )
        try {
            val expected = listOf(
                "Кардио в зале",
                "На улице",
                "Вода",
                "Спокойные",
                "Группы и игры",
            )
            val nodes = scene.nodes()
            val found = expected.map { heading ->
                val node = nodes.firstOrNull { it.text() == heading }
                assertTrue(node != null, "Heading '$heading' is missing")
                assertTrue(
                    SemanticsProperties.Heading in node.config,
                    "'$heading' is not marked as a heading",
                )
                heading to node
            }
            assertEquals(
                expected,
                found.sortedBy { it.second.boundsInRoot.top }.map { it.first },
                "Headings are not in the ActivityGroup order",
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun ownActivityStandsAboveTheFirstHeading(): Unit = withLocale(ru) {
        val base = buildState(section = CatalogSection.ACTIVITY)
        val own = PickerItem(
            id = "own:activity",
            name = "Моя растяжка",
            details = "Занятие, своё",
            move = FigureMove.NONE,
            chosen = false,
        )
        val scene = scene(
            base.copy(items = listOf(own) + base.items),
            mutableListOf(),
            height = 4000,
        )
        try {
            val nodes = scene.nodes()
            val ownRow = nodes.firstOrNull { "Моя растяжка" in it.text() }
            assertTrue(ownRow != null, "The own activity is missing")
            val firstHeading = nodes.firstOrNull { it.text() == "Кардио в зале" }
            assertTrue(firstHeading != null, "The first heading is missing")
            assertTrue(
                ownRow.boundsInRoot.top < firstHeading.boundsInRoot.top,
                "The own activity is not above the first heading",
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun noHeadingsWhileSearchingOrAmongExercises(): Unit = withLocale(ru) {
        val headings = setOf(
            "Кардио в зале",
            "На улице",
            "Вода",
            "Спокойные",
            "Группы и игры",
        )
        val searching = scene(
            buildState(section = CatalogSection.ACTIVITY, query = "бег"),
            mutableListOf(),
            height = 4000,
        )
        try {
            assertTrue(
                searching.nodes().none { it.text() in headings },
                "Headings are shown while searching",
            )
        } finally {
            searching.closeFrames()
        }
        val exercising = scene(
            buildState(section = CatalogSection.EXERCISE),
            mutableListOf(),
            height = 4000,
        )
        try {
            assertTrue(
                exercising.nodes().none { it.text() in headings },
                "Headings are shown among exercises",
            )
        } finally {
            exercising.closeFrames()
        }
    }

    @Test
    fun pickerSearchRu() = screenshots("picker-search-ru") {
        PickerContent(buildState(query = "жим"))
    }

    @Test
    fun pickerNoneRu() = screenshots("picker-none-ru") {
        PickerContent(buildState(query = "абв"))
    }

    @Test
    fun pickerEn() = screenshots(
        name = "picker-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        PickerContent(buildState(language = "en"))
    }

    @Test
    fun pickerChipsAreInOrderAndLabelledInRu(): Unit = withLocale(ru) {
        val scene = scene(buildState(), mutableListOf(), width = 900)
        try {
            val order = listOf("Все", "Спина", "Грудь", "Ноги", "Ягодицы", "Плечи", "Руки", "Пресс", "Кардио")
            val nodes = scene.nodes()
            val found = order.map { label ->
                val node = nodes.firstOrNull { it.text() == label }
                assertTrue(node != null, "Chip $label is missing")
                label to node
            }
            assertEquals(order, found.map { it.first })
            assertEquals(order, found.sortedBy { it.second.positionInRoot.x }.map { it.first })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun pickerGlutesLabelEn(): Unit = withLocale(Locale.ENGLISH) {
        val scene = scene(buildState(language = "en"), mutableListOf(), width = 900)
        try {
            assertTrue(scene.nodes().any { it.text() == "Glutes" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun emptyGlutesGroupShowsEmptyTextAndCreateAction(): Unit = withLocale(ru) {
        val scene = scene(buildState(group = PickerGroup.GLUTES).copy(items = emptyList()), mutableListOf())
        try {
            val nodes = scene.nodes()
            assertTrue(nodes.any { it.text() == "Такого упражнения нет" })
            assertTrue(nodes.any { it.text() == "Создать своё упражнение" })
            assertTrue(nodes.any { it.text() == "Ягодицы" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun firstRowTapCallbacks() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val scene = scene(buildState(), fired)
        try {
            val image = scene.frame(FRAME_NANO)
            assertTrue(
                image.isColor(LightBybbColors.field.toArgb(), 336..342, 342..348),
                "Toggle button of the first row is not at the expected place",
            )
            scene.click(350f, 357f)
        } finally {
            scene.closeFrames()
        }
        assertTrue("toggle:pullup" in fired, "Toggle did not fire: $fired")
        assertFalse(fired.any { it.startsWith("open:") }, "Open fired on the toggle button: $fired")

        val nameFired = mutableListOf<String>()
        val nameScene = scene(buildState(), nameFired)
        try {
            nameScene.click(110f, 347f)
        } finally {
            nameScene.closeFrames()
        }
        assertTrue("open:pullup" in nameFired, "Open did not fire on the name: $nameFired")
        assertFalse(
            nameFired.any { it.startsWith("toggle:") },
            "Toggle fired on the name: $nameFired",
        )
    }

    @Test
    fun sectionAndGroupCallbacks() = withLocale(ru) {
        val sectionFired = mutableListOf<String>()
        val sectionScene = scene(buildState(), sectionFired)
        try {
            val image = sectionScene.frame(FRAME_NANO)
            assertTrue(
                image.isColor(LightBybbColors.field.toArgb(), 212..218, 212..218),
                "Activities button is not at the expected place",
            )
            sectionScene.click(286f, 232f)
        } finally {
            sectionScene.closeFrames()
        }
        assertTrue("section:ACTIVITY" in sectionFired, "Section did not fire: $sectionFired")
        assertFalse(
            sectionFired.any { it.startsWith("group:") },
            "Group fired on the section button: $sectionFired",
        )

        val groupFired = mutableListOf<String>()
        val groupScene = scene(buildState(), groupFired)
        try {
            val image = groupScene.frame(FRAME_NANO)
            assertTrue(
                image.isColor(LightBybbColors.field.toArgb(), 110..130, 270..274),
                "Second chip is not at the expected place",
            )
            groupScene.click(120f, 288f)
        } finally {
            groupScene.closeFrames()
        }
        assertTrue("group:BACK" in groupFired, "Group did not fire: $groupFired")
        assertFalse(
            groupFired.any { it.startsWith("section:") },
            "Section fired on the group chip: $groupFired",
        )
    }

    @Test
    fun sectionSwitchChangesThePickerSection(): Unit = withLocale(ru) {
        var state by mutableStateOf(buildState())
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbTheme(dark = false) {
                PickerScreen(
                    state = state,
                    onBack = {},
                    onQuery = {},
                    onSection = { section ->
                        state = buildState(section = section, group = PickerGroup.ALL)
                    },
                    onGroup = {},
                    onOpen = {},
                    onToggle = {},
                    onCreateOwn = {},
                )
            }
        }
        try {
            var time = 0L
            repeat(3) {
                time += FRAME_NANO
                scene.frame(time)
            }
            assertEquals(
                true,
                scene.tab("Упражнения").config[SemanticsProperties.Selected],
            )
            val activities = scene.tab("Занятия")
            assertEquals(false, activities.config[SemanticsProperties.Selected])
            scene.click(activities.boundsInRoot.center.x, activities.boundsInRoot.center.y) {
                time += FRAME_NANO
                scene.frame(time)
            }
            repeat(3) {
                time += FRAME_NANO
                scene.frame(time)
            }
            assertEquals(CatalogSection.ACTIVITY, state.section)
            assertEquals(true, scene.tab("Занятия").config[SemanticsProperties.Selected])
            assertEquals(false, scene.tab("Упражнения").config[SemanticsProperties.Selected])
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun compactDoneCallsBack() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val scene = scene(
            state = buildState(chosen = setOf("row", "squat"), detailsOverride = chosenDetails),
            fired = fired,
            width = 844,
            height = 390,
        )
        try {
            val image = scene.frame(FRAME_NANO)
            assertTrue(
                image.isColor(LightBybbColors.primaryFill.toArgb(), 635..665, 67..73),
                "Compact Done button is not at the expected place",
            )
            scene.click(650f, 90f)
        } finally {
            scene.closeFrames()
        }
        assertTrue("back" in fired, "Back did not fire from the compact Done button: $fired")
    }

    @Test
    fun searchFieldKeepsFocusWhenHeightChanges() = withLocale(ru) {
        val fired = mutableListOf<String>()
        var focused = false
        val scene = focusScene(fired) { focused = it }
        try {
            scene.click(195f, 172f)
            scene.frame(FRAME_NANO)
            assertTrue(focused, "Search field did not take focus")
            scene.constraints = Constraints.fixed(390, 400)
            scene.frame(FRAME_NANO)
            scene.frame(FRAME_NANO)
            val resized = scene.frame(FRAME_NANO)
            assertTrue(focused, "Search field lost focus when the height changed")
            assertTrue(
                resized.isColor(LightBybbColors.field.toArgb(), 180..210, 80..100),
                "Search field did not move to the top in the compact layout",
            )
            assertTrue(focused, "Search field lost focus after the compact layout was drawn")
        } finally {
            scene.closeFrames()
        }
        // ImageComposeScene has no text input API, so the focus is checked through onFocusChanged.
    }

    private fun focusScene(
        fired: MutableList<String>,
        onFocus: (Boolean) -> Unit,
    ): ImageComposeScene = testScene(
        width = 390,
        height = 844,
        density = Density(1f),
    ) {
        BybbTheme(dark = false) {
            Box(modifier = Modifier.onFocusChanged { onFocus(it.hasFocus) }) {
                PickerScreen(
                    state = buildState(),
                    onBack = { fired += "back" },
                    onQuery = { fired += "query:$it" },
                    onSection = { fired += "section:$it" },
                    onGroup = { fired += "group:$it" },
                    onOpen = { fired += "open:$it" },
                    onToggle = { fired += "toggle:$it" },
                    onCreateOwn = { fired += "create" },
                )
            }
        }
    }.also { scene ->
        scene.frame(FRAME_NANO)
        scene.frame(FRAME_NANO)
    }

    private fun scene(
        state: PickerState,
        fired: MutableList<String>,
        width: Int = 390,
        height: Int = 844,
    ): ImageComposeScene = testScene(
        width = width,
        height = height,
        density = Density(1f),
    ) {
        BybbTheme(dark = false) {
            PickerScreen(
                state = state,
                onBack = { fired += "back" },
                onQuery = { fired += "query:$it" },
                onSection = { fired += "section:$it" },
                onGroup = { fired += "group:$it" },
                onOpen = { fired += "open:$it" },
                onToggle = { fired += "toggle:$it" },
                onCreateOwn = { fired += "create" },
            )
        }
    }.also { scene ->
        scene.frame(FRAME_NANO)
        scene.frame(FRAME_NANO)
    }

    private fun Image.isColor(color: Int, xRange: IntRange, yRange: IntRange): Boolean =
        Bitmap.makeFromImage(this).use { bitmap ->
            for (y in yRange) {
                for (x in xRange) {
                    if (bitmap.getColor(x, y) == color) return@use true
                }
            }
            false
        }

}
