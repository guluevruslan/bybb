package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.save
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

/**
 * A bottom sheet with a multiline text field. The field starts at three lines and
 * scrolls inside after six; the save button stays visible above the keyboard.
 */
@Composable
fun TextSheet(
    title: String,
    placeholder: String,
    text: String,
    limit: Int,
    onText: (String) -> Unit,
    onClose: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val density = LocalDensity.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val lineHeight = 22.sp
    val lineHeightDp = with(density) { lineHeight.toDp() }
    val minHeight = lineHeightDp * 3 + 28.dp
    val maxHeight = lineHeightDp * 6 + 28.dp
    val textStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W400,
        fontSize = 16.sp,
        lineHeight = lineHeight,
    )
    val saveText = stringResource(Res.string.save)

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
    }

    BottomSheet(
        onClose = onClose,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 12.dp),
        spacing = 12.dp,
        footer = {
            PrimaryButton(
                text = saveText,
                onClick = onSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
            )
        },
    ) {
        SheetTitle(title)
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.field)
                .padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
            BasicTextField(
                value = text,
                onValueChange = { next ->
                    onText(if (limit > 0) next.take(limit) else next)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight, max = maxHeight)
                    .focusRequester(focusRequester)
                    .semantics { contentDescription = title },
                textStyle = textStyle.copy(color = colors.text),
                singleLine = false,
                maxLines = Int.MAX_VALUE,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Default,
                ),
                cursorBrush = SolidColor(colors.text),
                decorationBox = { innerTextField ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (text.isEmpty()) {
                            Text(
                                text = placeholder,
                                modifier = Modifier.fillMaxWidth(),
                                style = textStyle,
                                color = colors.secondaryText,
                            )
                        }
                        innerTextField()
                    }
                },
            )
        }
    }
}
