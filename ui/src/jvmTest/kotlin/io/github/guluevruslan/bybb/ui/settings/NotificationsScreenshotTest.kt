package io.github.guluevruslan.bybb.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.core.intake.IntakeReminder
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.settings.NotificationGroup
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.ui.intake.DraftTime
import io.github.guluevruslan.bybb.ui.intake.IntakeRemindersScreen
import io.github.guluevruslan.bybb.ui.intake.newIntakeDraft
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlin.test.Test
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class NotificationsScreenshotTest {
    private val sample = NotificationSettings(workouts = true, intakes = true)
    private val today = LocalDate(2026, 12, 24)

    @Composable
    private fun SettingsContent(
        notifications: NotificationSettings = sample,
        enabled: Boolean = true,
        expanded: Set<NotificationGroup> = emptySet(),
        exactAlarmsAllowed: Boolean = true,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            SettingsNotificationsScreen(
                backTitle = "Приложение",
                notifications = notifications,
                notificationsEnabled = enabled,
                expanded = expanded,
                onToggleExpanded = {},
                onBack = {},
                onTurnOn = {},
                onSoundVibration = {},
                onNotifyWorkouts = {},
                onWorkoutReminders = {},
                onDuringWorkout = {},
                onNotifyIntakes = {},
                onTakeOn = {},
                onCourse = {},
                onMode = {},
                exactAlarmsAllowed = exactAlarmsAllowed,
                onExactTime = {},
                onExactAlarmSettings = {},
            )
        }
    }

    private fun ownDraft() = newIntakeDraft("Омега-3", today).copy(
        times = listOf(
            DraftTime(1, LocalTime(8, 0), "1"),
            DraftTime(2, LocalTime(20, 0), "1"),
        ),
        reminder = IntakeReminder(
            on = true,
            mode = ReminderMode.Repeat(45),
            nightRepeats = false,
            showName = true,
        ),
    )

    @Test
    fun notificationsCollapsedRu() = screenshots("notifications-collapsed-ru") {
        SettingsContent()
    }

    @Test
    fun notificationsBothGroupsOpenRu() = screenshots("notifications-open-ru") {
        SettingsContent(expanded = setOf(NotificationGroup.WORKOUTS, NotificationGroup.INTAKES))
    }

    @Test
    fun notificationsNotAllowedRu() = screenshots("notifications-not-allowed-ru") {
        SettingsContent(enabled = false)
    }

    @Test
    fun notificationsExactTimeMissingPermissionRu() =
        screenshots("notifications-exact-time-permission-ru") {
            SettingsContent(
                notifications = sample.copy(exactTime = true),
                expanded = setOf(NotificationGroup.INTAKES),
                exactAlarmsAllowed = false,
            )
        }

    @Test
    fun itemRemindersOwnIntervalRu() = screenshots("item-reminders-own-ru") {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            IntakeRemindersScreen(
                draft = ownDraft(),
                backTitle = "Омега-3",
                notifications = sample,
                onBack = {},
                onDone = {},
                onReminder = {},
                onOpenNotificationSettings = {},
            )
        }
    }
}
