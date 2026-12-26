package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** The open sheet of one intake with its draft values. */
data class IntakeSheetDraft(
    val itemId: String,
    val day: LocalDate,
    val time: LocalTime,
    val amount: String,
    val takenAt: LocalTime?,
    val timeOpen: Boolean = false,
)

/**
 * The state of the intake screens: the opened day and the sheet of one intake with its
 * draft. The write guard is transient and is not saved.
 */
@Stable
class IntakeState(
    selectedDay: LocalDate? = null,
    sheet: IntakeSheetDraft? = null,
) {
    /** The opened day; null means today, so that midnight moves it. */
    var selectedDay: LocalDate? by mutableStateOf(selectedDay)
        private set

    /** The open sheet, or null when it is closed. */
    var sheet: IntakeSheetDraft? by mutableStateOf(sheet)
        private set

    /** True while a write is in flight; a second tap must not write again. */
    var saving: Boolean by mutableStateOf(false)
        private set

    /** The day the screen shows: today while no other day is opened. */
    fun day(today: LocalDate): LocalDate {
        val selected = selectedDay ?: return today
        return if (selected > today) today else selected
    }

    /** Opens the previous day. */
    fun previous(today: LocalDate) {
        val current = day(today)
        selectedDay = LocalDate.fromEpochDays(current.toEpochDays() - 1)
    }

    /** Opens the next day; never goes after today, and coming back to today follows it again. */
    fun next(today: LocalDate) {
        val current = day(today)
        if (current >= today) return
        val nextDay = LocalDate.fromEpochDays(current.toEpochDays() + 1)
        selectedDay = if (nextDay >= today) null else nextDay
    }

    /** Opens the sheet of one intake; a second open while it is open is ignored. */
    fun openSheet(
        itemId: String,
        day: LocalDate,
        time: LocalTime,
        amount: String,
        takenAt: LocalTime?,
    ) {
        if (sheet != null) return
        sheet = IntakeSheetDraft(
            itemId = itemId,
            day = day,
            time = time,
            amount = amount,
            takenAt = takenAt,
            timeOpen = false,
        )
    }

    fun changeAmount(text: String) {
        val current = sheet ?: return
        sheet = current.copy(amount = cleanIntakeAmountInput(text))
    }

    fun openTime() {
        val current = sheet ?: return
        if (!current.timeOpen) sheet = current.copy(timeOpen = true)
    }

    fun closeTime() {
        val current = sheet ?: return
        if (current.timeOpen) sheet = current.copy(timeOpen = false)
    }

    fun setTakenAt(time: LocalTime) {
        val current = sheet ?: return
        sheet = current.copy(takenAt = time, timeOpen = false)
    }

    fun closeSheet() {
        if (sheet != null) sheet = null
    }

    /** True when Back would close the time sheet or the intake sheet. */
    fun canGoBack(): Boolean = sheet != null

    /** Closes the time sheet first, then the intake sheet. */
    fun back(): Boolean {
        val current = sheet ?: return false
        if (current.timeOpen) {
            sheet = current.copy(timeOpen = false)
        } else {
            sheet = null
        }
        return true
    }

    /** Whether the person can leave by the bar: no sheet is open. */
    fun canLeaveByBar(): Boolean = sheet == null

    /** Resets the screen when it is left: the sheet is closed and the day is today. */
    fun leave() {
        sheet = null
        selectedDay = null
    }

    fun beginWrite(): Boolean {
        if (saving) return false
        saving = true
        return true
    }

    fun endWrite() {
        saving = false
    }

    /** The state as one saveable list. */
    fun saveValues(): List<Any> = listOf(
        selectedDay?.toString() ?: "",
        sheet?.let { draft ->
            arrayListOf<Any>(
                draft.itemId,
                draft.day.toString(),
                draft.time.hour,
                draft.time.minute,
                draft.amount,
                draft.takenAt?.hour ?: -1,
                draft.takenAt?.minute ?: -1,
                draft.timeOpen,
            )
        } ?: arrayListOf<Any>(),
    )

    companion object {
        val Saver: Saver<IntakeState, Any> = listSaver(
            save = { it.saveValues() },
            restore = { values -> restore(values) },
        )

        fun restore(values: List<*>): IntakeState {
            val selectedText = values.getOrNull(0) as? String ?: ""
            val selectedDay = selectedText
                .takeIf { it.isNotEmpty() }
                ?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() }
            val raw = values.getOrNull(1) as? List<*>
            val sheet = if (raw != null && raw.size >= 8) {
                val itemId = raw[0] as? String ?: ""
                val day = (raw[1] as? String)
                    ?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() }
                val hour = raw[2] as? Int
                val minute = raw[3] as? Int
                val amount = raw[4] as? String ?: ""
                val takenHour = raw[5] as? Int ?: -1
                val takenMinute = raw[6] as? Int ?: -1
                val timeOpen = raw[7] as? Boolean ?: false
                if (
                    itemId.isNotEmpty() && day != null && hour != null && minute != null &&
                    hour in 0..23 && minute in 0..59
                ) {
                    val takenAt = if (takenHour in 0..23 && takenMinute in 0..59) {
                        LocalTime(takenHour, takenMinute)
                    } else {
                        null
                    }
                    IntakeSheetDraft(
                        itemId = itemId,
                        day = day,
                        time = LocalTime(hour, minute),
                        amount = amount,
                        takenAt = takenAt,
                        timeOpen = timeOpen,
                    )
                } else {
                    null
                }
            } else {
                null
            }
            return IntakeState(selectedDay = selectedDay, sheet = sheet)
        }
    }
}
