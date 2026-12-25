package io.github.guluevruslan.bybb.ui.item

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.ExerciseTile
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.figure.FigureMove
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.decimal_separator
import io.github.guluevruslan.bybb.ui.generated.resources.how_to
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_hint
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_label
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_less
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_more
import io.github.guluevruslan.bybb.ui.generated.resources.prep_label
import io.github.guluevruslan.bybb.ui.generated.resources.prep_less
import io.github.guluevruslan.bybb.ui.generated.resources.prep_more
import io.github.guluevruslan.bybb.ui.generated.resources.rest_between_sets
import io.github.guluevruslan.bybb.ui.generated.resources.rest_change
import io.github.guluevruslan.bybb.ui.generated.resources.rest_less
import io.github.guluevruslan.bybb.ui.generated.resources.rest_more
import io.github.guluevruslan.bybb.ui.generated.resources.rest_timer
import io.github.guluevruslan.bybb.ui.generated.resources.rest_timer_off
import io.github.guluevruslan.bybb.ui.generated.resources.rest_timer_on
import io.github.guluevruslan.bybb.ui.generated.resources.step_own
import io.github.guluevruslan.bybb.ui.generated.resources.step_own_description
import io.github.guluevruslan.bybb.ui.generated.resources.step_own_hint
import io.github.guluevruslan.bybb.ui.generated.resources.step_own_placeholder
import io.github.guluevruslan.bybb.ui.generated.resources.weight_step_label
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun ItemSheet(
    name: String,
    move: FigureMove,
    draft: ItemDraft,
    saveText: String,
    onDraft: (ItemDraft) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onHow: (() -> Unit)? = null,
    removeText: String? = null,
    onRemove: () -> Unit = {},
    onRest: () -> Unit = {},
    defaultRestSeconds: Int = AppSettings.DEFAULT_REST_SECONDS,
) {
    val colors = BybbTheme.colors
    BottomSheet(
        onClose = onClose,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp),
        spacing = 18.dp,
    ) {
        SheetHeader(name = name, move = move, onHow = onHow)
        if (draft.kind != ItemKind.ACTIVITY) {
            RestTimerRow(
                draft = draft,
                onDraft = onDraft,
                defaultRestSeconds = defaultRestSeconds,
            )
            if (draft.restSeconds > 0) {
                val restText = Format.duration(draft.restSeconds)
                NumberRow(
                    label = stringResource(Res.string.rest_between_sets),
                    value = restText,
                    lessDescription = stringResource(Res.string.rest_less),
                    moreDescription = stringResource(Res.string.rest_more),
                    onLess = {
                        if (draft.restSeconds > 10) onDraft(draft.restBy(-10))
                    },
                    onMore = {
                        if (draft.restSeconds < 600) onDraft(draft.restBy(10))
                    },
                    changeDescription = stringResource(Res.string.rest_change, restText),
                    onChange = onRest,
                )
            }
            if (draft.kind == ItemKind.TIMED) {
                NumberRow(
                    label = stringResource(Res.string.prep_label),
                    value = draft.prepSeconds.toString(),
                    lessDescription = stringResource(Res.string.prep_less),
                    moreDescription = stringResource(Res.string.prep_more),
                    onLess = {
                        if (draft.prepSeconds > 0) onDraft(draft.prepBy(-1))
                    },
                    onMore = {
                        if (draft.prepSeconds < 60) onDraft(draft.prepBy(1))
                    },
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberRow(
                    label = stringResource(Res.string.minutes_label),
                    value = draft.minutes.toString(),
                    lessDescription = stringResource(Res.string.minutes_less),
                    moreDescription = stringResource(Res.string.minutes_more),
                    onLess = {
                        if (draft.minutes > 5) onDraft(draft.minutesBy(-5))
                    },
                    onMore = {
                        if (draft.minutes < 600) onDraft(draft.minutesBy(5))
                    },
                )
                Text(
                    text = stringResource(Res.string.minutes_hint),
                    style = TextStyle(
                        fontFamily = BybbTheme.typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
            }
        }
        if (draft.kind == ItemKind.WEIGHT) {
            WeightStepSection(
                draft = draft,
                onDraft = onDraft,
                decimalSeparator = stringResource(Res.string.decimal_separator).first(),
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PrimaryButton(
                text = saveText,
                enabled = draft.canSave,
                onClick = onSave,
            )
            if (removeText != null) {
                RemoveButton(text = removeText, onClick = onRemove)
            }
        }
    }
}

@Composable
private fun SheetHeader(
    name: String,
    move: FigureMove,
    onHow: (() -> Unit)?,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ExerciseTile(move = move)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = TextStyle(
                    fontFamily = typography.headingFont,
                    fontWeight = FontWeight.W800,
                    fontSize = 28.sp,
                    lineHeight = 28.sp,
                ),
                color = colors.text,
            )
            if (onHow != null) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClick = onHow),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = stringResource(Res.string.how_to),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W600,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                        ),
                        color = colors.primaryText,
                    )
                }
            }
        }
    }
}

@Composable
private fun RestTimerRow(
    draft: ItemDraft,
    onDraft: (ItemDraft) -> Unit,
    defaultRestSeconds: Int,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val on = draft.restSeconds > 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = on, role = Role.Switch) { next ->
                onDraft(draft.withRestTimer(next, defaultRestSeconds))
            }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(Res.string.rest_timer),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
            Text(
                text = stringResource(
                    if (on) Res.string.rest_timer_on else Res.string.rest_timer_off,
                ),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.secondaryText,
            )
        }
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (on) colors.primaryFill else colors.line)
                .padding(4.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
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
}

@Composable
private fun NumberRow(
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

@Composable
private fun WeightStepSection(
    draft: ItemDraft,
    onDraft: (ItemDraft) -> Unit,
    decimalSeparator: Char,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val fontScale = LocalDensity.current.fontScale
    val ownLabel = stringResource(Res.string.step_own)
    val stepLabels = ItemDraft.STEPS.map { Format.weight(it, decimalSeparator) } + ownLabel
    val selectedIndex = if (draft.ownStep != null) {
        ItemDraft.STEPS.size
    } else {
        ItemDraft.STEPS.indexOf(draft.stepGrams)
    }
    val onPick: (Int) -> Unit = { index ->
        if (index < ItemDraft.STEPS.size) {
            onDraft(draft.withStep(ItemDraft.STEPS[index]))
        } else {
            onDraft(draft.withOwnStep(""))
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.weight_step_label),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.text,
        )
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
        val own = draft.ownStep
        if (own != null) {
            OwnStepField(
                text = own,
                onValueChange = { onDraft(draft.withOwnStep(it)) },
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
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val description = stringResource(Res.string.step_own_description)
    val placeholder = stringResource(Res.string.step_own_placeholder)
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
        BasicTextField(
            value = text,
            onValueChange = onValueChange,
            modifier = Modifier
                .width(110.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.field)
                .semantics { contentDescription = description },
            textStyle = textStyle.copy(color = colors.text),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            cursorBrush = SolidColor(colors.primaryText),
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
            text = stringResource(Res.string.step_own_hint),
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

@Composable
private fun RemoveButton(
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
                fontWeight = FontWeight.W700,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.destructiveText,
            textAlign = TextAlign.Center,
        )
    }
}
