package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.save
import io.github.guluevruslan.bybb.ui.generated.resources.save_changes_discard
import io.github.guluevruslan.bybb.ui.generated.resources.save_changes_stay
import io.github.guluevruslan.bybb.ui.generated.resources.save_changes_title
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

/**
 * The reusable question asked when leaving a screen with unsaved changes: save,
 * discard or stay on the screen. Closing the sheet, the backdrop or Back stays.
 * When [blocked] is not null the changes cannot be saved: the line explains what is
 * missing and only "discard" and "stay" are offered.
 */
@Composable
fun UnsavedChangesSheet(
    subtitle: String,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onStay: () -> Unit,
    modifier: Modifier = Modifier,
    blocked: String? = null,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    BottomSheet(
        onClose = onStay,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 12.dp,
    ) {
        SheetTitle(stringResource(Res.string.save_changes_title))
        Text(
            text = subtitle,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.secondaryText,
        )
        if (blocked != null) {
            Text(
                text = blocked,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.destructiveText,
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (blocked == null) {
                PrimaryButton(
                    text = stringResource(Res.string.save),
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SecondaryButton(
                text = stringResource(Res.string.save_changes_discard),
                onClick = onDiscard,
            )
            if (blocked != null) {
                SecondaryButton(
                    text = stringResource(Res.string.save_changes_stay),
                    onClick = onStay,
                )
            }
        }
    }
}
