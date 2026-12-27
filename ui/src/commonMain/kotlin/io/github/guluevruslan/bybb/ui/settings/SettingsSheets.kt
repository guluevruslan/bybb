package io.github.guluevruslan.bybb.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.lock.AppLockChoice
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.NumberRow
import io.github.guluevruslan.bybb.ui.components.NumberTextField
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.RestTimerSwitchRow
import io.github.guluevruslan.bybb.ui.components.WeightStepSection
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.decimal_separator
import io.github.guluevruslan.bybb.ui.generated.resources.prep_label
import io.github.guluevruslan.bybb.ui.generated.resources.prep_less
import io.github.guluevruslan.bybb.ui.generated.resources.prep_more
import io.github.guluevruslan.bybb.ui.generated.resources.prep_title
import io.github.guluevruslan.bybb.ui.generated.resources.rest_between_sets
import io.github.guluevruslan.bybb.ui.generated.resources.rest_change
import io.github.guluevruslan.bybb.ui.generated.resources.rest_less
import io.github.guluevruslan.bybb.ui.generated.resources.rest_more
import io.github.guluevruslan.bybb.ui.generated.resources.save
import io.github.guluevruslan.bybb.ui.generated.resources.settings_add_rest
import io.github.guluevruslan.bybb.ui.generated.resources.settings_default_title
import io.github.guluevruslan.bybb.ui.generated.resources.settings_extend_note
import io.github.guluevruslan.bybb.ui.generated.resources.settings_extend_own_description
import io.github.guluevruslan.bybb.ui.generated.resources.settings_extend_own_hint
import io.github.guluevruslan.bybb.ui.generated.resources.settings_lock
import io.github.guluevruslan.bybb.ui.generated.resources.settings_lock_note
import io.github.guluevruslan.bybb.ui.generated.resources.step_own
import io.github.guluevruslan.bybb.ui.generated.resources.weight_step_label
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.workout.weightUnitLabel
import org.jetbrains.compose.resources.stringResource

@Composable
private fun SettingsSheetTitle(title: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = title,
        modifier = Modifier.fillMaxWidth(),
        style = TextStyle(
            fontFamily = typography.headingFont,
            fontWeight = FontWeight.W800,
            fontSize = 28.sp,
            lineHeight = 28.sp,
        ),
        color = colors.text,
    )
}

@Composable
fun SettingsRestSheet(
    draft: SettingsDraft,
    onDraft: (SettingsDraft) -> Unit,
    onWheel: () -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BottomSheet(
        onClose = onClose,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp),
        spacing = 18.dp,
    ) {
        SettingsSheetTitle(stringResource(Res.string.settings_default_title))
        RestTimerSwitchRow(
            on = draft.restSeconds > 0,
            onToggle = { next -> onDraft(draft.withRestTimer(next)) },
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
                    if (draft.restSeconds < AppSettings.MAX_REST_SECONDS) onDraft(draft.restBy(10))
                },
                changeDescription = stringResource(Res.string.rest_change, restText),
                onChange = onWheel,
            )
        }
        PrimaryButton(
            text = stringResource(Res.string.save),
            onClick = onSave,
        )
    }
}

@Composable
fun SettingsExtendSheet(
    draft: SettingsDraft,
    onDraft: (SettingsDraft) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    BottomSheet(
        onClose = onClose,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp),
        spacing = 18.dp,
    ) {
        SettingsSheetTitle(stringResource(Res.string.settings_add_rest))
        Column(modifier = Modifier.fillMaxWidth()) {
            AppSettings.EXTEND_PRESETS.forEach { seconds ->
                SettingsChoiceRow(
                    label = secondsText(seconds),
                    selected = draft.extendPreset == seconds,
                    onClick = { onDraft(draft.withExtendPreset(seconds)) },
                )
            }
            SettingsChoiceRow(
                label = stringResource(Res.string.step_own),
                selected = draft.extendPreset == null,
                onClick = {
                    if (draft.extendPreset != null) onDraft(draft.withExtendOwn(""))
                },
            )
        }
        if (draft.extendPreset == null) {
            ExtendOwnField(
                text = draft.extendOwn,
                onValueChange = { text -> onDraft(draft.withExtendOwn(text)) },
            )
        }
        Text(
            text = stringResource(Res.string.settings_extend_note),
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 14.sp,
                lineHeight = 19.sp,
            ),
            color = colors.secondaryText,
        )
        PrimaryButton(
            text = stringResource(Res.string.save),
            enabled = draft.extendValid,
            onClick = onSave,
        )
    }
}

