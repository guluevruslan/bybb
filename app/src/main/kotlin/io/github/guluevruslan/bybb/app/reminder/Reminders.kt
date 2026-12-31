package io.github.guluevruslan.bybb.app.reminder

import io.github.guluevruslan.bybb.app.BybbApplication
import io.github.guluevruslan.bybb.core.retry.RetrySchedule
import io.github.guluevruslan.bybb.core.schedule.WorkoutSnooze
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.nextReminderAt
import io.github.guluevruslan.bybb.data.reminder.ReminderPlanner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

/**
 * Checks due workout reminders and keeps the single alarm for the next one.
 * The programs of the last check stay in memory to tell a late reminder of an
 * unchanged program from a reminder of a new or changed schedule.
 */
class Reminders(private val app: BybbApplication) {
    private val mutex = Mutex()
    private var known: List<Program>? = null

    suspend fun check() {
        mutex.withLock {
            try {
                val programs = app.programs.programs.first()
                val workoutRunning = app.workouts.running.first() != null
                val notifications = app.settings.notifications.first()
                val enabled = notifications.workoutRemindersOn
                val checkedAt = app.settings.remindersCheckedAt()
                val now = Clock.System.now()
                val zone = TimeZone.currentSystemDefault()
                val due = ReminderPlanner.due(
                    programs = programs,
                    known = known,
                    checkedAt = checkedAt,
                    now = now,
                    zone = zone,
                    workoutRunning = workoutRunning,
                    enabled = enabled,
                )
                for (reminder in due) {
                    safely { ReminderNotifications.show(app, reminder) }
                }
                val snoozes = app.settings.workoutSnoozes()
                if (enabled) {
                    val split = ReminderPlanner.splitSnoozes(
                        snoozes = snoozes,
                        programs = programs,
                        now = now,
                    )
                    for (snooze in split.due) {
                        safely {
                            ReminderPlanner.snoozed(
                                programs = programs,
                                programId = snooze.programId,
                                day = snooze.day,
                                now = now,
                                workoutRunning = workoutRunning,
                            )?.let { reminder -> ReminderNotifications.show(app, reminder) }
                        }
                    }
                    for (snooze in split.waiting) {
                        ReminderAlarms.setSnooze(app, snooze.programId, snooze.day, snooze.until)
                    }
                    if (split.waiting != snoozes) {
                        app.settings.setWorkoutSnoozes(split.waiting)
                    }
                } else if (snoozes.isNotEmpty()) {
                    app.settings.setWorkoutSnoozes(emptyList())
                }
                val shown = ReminderNotifications.activeShown(app)
                val stale = ReminderPlanner.staleShownReminders(
                    shown = shown,
                    programs = programs,
                    enabled = enabled,
                )
                for (programId in stale) safely { ReminderNotifications.cancel(app, programId) }
                app.settings.setRemindersCheckedAt(now)
                known = programs
                val next = if (enabled) programs.nextReminderAt(now, zone) else null
                if (next != null) {
                    ReminderAlarms.setCheck(app, next)
                } else {
                    ReminderAlarms.cancelCheck(app)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                // A broadcast must never crash the process; check again later.
                runCatching {
                    ReminderAlarms.setCheck(app, Clock.System.now() + RetrySchedule.alarmDelay())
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

    suspend fun snooze(programId: String, day: LocalDate) {
        mutex.withLock {
            try {
                ReminderNotifications.cancel(app, programId)
                if (app.settings.notifications.first().workoutRemindersOn) {
                    val until = Clock.System.now() + 30.minutes
                    val snoozes = app.settings.workoutSnoozes()
                    val updated = snoozes.filterNot { it.programId == programId } +
                        WorkoutSnooze(programId = programId, day = day, until = until)
                    app.settings.setWorkoutSnoozes(updated)
                    ReminderAlarms.setSnooze(app, programId, day, until)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                // A broadcast must never crash the process.
            }
        }
    }

    suspend fun showSnoozed(programId: String, day: LocalDate) {
        mutex.withLock {
            try {
                if (!app.settings.notifications.first().workoutRemindersOn) return@withLock
                val snoozes = app.settings.workoutSnoozes()
                val snooze = snoozes.firstOrNull { it.programId == programId && it.day == day }
                    ?: return@withLock
                app.settings.setWorkoutSnoozes(snoozes - snooze)
                val programs = app.programs.programs.first()
                val workoutRunning = app.workouts.running.first() != null
                val reminder = ReminderPlanner.snoozed(
                    programs = programs,
                    programId = programId,
                    day = day,
                    now = Clock.System.now(),
                    workoutRunning = workoutRunning,
                ) ?: return@withLock
                ReminderNotifications.show(app, reminder)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                // A broadcast must never crash the process.
            }
        }
    }
}
