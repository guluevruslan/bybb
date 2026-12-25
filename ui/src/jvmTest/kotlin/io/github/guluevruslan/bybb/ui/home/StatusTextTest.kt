package io.github.guluevruslan.bybb.ui.home

import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.onUiThread
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class StatusTextTest {
    private val today = LocalDate(2026, 12, 24)

    @Test
    fun statusTextRussian() {
        val expected = mapOf(
            ProgramStatus.Running to "Сейчас идёт",
            ProgramStatus.Planned(today, null) to "Сегодня",
            ProgramStatus.Planned(today, LocalTime(11, 0)) to "Сегодня в 11:00",
            ProgramStatus.Planned(LocalDate(2026, 12, 23), null) to "Сегодня",
            ProgramStatus.Planned(LocalDate(2026, 12, 23), LocalTime(9, 5)) to "Сегодня в 9:05",
            ProgramStatus.Planned(LocalDate(2026, 12, 25), null) to "Завтра",
            ProgramStatus.Planned(LocalDate(2026, 12, 26), null) to "В субботу",
            ProgramStatus.Planned(LocalDate(2026, 12, 26), LocalTime(11, 0)) to "В субботу в 11:00",
            ProgramStatus.Planned(LocalDate(2026, 12, 30), null) to "В среду",
            ProgramStatus.Planned(LocalDate(2026, 12, 31), null) to "31 декабря",
            ProgramStatus.Planned(LocalDate(2027, 1, 5), null) to "5 января",
            ProgramStatus.Last(today) to "Была сегодня",
            ProgramStatus.Last(LocalDate(2026, 12, 23)) to "Была вчера",
            ProgramStatus.Last(LocalDate(2026, 12, 20)) to "Была 20 декабря",
            ProgramStatus.Last(LocalDate(2025, 12, 31)) to "Была 31 декабря 2025",
            ProgramStatus.Never to "Ещё не было",
        )
        checkAll(Locale.forLanguageTag("ru"), expected)
    }

    @Test
    fun statusTextEnglish() {
        val expected = mapOf(
            ProgramStatus.Running to "In progress",
            ProgramStatus.Planned(today, null) to "Today",
            ProgramStatus.Planned(today, LocalTime(11, 0)) to "Today at 11:00",
            ProgramStatus.Planned(LocalDate(2026, 12, 23), null) to "Today",
            ProgramStatus.Planned(LocalDate(2026, 12, 23), LocalTime(9, 5)) to "Today at 9:05",
            ProgramStatus.Planned(LocalDate(2026, 12, 25), null) to "Tomorrow",
            ProgramStatus.Planned(LocalDate(2026, 12, 26), null) to "On Saturday",
            ProgramStatus.Planned(LocalDate(2026, 12, 26), LocalTime(11, 0)) to "On Saturday at 11:00",
            ProgramStatus.Planned(LocalDate(2026, 12, 30), null) to "On Wednesday",
            ProgramStatus.Planned(LocalDate(2026, 12, 31), null) to "December 31",
            ProgramStatus.Planned(LocalDate(2027, 1, 5), null) to "January 5",
            ProgramStatus.Last(today) to "Last today",
            ProgramStatus.Last(LocalDate(2026, 12, 23)) to "Last yesterday",
            ProgramStatus.Last(LocalDate(2026, 12, 20)) to "Last on December 20",
            ProgramStatus.Last(LocalDate(2025, 12, 31)) to "Last on December 31, 2025",
            ProgramStatus.Never to "Not done yet",
        )
        checkAll(Locale.ENGLISH, expected)
    }

    private fun checkAll(locale: Locale, expected: Map<ProgramStatus, String>) {
        withLocale(locale) {
            expected.forEach { (status, text) ->
                assertEquals(text, collect(status), "Wrong text for $status in $locale")
            }
        }
    }

    // Scenes must run on the AWT event thread, see onUiThread in Screens.kt.
    private fun collect(status: ProgramStatus): String = onUiThread {
        var result: String? = null
        val scene = testScene(width = 1, height = 1) {
            result = statusText(status, today)
        }
        try {
            scene.frame()
        } finally {
            scene.closeFrames()
        }
        requireNotNull(result) { "statusText did not run for $status" }
    }
}
