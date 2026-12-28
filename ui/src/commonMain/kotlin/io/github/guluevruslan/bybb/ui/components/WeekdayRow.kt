package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.weekdays_full
import io.github.guluevruslan.bybb.ui.generated.resources.weekdays_short
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.stringArrayResource

private val WEEKDAYS = listOf(
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY,
    DayOfWeek.SATURDAY,
    DayOfWeek.SUNDAY,
)

/**
 * The seven weekday chips shared by the workout schedule and the repeat sheet.
 * Chips are oval, speak their full day name and split into two rows when a chip
 * would be too narrow for the short name at the current font scale.
 */
@Composable
internal fun WeekdayRow(
    selected: Set<DayOfWeek>,
    onDay: (DayOfWeek) -> Unit,
    modifier: Modifier = Modifier,
    chipBackground: Color = BybbTheme.colors.field,
) {
    val shortNames = stringArrayResource(Res.array.weekdays_short)
    val fullNames = stringArrayResource(Res.array.weekdays_full)
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val twoRows = (maxWidth - 36.dp) / 7 < 30.dp * fontScale
        if (twoRows) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                WeekdayChipLine(
                    WEEKDAYS.take(4),
                    shortNames,
                    fullNames,
                    selected,
                    onDay,
                    chipBackground,
                )
                WeekdayChipLine(
                    WEEKDAYS.drop(4),
                    shortNames,
                    fullNames,
                    selected,
                    onDay,
                    chipBackground,
                )
            }
        } else {
            WeekdayChipLine(
                WEEKDAYS,
                shortNames,
                fullNames,
                selected,
                onDay,
                chipBackground,
            )
        }
    }
}

@Composable
private fun WeekdayChipLine(
    days: List<DayOfWeek>,
    shortNames: List<String>,
    fullNames: List<String>,
    selected: Set<DayOfWeek>,
    onDay: (DayOfWeek) -> Unit,
    chipBackground: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        days.forEach { day ->
            val index = day.isoDayNumber - 1
            ChoiceChip(
                text = shortNames[index],
                selected = day in selected,
                onClick = { onDay(day) },
                modifier = Modifier.weight(1f),
                horizontalPadding = 0.dp,
                description = fullNames[index],
                background = chipBackground,
            )
        }
    }
}
