package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
        Text(
            text = stringResource(Res.string.save_changes_title),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 20.sp,
                lineHeight = 27.sp,
            ),
            color = colors.text,
        )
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
        } else {
            PrimaryButton(
                text = stringResource(Res.string.save),
                onClick = onSave,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        SheetButton(
            text = stringResource(Res.string.save_changes_discard),
            onClick = onDiscard,
        )
        if (blocked != null) {
            SheetButton(
                text = stringResource(Res.string.save_changes_stay),
                onClick = onStay,
            )
        }
    }
}

@Composable
private fun SheetButton(
    text: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 18.sp,
                lineHeight = 24.sp,
            ),
            color = colors.text,
            textAlign = TextAlign.Center,
        )
    }
}
