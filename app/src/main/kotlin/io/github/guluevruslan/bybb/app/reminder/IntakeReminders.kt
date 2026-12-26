package io.github.guluevruslan.bybb.app.reminder

import io.github.guluevruslan.bybb.app.AppLanguage
import io.github.guluevruslan.bybb.app.BybbApplication
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeSlot
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.nextCourseNoticeAt
import io.github.guluevruslan.bybb.core.intake.nextIntakeReminderAt
import io.github.guluevruslan.bybb.core.intake.pendingSnoozes
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/**
 * Checks due intake reminders and course notices, updates the notifications that are
 * on screen and keeps the single alarm for the next one. The items of the last check
 * stay in memory to tell a late reminder of an unchanged item from one of a new or
 * changed schedule.
 */
class IntakeReminders(private val app: BybbApplication) {
    private val mutex = Mutex()
    private var known: List<IntakeItem>? = null

    suspend fun check() = guarded {
        checkLocked()
    }

    suspend fun take(slot: IntakeSlot) = guarded {
        act(slot, IntakeStatus.TAKEN)
    }

    suspend fun skip(slot: IntakeSlot) = guarded {
        act(slot, IntakeStatus.SKIPPED)
    }

    suspend fun snooze(slot: IntakeSlot) = guarded {
        val now = Clock.System.now()
        val snoozes = app.settings.intakeSnoozes()
        app.settings.setIntakeSnoozes(
            IntakeNotificationPlanner.withSnooze(snoozes, slot, now + 30.minutes),
        )
        IntakeNotifications.cancelSlot(app, slot)
        checkLocked()
    }

    private suspend fun guarded(block: suspend () -> Unit) {
        mutex.withLock {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // A broadcast must never crash the process.
            }
        }
    }

    private suspend fun act(slot: IntakeSlot, status: IntakeStatus) {
        val now = Clock.System.now()
        val zone = TimeZone.currentSystemDefault()
        val today = now.toLocalDateTime(zone).date
        val items = app.intakes.items.first()
        val records = app.intakes
            .records(today.minus(DatePeriod(days = 1)), today.plus(DatePeriod(days = 1)))
            .first()
        val toWrite = IntakeNotificationPlanner.actionRecords(slot, items, records, now, zone, status)
        app.intakes.markAll(toWrite)
        IntakeNotifications.cancelSlot(app, slot)
        checkLocked()
    }

    private suspend fun checkLocked() {
        val now = Clock.System.now()
        val zone = TimeZone.currentSystemDefault()
        val today = now.toLocalDateTime(zone).date
        val items = app.intakes.items.first()
        val records = app.intakes
            .records(today.minus(DatePeriod(days = 1)), today.plus(DatePeriod(days = 1)))
            .first()
        val settings = app.settings.intakeReminders.first()
        val snoozes = app.settings.intakeSnoozes()
        val checkedAt = app.settings.intakeCheckedAt()
        val language = AppLanguage.localized(app).resources.configuration.locales[0].language

        val due = IntakeNotificationPlanner.due(
            items = items,
            known = known,
            records = records,
            settings = settings,
            snoozes = snoozes,
            checkedAt = checkedAt,
            now = now,
            zone = zone,
        )
        val dueSlots = due.map { reminder -> reminder.slot }.toSet()
        val shown = IntakeNotifications.activeSlots(app).filterNot { slot -> slot in dueSlots }
        val refresh = IntakeNotificationPlanner.refresh(
            shown = shown,
            items = items,
            records = records,
            settings = settings,
            now = now,
            zone = zone,
            language = language,
        )
        for (slot in refresh.cancel) IntakeNotifications.cancelSlot(app, slot)
        for (update in refresh.update) IntakeNotifications.showSlot(app, update, silent = true)

        val notifications = IntakeNotificationPlanner.notifications(due, zone, language)
        for (notification in notifications) {
            IntakeNotifications.showSlot(app, notification, silent = false)
        }

        val course = IntakeNotificationPlanner.courseDue(
            items = items,
            known = known,
            settings = settings,
            checkedAt = checkedAt,
            now = now,
            zone = zone,
        )
        for (notice in course) IntakeNotifications.showCourse(app, notice)
        val activeCourse = IntakeNotifications.activeCourseTags(app)
        val staleCourse = IntakeNotificationPlanner.staleCourseTags(activeCourse, items, settings)
        for (tag in staleCourse) IntakeNotifications.cancelCourse(app, tag)

        val keptSnoozes = pendingSnoozes(snoozes, records, items, now)
        app.settings.setIntakeSnoozes(keptSnoozes)
        app.settings.setIntakeCheckedAt(now)
        known = items

        val next = listOfNotNull(
            nextIntakeReminderAt(items, records, settings, keptSnoozes, now, zone),
            nextCourseNoticeAt(items, settings, now, zone),
        ).minOrNull()
        if (next != null) {
            ReminderAlarms.setIntakeCheck(app, next)
        } else {
            ReminderAlarms.cancelIntakeCheck(app)
        }
    }
}
