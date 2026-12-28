package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class WorkoutTextTest {
    private val ru = Locale.forLanguageTag("ru")
    private val en = Locale.ENGLISH

    private fun weight(grams: Int, reps: Int, id: String = "s", warmUp: Boolean = false) =
        WorkoutSet(id = id, values = SetValues(weightGrams = grams, reps = reps), warmUp = warmUp)

    private fun reps(reps: Int, id: String = "s", warmUp: Boolean = false) =
        WorkoutSet(id = id, values = SetValues(reps = reps), warmUp = warmUp)

    private fun time(seconds: Int, id: String = "s", warmUp: Boolean = false) =
        WorkoutSet(id = id, values = SetValues(seconds = seconds), warmUp = warmUp)

    private fun distance(meters: Int, seconds: Int, id: String = "s", warmUp: Boolean = false) =
        WorkoutSet(id = id, values = SetValues(meters = meters, seconds = seconds), warmUp = warmUp)

    private fun collect(content: @Composable () -> String): String {
        var result: String? = null
        val scene = testScene(width = 1, height = 1) {
            result = content()
        }
        try {
            scene.frame()
        } finally {
            scene.closeFrames()
        }
        return requireNotNull(result) { "Composable did not run" }
    }

    private fun setText(expression: @Composable () -> String, locale: Locale): String =
        withLocale(locale) { collect(expression) }

    @Test
    fun setTextAllKindsRussian() {
        assertEquals("60×8", setText({ setText(SetKind.WEIGHT_REPS, SetValues(weightGrams = 60_000, reps = 8)) }, ru))
        assertEquals("62,5×8", setText({ setText(SetKind.WEIGHT_REPS, SetValues(weightGrams = 62_500, reps = 8)) }, ru))
        assertEquals("12", setText({ setText(SetKind.REPS, SetValues(reps = 12)) }, ru))
        assertEquals("1:15", setText({ setText(SetKind.TIME, SetValues(seconds = 75)) }, ru))
        assertEquals(
            "500 м за 2:10",
            setText({ setText(SetKind.DISTANCE_TIME, SetValues(meters = 500, seconds = 130)) }, ru),
        )
        assertEquals(
            "1,5 км за 2:10",
            setText({ setText(SetKind.DISTANCE_TIME, SetValues(meters = 1500, seconds = 130)) }, ru),
        )
        assertEquals(
            "1 км за 2:10",
            setText({ setText(SetKind.DISTANCE_TIME, SetValues(meters = 1000, seconds = 130)) }, ru),
        )
        assertEquals(
            "1,25 км за 2:10",
            setText({ setText(SetKind.DISTANCE_TIME, SetValues(meters = 1250, seconds = 130)) }, ru),
        )
        assertEquals("40 с", setText({ setText(SetKind.TIME, SetValues(seconds = 40), activity = true) }, ru))
        assertEquals("59 с", setText({ setText(SetKind.TIME, SetValues(seconds = 59), activity = true) }, ru))
        assertEquals("35 минут", setText({ setText(SetKind.TIME, SetValues(seconds = 2100), activity = true) }, ru))
        assertEquals("2 минуты", setText({ setText(SetKind.TIME, SetValues(seconds = 90), activity = true) }, ru))
    }

    @Test
    fun setTextAllKindsEnglish() {
        assertEquals("60×8", setText({ setText(SetKind.WEIGHT_REPS, SetValues(weightGrams = 60_000, reps = 8)) }, en))
        assertEquals("62.5×8", setText({ setText(SetKind.WEIGHT_REPS, SetValues(weightGrams = 62_500, reps = 8)) }, en))
        assertEquals("12", setText({ setText(SetKind.REPS, SetValues(reps = 12)) }, en))
        assertEquals("1:15", setText({ setText(SetKind.TIME, SetValues(seconds = 75)) }, en))
        assertEquals(
            "500 m in 2:10",
            setText({ setText(SetKind.DISTANCE_TIME, SetValues(meters = 500, seconds = 130)) }, en),
        )
        assertEquals(
            "1.5 km in 2:10",
            setText({ setText(SetKind.DISTANCE_TIME, SetValues(meters = 1500, seconds = 130)) }, en),
        )
        assertEquals(
            "1 km in 2:10",
            setText({ setText(SetKind.DISTANCE_TIME, SetValues(meters = 1000, seconds = 130)) }, en),
        )
        assertEquals("40 s", setText({ setText(SetKind.TIME, SetValues(seconds = 40), activity = true) }, en))
        assertEquals("35 minutes", setText({ setText(SetKind.TIME, SetValues(seconds = 2100), activity = true) }, en))
    }

    @Test
    fun resultTextWorkingSetsOnlyJoined() {
        val sets = listOf(
            weight(50_000, 10, "warm", warmUp = true),
            weight(60_000, 8, "s1"),
            weight(60_000, 10, "s2"),
        )
        assertEquals(
            "60×8, 60×10",
            setText({ resultText(SetKind.WEIGHT_REPS, sets) }, ru),
        )
        assertEquals(
            "60×8, 60×10",
            setText({ resultText(SetKind.WEIGHT_REPS, sets) }, en),
        )
        assertEquals(
            "1:15, 1:30",
            setText({ resultText(SetKind.TIME, listOf(time(75), time(90))) }, ru),
        )
        assertEquals(
            "40 с, 35 минут",
            setText({ resultText(SetKind.TIME, listOf(time(40), time(2100)), activity = true) }, ru),
        )
        assertEquals("", setText({ resultText(SetKind.WEIGHT_REPS, listOf(weight(60_000, 8, warmUp = true))) }, ru))
    }

    @Test
    fun resultTextRepsRussianPlurals() {
        assertEquals("21 повтор", setText({ resultText(SetKind.REPS, listOf(reps(21))) }, ru))
        assertEquals("12, 10, 1 повтор", setText({ resultText(SetKind.REPS, listOf(reps(12), reps(10), reps(1))) }, ru))
        assertEquals(
            "12, 10, 2 повтора",
            setText({ resultText(SetKind.REPS, listOf(reps(12), reps(10), reps(2))) }, ru),
        )
        assertEquals(
            "12, 10, 5 повторов",
            setText({ resultText(SetKind.REPS, listOf(reps(12), reps(10), reps(5))) }, ru),
        )
        assertEquals(
            "12, 10, 21 повтор",
            setText({ resultText(SetKind.REPS, listOf(reps(12), reps(10), reps(21))) }, ru),
        )
        assertEquals("12 повторов", setText({ resultText(SetKind.REPS, listOf(reps(12))) }, ru))
    }

    @Test
    fun resultTextRepsEnglishPlurals() {
        assertEquals("1 rep", setText({ resultText(SetKind.REPS, listOf(reps(1))) }, en))
        assertEquals("12, 10, 1 rep", setText({ resultText(SetKind.REPS, listOf(reps(12), reps(10), reps(1))) }, en))
        assertEquals("12, 10, 2 reps", setText({ resultText(SetKind.REPS, listOf(reps(12), reps(10), reps(2))) }, en))
        assertEquals("12, 10, 5 reps", setText({ resultText(SetKind.REPS, listOf(reps(12), reps(10), reps(5))) }, en))
        assertEquals("12, 10, 21 reps", setText({ resultText(SetKind.REPS, listOf(reps(12), reps(10), reps(21))) }, en))
        assertEquals("12 reps", setText({ resultText(SetKind.REPS, listOf(reps(12))) }, en))
    }

    @Test
    fun resultTextEqualDistancesShareTheDistance() {
        val sets = listOf(distance(500, 130, "s1"), distance(500, 125, "s2"))
        assertEquals(
            "500 м за 2:10, 2:05",
            setText({ resultText(SetKind.DISTANCE_TIME, sets) }, ru),
        )
        assertEquals(
            "500 m in 2:10, 2:05",
            setText({ resultText(SetKind.DISTANCE_TIME, sets) }, en),
        )
        val far = listOf(distance(1500, 600, "s1"), distance(1500, 590, "s2"))
        assertEquals(
            "1,5 км за 10:00, 9:50",
            setText({ resultText(SetKind.DISTANCE_TIME, far) }, ru),
        )
    }

    @Test
    fun resultTextDifferentDistancesRepeatEachDistance() {
        val sets = listOf(distance(500, 130, "s1"), distance(1000, 300, "s2"))
        assertEquals(
            "500 м за 2:10, 1 км за 5:00",
            setText({ resultText(SetKind.DISTANCE_TIME, sets) }, ru),
        )
        assertEquals(
            "500 m in 2:10, 1 km in 5:00",
            setText({ resultText(SetKind.DISTANCE_TIME, sets) }, en),
        )
    }
}
