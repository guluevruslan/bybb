package io.github.guluevruslan.bybb.ui.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.color.figureColors
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.figure.Figure
import io.github.guluevruslan.bybb.ui.figure.FigureColors
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.lock_message
import io.github.guluevruslan.bybb.ui.generated.resources.lock_open
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

private val LockFigureColors: FigureColors = run {
    val palette = figureColors(ProgramColor(0x1F3FD6))
    FigureColors(
        body = palette.body.toColor(),
        far = palette.far.toColor(),
        accent = palette.accent.toColor(),
        plate = palette.plate.toColor(),
    )
}

private fun ProgramColor.toColor(): Color = Color(0xFF000000L or rgb.toLong())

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
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Figure(
                move = FigureMove.MEDITATION,
                colors = LockFigureColors,
                animated = true,
                modifier = Modifier.size(160.dp),
            )
            Text(
                text = "bybb",
                style = TextStyle(
                    fontFamily = typography.headingFont,
                    fontWeight = FontWeight.W800,
                    fontSize = 42.sp,
                    lineHeight = 42.sp,
                ),
                color = colors.text,
            )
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
            PrimaryButton(
                text = stringResource(Res.string.lock_open),
                onClick = onOpen,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
