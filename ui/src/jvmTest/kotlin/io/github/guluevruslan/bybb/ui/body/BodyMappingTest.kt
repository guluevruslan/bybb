package io.github.guluevruslan.bybb.ui.body

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPair
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.LocalDate
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BodyMappingTest {
    private val ru = Locale.forLanguageTag("ru")
    private val en = Locale.ENGLISH
    private val today = LocalDate(2026, 12, 22)

    private fun record(metric: BodyMetric, day: LocalDate, value: Int) =
        BodyRecord(metric = metric, day = day, value = value)

    private fun mapped(
        profile: BodyProfile = BodyProfile(),
        records: List<BodyRecord> = emptyList(),
        today: LocalDate = this.today,
        locale: Locale = ru,
        separator: Char = ',',
    ): BodyPartState = withLocale(locale) { collect { bodyState(profile, records, today, separator) } }

    private fun <T> collect(content: @Composable () -> T): T {
        var result: T? = null
        var called = false
        val scene = testScene(width = 1, height = 1) {
            BybbTheme(dark = false) {
                result = content()
                called = true
            }
        }
        try {
            scene.frame()
        } finally {
            scene.closeFrames()
        }
        check(called) { "Content was not composed" }
        return result as T
    }

    @Test
    fun emptyProfileAndRecords() {
        val state = mapped()
        assertEquals("Пол", state.sex.title)
        assertEquals("По желанию", state.sex.subtitle)
        assertEquals("Указать", state.sex.value)
        assertTrue(state.sex.link)

        assertEquals("Дата рождения", state.birthDate.title)
        assertEquals("Возраст нужен для расчёта нормы", state.birthDate.subtitle)
        assertEquals("Указать", state.birthDate.value)
        assertTrue(state.birthDate.link)

        assertEquals("Рост", state.height.title)
        assertEquals("", state.height.subtitle)
        assertEquals("Указать", state.height.value)
        assertTrue(state.height.link)

        assertEquals("Вес", state.weight.title)
        assertEquals("", state.weight.subtitle)
        assertEquals("Добавить", state.weight.value)
        assertTrue(state.weight.link)

        assertTrue(state.compositionEmpty)
        assertTrue(state.girthEmpty)
        assertTrue(state.composition.isEmpty())
        assertTrue(state.girth.isEmpty())
    }

    @Test
    fun fullProfileShowsValuesAndAge() {
        val profile = BodyProfile(
            sex = Sex.FEMALE,
            birthDate = LocalDate(1996, 3, 14),
            heightMillimetres = 1680,
        )
        val state = mapped(profile = profile)
        assertEquals("Женский", state.sex.value)
        assertFalse(state.sex.link)
        assertEquals("По желанию", state.sex.subtitle)

        assertEquals("30 лет", state.birthDate.value)
        assertEquals("14 марта 1996", state.birthDate.subtitle)
        assertFalse(state.birthDate.link)

        assertEquals("168 см", state.height.value)
        assertEquals("", state.height.subtitle)
        assertFalse(state.height.link)
    }

    @Test
    fun agesInBothLanguages() {
        val oneYear = BodyProfile(birthDate = LocalDate(2025, 12, 22))
        val twoYears = BodyProfile(birthDate = LocalDate(2024, 12, 22))
        val fiveYears = BodyProfile(birthDate = LocalDate(2021, 12, 22))
        assertEquals("1 год", mapped(profile = oneYear).birthDate.value)
        assertEquals("2 года", mapped(profile = twoYears).birthDate.value)
        assertEquals("5 лет", mapped(profile = fiveYears).birthDate.value)

        assertEquals("1 year", mapped(profile = oneYear, locale = en).birthDate.value)
        assertEquals("2 years", mapped(profile = twoYears, locale = en).birthDate.value)
        assertEquals("5 years", mapped(profile = fiveYears, locale = en).birthDate.value)
    }

    @Test
    fun weightSubtitleShowsChangeOnlyWithTwoDifferentRecords() {
        val day = LocalDate(2026, 12, 19)
        val single = mapped(
            records = listOf(record(BodyMetric.WEIGHT, day, 68_000)),
        ).weight
        assertEquals("68 кг", single.value)
        assertEquals("19 декабря", single.subtitle)
        assertFalse(single.link)

        val changed = mapped(
            records = listOf(
                record(BodyMetric.WEIGHT, LocalDate(2026, 12, 1), 68_400),
                record(BodyMetric.WEIGHT, day, 68_000),
            ),
        ).weight
        assertEquals("68 кг", changed.value)
        assertEquals("19 декабря, −0,4", changed.subtitle)

        val grown = mapped(
            records = listOf(
                record(BodyMetric.WEIGHT, LocalDate(2026, 12, 1), 68_000),
                record(BodyMetric.WEIGHT, day, 68_400),
            ),
        ).weight
        assertEquals("68,4 кг", grown.value)
        assertEquals("19 декабря, +0,4", grown.subtitle)

        val same = mapped(
            records = listOf(
                record(BodyMetric.WEIGHT, LocalDate(2026, 12, 1), 68_000),
                record(BodyMetric.WEIGHT, day, 68_000),
            ),
        ).weight
        assertEquals("19 декабря", same.subtitle)
    }

    @Test
    fun compositionRowsKeepOrderAndChanges() {
        val day = LocalDate(2026, 12, 19)
        val state = mapped(
            records = listOf(
                record(BodyMetric.MUSCLE, day, 27_400),
                record(BodyMetric.FAT, LocalDate(2026, 12, 1), 260),
                record(BodyMetric.FAT, day, 250),
                record(BodyMetric.WATER, day, 520),
            ),
        )
        assertFalse(state.compositionEmpty)
        assertEquals(listOf("Жир", "Вода", "Мышцы"), state.composition.map { it.title })
        assertEquals("25 %", state.composition[0].value)
        assertEquals("19 декабря, −1", state.composition[0].subtitle)
        assertEquals("52 %", state.composition[1].value)
        assertEquals("19 декабря", state.composition[1].subtitle)
        assertEquals("27,4 кг", state.composition[2].value)
        assertEquals("19 декабря", state.composition[2].subtitle)
        assertTrue(state.composition.none { it.link })
    }

    @Test
    fun girthRowsShowPairsAndMissingSides() {
        val day = LocalDate(2026, 12, 19)
        val state = mapped(
            records = listOf(
                record(BodyMetric.NECK, day, 330),
                record(BodyMetric.BICEPS_RIGHT, day, 295),
                record(BodyMetric.BICEPS_LEFT, day, 290),
                record(BodyMetric.THIGH_LEFT, LocalDate(2026, 12, 20), 560),
                record(BodyMetric.CALF_RIGHT, day, 365),
                record(BodyMetric.CALF_LEFT, day, 365),
            ),
        )
        assertFalse(state.girthEmpty)
        assertEquals(
            listOf("Шея", "Бицепс", "Бедро", "Икроножная"),
            state.girth.map { it.title },
        )
        assertEquals("33 см", state.girth[0].value)
        assertEquals("19 декабря", state.girth[0].subtitle)

        assertEquals("29,5 / 29 см", state.girth[1].value)
        assertEquals("19 декабря, справа и слева", state.girth[1].subtitle)

        assertEquals("– / 56 см", state.girth[2].value)
        assertEquals("20 декабря, справа и слева", state.girth[2].subtitle)

        assertEquals("36,5 / 36,5 см", state.girth[3].value)
        assertEquals("19 декабря, справа и слева", state.girth[3].subtitle)
    }

    @Test
    fun pairValueTextHandlesMissingSides() {
        assertEquals("29,5 / 29", pairValueText(295, 290, BodyPair.BICEPS, ','))
        assertEquals("29,5 / –", pairValueText(295, null, BodyPair.BICEPS, ','))
        assertEquals("– / 29", pairValueText(null, 290, BodyPair.BICEPS, ','))
        assertEquals("29.5 / 29", pairValueText(295, 290, BodyPair.BICEPS, '.'))
    }

    @Test
    fun englishLabels() {
        val profile = BodyProfile(
            sex = Sex.MALE,
            birthDate = LocalDate(1996, 3, 14),
            heightMillimetres = 1680,
        )
        val records = listOf(
            record(BodyMetric.WEIGHT, LocalDate(2026, 12, 19), 68_000),
            record(BodyMetric.FAT, LocalDate(2026, 12, 19), 250),
            record(BodyMetric.BICEPS_RIGHT, LocalDate(2026, 12, 19), 295),
        )
        val state = mapped(profile = profile, records = records, locale = en, separator = '.')
        assertEquals("Sex", state.sex.title)
        assertEquals("Optional", state.sex.subtitle)
        assertEquals("Male", state.sex.value)
        assertEquals("Date of birth", state.birthDate.title)
        assertEquals("March 14, 1996", state.birthDate.subtitle)
        assertEquals("30 years", state.birthDate.value)
        assertEquals("Height", state.height.title)
        assertEquals("168 cm", state.height.value)
        assertEquals("Weight", state.weight.title)
        assertEquals("68 kg", state.weight.value)
        assertEquals("December 19", state.weight.subtitle)
        assertEquals("Fat", state.composition.single().title)
        assertEquals("25 %", state.composition.single().value)
        assertEquals("Biceps", state.girth.single().title)
        assertEquals("29.5 / – cm", state.girth.single().value)
        assertEquals("December 19, right and left", state.girth.single().subtitle)

        val empty = mapped(locale = en)
        assertEquals("Set", empty.sex.value)
        assertEquals("Age is needed to calculate the norm", empty.birthDate.subtitle)
        assertEquals("Add", empty.weight.value)
    }

    @Test
    fun heightFormattingAndParsing() {
        assertEquals("168", formatHeight(1680, ','))
        assertEquals("168,5", formatHeight(1685, ','))
        assertEquals("168.5", formatHeight(1685, '.'))
        assertEquals(1680, parseHeightMillimetres("168"))
        assertEquals(1685, parseHeightMillimetres("168,5"))
        assertEquals(1685, parseHeightMillimetres("168.5"))
        assertEquals(800, parseHeightMillimetres("80"))
        assertNull(parseHeightMillimetres(""))
        assertNull(parseHeightMillimetres("abc"))
        assertNull(parseHeightMillimetres("168,55"))
        assertNull(parseHeightMillimetres("168,5,1"))
        assertEquals("168,5", cleanHeightText("1a6b8,5"))
        assertEquals("168.5", cleanHeightText("168.5.2"))
    }

    @Test
    fun signedChangeTextFormatting() {
        assertNull(signedChangeText(null, BodyMetric.WEIGHT, ','))
        assertNull(signedChangeText(0, BodyMetric.WEIGHT, ','))
        assertEquals("+0,4", signedChangeText(400, BodyMetric.WEIGHT, ','))
        assertEquals("−0,4", signedChangeText(-400, BodyMetric.WEIGHT, ','))
        assertEquals("−1", signedChangeText(-10, BodyMetric.FAT, ','))
        assertEquals("+1,5", signedChangeText(15, BodyMetric.NECK, ','))

        // Pounds convert the exact difference in grams, not the shown numbers.
        assertEquals("+0,9", signedChangeText(400, BodyMetric.WEIGHT, ',', WeightUnit.LB))
        assertEquals("−0,9", signedChangeText(-400, BodyMetric.WEIGHT, ',', WeightUnit.LB))
        assertEquals("−1", signedChangeText(-454, BodyMetric.WEIGHT, ',', WeightUnit.LB))
        assertEquals("+0,1", signedChangeText(45, BodyMetric.WEIGHT, ',', WeightUnit.LB))
        // Percent ignores the unit.
        assertEquals("−1", signedChangeText(-10, BodyMetric.FAT, ',', WeightUnit.LB))
    }

    @Test
    fun birthDateTextPadsDayAndMonth() {
        assertEquals("14.03.1996", birthDateText(LocalDate(1996, 3, 14)))
        assertEquals("05.11.2001", birthDateText(LocalDate(2001, 11, 5)))
    }
}
