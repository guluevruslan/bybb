package io.github.guluevruslan.bybb.ui.program

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.color.fill
import io.github.guluevruslan.bybb.core.color.figureColors as coreFigureColors
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.ColorRow
import io.github.guluevruslan.bybb.ui.components.ColorSheet
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.figure.Figure
import io.github.guluevruslan.bybb.ui.figure.FigureColors
import io.github.guluevruslan.bybb.ui.figure.FigureMove
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.choose_exercise
import io.github.guluevruslan.bybb.ui.generated.resources.color_hint
import io.github.guluevruslan.bybb.ui.generated.resources.untitled
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import org.jetbrains.compose.resources.stringResource

private fun ProgramColor.toFormColor(): Color = Color(0xFF000000L or rgb.toLong())

@Composable
internal fun ProgramFormScaffold(
    headerTitle: String,
    onBack: () -> Unit,
    scrollState: ScrollState,
    colorSheet: Boolean,
    selectedColor: ProgramColor,
    onColor: (ProgramColor) -> Unit,
    onColorSheet: (Boolean) -> Unit,
    button: @Composable () -> Unit,
    onViewport: ((LayoutCoordinates) -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .then(if (colorSheet) Modifier.clearAndSetSemantics {} else Modifier),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ScreenHeader(
                title = headerTitle,
                onBack = onBack,
            )
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val pinButton = maxHeight >= 480.dp
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .then(
                                if (onViewport != null) {
                                    Modifier.onGloballyPositioned { onViewport(it) }
                                } else {
                                    Modifier
                                },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            content()
                        }
                        if (!pinButton) {
                            button()
                        }
                    }
                    if (pinButton) {
                        button()
                    }
                }
            }
        }
        if (colorSheet) {
            ColorSheet(
                selected = selectedColor,
                onSelect = { color ->
                    onColor(color)
                    onColorSheet(false)
                },
                onClose = { onColorSheet(false) },
            )
        }
    }
}

@Composable
internal fun ProgramFormTitle(text: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = TextStyle(
            fontFamily = typography.headingFont,
            fontWeight = FontWeight.W800,
            fontSize = 42.sp,
            lineHeight = 42.sp,
        ),
        color = colors.text,
    )
}

@Composable
internal fun ProgramPreviewCard(
    name: String,
    color: ProgramColor,
    move: FigureMove,
    enabled: Boolean,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val dark = colors == DarkBybbColors
    val palette = coreFigureColors(color)
    val figureColors = FigureColors(
        body = palette.body.toFormColor(),
        far = palette.far.toFormColor(),
        accent = palette.accent.toFormColor(),
        plate = palette.plate.toFormColor(),
    )
    val title = name.trim().ifEmpty { stringResource(Res.string.untitled) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(color.fill(dark).toFormColor())
            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = typography.headingFont,
                fontWeight = FontWeight.W800,
                fontSize = 40.sp,
                lineHeight = 40.sp,
            ),
            color = palette.text.toFormColor().copy(alpha = if (enabled) 1f else 0.6f),
        )
        Figure(
            move = move,
            colors = figureColors,
            animated = false,
            modifier = Modifier
                .width(110.dp)
                .height(100.dp),
        )
    }
}

@Composable
internal fun ProgramColorBlock(
    selected: ProgramColor,
    onSelect: (ProgramColor) -> Unit,
    onMore: () -> Unit,
    showHint: Boolean = true,
) {
    val colors = BybbTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ColorRow(
            selected = selected,
            onSelect = onSelect,
            onMore = onMore,
        )
        if (showHint) {
            Text(
                text = stringResource(Res.string.color_hint),
                style = TextStyle(
                    fontFamily = BybbTheme.typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.secondaryText,
            )
        }
    }
}

@Composable
internal fun ProgramChooseButton(onClick: () -> Unit) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val shape = RoundedCornerShape(18.dp)
    val borderColor = colors.secondaryText.copy(alpha = 0.5f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .clip(shape)
            .drawBehind {
                drawRoundRect(
                    color = borderColor,
                    cornerRadius = CornerRadius(18.dp.toPx()),
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(6.dp.toPx(), 5.dp.toPx()),
                        ),
                    ),
                )
            }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BybbIcon(
                icon = BybbIconKind.PLUS,
                contentDescription = null,
                size = 24.dp,
                color = colors.primaryText,
            )
            Text(
                text = stringResource(Res.string.choose_exercise),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.primaryText,
            )
        }
    }
}
