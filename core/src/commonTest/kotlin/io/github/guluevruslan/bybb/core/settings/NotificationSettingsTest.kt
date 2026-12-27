package io.github.guluevruslan.bybb.core.settings

import io.github.guluevruslan.bybb.core.intake.IntakeReminderSettings
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NotificationSettingsTest {
    @Test
    fun defaultsAreGroupsOffWithKindsOnAndOnce() {
        val settings = NotificationSettings()
        assertFalse(settings.workouts)
        assertTrue(settings.workoutReminders)
        assertTrue(settings.duringWorkout)
        assertFalse(settings.intakes)
        assertTrue(settings.takeOn)
        assertEquals(ReminderMode.Once, settings.mode)
        assertTrue(settings.course)
        assertFalse(settings.exactTime)
        assertFalse(settings.workoutRemindersOn)
        assertFalse(settings.duringWorkoutOn)
        assertFalse(settings.takeOnEffective)
        assertFalse(settings.courseEffective)
        assertEquals(
            IntakeReminderSettings(on = false, mode = ReminderMode.Once, course = false),
            settings.intakeReminders,
        )
        assertEquals(
            listOf(NotificationKind.WORKOUT_REMINDERS, NotificationKind.DURING_WORKOUT),
            settings.kindsOf(NotificationGroup.WORKOUTS),
        )
        assertEquals(
            listOf(NotificationKind.TIME_TO_TAKE, NotificationKind.COURSE),
            settings.kindsOf(NotificationGroup.INTAKES),
        )
        assertEquals(2, settings.onCount(NotificationGroup.WORKOUTS))
        assertEquals(2, settings.onCount(NotificationGroup.INTAKES))
    }

    @Test
    fun effectiveValuesCombineTheGroupAndTheKind() {
        val off = NotificationSettings(
            workouts = false,
            intakes = false,
            takeOn = true,
            course = true,
            mode = ReminderMode.Repeat(45),
        )
        assertTrue(off.workoutReminders)
        assertTrue(off.duringWorkout)
        assertFalse(off.workoutRemindersOn)
        assertFalse(off.duringWorkoutOn)
        assertTrue(off.takeOn)
        assertTrue(off.course)
        assertFalse(off.takeOnEffective)
        assertFalse(off.courseEffective)
        assertEquals(
            IntakeReminderSettings(
                on = false,
                mode = ReminderMode.Repeat(45),
                course = false,
            ),
            off.intakeReminders,
        )

        val kindOff = NotificationSettings(
            workouts = true,
            workoutReminders = false,
            intakes = true,
            takeOn = false,
            course = true,
            mode = ReminderMode.Repeat(30),
        )
        assertFalse(kindOff.workoutRemindersOn)
        assertTrue(kindOff.duringWorkoutOn)
        assertFalse(kindOff.takeOnEffective)
        assertTrue(kindOff.courseEffective)
        assertEquals(
            IntakeReminderSettings(on = false, mode = ReminderMode.Repeat(30), course = true),
            kindOff.intakeReminders,
        )
    }

    @Test
    fun lastKindOffSwitchesTheGroupOffAndOnTurnsAllKindsOn() {
        val workouts = NotificationSettings(workouts = true)
            .withKind(NotificationKind.WORKOUT_REMINDERS, false)
        assertTrue(workouts.workouts)
        assertEquals(1, workouts.onCount(NotificationGroup.WORKOUTS))

        val lastOff = workouts.withKind(NotificationKind.DURING_WORKOUT, false)
        assertFalse(lastOff.workouts)
        assertFalse(lastOff.workoutReminders)
        assertFalse(lastOff.duringWorkout)
        assertFalse(lastOff.workoutRemindersOn)
        assertFalse(lastOff.duringWorkoutOn)

        val again = lastOff.withGroup(NotificationGroup.WORKOUTS, true)
        assertTrue(again.workouts)
        assertTrue(again.workoutReminders)
        assertTrue(again.duringWorkout)
        assertEquals(2, again.onCount(NotificationGroup.WORKOUTS))
        assertEquals(lastOff.course, again.course)
    }

    @Test
    fun groupOffKeepsKindsAndGroupOnKeepsThemOrTurnsAllOn() {
        val off = NotificationSettings()
            .withGroup(NotificationGroup.INTAKES, false)
        assertFalse(off.intakes)
        assertTrue(off.takeOn)
        assertTrue(off.course)
        assertFalse(off.takeOnEffective)
        assertFalse(off.courseEffective)

        val partial = NotificationSettings(intakes = true)
            .withKind(NotificationKind.COURSE, false)
        assertTrue(partial.intakes)
        assertEquals(1, partial.onCount(NotificationGroup.INTAKES))
        val partialOff = partial.withGroup(NotificationGroup.INTAKES, false)
        assertFalse(partialOff.intakes)
        val partialOn = partialOff.withGroup(NotificationGroup.INTAKES, true)
        assertTrue(partialOn.intakes)
        assertTrue(partialOn.takeOn)
        assertFalse(partialOn.course)
        assertEquals(1, partialOn.onCount(NotificationGroup.INTAKES))

        val allOff = NotificationSettings()
            .withKind(NotificationKind.TIME_TO_TAKE, false)
            .withKind(NotificationKind.COURSE, false)
        assertFalse(allOff.intakes)
        assertFalse(allOff.takeOn)
        assertFalse(allOff.course)

        val turnedOn = allOff.withGroup(NotificationGroup.INTAKES, true)
        assertTrue(turnedOn.intakes)
        assertTrue(turnedOn.takeOn)
        assertTrue(turnedOn.course)
    }

    @Test
    fun turningAKindOnTurnsItsGroupOn() {
        val off = NotificationSettings(workouts = false, workoutReminders = false)
            .withKind(NotificationKind.WORKOUT_REMINDERS, true)
        assertTrue(off.workouts)
        assertTrue(off.workoutReminders)
        assertTrue(off.duringWorkout)
    }

    @Test
    fun duringWorkoutAllowedCoversAllCombinations() {
        for (workouts in listOf(false, true)) {
            for (duringWorkout in listOf(false, true)) {
                val settings = NotificationSettings(
                    workouts = workouts,
                    duringWorkout = duringWorkout,
                )
                val kindOn = workouts && duringWorkout
                assertEquals(false, duringWorkoutAllowed(settings, false))
                if (kindOn) {
                    assertFalse(duringWorkoutAllowed(settings, false))
                    assertTrue(duringWorkoutAllowed(settings, true))
                    assertTrue(duringWorkoutAllowed(settings, null))
                } else {
                    // The switched off group or kind always wins over the choice.
                    assertFalse(duringWorkoutAllowed(settings, true))
                    assertFalse(duringWorkoutAllowed(settings, false))
                    assertFalse(duringWorkoutAllowed(settings, null))
                }
            }
        }
    }
}
