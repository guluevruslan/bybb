package io.github.guluevruslan.bybb.ui.program

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class ProgramTextTest {
    private val evening = LocalTime(19, 0)
    private val morning = LocalTime(11, 0)

    @Test
    fun countTextRussian() {
        val expected = listOf(
            Triple(0, 0, "Упражнений пока нет"),
            Triple(1, 0, "1 упражнение"),
            Triple(2, 0, "2 упражнения"),
            Triple(5, 0, "5 упражнений"),
            Triple(21, 0, "21 упражнение"),
            Triple(0, 1, "1 занятие"),
            Triple(0, 2, "2 занятия"),
            Triple(0, 5, "5 занятий"),
            Triple(0, 21, "21 занятие"),
            Triple(4, 1, "4 упражнения, 1 занятие"),
        )
        withLocale(Ru) {
            expected.forEach { (exercises, activities, text) ->
                assertEquals(text, collectCount(exercises, activities), "Wrong count for $exercises/$activities")
            }
        }
    }

    @Test
    fun countTextEnglish() {
        val expected = listOf(
            Triple(0, 0, "No exercises yet"),
            Triple(1, 0, "1 exercise"),
            Triple(2, 0, "2 exercises"),
            Triple(5, 0, "5 exercises"),
            Triple(21, 0, "21 exercises"),
            Triple(0, 1, "1 activity"),
            Triple(0, 2, "2 activities"),
            Triple(0, 5, "5 activities"),
            Triple(0, 21, "21 activities"),
            Triple(4, 1, "4 exercises, 1 activity"),
        )
        withLocale(Locale.ENGLISH) {
            expected.forEach { (exercises, activities, text) ->
                assertEquals(text, collectCount(exercises, activities), "Wrong count for $exercises/$activities")
            }
        }
    }

    @Test
    fun scheduleTextRussian() {
        val expected = mapOf(
            null to "Не задано",
            weekly(dayOnly(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY)) to "Вт, Сб",
            weekly(times(evening, DayOfWeek.TUESDAY, DayOfWeek.SATURDAY)) to "Вт, Сб в 19:00",
            weekly(different(evening to DayOfWeek.TUESDAY, morning to DayOfWeek.SATURDAY)) to "Вт 19:00, Сб 11:00",
            weekly(dayOnly(*DayOfWeek.entries.toTypedArray())) to "Каждый день",
            weekly(times(evening, *DayOfWeek.entries.toTypedArray())) to "Каждый день в 19:00",
            everyDays(1, null) to "Каждый день",
            everyDays(1, evening) to "Каждый день в 19:00",
            everyDays(2, null) to "Через день",
            everyDays(2, evening) to "Через день в 19:00",
            everyDays(3, null) to "Каждые 3 дня",
            everyDays(3, evening) to "Каждые 3 дня в 19:00",
            everyDays(5, null) to "Каждые 5 дней",
            everyDays(21, null) to "Каждый 21 день",
            monthly(setOf(15, 1), null) to "Каждый месяц: 1, 15",
            monthly(setOf(15, 1), evening) to "Каждый месяц: 1, 15 в 19:00",
        )
        withLocale(Ru) {
            expected.forEach { (schedule, text) ->
                assertEquals(text, collectSchedule(schedule), "Wrong schedule for $schedule")
            }
        }
    }

    @Test
    fun scheduleTextEnglish() {
        val expected = mapOf(
            null to "Not set",
            weekly(dayOnly(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY)) to "Tue, Sat",
            weekly(times(evening, DayOfWeek.TUESDAY, DayOfWeek.SATURDAY)) to "Tue, Sat at 19:00",
            weekly(different(evening to DayOfWeek.TUESDAY, morning to DayOfWeek.SATURDAY)) to "Tue 19:00, Sat 11:00",
            weekly(dayOnly(*DayOfWeek.entries.toTypedArray())) to "Every day",
            weekly(times(evening, *DayOfWeek.entries.toTypedArray())) to "Every day at 19:00",
            everyDays(1, null) to "Every day",
            everyDays(1, evening) to "Every day at 19:00",
            everyDays(2, null) to "Every other day",
            everyDays(2, evening) to "Every other day at 19:00",
            everyDays(3, null) to "Every 3 days",
            everyDays(3, evening) to "Every 3 days at 19:00",
            everyDays(5, null) to "Every 5 days",
            everyDays(21, null) to "Every 21 days",
            monthly(setOf(15, 1), null) to "Every month: 1, 15",
            monthly(setOf(15, 1), evening) to "Every month: 1, 15 at 19:00",
        )
        withLocale(Locale.ENGLISH) {
            expected.forEach { (schedule, text) ->
                assertEquals(text, collectSchedule(schedule), "Wrong schedule for $schedule")
            }
        }
    }

    private fun weekly(days: Map<DayOfWeek, LocalTime?>): Schedule = Schedule(Repeat.Weekly(days))

    private fun everyDays(n: Int, time: LocalTime?): Schedule = Schedule(Repeat.EveryDays(n, time))

    private fun monthly(dates: Set<Int>, time: LocalTime?): Schedule = Schedule(Repeat.Monthly(dates, time))

    private fun dayOnly(vararg days: DayOfWeek): Map<DayOfWeek, LocalTime?> =
        days.associateWith { null }

    private fun times(time: LocalTime, vararg days: DayOfWeek): Map<DayOfWeek, LocalTime?> =
        days.associateWith { time }

    private fun different(vararg days: Pair<LocalTime, DayOfWeek>): Map<DayOfWeek, LocalTime?> =
        days.associate { (time, day) -> day to time }

    private fun collectCount(exercises: Int, activities: Int): String =
        collect { countText(exercises, activities) }

    private fun collectSchedule(schedule: Schedule?): String =
        collect { scheduleText(schedule) }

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

    private companion object {
        val Ru: Locale = Locale.forLanguageTag("ru")
    }
}
