package io.github.guluevruslan.bybb.core.workout

import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/**
 * The instant of [chosen] on the local day of [now]. When that moment is still in the
 * future, the same time on the previous day is used instead, but only when it is at most
 * six hours before [now] (a workout that started before midnight). Otherwise null.
 */
fun correctedStart(chosen: LocalTime, now: Instant, zone: TimeZone): Instant? {
    val today = now.toLocalDateTime(zone).date
    val sameDay = instantAt(today, chosen, zone)
    if (sameDay <= now) return sameDay
    val previousDay = instantAt(today.minus(DatePeriod(days = 1)), chosen, zone)
    if (previousDay <= now && now - previousDay <= 6.hours) return previousDay
    return null
}

private fun instantAt(date: LocalDate, time: LocalTime, zone: TimeZone): Instant {
    val local = LocalDateTime(date, time)
    return runCatching { local.toInstant(zone) }.getOrElse {
        // A time inside a clock change can have no unique mapping; resolve it through
        // the offset at the local wall-clock timestamp without throwing.
        val base = local.toInstant(UtcOffset.ZERO)
        base - zone.offsetAt(base).totalSeconds.seconds
    }
}
