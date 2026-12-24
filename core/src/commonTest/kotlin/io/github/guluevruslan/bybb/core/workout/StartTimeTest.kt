package io.github.guluevruslan.bybb.core.workout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

class StartTimeTest {
    private val utc = TimeZone.UTC
    private val berlin = TimeZone.of("Europe/Berlin")

    @Test
    fun chosenTimeEarlierTodayKeepsTheSameDay() {
        val now = Instant.parse("2026-12-24T18:00:00Z")
        assertEquals(
            Instant.parse("2026-12-24T16:30:00Z"),
            correctedStart(LocalTime(16, 30), now, utc),
        )
        assertEquals(
            Instant.parse("2026-12-24T18:00:00Z"),
            correctedStart(LocalTime(18, 0), now, utc),
        )
    }

    @Test
    fun presentMinuteIsAllowed() {
        val now = Instant.parse("2026-12-24T18:00:45Z")
        assertEquals(
            Instant.parse("2026-12-24T18:00:00Z"),
            correctedStart(LocalTime(18, 0), now, utc),
        )
    }

    @Test
    fun futureTimeMovesToYesterdayWhenWithinSixHours() {
        val now = Instant.parse("2026-12-25T00:30:00Z")
        assertEquals(
            Instant.parse("2026-12-24T23:00:00Z"),
            correctedStart(LocalTime(23, 0), now, utc),
        )
        // Exactly six hours before now is still allowed.
        assertEquals(
            Instant.parse("2026-12-24T18:30:00Z"),
            correctedStart(LocalTime(18, 30), now, utc),
        )
    }

    @Test
    fun futureTimeOlderThanSixHoursAndTooLateTodayAreNull() {
        val now = Instant.parse("2026-12-25T00:30:00Z")
        assertNull(correctedStart(LocalTime(18, 29), now, utc))
        assertNull(correctedStart(LocalTime(1, 0), now, utc))
        val evening = Instant.parse("2026-12-24T18:00:00Z")
        assertNull(correctedStart(LocalTime(19, 0), evening, utc))
    }

    @Test
    fun usesTheLocalDayInTheGivenZone() {
        // 2026-12-24T23:30Z is 00:30 on 25 December in Berlin.
        val now = Instant.parse("2026-12-24T23:30:00Z")
        assertEquals(
            Instant.parse("2026-12-24T22:00:00Z"),
            correctedStart(LocalTime(23, 0), now, berlin),
        )
    }

    @Test
    fun springForwardClockChangeDoesNotCrash() {
        // 2027-03-28 02:00 CET jumps to 03:00 CEST.
        val now = Instant.parse("2027-03-28T09:00:00Z")
        val at = correctedStart(LocalTime(2, 30), now, berlin)
        assertNotNull(at)
        assertTrue(at <= now)
        assertEquals(
            Instant.parse("2027-03-28T00:00:00Z"),
            correctedStart(LocalTime(1, 0), now, berlin),
        )
        assertEquals(
            Instant.parse("2027-03-28T01:00:00Z"),
            correctedStart(LocalTime(3, 0), now, berlin),
        )
    }

    @Test
    fun fallBackClockChangeDoesNotCrash() {
        // 2027-10-31 03:00 CEST goes back to 02:00 CET.
        val now = Instant.parse("2027-10-31T09:00:00Z")
        val at = correctedStart(LocalTime(2, 30), now, berlin)
        assertNotNull(at)
        assertTrue(at <= now)
        assertEquals(
            Instant.parse("2027-10-30T23:30:00Z"),
            correctedStart(LocalTime(1, 30), now, berlin),
        )
        assertEquals(
            Instant.parse("2027-10-31T02:30:00Z"),
            correctedStart(LocalTime(3, 30), now, berlin),
        )
    }
}
