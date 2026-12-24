package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.color.fill
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.another_color
import io.github.guluevruslan.bybb.ui.generated.resources.close
import io.github.guluevruslan.bybb.ui.generated.resources.color_label
import io.github.guluevruslan.bybb.ui.generated.resources.color_number
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import org.jetbrains.compose.resources.stringResource

private val RainbowColors = listOf(
    Color(0xFFE0508F),
    Color(0xFFEE7A1D),
    Color(0xFFCFE06A),
    Color(0xFF2FA56C),
    Color(0xFF1F9FB3),
    Color(0xFF7C58E4),
    Color(0xFFE0508F),
)

private val SheetDim = Color(0xFF17181A).copy(alpha = 0.6f)

private data class SwatchItem(
    val description: String,
    val selected: Boolean,
    val brush: Brush,
    val onClick: () -> Unit,
)

private fun ProgramColor.toComposeColor(): Color = Color(0xFF000000L or rgb.toLong())

@Composable
private fun Swatch(
    item: SwatchItem,
    maxDiameter: Dp,
    touchHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val ring = if (item.selected) colors.text else Color.Transparent
    BoxWithConstraints(
        modifier = modifier
            .height(touchHeight)
            .selectable(
                selected = item.selected,
                role = Role.RadioButton,
                onClick = item.onClick,
            )
            .semantics { contentDescription = item.description },
        contentAlignment = Alignment.Center,
    ) {
        val diameter = minOf(maxWidth, maxDiameter)
        Box(
            modifier = Modifier
                .size(diameter)
                .clip(CircleShape)
                .border(3.dp, ring, CircleShape)
                .padding(4.dp)
                .clip(CircleShape)
                .background(item.brush),
        )
    }
}

@Composable
private fun RowScope.SwatchCell(
    item: SwatchItem,
    maxDiameter: Dp,
    touchHeight: Dp,
    weighted: Boolean,
) {
    Swatch(
        item = item,
        maxDiameter = maxDiameter,
        touchHeight = touchHeight,
        modifier = if (weighted) Modifier.weight(1f) else Modifier.width(maxDiameter),
    )
}

@Composable
fun ColorRow(
    selected: ProgramColor,
    onSelect: (ProgramColor) -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val dark = colors == DarkBybbColors
    val selectedMain = selected in ProgramColor.MAIN
    val moreBrush = if (selectedMain) {
        Brush.sweepGradient(RainbowColors)
    } else {
        SolidColor(selected.fill(dark).toComposeColor())
    }
    val items = ProgramColor.MAIN.mapIndexed { index, color ->
        SwatchItem(
            description = stringResource(Res.string.color_number, index + 1),
            selected = selected == color,
            brush = SolidColor(color.fill(dark).toComposeColor()),
            onClick = { onSelect(color) },
        )
    } + SwatchItem(
        description = stringResource(Res.string.another_color),
        selected = !selectedMain,
        brush = moreBrush,
        onClick = onMore,
    )
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.color_label),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 15.sp,
                lineHeight = 20.sp,
            ),
            color = colors.text,
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val fits = maxWidth >= 46.dp * items.size
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                items.forEach { item ->
                    SwatchCell(
                        item = item,
                        maxDiameter = 46.dp,
                        touchHeight = 48.dp,
                        weighted = !fits,
                    )
                }
            }
        }
    }
}

@Composable
fun ColorSheet(
    selected: ProgramColor,
    onSelect: (ProgramColor) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val dark = colors == DarkBybbColors
    val closeLabel = stringResource(Res.string.close)
    val sheetItems = ProgramColor.MORE.withIndex().chunked(6).map { row ->
        row.map { entry ->
            SwatchItem(
                description = stringResource(Res.string.color_number, entry.index + 7),
                selected = selected == entry.value,
                brush = SolidColor(entry.value.fill(dark).toComposeColor()),
                onClick = { onSelect(entry.value) },
            )
        }
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SheetDim),
    ) {
        val maxSheetHeight = (maxHeight - 48.dp).coerceAtLeast(0.dp)
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(role = Role.Button, onClick = onClose)
                .semantics { contentDescription = closeLabel },
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(colors.sheet)
                .pointerInput(Unit) {
                    detectTapGestures { }
                }
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(Res.string.another_color),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W700,
                        fontSize = 20.sp,
                        lineHeight = 27.sp,
                    ),
                    color = colors.text,
                )
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val fits = maxWidth >= 54.dp * 6
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        sheetItems.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (fits) {
                                    Arrangement.SpaceBetween
                                } else {
                                    Arrangement.spacedBy(8.dp)
                                },
                            ) {
                                row.forEach { item ->
                                    SwatchCell(
                                        item = item,
                                        maxDiameter = 54.dp,
                                        touchHeight = 54.dp,
                                        weighted = !fits,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
