package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import io.github.guluevruslan.bybb.ui.theme.BybbTheme

/**
 * A single-line number field that takes its text from outside as a [String].
 *
 * A tap that focuses the field selects the whole number, so the first typed digit replaces it;
 * a second tap places the cursor as usual. A focus request through the keyboard or code does the
 * same. When the caller changes [value] (a cleanup, the steps plus and minus or a unit chip), the
 * field shows the new text with the cursor at the end and nothing selected. [clean] removes
 * characters from the typed text; the cursor stays in place when it changes nothing.
 */
@Composable
fun NumberTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = TextStyle(color = BybbTheme.colors.text),
    keyboardType: KeyboardType = KeyboardType.Decimal,
    clean: (String) -> String = { it },
    onFocusChange: ((Boolean) -> Unit)? = null,
    decorationBox: @Composable (innerTextField: @Composable () -> Unit) -> Unit = { it() },
) {
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(value, selection = TextRange(value.length)))
    }
    var wasFocused by remember { mutableStateOf(false) }
    var selectAllGesture by remember { mutableStateOf(false) }
    SideEffect {
        if (fieldValue.text != value) {
            fieldValue = TextFieldValue(value, selection = TextRange(value.length))
        }
    }
    BasicTextField(
        value = fieldValue,
        onValueChange = { raw ->
            if (selectAllGesture && raw.text == fieldValue.text) {
                fieldValue = raw.copy(
                    selection = TextRange(0, raw.text.length),
                    composition = null,
                )
            } else {
                val cleaned = clean(raw.text)
                val next = if (cleaned == raw.text) {
                    raw
                } else {
                    TextFieldValue(
                        text = cleaned,
                        selection = TextRange(cleaned.length),
                        composition = null,
                    )
                }
                fieldValue = next
                onValueChange(cleaned)
            }
        },
        modifier = modifier
            .onFocusChanged { state ->
                if (state.isFocused && !wasFocused) {
                    fieldValue = fieldValue.copy(
                        selection = TextRange(0, fieldValue.text.length),
                        composition = null,
                    )
                } else if (!state.isFocused && wasFocused) {
                    fieldValue = fieldValue.copy(
                        selection = TextRange(fieldValue.text.length),
                        composition = null,
                    )
                }
                wasFocused = state.isFocused
                onFocusChange?.invoke(state.isFocused)
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    selectAllGesture = !wasFocused
                    try {
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Final)
                        } while (event.changes.any { it.pressed })
                    } finally {
                        selectAllGesture = false
                    }
                }
            },
        textStyle = textStyle,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        cursorBrush = SolidColor(BybbTheme.colors.primaryText),
        decorationBox = decorationBox,
    )
}
