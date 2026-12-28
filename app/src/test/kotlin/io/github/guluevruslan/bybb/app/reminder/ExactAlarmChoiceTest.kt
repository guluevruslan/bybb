package io.github.guluevruslan.bybb.app.reminder

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class ExactAlarmChoiceTest {
    @Test
    fun offIsAlwaysOrdinary() {
        for (sdk in listOf(29, 30, 31, 35)) {
            for (permission in listOf(false, true)) {
                assertFalse(intakeAlarmExact(false, sdk, permission))
            }
        }
    }

    @Test
    fun beforeApi31ExactNeedsNoPermission() {
        for (sdk in listOf(29, 30)) {
            assertTrue(intakeAlarmExact(true, sdk, permission = true))
            assertTrue(intakeAlarmExact(true, sdk, permission = false))
        }
    }

    @Test
    fun fromApi31ExactNeedsThePermission() {
        for (sdk in listOf(31, 34, 36)) {
            assertTrue(intakeAlarmExact(true, sdk, permission = true))
            assertFalse(intakeAlarmExact(true, sdk, permission = false))
        }
    }

    @Test
    fun exactPlanAddsAnOrdinaryBackupFiveMinutesLater() {
        val at = Instant.parse("2026-01-10T08:00:00Z")
        val exact = intakeAlarmPlan(at, exact = true)
        assertEquals(at, exact.exactAt)
        assertNull(exact.ordinaryAt)
        assertEquals(Instant.parse("2026-01-10T08:05:00Z"), exact.backupAt)

        val ordinary = intakeAlarmPlan(at, exact = false)
        assertNull(ordinary.exactAt)
        assertEquals(at, ordinary.ordinaryAt)
        assertNull(ordinary.backupAt)
    }
}
