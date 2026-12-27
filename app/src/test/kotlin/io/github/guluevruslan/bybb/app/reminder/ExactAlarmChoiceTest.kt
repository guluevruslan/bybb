package io.github.guluevruslan.bybb.app.reminder

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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
}
