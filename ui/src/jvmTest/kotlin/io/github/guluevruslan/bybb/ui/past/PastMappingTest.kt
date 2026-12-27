package io.github.guluevruslan.bybb.ui.past

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.log.LogDraft
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class PastMappingTest {
    private val ru = Locale.forLanguageTag("ru")
    private val en = Locale.ENGLISH
    private val startedAt = Instant.parse("2026-12-24T18:00:00Z")
    private val today = LocalDate(2026, 12, 26)
    private val library = ExerciseLibrary()

    private fun set(
        id: String,
        weightGrams: Int? = null,
        reps: Int? = null,
        seconds: Int? = null,
        meters: Int? = null,
        warmUp: Boolean = false,
    ) = WorkoutSet(id, SetValues(weightGrams, reps, seconds, meters), warmUp)

    private fun item(
        id: String,
        exerciseId: String,
        sets: List<WorkoutSet> = emptyList(),
    ) = WorkoutItem(
        id = id,
        exerciseId = exerciseId,
        restSeconds = null,
        weightStepGrams = null,
        prepSeconds = null,
        plannedMinutes = null,
        done = true,
        sets = sets,
        last = null,
    )

    private fun finished(items: List<WorkoutItem>) = FinishedWorkout(
        id = "w1",
        programId = null,
        name = "Спина",
        color = ProgramColor.MAIN.first(),
        startedAt = startedAt,
        finishedAt = startedAt + 61.minutes,
        offset = UtcOffset(seconds = 10_800),
        note = "",
        items = items,
    )

    private val workout = finished(
        listOf(
            item(
                "i-row",
                "row",
                listOf(
                    set("s0", weightGrams = 40_000, reps = 10, warmUp = true),
                    set("s1", weightGrams = 60_000, reps = 8),
                    set("s2", weightGrams = 30_000, reps = 10, warmUp = true),
                    set("s3", weightGrams = 62_500, reps = 5),
                ),
            ),
            item("i-pullup", "pullup"),
            item(
                "i-yoga",
                "yoga",
                listOf(set("s4", seconds = 1800)),
            ),
            item("i-stretch", "stretch"),
            item(
                "i-missing",
                "missing",
                listOf(set("s5", weightGrams = 10_000, reps = 5)),
            ),
        ),
    )

    private class Box<T>(val value: T)

    private fun <T> collect(locale: Locale = ru, content: @Composable () -> T): T {
        var box: Box<T>? = null
        withLocale(locale) {
            val scene = testScene(width = 1, height = 1) {
                box = Box(content())
            }
            try {
                scene.frame()
            } finally {
                scene.closeFrames()
            }
        }
        return requireNotNull(box).value
    }

    @Test
    fun mapsSetsWithWarmUpsItemsWithoutSetsActivitiesAndUnknownIds() {
        val state = collect {
            editPastState(workout, library, language = "ru", today = today)
        }
        assertEquals("Спина, 24 декабря", state.subtitle)
        assertEquals("Длительность", state.durationTitle)
        assertEquals("61 минута", state.durationText)
        assertEquals(
            listOf("i-row", "i-pullup", "i-yoga", "i-stretch", "i-missing"),
            state.items.map { it.itemId },
        )
        val row = state.items[0]
        assertEquals("Тяга штанги в наклоне", row.name)
        assertFalse(row.activity)
        assertTrue(row.addSet)
        assertEquals("Подход", row.addText)
        assertEquals("Тяга штанги в наклоне: добавить подход", row.addDescription)
        assertEquals(
            listOf(
                "Тяга штанги в наклоне, разминка: исправить",
                "Тяга штанги в наклоне, подход 1: исправить",
                "Тяга штанги в наклоне, разминка: исправить",
                "Тяга штанги в наклоне, подход 2: исправить",
            ),
            row.sets.map { it.description },
        )
        assertEquals(
            listOf("40×10", "60×8", "30×10", "62,5×5"),
            row.sets.map { it.text },
        )
        assertEquals(listOf(true, false, true, false), row.sets.map { it.warmUp })
        assertEquals(listOf("s0", "s1", "s2", "s3"), row.sets.map { it.setId })

        val pullup = state.items[1]
        assertEquals("Подтягивания", pullup.name)
        assertTrue(pullup.sets.isEmpty())
        assertTrue(pullup.addSet)
        assertEquals("Подтягивания: добавить подход", pullup.addDescription)

        val yoga = state.items[2]
        assertEquals("Йога", yoga.name)
        assertTrue(yoga.activity)
        assertEquals(listOf("30 минут"), yoga.sets.map { it.text })
        assertEquals(
            listOf("Йога, подход 1: исправить"),
            yoga.sets.map { it.description },
        )
        assertFalse(yoga.addSet)

        val stretch = state.items[3]
        assertEquals("Растяжка", stretch.name)
        assertTrue(stretch.activity)
        assertTrue(stretch.sets.isEmpty())
        assertTrue(stretch.addSet)
        assertEquals("Время", stretch.addText)
        assertEquals("Растяжка: добавить время", stretch.addDescription)

        val unknown = state.items[4]
        assertEquals("Неизвестное упражнение", unknown.name)
        assertEquals("missing", unknown.exerciseId)
        assertFalse(unknown.activity)
        assertFalse(unknown.addSet)
        assertEquals(listOf("10×5"), unknown.sets.map { it.text })
        assertEquals(listOf(""), unknown.sets.map { it.description })
    }

    @Test
    fun unknownExerciseKindFollowsItsSets() {
        val onlyUnknown = finished(
            listOf(
                item("i-weight", "missing-weight", listOf(set("sw", weightGrams = 60_000, reps = 8))),
                item("i-reps", "missing-reps", listOf(set("sr", reps = 12))),
                item("i-time", "missing-time", listOf(set("st", seconds = 45))),
                item("i-dist", "missing-dist", listOf(set("sd", meters = 500, seconds = 130))),
                item("i-empty", "missing-empty"),
            ),
        )
        val state = collect {
            editPastState(onlyUnknown, library, language = "ru", today = today)
        }
        assertEquals(
            listOf(
                "60×8",
                "12",
                "0:45",
                "500 м за 2:10",
            ),
            state.items.take(4).map { row -> row.sets.single().text },
        )
        assertEquals(
            listOf("Неизвестное упражнение"),
            state.items.map { it.name }.distinct(),
        )
        assertTrue(state.items.all { !it.activity })
        assertTrue(state.items.all { !it.addSet })
        assertTrue(state.items.all { row -> row.sets.all { it.description.isEmpty() } })
        assertTrue(state.items.last().sets.isEmpty())
    }

    @Test
    fun mapsEnglishLabels() {
        val state = collect(en) {
            editPastState(
                workout.copy(name = "Back"),
                library,
                language = "en",
                today = today,
            )
        }
        assertEquals("Back, December 24", state.subtitle)
        assertEquals("Duration", state.durationTitle)
        assertEquals("61 minutes", state.durationText)
        val row = state.items[0]
        assertEquals("Bent-over barbell row", row.name)
        assertEquals(
            listOf(
                "Bent-over barbell row, warm-up: correct",
                "Bent-over barbell row, set 1: correct",
                "Bent-over barbell row, warm-up: correct",
                "Bent-over barbell row, set 2: correct",
            ),
            row.sets.map { it.description },
        )
        assertEquals("Bent-over barbell row: add a set", row.addDescription)
        assertEquals("Set", row.addText)
        val pullup = state.items[1]
        assertEquals("Pull-up", pullup.name)
        assertEquals("Pull-up: add a set", pullup.addDescription)
        val stretch = state.items[3]
        assertEquals("Time", stretch.addText)
        assertEquals("Stretching: add time", stretch.addDescription)
    }

    @Test
    fun sheetTitlesSubtitlesButtonsAndDeleteFollowTheTarget() {
        val duration = collect {
            pastSheetState(
                workout,
                library,
                "ru",
                PastTarget.Duration,
                LogDraft("w1", SetKind.REPS, null, SetValues(), minutes = MinutesDraft.of(61)),
            )
        }
        assertEquals("Длительность тренировки", duration?.title)
        assertNull(duration?.subtitle)
        assertFalse(duration!!.canWarmUp)
        assertFalse(duration.canDelete)
        assertNull(duration.deleteText)
        assertEquals("Сохранить", duration.saveText)

        val existing = collect {
            pastSheetState(
                workout,
                library,
                "ru",
                PastTarget.Set("i-row", "s3"),
                LogDraft(
                    itemId = "i-row",
                    kind = SetKind.WEIGHT_REPS,
                    weightStepGrams = null,
                    values = SetValues(weightGrams = 62_500, reps = 5),
                ),
            )
        }
        assertEquals("Тяга штанги в наклоне", existing?.title)
        assertEquals("Подход 2", existing?.subtitle)
        assertTrue(existing!!.canWarmUp)
        assertTrue(existing.canDelete)
        assertEquals("Удалить подход", existing.deleteText)
        assertEquals("Сохранить", existing.saveText)

        val warmUp = collect {
            pastSheetState(
                workout,
                library,
                "ru",
                PastTarget.Set("i-row", "s2"),
                LogDraft(
                    itemId = "i-row",
                    kind = SetKind.WEIGHT_REPS,
                    weightStepGrams = null,
                    values = SetValues(weightGrams = 30_000, reps = 10),
                    warmUp = true,
                ),
            )
        }
        assertEquals("Разминка", warmUp?.subtitle)

        val toggled = collect {
            pastSheetState(
                workout,
                library,
                "ru",
                PastTarget.Set("i-row", "s3"),
                LogDraft(
                    itemId = "i-row",
                    kind = SetKind.WEIGHT_REPS,
                    weightStepGrams = null,
                    values = SetValues(weightGrams = 62_500, reps = 5),
                    warmUp = true,
                ),
            )
        }
        assertEquals("Разминка", toggled?.subtitle)

        val fresh = collect {
            pastSheetState(
                workout,
                library,
                "ru",
                PastTarget.Set("i-pullup", null),
                LogDraft(
                    itemId = "i-pullup",
                    kind = SetKind.REPS,
                    weightStepGrams = null,
                    values = SetValues(reps = 10),
                ),
            )
        }
        assertEquals("Новый подход", fresh?.subtitle)
        assertEquals("Добавить", fresh?.saveText)
        assertFalse(fresh!!.canDelete)
        assertNull(fresh.deleteText)

        val activity = collect {
            pastSheetState(
                workout,
                library,
                "ru",
                PastTarget.Activity("i-yoga"),
                LogDraft(
                    itemId = "i-yoga",
                    kind = SetKind.TIME,
                    weightStepGrams = null,
                    values = SetValues(),
                    minutes = MinutesDraft.of(30),
                ),
            )
        }
        assertEquals("Йога", activity?.title)
        assertEquals("Время занятия", activity?.subtitle)
        assertFalse(activity!!.canWarmUp)
        assertTrue(activity.canDelete)
        assertEquals("Удалить занятие", activity.deleteText)
        assertEquals("Сохранить", activity.saveText)

        val freshActivity = collect {
            pastSheetState(
                workout,
                library,
                "ru",
                PastTarget.Activity("i-stretch"),
                LogDraft(
                    itemId = "i-stretch",
                    kind = SetKind.TIME,
                    weightStepGrams = null,
                    values = SetValues(),
                    minutes = MinutesDraft.of(30),
                ),
            )
        }
        assertFalse(freshActivity!!.canDelete)
        assertNull(freshActivity.deleteText)

        val missing = collect {
            pastSheetState(
                workout,
                library,
                "ru",
                PastTarget.Set("i-missing", null),
                LogDraft(
                    itemId = "i-missing",
                    kind = SetKind.REPS,
                    weightStepGrams = null,
                    values = SetValues(reps = 10),
                ),
            )
        }
        assertNull(missing)
    }

    @Test
    fun activityMinutesRoundLikeSetTextAndAtLeastOne() {
        assertEquals(1, activityMinutes(0))
        assertEquals(1, activityMinutes(25))
        assertEquals(1, activityMinutes(30))
        assertEquals(1, activityMinutes(60))
        assertEquals(1, activityMinutes(62))
        assertEquals(1, activityMinutes(89))
        assertEquals(2, activityMinutes(90))
        assertEquals(30, activityMinutes(1800))
    }
}
