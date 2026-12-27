package io.github.guluevruslan.bybb.ui.item

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.ExerciseTile
import io.github.guluevruslan.bybb.ui.components.NumberRow
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.RestTimerSwitchRow
import io.github.guluevruslan.bybb.ui.components.WeightStepSection
import io.github.guluevruslan.bybb.core.figure.FigureMove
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
import io.github.guluevruslan.bybb.ui.generated.resources.weight_step_label
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.workout.weightUnitLabel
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
            RestTimerSwitchRow(
                on = draft.restSeconds > 0,
                onToggle = { next -> onDraft(draft.withRestTimer(next, defaultRestSeconds)) },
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
                selectedGrams = draft.stepGrams,
                ownStep = draft.ownStep,
                onPreset = { grams -> onDraft(draft.withStep(grams)) },
                onOwn = { text -> onDraft(draft.withOwnStep(text)) },
                decimalSeparator = stringResource(Res.string.decimal_separator).first(),
                unit = draft.unit,
                label = stringResource(Res.string.weight_step_label, weightUnitLabel(draft.unit)),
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