@Composable
fun SettingsLockSheet(
    choice: AppLockChoice,
    onSelect: (AppLockChoice) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    BottomSheet(
        onClose = onClose,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp),
        spacing = 18.dp,
    ) {
        SettingsSheetTitle(stringResource(Res.string.settings_lock))
        Column(modifier = Modifier.fillMaxWidth()) {
            AppLockChoice.entries.forEach { option ->
                SettingsChoiceRow(
                    label = lockChoiceText(option),
                    selected = option == choice,
                    onClick = { onSelect(option) },
                )
            }
        }
        Text(
            text = stringResource(Res.string.settings_lock_note),
            modifier = Modifier.fillMaxWidth(),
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
fun SettingsChoiceSheet(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BottomSheet(
        onClose = onClose,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp),
        spacing = 18.dp,
    ) {
        SettingsSheetTitle(title)
        Column(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, label ->
                SettingsChoiceRow(
                    label = label,
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                )
            }
        }
    }
}

@Composable
private fun SettingsChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(22.dp)
                    .border(
                        width = if (selected) 7.dp else 2.dp,
                        color = if (selected) colors.primaryFill else colors.line,
                        shape = CircleShape,
                    ),
            )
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.line),
        )
    }
}

@Composable
private fun ExtendOwnField(
    text: String,
    onValueChange: (String) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val description = stringResource(Res.string.settings_extend_own_description)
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
            keyboardType = KeyboardType.Number,
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    innerTextField()
                }
            },
        )
        Text(
            text = stringResource(Res.string.settings_extend_own_hint),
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
fun SettingsStepSheet(
    draft: SettingsDraft,
    onDraft: (SettingsDraft) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val separator = stringResource(Res.string.decimal_separator).first()
    BottomSheet(
        onClose = onClose,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp),
        spacing = 18.dp,
    ) {
        SettingsSheetTitle(
            stringResource(Res.string.weight_step_label, weightUnitLabel(draft.unit)),
        )
        WeightStepSection(
            selectedGrams = draft.stepGrams,
            ownStep = draft.ownStep,
            onPreset = { grams -> onDraft(draft.withStepPreset(grams)) },
            onOwn = { text -> onDraft(draft.withOwnStep(text)) },
            decimalSeparator = separator,
            unit = draft.unit,
        )
        PrimaryButton(
            text = stringResource(Res.string.save),
            enabled = draft.stepValid,
            onClick = onSave,
        )
    }
}

@Composable
fun SettingsPrepSheet(
    draft: SettingsDraft,
    onDraft: (SettingsDraft) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BottomSheet(
        onClose = onClose,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp),
        spacing = 18.dp,
    ) {
        SettingsSheetTitle(stringResource(Res.string.prep_title))
        NumberRow(
            label = stringResource(Res.string.prep_label),
            value = draft.prepSeconds.toString(),
            lessDescription = stringResource(Res.string.prep_less),
            moreDescription = stringResource(Res.string.prep_more),
            onLess = {
                if (draft.prepSeconds > 0) onDraft(draft.prepBy(-1))
            },
            onMore = {
                if (draft.prepSeconds < SetTimer.MAX_PREP_SECONDS) onDraft(draft.prepBy(1))
            },
        )
        PrimaryButton(
            text = stringResource(Res.string.save),
            onClick = onSave,
        )
    }
}
