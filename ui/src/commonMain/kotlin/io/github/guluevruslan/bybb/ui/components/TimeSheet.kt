package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.duration_hours_short
import io.github.guluevruslan.bybb.ui.generated.resources.duration_minutes_short
import io.github.guluevruslan.bybb.ui.generated.resources.duration_seconds_short
import io.github.guluevruslan.bybb.ui.generated.resources.hours_label
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_wheel_label
import io.github.guluevruslan.bybb.ui.generated.resources.seconds_wheel_label
import io.github.guluevruslan.bybb.ui.generated.resources.time_sheet_cancel
import io.github.guluevruslan.bybb.ui.generated.resources.time_sheet_day_before
import io.github.guluevruslan.bybb.ui.generated.resources.time_sheet_done
import io.github.guluevruslan.bybb.ui.generated.resources.time_sheet_on_day
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

enum class TimeSheetKind(
    val firstSize: Int,
    val secondSize: Int,
    val firstTwoDigits: Boolean,
    val secondTwoDigits: Boolean,
    val firstLabel: StringResource,
    val secondLabel: StringResource,
    val middleLabel: StringResource?,
    val endLabel: StringResource?,
) {
    CLOCK(
        firstSize = 24,
        secondSize = 60,
        firstTwoDigits = true,
        secondTwoDigits = true,
        firstLabel = Res.string.hours_label,
        secondLabel = Res.string.minutes_wheel_label,
        middleLabel = null,
        endLabel = null,
    ),
    DURATION(
        firstSize = 24,
        secondSize = 60,
        firstTwoDigits = false,
        secondTwoDigits = false,
        firstLabel = Res.string.hours_label,
        secondLabel = Res.string.minutes_wheel_label,
        middleLabel = Res.string.duration_hours_short,
        endLabel = Res.string.duration_minutes_short,
    ),
    MINUTES(
        firstSize = 11,
        secondSize = 60,
        firstTwoDigits = false,
        secondTwoDigits = true,
        firstLabel = Res.string.minutes_wheel_label,
        secondLabel = Res.string.seconds_wheel_label,
        middleLabel = Res.string.duration_minutes_short,
        endLabel = Res.string.duration_seconds_short,
    ),
}

@Composable
fun TimeSheet(
    title: String,
    first: Int,
    second: Int,
    kind: TimeSheetKind,
    onCancel: () -> Unit,
    onDone: (first: Int, second: Int, dayBefore: Boolean) -> Unit,
    dayBefore: Boolean? = null,
    onClear: (() -> Unit)? = null,
    clearText: String = "",
    modifier: Modifier = Modifier,
) {
    var chosenFirst by rememberSaveable { mutableStateOf(WheelMath.wrap(first, kind.firstSize)) }
    var chosenSecond by rememberSaveable { mutableStateOf(WheelMath.wrap(second, kind.secondSize)) }
    var chosenDayBefore by rememberSaveable { mutableStateOf(dayBefore ?: false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val visibleRows = if (maxHeight < 480.dp) 3 else 5
        BottomSheet(
            onClose = onCancel,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
            spacing = 14.dp,
        ) {
            SheetTitle(title)
            if (dayBefore != null) {
                DayChoice(
                    dayBefore = chosenDayBefore,
                    onDayBefore = { chosenDayBefore = it },
                )
            }
            WheelRow(
                kind = kind,
                first = chosenFirst,
                second = chosenSecond,
                visibleRows = visibleRows,
                onFirst = { chosenFirst = it },
                onSecond = { chosenSecond = it },
            )
            SheetButtons(
                onCancel = onCancel,
                onDone = { onDone(chosenFirst, chosenSecond, chosenDayBefore) },
            )
            if (onClear != null) {
                ClearButton(text = clearText, onClick = onClear)
            }
        }
    }
}

@Composable
private fun SheetTitle(title: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = title,
        modifier = Modifier.fillMaxWidth(),
        style = TextStyle(
            fontFamily = typography.bodyFont,
            fontWeight = FontWeight.W700,
            fontSize = 20.sp,
            lineHeight = 27.sp,
        ),
        color = colors.text,
    )
}

@Composable
private fun DayChoice(
    dayBefore: Boolean,
    onDayBefore: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ChoiceChip(
            text = stringResource(Res.string.time_sheet_on_day),
            selected = !dayBefore,
            onClick = { onDayBefore(false) },
            modifier = Modifier.weight(1f),
        )
        ChoiceChip(
            text = stringResource(Res.string.time_sheet_day_before),
            selected = dayBefore,
            onClick = { onDayBefore(true) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.text else colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 15.sp,
                lineHeight = 20.sp,
            ),
            color = if (selected) colors.background else colors.text,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun WheelRow(
    kind: TimeSheetKind,
    first: Int,
    second: Int,
    visibleRows: Int,
    onFirst: (Int) -> Unit,
    onSecond: (Int) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val middle = kind.middleLabel?.let { stringResource(it) } ?: ":"
    val end = kind.endLabel?.let { stringResource(it) }
    val separatorStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W700,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
    )
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.field),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NumberWheel(
                value = first,
                size = kind.firstSize,
                onValue = onFirst,
                label = stringResource(kind.firstLabel),
                twoDigits = kind.firstTwoDigits,
                visibleRows = visibleRows,
                modifier = Modifier.weight(1f),
            )
            SeparatorBox(text = middle, style = separatorStyle)
            NumberWheel(
                value = second,
                size = kind.secondSize,
                onValue = onSecond,
                label = stringResource(kind.secondLabel),
                twoDigits = kind.secondTwoDigits,
                visibleRows = visibleRows,
                modifier = Modifier.weight(1f),
            )
            if (end != null) {
                SeparatorBox(text = end, style = separatorStyle)
            }
        }
    }
}

@Composable
private fun SeparatorBox(text: String, style: TextStyle) {
    val colors = BybbTheme.colors
    Box(
        modifier = Modifier.width(44.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = style,
            color = colors.text,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun SheetButtons(
    onCancel: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = BybbTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SheetButton(
            text = stringResource(Res.string.time_sheet_cancel),
            background = colors.field,
            textColor = colors.text,
            onClick = onCancel,
            modifier = Modifier.weight(1f),
        )
        SheetButton(
            text = stringResource(Res.string.time_sheet_done),
            background = colors.primaryFill,
            textColor = MaterialTheme.colorScheme.onPrimary,
            onClick = onDone,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SheetButton(
    text: String,
    background: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val typography = BybbTheme.typography
    Box(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = textColor,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ClearButton(
    text: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.secondaryText,
            textAlign = TextAlign.Center,
        )
    }
}
