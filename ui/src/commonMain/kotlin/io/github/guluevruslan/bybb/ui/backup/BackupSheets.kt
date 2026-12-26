package io.github.guluevruslan.bybb.ui.backup

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.data.backup.BackupCounts
import io.github.guluevruslan.bybb.data.backup.BackupPreview
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.backup_cancel
import io.github.guluevruslan.bybb.ui.generated.resources.backup_could_not_read
import io.github.guluevruslan.bybb.ui.generated.resources.backup_current_phone
import io.github.guluevruslan.bybb.ui.generated.resources.backup_file_date
import io.github.guluevruslan.bybb.ui.generated.resources.backup_food_days
import io.github.guluevruslan.bybb.ui.generated.resources.backup_hide_password
import io.github.guluevruslan.bybb.ui.generated.resources.backup_intake_items
import io.github.guluevruslan.bybb.ui.generated.resources.backup_password_placeholder
import io.github.guluevruslan.bybb.ui.generated.resources.backup_preview_title
import io.github.guluevruslan.bybb.ui.generated.resources.backup_replace
import io.github.guluevruslan.bybb.ui.generated.resources.backup_replace_note
import io.github.guluevruslan.bybb.ui.generated.resources.backup_save_first
import io.github.guluevruslan.bybb.ui.generated.resources.backup_show_password
import io.github.guluevruslan.bybb.ui.generated.resources.backup_programs_count
import io.github.guluevruslan.bybb.ui.generated.resources.backup_workouts_count
import io.github.guluevruslan.bybb.ui.home.formatDate
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
private fun BackupSheetTitle(title: String) {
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
fun BackupPasswordSheet(
    title: String,
    note: String?,
    password: String,
    error: String?,
    confirmText: String,
    confirmEnabled: Boolean,
    loading: Boolean,
    onPassword: (String) -> Unit,
    onConfirm: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    var shown by remember { mutableStateOf(false) }
    val placeholder = stringResource(Res.string.backup_password_placeholder)
    val showText = stringResource(Res.string.backup_show_password)
    val hideText = stringResource(Res.string.backup_hide_password)
    val fieldStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W600,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    )
    BottomSheet(
        onClose = { if (!loading) onClose() },
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp),
        spacing = 16.dp,
    ) {
        BackupSheetTitle(title)
        if (note != null) {
            Text(
                text = note,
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.field)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                BasicTextField(
                    value = password,
                    onValueChange = { next ->
                        if (!loading) onPassword(next)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = title },
                    enabled = !loading,
                    singleLine = true,
                    textStyle = fieldStyle.copy(color = colors.text),
                    visualTransformation = if (shown) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (confirmEnabled && !loading) onConfirm()
                        },
                    ),
                    cursorBrush = SolidColor(colors.text),
                    decorationBox = { innerTextField ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (password.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    modifier = Modifier.fillMaxWidth(),
                                    style = fieldStyle,
                                    color = colors.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
            }
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = !loading, role = Role.Button) { shown = !shown }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (shown) hideText else showText,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W600,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.primaryText,
                )
            }
        }
        if (error != null) {
            Text(
                text = error,
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W500,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.destructiveText,
            )
        }
        BackupButton(
            text = confirmText,
            onClick = onConfirm,
            enabled = confirmEnabled,
            loading = loading,
        )
    }
}

@Composable
fun BackupPreviewSheet(
    preview: BackupPreview,
    current: BackupCounts?,
    busy: Boolean,
    loadingReplace: Boolean,
    loadingSaveFirst: Boolean,
    onReplace: () -> Unit,
    onSaveFirst: () -> Unit,
    onClose: () -> Unit,
    today: LocalDate,
    modifier: Modifier = Modifier,
    zone: TimeZone = TimeZone.currentSystemDefault(),
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val fileDate = Instant.fromEpochMilliseconds(preview.createdAt)
        .toLocalDateTime(zone)
        .date
    BottomSheet(
        onClose = { if (!busy) onClose() },
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp),
        spacing = 16.dp,
    ) {
        BackupSheetTitle(stringResource(Res.string.backup_preview_title))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.field)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BackupCountsBlock(
                title = stringResource(
                    Res.string.backup_file_date,
                    formatDate(fileDate, today),
                ),
                counts = preview.counts,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.line),
            )
            BackupCountsBlock(
                title = stringResource(Res.string.backup_current_phone),
                counts = current,
            )
        }
        Text(
            text = stringResource(Res.string.backup_replace_note),
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 14.sp,
                lineHeight = 19.sp,
            ),
            color = colors.secondaryText,
        )
        BackupButton(
            text = stringResource(Res.string.backup_replace),
            onClick = onReplace,
            enabled = !busy,
            loading = loadingReplace,
            background = colors.destructiveFill,
            textColor = Color.White,
        )
        BackupButton(
            text = stringResource(Res.string.backup_save_first),
            onClick = onSaveFirst,
            enabled = !busy,
            loading = loadingSaveFirst,
            background = colors.field,
            textColor = colors.text,
        )
        BackupButton(
            text = stringResource(Res.string.backup_cancel),
            onClick = onClose,
            enabled = !busy,
            background = colors.field,
            textColor = colors.text,
        )
    }
}

@Composable
private fun BackupCountsBlock(
    title: String,
    counts: BackupCounts?,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val lineStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W400,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = title,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 16.sp,
                lineHeight = 22.sp,
            ),
            color = colors.text,
        )
        if (counts == null) {
            Text(
                text = stringResource(Res.string.backup_could_not_read),
                style = lineStyle,
                color = colors.secondaryText,
            )
        } else {
            val programs = pluralStringResource(
                Res.plurals.backup_programs_count,
                counts.programs,
                counts.programs,
            )
            val workouts = pluralStringResource(
                Res.plurals.backup_workouts_count,
                counts.finishedWorkouts,
                counts.finishedWorkouts,
            )
            Text(
                text = "$programs, $workouts",
                style = lineStyle,
                color = colors.secondaryText,
            )
            if (counts.foodDays != 0) {
                Text(
                    text = stringResource(Res.string.backup_food_days, counts.foodDays),
                    style = lineStyle,
                    color = colors.secondaryText,
                )
            }
            if (counts.intakeItems != 0) {
                Text(
                    text = stringResource(Res.string.backup_intake_items, counts.intakeItems),
                    style = lineStyle,
                    color = colors.secondaryText,
                )
            }
        }
    }
}
