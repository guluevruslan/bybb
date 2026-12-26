package io.github.guluevruslan.bybb.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.food_title
import io.github.guluevruslan.bybb.ui.generated.resources.history
import io.github.guluevruslan.bybb.ui.generated.resources.menu_supplements
import io.github.guluevruslan.bybb.ui.generated.resources.settings_body
import io.github.guluevruslan.bybb.ui.generated.resources.title_workouts
import org.jetbrains.compose.resources.stringResource

/** The pages that can be reached from the bottom bar or the menu. */
enum class AppSection {
    CALENDAR,
    BODY,
    WORKOUTS,
    FOOD,
    INTAKES,
}

val DEFAULT_QUICK_SECTIONS = listOf(AppSection.WORKOUTS, AppSection.FOOD)

/** The bottom bar: a menu tab followed by the quick sections. */
class BottomNavigation(
    val quick: List<AppSection>,
    val onMenu: () -> Unit,
    val onSection: (AppSection) -> Unit,
)

val LocalBottomNavigation = staticCompositionLocalOf {
    BottomNavigation(
        quick = DEFAULT_QUICK_SECTIONS,
        onMenu = {},
        onSection = {},
    )
}

internal val AppSection.icon: BybbIconKind
    get() = when (this) {
        AppSection.CALENDAR -> BybbIconKind.CALENDAR
        AppSection.BODY -> BybbIconKind.PERSON
        AppSection.WORKOUTS -> BybbIconKind.BARBELL
        AppSection.FOOD -> BybbIconKind.FOOD
        AppSection.INTAKES -> BybbIconKind.PILL
    }

internal val AppSection.label: String
    @Composable get() = when (this) {
        AppSection.CALENDAR -> stringResource(Res.string.history)
        AppSection.BODY -> stringResource(Res.string.settings_body)
        AppSection.WORKOUTS -> stringResource(Res.string.title_workouts)
        AppSection.FOOD -> stringResource(Res.string.food_title)
        AppSection.INTAKES -> stringResource(Res.string.menu_supplements)
    }
