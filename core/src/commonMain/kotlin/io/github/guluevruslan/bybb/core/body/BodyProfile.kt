package io.github.guluevruslan.bybb.core.body

import kotlinx.datetime.LocalDate

const val HEIGHT_MIN_MILLIMETRES = 800
const val HEIGHT_MAX_MILLIMETRES = 2500
const val MAX_AGE_YEARS = 120

enum class Sex { FEMALE, MALE }

data class BodyProfile(
    val sex: Sex? = null,
    val birthDate: LocalDate? = null,
    val heightMillimetres: Int? = null,
)

/** Full years from [birthDate] to [today]; a 29 February birthday in a common year is 1 March. */
fun age(birthDate: LocalDate, today: LocalDate): Int {
    val birthday = birthdayIn(birthDate, today.year)
    var years = today.year - birthDate.year
    if (today < birthday) years -= 1
    return years
}

/** Height in millimetres must be 80..250 cm. */
fun isValidHeight(heightMillimetres: Int): Boolean =
    heightMillimetres in HEIGHT_MIN_MILLIMETRES..HEIGHT_MAX_MILLIMETRES

/** Birth date must not be after [today] and the age must be at most 120. */
fun isValidBirthDate(birthDate: LocalDate, today: LocalDate): Boolean =
    birthDate <= today && age(birthDate, today) <= MAX_AGE_YEARS

fun BodyProfile.isValid(today: LocalDate): Boolean =
    (heightMillimetres == null || isValidHeight(heightMillimetres)) &&
        (birthDate == null || isValidBirthDate(birthDate, today))

/** Parses '14.03.1996'; null for a broken date, a future date or an unfinished text. */
fun parseBirthDate(text: String, today: LocalDate): LocalDate? {
    val parts = text.split('.')
    if (parts.size != 3) return null
    if (parts[0].length != 2 || parts[1].length != 2 || parts[2].length != 4) return null
    if (parts.any { part -> part.any { it !in '0'..'9' } }) return null
    val day = parts[0].toInt()
    val month = parts[1].toInt()
    val year = parts[2].toInt()
    val date = try {
        LocalDate(year, month, day)
    } catch (_: IllegalArgumentException) {
        return null
    }
    if (!isValidBirthDate(date, today)) return null
    return date
}

/** Keeps at most 8 digits and puts dots after the day and the month: '1403' -> '14.03'. */
fun cleanBirthDate(text: String): String {
    val digits = text.filter { it in '0'..'9' }.take(8)
    val result = StringBuilder()
    for ((index, c) in digits.withIndex()) {
        if (index == 2 || index == 4) result.append('.')
        result.append(c)
    }
    return result.toString()
}

private fun birthdayIn(birthDate: LocalDate, year: Int): LocalDate {
    val month = birthDate.month.ordinal + 1
    val day = birthDate.day
    return if (month == 2 && day == 29 && !isLeapYear(year)) {
        LocalDate(year, 3, 1)
    } else {
        LocalDate(year, month, day)
    }
}

private fun isLeapYear(year: Int): Boolean =
    (year % 4 == 0 && year % 100 != 0) || year % 400 == 0
