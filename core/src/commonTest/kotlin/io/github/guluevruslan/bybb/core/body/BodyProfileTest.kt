package io.github.guluevruslan.bybb.core.body

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BodyProfileTest {
    @Test
    fun ageCountsFullYearsOnTheBirthday() {
        val birth = LocalDate(1996, 3, 14)
        assertEquals(29, age(birth, LocalDate(2026, 3, 13)))
        assertEquals(30, age(birth, LocalDate(2026, 3, 14)))
        assertEquals(30, age(birth, LocalDate(2026, 3, 15)))
        assertEquals(0, age(birth, LocalDate(1996, 3, 14)))
        assertEquals(0, age(birth, LocalDate(1996, 12, 31)))
        assertEquals(29, age(birth, LocalDate(2025, 12, 31)))
    }

    @Test
    fun leapDayBirthdayIsFirstOfMarchInACommonYear() {
        val birth = LocalDate(2000, 2, 29)
        assertEquals(20, age(birth, LocalDate(2021, 2, 28)))
        assertEquals(21, age(birth, LocalDate(2021, 3, 1)))
        assertEquals(23, age(birth, LocalDate(2024, 2, 28)))
        assertEquals(24, age(birth, LocalDate(2024, 2, 29)))
        assertEquals(24, age(birth, LocalDate(2025, 2, 28)))
        assertEquals(25, age(birth, LocalDate(2025, 3, 1)))
    }

    @Test
    fun heightIsValidBetween80And250Centimetres() {
        assertTrue(isValidHeight(800))
        assertTrue(isValidHeight(1750))
        assertTrue(isValidHeight(2500))
        assertFalse(isValidHeight(799))
        assertFalse(isValidHeight(2501))
        assertFalse(isValidHeight(0))
    }

    @Test
    fun birthDateIsValidUpToTodayAnd120Years() {
        val today = LocalDate(2026, 6, 15)
        assertTrue(isValidBirthDate(today, today))
        assertFalse(isValidBirthDate(LocalDate(2026, 6, 16), today))
        assertTrue(isValidBirthDate(LocalDate(1906, 6, 15), today))
        assertTrue(isValidBirthDate(LocalDate(1905, 6, 16), today))
        assertFalse(isValidBirthDate(LocalDate(1905, 6, 15), today))
    }

    @Test
    fun profileValiditySkipsEmptyFields() {
        val today = LocalDate(2026, 6, 15)
        assertTrue(BodyProfile().isValid(today))
        assertTrue(
            BodyProfile(
                sex = Sex.FEMALE,
                birthDate = LocalDate(1996, 3, 14),
                heightMillimetres = 1700,
            ).isValid(today),
        )
        assertFalse(BodyProfile(heightMillimetres = 799).isValid(today))
        assertFalse(BodyProfile(heightMillimetres = 2501).isValid(today))
        assertFalse(BodyProfile(birthDate = LocalDate(2026, 6, 16)).isValid(today))
        assertFalse(BodyProfile(birthDate = LocalDate(1900, 1, 1)).isValid(today))

        assertEquals(Sex.FEMALE, BodyProfile(sex = Sex.FEMALE).sex)
        assertEquals(Sex.MALE, Sex.MALE)
        assertNull(BodyProfile().sex)
        assertNull(BodyProfile().birthDate)
        assertNull(BodyProfile().heightMillimetres)
    }

    @Test
    fun parseBirthDateAcceptsCompletePastDates() {
        val today = LocalDate(2026, 12, 25)
        assertEquals(LocalDate(1996, 3, 14), parseBirthDate("14.03.1996", today))
        assertEquals(today, parseBirthDate("25.12.2026", today))
        assertEquals(LocalDate(1906, 12, 25), parseBirthDate("25.12.1906", today))
    }

    @Test
    fun parseBirthDateRejectsBrokenFutureAndUnfinishedText() {
        val today = LocalDate(2026, 12, 25)
        assertNull(parseBirthDate("31.02.1990", today))
        assertNull(parseBirthDate("29.02.1900", today))
        assertNull(parseBirthDate("01.01.2027", today))
        assertNull(parseBirthDate("24.12.1905", today))
        assertNull(parseBirthDate("14.03", today))
        assertNull(parseBirthDate("14.03.19", today))
        assertNull(parseBirthDate("14031996", today))
        assertNull(parseBirthDate("", today))
        assertNull(parseBirthDate("14.3.1996", today))
        assertNull(parseBirthDate("aa.bb.cccc", today))
    }

    @Test
    fun cleanBirthDatePutsDotsAndKeepsEightDigits() {
        assertEquals("14.03", cleanBirthDate("1403"))
        assertEquals("14.03.1996", cleanBirthDate("14031996"))
        assertEquals("14.03.1996", cleanBirthDate("14.03.1996"))
        assertEquals("14.03.1996", cleanBirthDate("140319969"))
        assertEquals("1", cleanBirthDate("1"))
        assertEquals("14", cleanBirthDate("14"))
        assertEquals("14.0", cleanBirthDate("140"))
        assertEquals("14.03.19", cleanBirthDate("14.03.19"))
        assertEquals("", cleanBirthDate(""))
        assertEquals("", cleanBirthDate("abc"))
        assertEquals("14.03.1996", cleanBirthDate("a1b4c0d3e1f9g9h6"))
    }
}
