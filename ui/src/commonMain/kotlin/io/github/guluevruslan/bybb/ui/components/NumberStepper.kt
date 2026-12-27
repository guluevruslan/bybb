package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.theme.BybbTheme

/** The width of the typed field of the small stepper for [suffix] at [fontScale]. */
internal fun smallStepperFieldWidth(suffix: String?, fontScale: Float): Dp {
    val longSuffix = suffix != null && suffix.length > 3
    return ((if (longSuffix) 112f else 88f) * fontScale.coerceIn(1f, 1.5f)).dp
}

/** The real width of the minus button, the field and the plus button of the small stepper. */
internal fun smallStepperControlsWidth(suffix: String?, fontScale: Float): Dp =
    (48 + 8 + 48).dp + smallStepperFieldWidth(suffix, fontScale)

/**
 * A number stepper with a typed value. [big] is the large centered stepper of an amount
 * sheet; otherwise it is a labeled row with a bordered field and +/- buttons.
 */
@Composable
fun NumberStepper(
    value: String,
    onValueChange: (String) -> Unit,
    lessDescription: String,
    moreDescription: String,
    inputDescription: String,
    onLess: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    labelHint: String? = null,
    hint: String? = null,
    suffix: String? = null,
    placeholder: String = "0",
    big: Boolean = false,
    matchWidth: Boolean = true,
    stretch: Boolean = false,
    requestFocus: Boolean = false,
    onFocusRequested: () -> Unit = {},
) {
    if (big) {
        BigNumberStepper(
            value = value,
            onValueChange = onValueChange,
            lessDescription = lessDescription,
            moreDescription = moreDescription,
            inputDescription = inputDescription,
            onLess = onLess,
            onMore = onMore,
            hint = hint,
            placeholder = placeholder,
            modifier = modifier,
        )
    } else {
        SmallNumberStepper(
            value = value,
            onValueChange = onValueChange,
            lessDescription = lessDescription,
            moreDescription = moreDescription,
            inputDescription = inputDescription,
            onLess = onLess,
            onMore = onMore,
            modifier = modifier,
            label = label,
            labelHint = labelHint,
            suffix = suffix,
            placeholder = placeholder,
            matchWidth = matchWidth,
            stretch = stretch,
            requestFocus = requestFocus,
            onFocusRequested = onFocusRequested,
        )
    }
}

@Composable
private fun StepBox(
    icon: BybbIconKind,
    description: String,
    size: Int,
    corner: Int,
    iconSize: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = modifier
            .width(size.dp)
            .height(size.dp)
            .clip(RoundedCornerShape(corner.dp))
            .background(colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = iconSize.dp,
            color = colors.text,
        )
    }
}

@Composable
private fun BigNumberStepper(
    value: String,
    onValueChange: (String) -> Unit,
    lessDescription: String,
    moreDescription: String,
    inputDescription: String,
    onLess: () -> Unit,
    onMore: () -> Unit,
    hint: String?,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val valueSize = (56f / fontScale).coerceAtLeast(34f).sp
    val valueStyle = TextStyle(
        fontFamily = typography.headingFont,
        fontWeight = FontWeight.W800,
        fontSize = valueSize,
        lineHeight = valueSize,
        textAlign = TextAlign.Center,
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StepBox(
            icon = BybbIconKind.MINUS,
            description = lessDescription,
            size = 56,
            corner = 16,
            iconSize = 24,
            onClick = onLess,
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            NumberTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = inputDescription },
                textStyle = valueStyle.copy(color = colors.text),
                decorationBox = { innerTextField ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = valueStyle,
                                    color = colors.secondaryText,
                                    maxLines = 1,
                                )
                            }
                            innerTextField()
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(colors.secondaryText),
                        )
                    }
                },
            )
            if (hint != null && hint.isNotEmpty()) {
                Text(
                    text = hint,
                    modifier = Modifier.padding(top = 6.dp),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                )
            }
        }
        StepBox(
            icon = BybbIconKind.PLUS,
            description = moreDescription,
            size = 56,
            corner = 16,
            iconSize = 24,
            onClick = onMore,
        )
    }
}

@Composable
private fun SmallNumberStepper(
    value: String,
    onValueChange: (String) -> Unit,
    lessDescription: String,
    moreDescription: String,
    inputDescription: String,
    onLess: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    label: String?,
    labelHint: String?,
    suffix: String?,
    placeholder: String,
    matchWidth: Boolean,
    stretch: Boolean,
    requestFocus: Boolean,
    onFocusRequested: () -> Unit,
) {
    val colors = BybbTheme.colors
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val typography = BybbTheme.typography
    val fontScale = LocalDensity.current.fontScale
    val longSuffix = suffix != null && suffix.length > 3
    val fieldWidth = smallStepperFieldWidth(suffix, fontScale)
    val fieldShape = RoundedCornerShape(12.dp)
    val textStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W700,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
        textAlign = TextAlign.End,
    )
    BoxWithConstraints(modifier = if (matchWidth) modifier.fillMaxWidth() else modifier) {
        val controlsWidth = smallStepperControlsWidth(suffix, fontScale)
        val stacked = if (label == null) {
            maxWidth < controlsWidth
        } else {
            maxWidth < (if (longSuffix) 304.dp else 280.dp) * fontScale
        }
        val labelContent: @Composable () -> Unit = {
            if (label != null) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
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
                    if (!labelHint.isNullOrEmpty()) {
                        Text(
                            text = labelHint,
                            style = TextStyle(
                                fontFamily = typography.bodyFont,
                                fontWeight = FontWeight.W400,
                                fontSize = 13.sp,
                                lineHeight = 17.sp,
                            ),
                            color = colors.secondaryText,
                        )
                    }
                }
            }
        }
        val controls: @Composable (Boolean) -> Unit = { fillWidth ->
            Row(
                modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StepBox(
                    icon = BybbIconKind.MINUS,
                    description = lessDescription,
                    size = 48,
                    corner = 14,
                    iconSize = 20,
                    onClick = onLess,
                )
                Row(
                    modifier = (if (fillWidth) Modifier.weight(1f) else Modifier.width(fieldWidth))
                        .heightIn(min = 48.dp)
                        .clip(fieldShape)
                        .border(1.dp, colors.secondaryText, fieldShape)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = textStyle,
                                color = colors.secondaryText,
                                maxLines = 1,
                            )
                        }
                        NumberTextField(
                            value = value,
                            onValueChange = onValueChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .semantics { contentDescription = inputDescription },
                            textStyle = textStyle.copy(color = colors.text),
                        )
                    }
                    if (suffix != null) {
                        Text(
                            text = suffix,
                            style = TextStyle(
                                fontFamily = typography.bodyFont,
                                fontWeight = FontWeight.W700,
                                fontSize = 16.sp,
                                lineHeight = 21.6.sp,
                            ),
                            color = colors.text,
                            maxLines = 1,
                        )
                    }
                }
                StepBox(
                    icon = BybbIconKind.PLUS,
                    description = moreDescription,
                    size = 48,
                    corner = 14,
                    iconSize = 20,
                    onClick = onMore,
                )
                LaunchedEffect(requestFocus) {
                    if (requestFocus) {
                        focusRequester.requestFocus()
                        keyboard?.show()
                        onFocusRequested()
                    }
                }
            }
        }
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                labelContent()
                controls(true)
            }
        } else if (stretch) {
            controls(true)
        } else if (matchWidth) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    labelContent()
                }
                controls(false)
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                labelContent()
                controls(false)
            }
        }
    }
}
