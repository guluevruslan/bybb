package io.github.guluevruslan.bybb.data

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeKind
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
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

internal const val REMIND_MODE_ONCE = "ONCE"
internal const val REMIND_MODE_REPEAT = "REPEAT"

internal const val REPEAT_EVERY_DAY = "EVERY_DAY"
internal const val REPEAT_WEEKDAYS = "WEEKDAYS"
internal const val REPEAT_EVERY_DAYS = "EVERY_DAYS"
internal const val REPEAT_BREAKS = "BREAKS"
internal const val REPEAT_PACK = "PACK"

internal const val END_NEVER = "NEVER"
internal const val END_LENGTH = "LENGTH"
internal const val END_UNTIL = "UNTIL"

/** A supplement, medicine or contraceptive pill. Days are epoch days, times are minutes of the day. */
@Entity(tableName = "intake_item")
data class IntakeItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kind: String,
    val unit: String,
    val meal: String,
    @ColumnInfo(name = "finished_on") val finishedOn: Int? = null,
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
    indices = [Index(value = ["item_id"])],
)
data class IntakePlanEntity(
    @ColumnInfo(name = "item_id") val itemId: String,
    @ColumnInfo(name = "from_day") val fromDay: Int,
    @ColumnInfo(name = "start_day") val startDay: Int,
    @ColumnInfo(name = "repeat_kind") val repeatKind: String,
    val weekdays: Int,
    @ColumnInfo(name = "repeat_a") val repeatA: Int,
    @ColumnInfo(name = "repeat_b") val repeatB: Int,
    @ColumnInfo(name = "repeat_c") val repeatC: Int,
    @ColumnInfo(name = "repeat_unit") val repeatUnit: String?,
    @ColumnInfo(name = "end_kind") val endKind: String,
    @ColumnInfo(name = "end_count") val endCount: Int?,
    @ColumnInfo(name = "end_unit") val endUnit: String?,
    @ColumnInfo(name = "end_day") val endDay: Int?,
)

/** A planned time of a plan with its dose in thousandths of the item unit. */
@Entity(
    tableName = "intake_time",
    primaryKeys = ["item_id", "from_day", "minutes"],
    foreignKeys = [
        ForeignKey(
            entity = IntakePlanEntity::class,
            parentColumns = ["item_id", "from_day"],
            childColumns = ["item_id", "from_day"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["item_id", "from_day"])],
)
data class IntakeTimeEntity(
    @ColumnInfo(name = "item_id") val itemId: String,
    @ColumnInfo(name = "from_day") val fromDay: Int,
    val minutes: Int,
    val amount: Int,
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
    indices = [Index(value = ["item_id"])],
)
data class IntakePauseEntity(
    @ColumnInfo(name = "item_id") val itemId: String,
    @ColumnInfo(name = "from_day") val fromDay: Int,
    @ColumnInfo(name = "to_day") val toDay: Int? = null,
)

/** A marked intake. */
@Entity(
    tableName = "intake_record",
    primaryKeys = ["item_id", "day", "minutes"],
    foreignKeys = [
        ForeignKey(
            entity = IntakeItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["item_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["item_id"]), Index(value = ["day"])],
)
data class IntakeRecordEntity(
    @ColumnInfo(name = "item_id") val itemId: String,
    val day: Int,
    val minutes: Int,
    val status: String,
    val amount: Int,
    @ColumnInfo(name = "taken_minutes") val takenMinutes: Int? = null,
)

internal fun minutesOf(time: LocalTime): Int = time.toSecondOfDay() / 60

internal fun timeFromMinutes(minutes: Int): LocalTime {
    require(minutes in 0..1439) { "minutes must be between 0 and 1439, was $minutes" }
    return LocalTime(minutes / 60, minutes % 60)
}

internal fun IntakePlan.toEntity(itemId: String): IntakePlanEntity {
    var repeatKind = REPEAT_EVERY_DAY
    var weekdays = 0
    var repeatA = 0
    var repeatB = 0
    var repeatC = 0
    var repeatUnit: String? = null
    when (val value = repeat) {
        IntakeRepeat.EveryDay -> repeatKind = REPEAT_EVERY_DAY
        is IntakeRepeat.Weekdays -> {
            repeatKind = REPEAT_WEEKDAYS
            weekdays = weekdayMask(value.days)
        }
        is IntakeRepeat.EveryDays -> {
            repeatKind = REPEAT_EVERY_DAYS
            repeatA = value.n
        }
        is IntakeRepeat.Breaks -> {
            repeatKind = REPEAT_BREAKS
            repeatA = value.on
            repeatB = value.off
            repeatUnit = value.unit.name
        }
        is IntakeRepeat.Pack -> {
            repeatKind = REPEAT_PACK
            repeatA = value.active
            repeatB = value.empty
            repeatC = value.off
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
        repeatA = repeatA,
        repeatB = repeatB,
        repeatC = repeatC,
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
            minutes = minutesOf(time.time),
            amount = time.amountMilli,
        )
    }
}

internal fun IntakeTimeEntity.toIntakeTime(): IntakeTime? =
    runCatching { IntakeTime(timeFromMinutes(minutes), amount) }.getOrNull()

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

internal fun IntakeRecord.toEntity(): IntakeRecordEntity = IntakeRecordEntity(
    itemId = itemId,
    day = day.toEpochDays().toInt(),
    minutes = minutesOf(time),
    status = status.name,
    amount = amountMilli,
    takenMinutes = takenAt?.let(::minutesOf),
)

internal fun IntakeRecordEntity.toIntakeRecord(): IntakeRecord? {
    val statusValue = IntakeStatus.entries.firstOrNull { it.name == status } ?: return null
    return runCatching {
        IntakeRecord(
            itemId = itemId,
            day = LocalDate.fromEpochDays(day),
            time = timeFromMinutes(minutes),
            status = statusValue,
            amountMilli = amount,
            takenAt = takenMinutes?.let { timeFromMinutes(it) },
        )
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
        REPEAT_EVERY_DAYS -> IntakeRepeat.EveryDays(repeatA)
        REPEAT_BREAKS -> {
            val unit = repeatUnit?.let { name -> PeriodUnit.entries.firstOrNull { it.name == name } }
                ?: throw IllegalArgumentException("Unknown repeat unit $repeatUnit")
            IntakeRepeat.Breaks(repeatA, repeatB, unit)
        }
        REPEAT_PACK -> IntakeRepeat.Pack(repeatA, repeatB, repeatC)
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
    val kindValue = IntakeKind.entries.firstOrNull { it.name == kind } ?: return null
    val unitValue = DoseUnit.entries.firstOrNull { it.name == unit } ?: return null
    val mealValue = MealRelation.entries.firstOrNull { it.name == meal } ?: return null
    val reminder = toReminder() ?: return null
    val plans = planRows.mapNotNull { row ->
        val times = timeRows
            .filter { it.fromDay == row.fromDay }
            .sortedBy { it.minutes }
            .mapNotNull { it.toIntakeTime() }
        row.toIntakePlan(times)
    }
    if (plans.isEmpty()) return null
    val pauses = pauseRows.mapNotNull { it.toIntakePause() }
    val finish = finishedOn?.let { day ->
        runCatching { LocalDate.fromEpochDays(day) }.getOrNull() ?: return null
    }
    return runCatching {
        IntakeItem(
            id = id,
            name = name,
            kind = kindValue,
            unit = unitValue,
            meal = mealValue,
            plans = plans.sortedBy { it.from },
            pauses = pauses.sortedBy { it.from },
            finishedOn = finish,
            reminder = reminder,
        )
    }.getOrNull()
}
