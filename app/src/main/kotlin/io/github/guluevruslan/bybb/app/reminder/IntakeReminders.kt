package io.github.guluevruslan.bybb.app.reminder

import android.os.Build
import io.github.guluevruslan.bybb.app.AppLanguage
import io.github.guluevruslan.bybb.app.BybbApplication
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeNotificationPlanner
import io.github.guluevruslan.bybb.core.intake.IntakeShownSlot
import io.github.guluevruslan.bybb.core.intake.IntakeSlot
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.nextCourseNoticeAt
import io.github.guluevruslan.bybb.core.intake.nextIntakeReminderAt
import io.github.guluevruslan.bybb.core.intake.pendingSnoozes
import io.github.guluevruslan.bybb.core.retry.RetrySchedule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

/**
 * Checks due intake reminders and course notices, updates the notifications that are
 * on screen and keeps the single alarm for the next one. The items of the last check
 * stay in memory to tell a late reminder of an unchanged item from one of a new or
 * changed schedule.
 */
class IntakeReminders(private val app: BybbApplication) {
    private val mutex = Mutex()
    private var known: List<IntakeItem>? = null
    private var wasOn: Boolean = true

    suspend fun check() = guarded {
        checkLocked()
    }

    suspend fun take(slot: IntakeSlot, itemIds: Set<String>) = guarded {
        act(slot, itemIds, IntakeStatus.TAKEN)
    }

    suspend fun skip(slot: IntakeSlot, itemIds: Set<String>) = guarded {
        act(slot, itemIds, IntakeStatus.SKIPPED)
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
            } catch (_: Throwable) {
                // A broadcast must never crash the process; check again later.
                runCatching {
                    ReminderAlarms.setIntakeCheck(
                        app,
                        Clock.System.now() + RetrySchedule.alarmDelay(),
                        exact = false,
                    )
                }
            }
        }
    }

    private fun safely(block: () -> Unit) {
        try {
            block()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            // One failed notification must not stop the others.
        }
    }

    private suspend fun act(slot: IntakeSlot, itemIds: Set<String>, status: IntakeStatus) {
        val now = Clock.System.now()
        val zone = TimeZone.currentSystemDefault()
        val today = now.toLocalDateTime(zone).date
        val items = app.intakes.items.first()
        val snoozes = app.settings.intakeSnoozes()
        val onScreen = IntakeNotifications.activeShownSlots(app).map { shown -> shown.slot }
        val from = IntakeNotificationPlanner.recordsFrom(
            today = today,
            slots = onScreen + slot,
            snoozes = snoozes,
        )
        val records = app.intakes
            .records(from, today.plus(DatePeriod(days = 2)))
            .first()
        val toWrite = IntakeNotificationPlanner.actionRecords(
            slot = slot,
            items = items,
            records = records,
            now = now,
            zone = zone,
            status = status,
            itemIds = itemIds,
        )
        app.intakes.markAll(toWrite)
        IntakeNotifications.cancelSlot(app, slot)
        checkLocked()
    }

    private suspend fun checkLocked() {
        val now = Clock.System.now()
        val zone = TimeZone.currentSystemDefault()
        val today = now.toLocalDateTime(zone).date
        val items = app.intakes.items.first()
        val notificationSettings = app.settings.notifications.first()
        val settings = notificationSettings.intakeReminders
        val snoozes = app.settings.intakeSnoozes()
        val checkedAt = app.settings.intakeCheckedAt()
        val language = AppLanguage.localized(app).resources.configuration.locales[0].language
        val onScreen = IntakeNotifications.activeShownSlots(app)
        val previousMissed = IntakeNotifications.activeMissed(app)
        val from = IntakeNotificationPlanner.recordsFrom(
            today = today,
            slots = onScreen.map { shown -> shown.slot },
            snoozes = snoozes,
        )
        val records = app.intakes
            .records(from, today.plus(DatePeriod(days = 2)))
            .first()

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
        val shown = onScreen.filterNot { entry -> entry.slot in dueSlots }
        val refresh = IntakeNotificationPlanner.refresh(
            shown = shown,
            items = items,
            records = records,
            settings = settings,
            now = now,
            zone = zone,
            language = language,
        )
        for (slot in refresh.cancel) safely { IntakeNotifications.cancelSlot(app, slot) }
        for (update in refresh.update) {
            safely { IntakeNotifications.showSlot(app, update, silent = true) }
        }

        val notifications = IntakeNotificationPlanner.notifications(due, now, zone, language)
        for (notification in notifications) {
            safely { IntakeNotifications.showSlot(app, notification, silent = false) }
        }

        val dueShown = due.map { reminder ->
            IntakeShownSlot(
                slot = reminder.slot,
                itemIds = reminder.lines.map { line -> line.item.id }.toSet(),
            )
        }
        val missed = IntakeNotificationPlanner.missed(
            items = items,
            records = records,
            settings = settings,
            checkedAt = checkedAt,
            now = now,
            zone = zone,
            known = known,
            wasOn = wasOn,
            shown = onScreen + dueShown,
            previous = previousMissed,
        )
        if (missed != null) {
            safely { IntakeNotifications.showMissed(app, missed) }
        } else {
            safely { IntakeNotifications.cancelMissed(app) }
        }

        val course = IntakeNotificationPlanner.courseDue(
            items = items,
            known = known,
            settings = settings,
            checkedAt = checkedAt,
            now = now,
            zone = zone,
        )
        for (notice in course) safely { IntakeNotifications.showCourse(app, notice) }
        val activeCourse = IntakeNotifications.activeCourseTags(app)
        val staleCourse = IntakeNotificationPlanner.staleCourseTags(activeCourse, items, settings)
        for (tag in staleCourse) safely { IntakeNotifications.cancelCourse(app, tag) }

        val keptSnoozes = pendingSnoozes(snoozes, records, items, now)
        app.settings.setIntakeSnoozes(keptSnoozes)
        app.settings.setIntakeCheckedAt(now)
        known = items
        wasOn = settings.on

        val next = listOfNotNull(
            nextIntakeReminderAt(items, records, settings, keptSnoozes, now, zone),
            nextCourseNoticeAt(items, settings, now, zone),
        ).minOrNull()
        if (next != null) {
            val exact = intakeAlarmExact(
                exactTime = notificationSettings.exactTime,
                sdkInt = Build.VERSION.SDK_INT,
                permission = ExactAlarms.allowed(app),
            )
            ReminderAlarms.setIntakeCheck(app, next, exact)
        } else {
            ReminderAlarms.cancelIntakeCheck(app)
        }
    }
}
