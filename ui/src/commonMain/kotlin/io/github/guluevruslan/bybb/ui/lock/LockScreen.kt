package io.github.guluevruslan.bybb.ui.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.figure.Figure
import io.github.guluevruslan.bybb.ui.figure.FigureColors
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.lock_message
import io.github.guluevruslan.bybb.ui.generated.resources.lock_open
import io.github.guluevruslan.bybb.ui.theme.BybbColors
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.BybbTypography
import org.jetbrains.compose.resources.stringResource

/**
 * The screen shown over the whole app while the diary is locked. The system prompt
 * opens by itself once at every locking; after a cancel only the button opens it.
 */
@Composable
fun LockScreen(
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val figureColors = FigureColors(
        body = colors.text,
        far = colors.figureFar,
        accent = colors.workingMuscle,
        plate = colors.restTimer,
    )
    LaunchedEffect(Unit) {
        onOpen()
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = maxHeight < 560.dp && maxWidth > maxHeight
            if (wide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Figure(
                        move = FigureMove.PRESS,
                        colors = figureColors,
                        animated = true,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        LockTitle(colors = colors, typography = typography)
                        LockMessage(colors = colors, typography = typography)
                        PrimaryButton(
                            text = stringResource(Res.string.lock_open),
                            onClick = onOpen,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Figure(
                        move = FigureMove.PRESS,
                        colors = figureColors,
                        animated = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 220.dp),
                    )
                    LockTitle(colors = colors, typography = typography)
                    LockMessage(colors = colors, typography = typography)
                    PrimaryButton(
                        text = stringResource(Res.string.lock_open),
                        onClick = onOpen,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun LockTitle(
    colors: BybbColors,
    typography: BybbTypography,
) {
    Text(
        text = "bybb",
        style = TextStyle(
            fontFamily = typography.headingFont,
            fontWeight = FontWeight.W800,
            fontSize = 64.sp,
            lineHeight = 64.sp,
        ),
        color = colors.text,
    )
}

@Composable
private fun LockMessage(
    colors: BybbColors,
    typography: BybbTypography,
) {
    Text(
        text = stringResource(Res.string.lock_message),
        modifier = Modifier.fillMaxWidth(),
        style = TextStyle(
            fontFamily = typography.bodyFont,
            fontWeight = FontWeight.W400,
            fontSize = 16.sp,
            lineHeight = 22.sp,
        ),
        color = colors.secondaryText,
        textAlign = TextAlign.Center,
    )
}
