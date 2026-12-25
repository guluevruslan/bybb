package io.github.guluevruslan.bybb.ui.body

import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.Sex
import kotlinx.datetime.LocalDate

/** The open sheet of the body screen. */
enum class BodySheet {
    NONE,
    SEX,
    HEIGHT,
    BIRTH,
}

/**
 * Draft of the open sheet. Nothing is written to the repository until the
 * sheet is saved; closing the sheet drops this draft.
 */
data class BodySheetState(
    val sheet: BodySheet = BodySheet.NONE,
    val sex: Sex? = null,
    val input: String = "",
    val error: Boolean = false,
) {
    companion object {
        fun sex(profile: BodyProfile): BodySheetState =
            BodySheetState(sheet = BodySheet.SEX, sex = profile.sex)

        fun height(profile: BodyProfile, decimalSeparator: Char): BodySheetState = BodySheetState(
            sheet = BodySheet.HEIGHT,
            input = profile.heightMillimetres?.let { formatHeight(it, decimalSeparator) } ?: "",
        )

        fun birth(profile: BodyProfile): BodySheetState = BodySheetState(
            sheet = BodySheet.BIRTH,
            input = profile.birthDate?.let(::birthDateText) ?: "",
        )
    }
}

/** The text of a birth date in a sheet: '14.03.1996'. */
fun birthDateText(date: LocalDate): String {
    val day = date.day.toString().padStart(2, '0')
    val month = (date.month.ordinal + 1).toString().padStart(2, '0')
    return "$day.$month.${date.year}"
}
