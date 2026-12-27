package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.decimal_separator
import io.github.guluevruslan.bybb.ui.generated.resources.rest_timer
import io.github.guluevruslan.bybb.ui.generated.resources.rest_timer_off
import io.github.guluevruslan.bybb.ui.generated.resources.rest_timer_on
import io.github.guluevruslan.bybb.ui.generated.resources.step_own
import io.github.guluevruslan.bybb.ui.generated.resources.step_own_description
import io.github.guluevruslan.bybb.ui.generated.resources.step_own_hint
import io.github.guluevruslan.bybb.ui.generated.resources.step_own_placeholder
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.workout.weightUnitDescription
import io.github.guluevruslan.bybb.ui.workout.weightUnitLabel
import org.jetbrains.compose.resources.stringResource

/** A radio row of a sheet choice card, the same look as the norm schedule sheet. */
@Composable
internal fun SheetOptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .border(
                    width = if (selected) 7.dp else 2.dp,
                    color = if (selected) colors.primaryText else colors.secondaryText,
                    shape = CircleShape,
                ),
        )
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = if (selected) FontWeight.W700 else FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.text,
        )
    }
}

/** One choice of a sheet: a radio row, with [content] inside the card when selected. */
@Composable
internal fun SheetOptionCard(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (selected) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(BybbTheme.colors.field),
        ) {
            SheetOptionRow(title = title, selected = true, onClick = onClick)
            content()
        }
    } else {
        SheetOptionRow(title = title, selected = false, onClick = onClick)
    }
}

@Composable
internal fun RestTimerSwitchRow(
    on: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    SwitchRow(
        title = stringResource(Res.string.rest_timer),
        subtitle = stringResource(
            if (on) Res.string.rest_timer_on else Res.string.rest_timer_off,
        ),
        checked = on,
        onCheckedChange = onToggle,
        minHeight = 48.dp,
    )
}

/** A row with a label and a switch; [divider] draws a line under it. */
@Composable
internal fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    divider: Boolean = false,
    minHeight: Dp = 56.dp,
    horizontalPadding: Dp = 0.dp,
    titleWeight: FontWeight = FontWeight.W600,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .toggleable(value = checked, role = Role.Switch) { next -> onCheckedChange(next) }
                .padding(horizontal = horizontalPadding, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = titleWeight,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.text,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                        ),
                        color = colors.secondaryText,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(52.dp)
                    .height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (checked) colors.primaryFill else colors.line)
                    .padding(4.dp),
                contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(24.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White),
                )
            }
        }
        if (divider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.line),
            )
        }
    }
}

@Composable
internal fun NumberRow(
    label: String,
    value: String,
    lessDescription: String,
    moreDescription: String,
    onLess: () -> Unit,
    onMore: () -> Unit,
    changeDescription: String? = null,
    onChange: (() -> Unit)? = null,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val stacked = maxWidth < 230.dp * fontScale + 90.dp
        val labelContent: @Composable () -> Unit = {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
        }
        val controls: @Composable () -> Unit = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StepButton(
                    icon = BybbIconKind.MINUS,
                    description = lessDescription,
                    onClick = onLess,
                )
                if (onChange != null && changeDescription != null) {
                    Box(
                        modifier = Modifier
                            .widthIn(min = 76.dp)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.field)
                            .clickable(role = Role.Button, onClick = onChange)
                            .semantics {
                                contentDescription = changeDescription
                                liveRegion = LiveRegionMode.Polite
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = value,
                            style = TextStyle(
                                fontFamily = typography.headingFont,
                                fontWeight = FontWeight.W800,
                                fontSize = 34.sp,
                                lineHeight = 34.sp,
                            ),
                            color = colors.text,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                } else {
                    Text(
                        text = value,
                        modifier = Modifier
                            .widthIn(min = 62.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        style = TextStyle(
                            fontFamily = typography.headingFont,
                            fontWeight = FontWeight.W800,
                            fontSize = 34.sp,
                            lineHeight = 34.sp,
                        ),
                        color = colors.text,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
                StepButton(
                    icon = BybbIconKind.PLUS,
                    description = moreDescription,
                    onClick = onMore,
                )
            }
        }
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                labelContent()
                controls()
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    labelContent()
                }
                controls()
            }
        }
    }
}

@Composable
private fun StepButton(
    icon: BybbIconKind,
    description: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = Modifier
            .width(56.dp)
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 24.dp,
            color = colors.text,
        )
    }
}

/**
 * The step choice of an exercise or of the default settings: preset chips and
 * an optional own value field. [selectedGrams] is the selected preset when
 * [ownStep] is null; a non-null [ownStep] means the own chip is selected.
 */
@Composable
internal fun WeightStepSection(
    selectedGrams: Int,
    ownStep: String?,
    onPreset: (Int) -> Unit,
    onOwn: (String) -> Unit,
    decimalSeparator: Char,
    modifier: Modifier = Modifier,
    label: String? = null,
    unit: WeightUnit = WeightUnit.KG,
    steps: List<Int> = unit.presetStepsGrams,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val fontScale = LocalDensity.current.fontScale
    val ownLabel = stringResource(Res.string.step_own)
    val stepLabels = steps.map { Format.weight(it, decimalSeparator, unit) } + ownLabel
    val selectedIndex = if (ownStep != null) {
        steps.size
    } else {
        steps.indexOf(selectedGrams)
    }
    val onPick: (Int) -> Unit = { index ->
        if (index < steps.size) {
            onPreset(steps[index])
        } else {
            onOwn("")
        }
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (label != null) {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
        }
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val twoRows = maxWidth / 6f < 50.dp * fontScale
            if (twoRows) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (row in 0 until 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for (column in 0 until 3) {
                                val index = row * 3 + column
                                StepChip(
                                    text = stepLabels[index],
                                    selected = index == selectedIndex,
                                    onClick = { onPick(index) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    stepLabels.forEachIndexed { index, label ->
                        StepChip(
                            text = label,
                            selected = index == selectedIndex,
                            onClick = { onPick(index) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        if (ownStep != null) {
            OwnStepField(
                text = ownStep,
                onValueChange = onOwn,
                unit = unit,
            )
        }
    }
}

@Composable
private fun StepChip(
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
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 2.dp),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = if (selected) colors.background else colors.text,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun OwnStepField(
    text: String,
    onValueChange: (String) -> Unit,
    unit: WeightUnit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val separator = stringResource(Res.string.decimal_separator).first()
    val description = stringResource(
        Res.string.step_own_description,
        weightUnitDescription(unit),
    )
    val placeholder = stringResource(Res.string.step_own_placeholder)
    val hint = stringResource(
        Res.string.step_own_hint,
        Format.weight(unit.minOwnStepGrams, separator, unit),
        Format.weight(unit.maxOwnStepGrams, separator, unit),
        weightUnitLabel(unit),
    )
    val textStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W700,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NumberTextField(
            value = text,
            onValueChange = onValueChange,
            modifier = Modifier
                .width(110.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.field)
                .semantics { contentDescription = description },
            textStyle = textStyle.copy(color = colors.text),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (text.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = textStyle,
                            color = colors.secondaryText,
                            maxLines = 1,
                        )
                    }
                    innerTextField()
                }
            },
        )
        Text(
            text = hint,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 14.sp,
                lineHeight = 19.sp,
            ),
            color = colors.secondaryText,
        )
    }
}
