package io.github.guluevruslan.bybb.data

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePause
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeReminder
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

internal const val REMIND_MODE_ONCE = "ONCE"
internal const val REMIND_MODE_REPEAT = "REPEAT"

internal const val REPEAT_EVERY_DAY = "EVERY_DAY"
internal const val REPEAT_WEEKDAYS = "WEEKDAYS"
internal const val REPEAT_EVERY_DAYS = "EVERY_DAYS"
internal const val REPEAT_BREAKS = "BREAKS"

internal const val END_NEVER = "NEVER"
internal const val END_LENGTH = "LENGTH"
internal const val END_UNTIL = "UNTIL"

/** A supplement or vitamin. Days are epoch days, times are minutes of the day. */
@Entity(tableName = "intake_item")
data class IntakeItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val unit: String,
    @ColumnInfo(name = "finished_from_day") val finishedFromDay: Int? = null,
    val position: Int,
    val remind: Boolean,
    @ColumnInfo(name = "remind_every") val remindEvery: Int? = null,
    @ColumnInfo(name = "remind_mode") val remindMode: String? = null,
    @ColumnInfo(name = "night_repeats") val nightRepeats: Boolean,
    @ColumnInfo(name = "show_name") val showName: Boolean,
)

/** A plan of an item from [fromDay] on. */
@Entity(
    tableName = "intake_plan",
    primaryKeys = ["item_id", "from_day"],
    foreignKeys = [
        ForeignKey(
            entity = IntakeItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["item_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class IntakePlanEntity(
    @ColumnInfo(name = "item_id") val itemId: String,
    @ColumnInfo(name = "from_day") val fromDay: Int,
    @ColumnInfo(name = "start_day") val startDay: Int,
    @ColumnInfo(name = "repeat_kind") val repeatKind: String,
    val weekdays: Int,
    @ColumnInfo(name = "every_days") val everyDays: Int?,
    @ColumnInfo(name = "breaks_on") val breaksOn: Int?,
    @ColumnInfo(name = "breaks_off") val breaksOff: Int?,
    @ColumnInfo(name = "repeat_unit") val repeatUnit: String?,
    @ColumnInfo(name = "end_kind") val endKind: String,
    @ColumnInfo(name = "end_count") val endCount: Int?,
    @ColumnInfo(name = "end_unit") val endUnit: String?,
    @ColumnInfo(name = "end_day") val endDay: Int?,
)

/** A planned time of a plan with its dose in thousandths of the item unit and its relation to food. */
@Entity(
    tableName = "intake_time",
    primaryKeys = ["item_id", "from_day", "time_minutes"],
    foreignKeys = [
        ForeignKey(
            entity = IntakePlanEntity::class,
            parentColumns = ["item_id", "from_day"],
            childColumns = ["item_id", "from_day"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class IntakeTimeEntity(
    @ColumnInfo(name = "item_id") val itemId: String,
    @ColumnInfo(name = "from_day") val fromDay: Int,
    @ColumnInfo(name = "time_minutes") val timeMinutes: Int,
    @ColumnInfo(name = "amount_milli") val amountMilli: Int,
    val meal: String,
)

/** A pause of an item; [toDay] null means still paused. */
@Entity(
    tableName = "intake_pause",
    primaryKeys = ["item_id", "from_day"],
    foreignKeys = [
        ForeignKey(
            entity = IntakeItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["item_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class IntakePauseEntity(
    @ColumnInfo(name = "item_id") val itemId: String,
    @ColumnInfo(name = "from_day") val fromDay: Int,
    @ColumnInfo(name = "to_day") val toDay: Int? = null,
)

/** A marked intake. */
@Entity(
    tableName = "intake_record",
    primaryKeys = ["item_id", "day", "time_minutes"],
    foreignKeys = [
        ForeignKey(
            entity = IntakeItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["item_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["day"])],
)
data class IntakeRecordEntity(
    @ColumnInfo(name = "item_id") val itemId: String,
    val day: Int,
    @ColumnInfo(name = "time_minutes") val timeMinutes: Int,
    val status: String,
    @ColumnInfo(name = "amount_milli") val amountMilli: Int,
    @ColumnInfo(name = "taken_at") val takenAt: Long? = null,
    @ColumnInfo(name = "taken_offset_seconds") val takenOffsetSeconds: Int? = null,
)

internal fun minutesOf(time: LocalTime): Int = time.toSecondOfDay() / 60

internal fun timeFromMinutes(minutes: Int): LocalTime {
    require(minutes in 0..1439) { "minutes must be between 0 and 1439, was $minutes" }
    return LocalTime(minutes / 60, minutes % 60)
}

internal fun IntakePlan.toEntity(itemId: String): IntakePlanEntity {
    var repeatKind = REPEAT_EVERY_DAY
    var weekdays = 0
    var everyDays: Int? = null
    var breaksOn: Int? = null
    var breaksOff: Int? = null
    var repeatUnit: String? = null
    when (val value = repeat) {
        IntakeRepeat.EveryDay -> repeatKind = REPEAT_EVERY_DAY
        is IntakeRepeat.Weekdays -> {
            repeatKind = REPEAT_WEEKDAYS
            weekdays = weekdayMask(value.days)
        }
        is IntakeRepeat.EveryDays -> {
            repeatKind = REPEAT_EVERY_DAYS
            everyDays = value.n
        }
        is IntakeRepeat.Breaks -> {
            repeatKind = REPEAT_BREAKS
            breaksOn = value.on
            breaksOff = value.off
            repeatUnit = value.unit.name
        }
    }
    var endKind = END_NEVER
    var endCount: Int? = null
    var endUnit: String? = null
    var endDay: Int? = null
    when (val value = end) {
        CourseEnd.Never -> endKind = END_NEVER
        is CourseEnd.Length -> {
            endKind = END_LENGTH
            endCount = value.count
            endUnit = value.unit.name
        }
        is CourseEnd.Until -> {
            endKind = END_UNTIL
            endDay = value.day.toEpochDays().toInt()
        }
    }
    return IntakePlanEntity(
        itemId = itemId,
        fromDay = from.toEpochDays().toInt(),
        startDay = start.toEpochDays().toInt(),
        repeatKind = repeatKind,
        weekdays = weekdays,
        everyDays = everyDays,
        breaksOn = breaksOn,
        breaksOff = breaksOff,
        repeatUnit = repeatUnit,
        endKind = endKind,
        endCount = endCount,
        endUnit = endUnit,
        endDay = endDay,
    )
}

internal fun IntakePlan.toTimeEntities(itemId: String): List<IntakeTimeEntity> {
    val fromDay = from.toEpochDays().toInt()
    return times.map { time ->
        IntakeTimeEntity(
            itemId = itemId,
            fromDay = fromDay,
            timeMinutes = minutesOf(time.time),
            amountMilli = time.amountMilli,
            meal = time.meal.name,
        )
    }
}

/** An unknown stored relation reads as ANY and does not hide the time. */
internal fun IntakeTimeEntity.toIntakeTime(): IntakeTime? {
    val relation = MealRelation.entries.firstOrNull { it.name == meal } ?: MealRelation.ANY
    return runCatching {
        IntakeTime(timeFromMinutes(timeMinutes), amountMilli, relation)
    }.getOrNull()
}

internal fun IntakePause.toEntity(itemId: String): IntakePauseEntity = IntakePauseEntity(
    itemId = itemId,
    fromDay = from.toEpochDays().toInt(),
    toDay = to?.toEpochDays()?.toInt(),
)

internal fun IntakePauseEntity.toIntakePause(): IntakePause? = runCatching {
    IntakePause(
        from = LocalDate.fromEpochDays(fromDay),
        to = toDay?.let { LocalDate.fromEpochDays(it) },
    )
}.getOrNull()

/**
 * Builds the stored row of [record]. A stored row with the same taken moment keeps its
 * epoch milliseconds and offset; a new moment is resolved in [zone], and a local time
 * that does not exist does not throw. A skipped record never stores a moment.
 */
internal suspend fun IntakeRecord.toEntity(
    existing: IntakeRecordEntity?,
    zone: TimeZone,
): IntakeRecordEntity {
    val takenAtMillis: Long?
    val offsetSeconds: Int?
    val moment = takenAt?.takeIf { status == IntakeStatus.TAKEN }?.let {
        LocalDateTime(it.date, LocalTime(it.hour, it.minute))
    }
    val kept = existing?.let { row ->
        if (row.takenAt != null && row.takenOffsetSeconds != null &&
            takenMomentFrom(row.takenAt, row.takenOffsetSeconds) == moment
        ) {
            row.takenAt to row.takenOffsetSeconds
        } else {
            null
        }
    }
    if (moment == null) {
        takenAtMillis = null
        offsetSeconds = null
    } else if (kept != null) {
        takenAtMillis = kept.first
        offsetSeconds = kept.second
    } else {
        val millis = instantMillis(moment, zone)
        takenAtMillis = millis
        offsetSeconds = zone.offsetAt(Instant.fromEpochMilliseconds(millis)).totalSeconds
    }
    return IntakeRecordEntity(
        itemId = itemId,
        day = day.toEpochDays().toInt(),
        timeMinutes = minutesOf(time),
        status = status.name,
        amountMilli = amountMilli,
        takenAt = takenAtMillis,
        takenOffsetSeconds = offsetSeconds,
    )
}

private fun instantMillis(local: LocalDateTime, zone: TimeZone): Long =
    runCatching { local.toInstant(zone).toEpochMilliseconds() }.getOrElse {
        // A local time inside a clock change has no unique mapping; resolve it through
        // the offset at the local wall-clock timestamp without throwing.
        val base = local.toInstant(UtcOffset.ZERO)
        (base - zone.offsetAt(base).totalSeconds.seconds).toEpochMilliseconds()
    }

internal fun IntakeRecordEntity.toIntakeRecord(): IntakeRecord? {
    val statusValue = IntakeStatus.entries.firstOrNull { it.name == status } ?: return null
    return runCatching {
        IntakeRecord(
            itemId = itemId,
            day = LocalDate.fromEpochDays(day),
            time = timeFromMinutes(timeMinutes),
            status = statusValue,
            amountMilli = amountMilli,
            takenAt = if (statusValue == IntakeStatus.TAKEN) {
                takenMomentFrom(takenAt, takenOffsetSeconds)
            } else {
                null
            },
        )
    }.getOrNull()
}

/** Both columns or none; a broken pair reads as no time without hiding the record. */
internal fun takenMomentFrom(takenAt: Long?, offsetSeconds: Int?): LocalDateTime? {
    if (takenAt == null || offsetSeconds == null) return null
    return runCatching {
        Instant.fromEpochMilliseconds(takenAt)
            .toLocalDateTime(UtcOffset(seconds = offsetSeconds).asTimeZone())
    }.getOrNull()
}

internal fun IntakeItemEntity.toReminder(): IntakeReminder? {
    val mode = when (remindMode) {
        null -> null
        REMIND_MODE_ONCE -> ReminderMode.Once
        REMIND_MODE_REPEAT -> {
            val minutes = remindEvery ?: return null
            runCatching { ReminderMode.Repeat(minutes) }.getOrNull() ?: return null
        }
        else -> return null
    }
    return IntakeReminder(
        on = remind,
        mode = mode,
        nightRepeats = nightRepeats,
        showName = showName,
    )
}

internal fun IntakeReminder.modeName(): String? = when (mode) {
    null -> null
    ReminderMode.Once -> REMIND_MODE_ONCE
    is ReminderMode.Repeat -> REMIND_MODE_REPEAT
}

internal fun IntakeReminder.repeatEvery(): Int? = (mode as? ReminderMode.Repeat)?.minutes

private fun IntakePlanEntity.toRepeat(): IntakeRepeat? = runCatching {
    when (repeatKind) {
        REPEAT_EVERY_DAY -> IntakeRepeat.EveryDay
        REPEAT_WEEKDAYS -> IntakeRepeat.Weekdays(daysFromMask(weekdays))
        REPEAT_EVERY_DAYS -> IntakeRepeat.EveryDays(
            everyDays ?: throw IllegalArgumentException("Every days without a count"),
        )
        REPEAT_BREAKS -> {
            val unit = repeatUnit?.let { name -> PeriodUnit.entries.firstOrNull { it.name == name } }
                ?: throw IllegalArgumentException("Unknown repeat unit $repeatUnit")
            IntakeRepeat.Breaks(
                on = breaksOn ?: throw IllegalArgumentException("Breaks without an on count"),
                off = breaksOff ?: throw IllegalArgumentException("Breaks without an off count"),
                unit = unit,
            )
        }
        else -> throw IllegalArgumentException("Unknown repeat kind $repeatKind")
    }
}.getOrNull()

private fun IntakePlanEntity.toCourseEnd(): CourseEnd? = runCatching {
    when (endKind) {
        END_NEVER -> CourseEnd.Never
        END_LENGTH -> {
            val unit = endUnit?.let { name -> PeriodUnit.entries.firstOrNull { it.name == name } }
                ?: throw IllegalArgumentException("Unknown end unit $endUnit")
            CourseEnd.Length(endCount ?: throw IllegalArgumentException("Length without count"), unit)
        }
        END_UNTIL -> CourseEnd.Until(
            LocalDate.fromEpochDays(endDay ?: throw IllegalArgumentException("Until without day")),
        )
        else -> throw IllegalArgumentException("Unknown end kind $endKind")
    }
}.getOrNull()

private fun IntakePlanEntity.toIntakePlan(times: List<IntakeTime>): IntakePlan? {
    val repeat = toRepeat() ?: return null
    val end = toCourseEnd() ?: return null
    return runCatching {
        IntakePlan(
            from = LocalDate.fromEpochDays(fromDay),
            start = LocalDate.fromEpochDays(startDay),
            repeat = repeat,
            end = end,
            times = times,
        )
    }.getOrNull()
}

internal fun IntakeItemEntity.toIntakeItem(
    planRows: List<IntakePlanEntity>,
    timeRows: List<IntakeTimeEntity>,
    pauseRows: List<IntakePauseEntity>,
): IntakeItem? {
    val unitValue = DoseUnit.entries.firstOrNull { it.name == unit } ?: return null
    val reminder = toReminder() ?: return null
    val plans = planRows.mapNotNull { row ->
        val times = timeRows
            .filter { it.fromDay == row.fromDay }
            .sortedBy { it.timeMinutes }
            .mapNotNull { it.toIntakeTime() }
        row.toIntakePlan(times)
    }
    if (plans.isEmpty()) return null
    val pauses = pauseRows.mapNotNull { it.toIntakePause() }
    val finish = finishedFromDay?.let { day ->
        runCatching { LocalDate.fromEpochDays(day) }.getOrNull() ?: return null
    }
    return runCatching {
        IntakeItem(
            id = id,
            name = name,
            unit = unitValue,
            plans = plans.sortedBy { it.from },
            pauses = pauses.sortedBy { it.from },
            finishedOn = finish,
            reminder = reminder,
        )
    }.getOrNull()
}
