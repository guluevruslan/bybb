package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.NumberStepper
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.SecondaryButton
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.components.TimeSheet
import io.github.guluevruslan.bybb.ui.components.TimeSheetKind
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_step_less
import io.github.guluevruslan.bybb.ui.generated.resources.body_step_more
import io.github.guluevruslan.bybb.ui.generated.resources.food_skip_label
import io.github.guluevruslan.bybb.ui.generated.resources.intake_dose
import io.github.guluevruslan.bybb.ui.generated.resources.intake_edit_item
import io.github.guluevruslan.bybb.ui.generated.resources.intake_open_item
import io.github.guluevruslan.bybb.ui.generated.resources.intake_taken
import io.github.guluevruslan.bybb.ui.generated.resources.intake_time_taken
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_capsule
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_drop
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_g
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_iu
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_mg
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_ml
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unit_tablet
import io.github.guluevruslan.bybb.ui.generated.resources.intake_unmark_action
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun IntakeMarkSheet(
    view: IntakeSheetView,
    draft: IntakeSheetDraft,
    saving: Boolean,
    onClose: () -> Unit,
    onAmount: (String) -> Unit,
    onStep: (Int) -> Unit,
    onOpenTime: () -> Unit,
    onCloseTime: () -> Unit,
    onTime: (Int, Int) -> Unit,
    onTaken: () -> Unit,
    onSkip: () -> Unit,
    onUnmark: () -> Unit,
    onOpenItem: () -> Unit,
    onEditItem: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val doseLabel = stringResource(Res.string.intake_dose)
    val timeLabel = stringResource(Res.string.intake_time_taken)
    val takenLabel = stringResource(Res.string.intake_taken)
    val skipLabel = stringResource(Res.string.food_skip_label)
    val unmarkLabel = stringResource(Res.string.intake_unmark_action)
    val lessLabel = stringResource(Res.string.body_step_less, doseLabel)
    val moreLabel = stringResource(Res.string.body_step_more, doseLabel)
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (draft.timeOpen) {
                        Modifier.clearAndSetSemantics {}
                    } else {
                        Modifier
                    },
                ),
        ) {
            BottomSheet(
                onClose = onClose,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 22.dp,
                    bottom = 20.dp,
                ),
                spacing = 12.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = view.name,
                        modifier = Modifier.weight(1f),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W700,
                            fontSize = 20.sp,
                            lineHeight = 27.sp,
                        ),
                        color = colors.text,
                    )
                    if (view.canEdit) {
                        SheetIconButton(
                            icon = BybbIconKind.PEN,
                            description = stringResource(Res.string.intake_edit_item, view.name),
                            onClick = onEditItem,
                        )
                    }
                    if (view.canOpen) {
                        SheetIconButton(
                            icon = BybbIconKind.NEXT,
                            description = stringResource(Res.string.intake_open_item, view.name),
                            onClick = onOpenItem,
                        )
                    }
                }
                Text(
                    text = view.whenText,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
                NumberStepper(
                    value = draft.amount,
                    onValueChange = onAmount,
                    lessDescription = lessLabel,
                    moreDescription = moreLabel,
                    inputDescription = doseLabel,
                    onLess = { onStep(-1) },
                    onMore = { onStep(1) },
                    label = doseLabel,
                    suffix = doseUnitSuffix(view.unit),
                )
                if (view.showTime) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable(role = Role.Button, onClick = onOpenTime),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = timeLabel,
                            modifier = Modifier.weight(1f),
                            style = TextStyle(
                                fontFamily = typography.bodyFont,
                                fontWeight = FontWeight.W600,
                                fontSize = 16.sp,
                                lineHeight = 21.6.sp,
                            ),
                            color = colors.text,
                        )
                        Text(
                            text = view.timeText,
                            style = TextStyle(
                                fontFamily = typography.bodyFont,
                                fontWeight = FontWeight.W700,
                                fontSize = 16.sp,
                                lineHeight = 21.6.sp,
                            ),
                            color = colors.text,
                        )
                        BybbIcon(
                            icon = BybbIconKind.NEXT,
                            contentDescription = null,
                            size = 20.dp,
                            color = colors.secondaryText,
                        )
                    }
                }
                PrimaryButton(
                    text = takenLabel,
                    onClick = onTaken,
                    enabled = view.amountValid && !saving,
                    modifier = Modifier.fillMaxWidth(),
                )
                SecondaryButton(
                    text = skipLabel,
                    onClick = onSkip,
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (view.hasMark) {
                    TextAction(
                        text = unmarkLabel,
                        icon = BybbIconKind.ERASE,
                        onClick = onUnmark,
                    )
                }
            }
        }
        if (draft.timeOpen) {
            TimeSheet(
                title = timeLabel,
                first = draft.takenAt?.hour ?: draft.time.hour,
                second = draft.takenAt?.minute ?: draft.time.minute,
                kind = TimeSheetKind.CLOCK,
                onCancel = onCloseTime,
                onDone = onTime,
            )
        }
    }
}

@Composable
private fun SheetIconButton(
    icon: BybbIconKind,
    description: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.CenterEnd,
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
internal fun doseUnitSuffix(unit: DoseUnit): String = when (unit) {
    DoseUnit.CAPSULE -> stringResource(Res.string.intake_unit_capsule)
    DoseUnit.TABLET -> stringResource(Res.string.intake_unit_tablet)
    DoseUnit.MG -> stringResource(Res.string.intake_unit_mg)
    DoseUnit.G -> stringResource(Res.string.intake_unit_g)
    DoseUnit.ML -> stringResource(Res.string.intake_unit_ml)
    DoseUnit.DROP -> stringResource(Res.string.intake_unit_drop)
    DoseUnit.IU -> stringResource(Res.string.intake_unit_iu)
}
