package io.github.guluevruslan.bybb.ui.activity

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import java.util.Locale
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class ActivityScreenshotTest {
    private val startedAt = Instant.parse("2026-12-24T18:00:00Z")
    private val nowAt = startedAt + (34 * 60 + 12).seconds

    private fun state(
        name: String = "Йога",
        workoutName: String = "Спина и ноги",
        last: String? = "Прошлый раз, 21 декабря: 30 минут",
        timer: ActivityTimer = ActivityTimer(runningSince = nowAt - 754.seconds),
        plannedMinutes: Int? = 30,
    ) = ActivityState(
        name = name,
        move = FigureMove.YOGA,
        last = last,
        header = ActivityHeader(workoutName, startedAt),
        timer = timer,
        plannedMinutes = plannedMinutes,
    )

    @Composable
    private fun Content(state: ActivityState, at: Instant = nowAt) {
        ActivityScreen(
            state = state,
            onBack = {},
            onCard = {},
            onStart = {},
            onPause = {},
            onAddMinutes = {},
            onLog = {},
            now = { at },
        )
    }

    @Test
    fun activityRu() = screenshots("activity-ru") {
        Content(state())
    }

    @Test
    fun activityStartRu() = screenshots("activity-start-ru") {
        Content(
            state(
                last = null,
                timer = ActivityTimer(),
            ),
        )
    }

    @Test
    fun activityDoneRu() = screenshots("activity-done-ru") {
        Content(
            state(
                timer = ActivityTimer(runningSince = nowAt - 2100.seconds),
            ),
        )
    }

    @Test
    fun activityEn() = screenshots(
        name = "activity-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        Content(
            state(
                name = "Yoga",
                workoutName = "Back and legs",
                last = "Last time, 21 December: 30 minutes",
            ),
        )
    }

    @Test
    fun activityHourRu() = screenshots(
        name = "activity-hour-ru",
        screens = listOf(TestScreen.NARROW),
    ) {
        Content(
            state(
                timer = ActivityTimer(runningSince = nowAt - 3725.seconds),
            ),
            at = nowAt,
        )
    }
}
