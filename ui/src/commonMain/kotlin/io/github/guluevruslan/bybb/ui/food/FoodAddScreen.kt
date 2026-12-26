package io.github.guluevruslan.bybb.ui.food

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.BybbTextField
import io.github.guluevruslan.bybb.ui.components.ChoiceChip
import io.github.guluevruslan.bybb.ui.components.NumberStepper
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.SearchField
import io.github.guluevruslan.bybb.ui.components.SheetTitle
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_step_less
import io.github.guluevruslan.bybb.ui.generated.resources.body_step_more
import io.github.guluevruslan.bybb.ui.generated.resources.food_add
import io.github.guluevruslan.bybb.ui.generated.resources.food_add_item
import io.github.guluevruslan.bybb.ui.generated.resources.food_already_recorded
import io.github.guluevruslan.bybb.ui.generated.resources.food_calories
import io.github.guluevruslan.bybb.ui.generated.resources.food_carbs
import io.github.guluevruslan.bybb.ui.generated.resources.food_fat
import io.github.guluevruslan.bybb.ui.generated.resources.food_meal_edit
import io.github.guluevruslan.bybb.ui.generated.resources.food_nothing_found
import io.github.guluevruslan.bybb.ui.generated.resources.food_only_macros
import io.github.guluevruslan.bybb.ui.generated.resources.food_own_dish
import io.github.guluevruslan.bybb.ui.generated.resources.food_own_product
import io.github.guluevruslan.bybb.ui.generated.resources.food_amount_open
import io.github.guluevruslan.bybb.ui.generated.resources.food_protein
import io.github.guluevruslan.bybb.ui.generated.resources.food_quantity
import io.github.guluevruslan.bybb.ui.generated.resources.food_remove
import io.github.guluevruslan.bybb.ui.generated.resources.food_remove_item
import io.github.guluevruslan.bybb.ui.generated.resources.food_repeat
import io.github.guluevruslan.bybb.ui.generated.resources.food_search_food
import io.github.guluevruslan.bybb.ui.generated.resources.food_search_placeholder
import io.github.guluevruslan.bybb.ui.generated.resources.food_title
import io.github.guluevruslan.bybb.ui.generated.resources.food_unit_grams
import io.github.guluevruslan.bybb.ui.generated.resources.log_less
import io.github.guluevruslan.bybb.ui.generated.resources.log_more
import io.github.guluevruslan.bybb.ui.generated.resources.name
import io.github.guluevruslan.bybb.ui.generated.resources.untitled
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FoodAddScreen(
    view: FoodAddView,
    ready: Boolean,
    amount: AmountView?,
    numbers: NumbersView?,
    onBack: () -> Unit,
    onQuery: (String) -> Unit,
    onRepeat: () -> Unit,
    onOnlyMacros: () -> Unit,
    onOwnProduct: () -> Unit,
    onOwnDish: () -> Unit,
    onRow: (FoodAddRow) -> Unit,
    onToggle: (FoodAddRow) -> Unit,
    onRecord: (FoodRecordRow) -> Unit,
    onRemoveRecord: (String) -> Unit,
    onDone: () -> Unit,
    onAmountClose: () -> Unit,
    onAmountText: (String) -> Unit,
    onAmountUnit: (FoodUnitKind) -> Unit,
    onAmountShare: (Int) -> Unit,
    onAmountEditDish: () -> Unit,
    onAmountStep: (Int) -> Unit,
    onAmountConfirm: () -> Unit,
    onAmountRemove: () -> Unit,
    onNumbersClose: () -> Unit,
    onNumbersName: (String) -> Unit,
    onNumbersProtein: (String) -> Unit,
    onNumbersFat: (String) -> Unit,
    onNumbersCarbs: (String) -> Unit,
    onNumbersStepProtein: (Int) -> Unit,
    onNumbersStepFat: (Int) -> Unit,
    onNumbersStepCarbs: (Int) -> Unit,
    onNumbersConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val scroll = rememberScrollState()
    LaunchedEffect(view.query) {
        scroll.scrollTo(0)
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .imePadding()
            .then(
                if (amount != null || numbers != null) {
                    Modifier.clearAndSetSemantics { }
                } else {
                    Modifier
                },
            ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
            ) {
                ScreenHeader(
                    title = stringResource(Res.string.food_title),
                    onBack = onBack,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = view.meal,
                        style = TextStyle(
                            fontFamily = typography.headingFont,
                            fontWeight = FontWeight.W800,
                            fontSize = 42.sp,
                            lineHeight = 42.sp,
                        ),
                        color = colors.text,
                    )
                    SearchField(
                        value = view.query,
                        onValueChange = onQuery,
                        placeholder = stringResource(Res.string.food_search_placeholder),
                        description = stringResource(Res.string.food_search_food),
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            if (ready) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .verticalScroll(scroll)
                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (view.searching) {
                        if (view.notFound) {
                            Text(
                                text = stringResource(Res.string.food_nothing_found),
                                style = TextStyle(
                                    fontFamily = typography.bodyFont,
                                    fontWeight = FontWeight.W700,
                                    fontSize = 18.sp,
                                    lineHeight = 24.sp,
                                ),
                                color = colors.text,
                            )
                            AddOwnProductAction(
                                text = view.addOwnText,
                                onClick = onOwnProduct,
                            )
                        } else if (view.results.isNotEmpty()) {
                            SectionTitle(view.resultsTitle)
                            for (row in view.results) {
                                AddChoiceRow(row = row, onOpen = onRow, onToggle = onToggle)
                            }
                            AddOwnProductAction(
                                text = view.addOwnText,
                                onClick = onOwnProduct,
                            )
                        }
                    } else {
                        val repeat = view.repeat
                        if (repeat != null) {
                            RepeatCard(repeat = repeat, onRepeat = onRepeat)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (view.hasNorm) {
                                FoodTile(
                                    icon = BybbIconKind.CALC,
                                    text = stringResource(Res.string.food_only_macros),
                                    onClick = onOnlyMacros,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            FoodTile(
                                icon = BybbIconKind.PLUS,
                                text = stringResource(Res.string.food_own_product),
                                onClick = onOwnProduct,
                                modifier = Modifier.weight(1f),
                            )
                            FoodTile(
                                icon = BybbIconKind.FOOD,
                                text = stringResource(Res.string.food_own_dish),
                                onClick = onOwnDish,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (view.recorded.isNotEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(0.dp),
                            ) {
                                SectionTitle(stringResource(Res.string.food_already_recorded))
                                for (row in view.recorded) {
                                    AddRecordRow(
                                        row = row,
                                        onOpen = onRecord,
                                        onRemove = onRemoveRecord,
                                    )
                                }
                            }
                        }
                        if (view.frequent.isNotEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(0.dp),
                            ) {
                                SectionTitle(view.frequentTitle)
                                for (row in view.frequent) {
                                    AddChoiceRow(row = row, onOpen = onRow, onToggle = onToggle)
                                }
                            }
                        }
                    }
                }
            }
        }
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.line),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                PrimaryButton(
                    text = view.doneText,
                    onClick = onDone,
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                )
            }
        }
    }
    if (amount != null) {
        AmountSheet(
            view = amount,
            onClose = onAmountClose,
            onText = onAmountText,
            onUnit = onAmountUnit,
            onShare = onAmountShare,
            onEditDish = onAmountEditDish,
            onStep = onAmountStep,
            onConfirm = onAmountConfirm,
            onRemove = onAmountRemove,
        )
    }
    if (numbers != null) {
        NumbersSheet(
            view = numbers,
            onClose = onNumbersClose,
            onName = onNumbersName,
            onProtein = onNumbersProtein,
            onFat = onNumbersFat,
            onCarbs = onNumbersCarbs,
            onStepProtein = onNumbersStepProtein,
            onStepFat = onNumbersStepFat,
            onStepCarbs = onNumbersStepCarbs,
            onConfirm = onNumbersConfirm,
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = TextStyle(
            fontFamily = typography.bodyFont,
            fontWeight = FontWeight.W700,
            fontSize = 18.sp,
            lineHeight = 24.sp,
        ),
        color = colors.text,
    )
}

@Composable
private fun RepeatCard(
    repeat: RepeatMeal,
    onRepeat: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.primaryFill)
            .padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = repeat.title,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = Color.White,
            )
            if (repeat.subtitle.isNotEmpty()) {
                Text(
                    text = repeat.subtitle,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = Color.White,
                )
            }
        }
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .clickable(role = Role.Button, onClick = onRepeat)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(Res.string.food_repeat),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.primaryFill,
            )
        }
    }
}

@Composable
private fun FoodTile(
    icon: BybbIconKind,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 22.dp,
            color = colors.text,
        )
        Text(
            text = text,
            modifier = Modifier.padding(top = 4.dp),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 14.sp,
                lineHeight = 18.sp,
            ),
            color = colors.text,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ActionButton(
    checked: Boolean,
    title: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val description = stringResource(
        if (checked) Res.string.food_remove_item else Res.string.food_add_item,
        title,
    )
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (checked) colors.primaryFill else colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        BybbIcon(
            icon = if (checked) BybbIconKind.CHECK else BybbIconKind.PLUS,
            contentDescription = null,
            size = 24.dp,
            color = if (checked) Color.White else colors.text,
        )
    }
}

@Composable
private fun AddChoiceRow(
    row: FoodAddRow,
    onOpen: (FoodAddRow) -> Unit,
    onToggle: (FoodAddRow) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val openLabel = stringResource(Res.string.food_amount_open, row.title)
    val mark = row.mark
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 62.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 60.dp)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = openLabel,
                        onClick = { onOpen(row) },
                    )
                    .then(
                        if (mark != null) {
                            Modifier.semantics { contentDescription = mark }
                        } else {
                            Modifier
                        },
                    )
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                OwnMarkedTitle(
                    title = row.title,
                    mark = mark,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W600,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.text,
                    brand = row.brand,
                )
                Text(
                    text = row.subtitle,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
            }
            ActionButton(
                checked = row.checked,
                title = row.title,
                onClick = { onToggle(row) },
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.line),
        )
    }
}

@Composable
private fun AddRecordRow(
    row: FoodRecordRow,
    onOpen: (FoodRecordRow) -> Unit,
    onRemove: (String) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val openLabel = stringResource(Res.string.food_meal_edit, row.title)
    val mark = row.mark
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 62.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 60.dp)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = openLabel,
                        onClick = { onOpen(row) },
                    )
                    .then(
                        if (mark != null) {
                            Modifier.semantics { contentDescription = mark }
                        } else {
                            Modifier
                        },
                    )
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                OwnMarkedTitle(
                    title = row.title,
                    mark = mark,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W600,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.text,
                    brand = row.brand,
                )
                Text(
                    text = row.subtitle,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
            }
            ActionButton(
                checked = true,
                title = row.title,
                onClick = { onRemove(row.id) },
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.line),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AmountSheet(
    view: AmountView,
    onClose: () -> Unit,
    onText: (String) -> Unit,
    onUnit: (FoodUnitKind) -> Unit,
    onShare: (Int) -> Unit,
    onEditDish: () -> Unit,
    onStep: (Int) -> Unit,
    onConfirm: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val lessLabel = stringResource(Res.string.log_less)
    val moreLabel = stringResource(Res.string.log_more)
    val quantityLabel = stringResource(Res.string.food_quantity)
    val removeLabel = stringResource(Res.string.food_remove)
    BottomSheet(
        onClose = onClose,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 8.dp),
        spacing = 12.dp,
        footer = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (!view.isTotals) {
                        PrimaryButton(
                            text = view.confirmText,
                            onClick = onConfirm,
                            enabled = view.canConfirm,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (view.removable) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(role = Role.Button, onClick = onRemove),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = removeLabel,
                                style = TextStyle(
                                    fontFamily = typography.bodyFont,
                                    fontWeight = FontWeight.W700,
                                    fontSize = 16.sp,
                                    lineHeight = 21.6.sp,
                                ),
                                color = colors.destructiveText,
                            )
                        }
                    }
                }
            }
        },
    ) {
        OwnMarkedTitle(
            title = view.title,
            mark = null,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 20.sp,
                lineHeight = 27.sp,
            ),
            color = colors.text,
            modifier = Modifier.fillMaxWidth(),
            brand = view.brand,
        )
        if (!view.isTotals) {
            if (view.chips.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (chip in view.chips) {
                        ChoiceChip(
                            text = chip.label,
                            selected = chip.selected,
                            onClick = {
                                val share = chip.share
                                if (share != null) onShare(share) else onUnit(chip.kind)
                            },
                            minHeight = 48.dp,
                            corner = 22.dp,
                            horizontalPadding = 16.dp,
                        )
                    }
                }
            }
            if (view.showStepper) {
                NumberStepper(
                    value = view.countText,
                    onValueChange = onText,
                    lessDescription = lessLabel,
                    moreDescription = moreLabel,
                    inputDescription = quantityLabel,
                    onLess = { onStep(-1) },
                    onMore = { onStep(1) },
                    hint = view.hint,
                    big = true,
                )
            } else if (view.shareWeightText.isNotEmpty()) {
                Text(
                    text = view.shareWeightText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    style = TextStyle(
                        fontFamily = typography.headingFont,
                        fontWeight = FontWeight.W800,
                        fontSize = 40.sp,
                        lineHeight = 40.sp,
                        textAlign = TextAlign.Center,
                    ),
                    color = colors.text,
                )
            }
            val warningText = view.warningText
            if (warningText != null) {
                Text(
                    text = warningText,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
                val editText = view.editDishText
                if (editText != null) {
                    TextAction(
                        text = editText,
                        icon = BybbIconKind.PEN,
                        onClick = onEditDish,
                    )
                }
            }
        }
        NutrientGrid(cells = view.nutrients)
    }
}

@Composable
internal fun NutrientGrid(cells: List<NutrientCell>) {
    val colors = BybbTheme.colors
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val inner = (maxWidth - 24.dp).coerceAtLeast(0.dp)
        val gaps = 8.dp * (cells.size - 1).coerceAtLeast(0)
        val perCell = if (cells.isEmpty()) 0.dp else (inner - gaps) / cells.size
        val twoRows = cells.size == 4 && perCell < 72.dp * fontScale
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.field)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (twoRows) {
                for (rowCells in cells.chunked(2)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (cell in rowCells) {
                            NutrientCellView(cell = cell, modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (cell in cells) {
                        NutrientCellView(cell = cell, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun NutrientCellView(cell: NutrientCell, modifier: Modifier = Modifier) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = cell.value,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 20.sp,
                lineHeight = 26.sp,
            ),
            color = colors.text,
            textAlign = TextAlign.Center,
        )
        Text(
            text = cell.label,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 13.sp,
                lineHeight = 17.sp,
            ),
            color = colors.secondaryText,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun NumbersSheet(
    view: NumbersView,
    onClose: () -> Unit,
    onName: (String) -> Unit,
    onProtein: (String) -> Unit,
    onFat: (String) -> Unit,
    onCarbs: (String) -> Unit,
    onStepProtein: (Int) -> Unit,
    onStepFat: (Int) -> Unit,
    onStepCarbs: (Int) -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val nameLabel = stringResource(Res.string.name)
    val untitled = stringResource(Res.string.untitled)
    val proteinLabel = stringResource(Res.string.food_protein)
    val fatLabel = stringResource(Res.string.food_fat)
    val carbsLabel = stringResource(Res.string.food_carbs)
    val caloriesLabel = stringResource(Res.string.food_calories)
    val grams = stringResource(Res.string.food_unit_grams)
    val addLabel = stringResource(Res.string.food_add)
    BottomSheet(
        onClose = onClose,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 8.dp),
        spacing = 12.dp,
        footer = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                PrimaryButton(
                    text = addLabel,
                    onClick = onConfirm,
                    enabled = view.canConfirm,
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                )
            }
        },
    ) {
        SheetTitle(stringResource(Res.string.food_only_macros))
        BybbTextField(
            value = view.name,
            onValueChange = onName,
            placeholder = untitled,
            label = nameLabel,
        )
        NumberStepper(
            label = proteinLabel,
            value = view.protein,
            onValueChange = onProtein,
            lessDescription = stringResource(Res.string.body_step_less, proteinLabel),
            moreDescription = stringResource(Res.string.body_step_more, proteinLabel),
            inputDescription = proteinLabel,
            onLess = { onStepProtein(-1) },
            onMore = { onStepProtein(1) },
            suffix = grams,
        )
        NumberStepper(
            label = fatLabel,
            value = view.fat,
            onValueChange = onFat,
            lessDescription = stringResource(Res.string.body_step_less, fatLabel),
            moreDescription = stringResource(Res.string.body_step_more, fatLabel),
            inputDescription = fatLabel,
            onLess = { onStepFat(-1) },
            onMore = { onStepFat(1) },
            suffix = grams,
        )
        NumberStepper(
            label = carbsLabel,
            value = view.carbs,
            onValueChange = onCarbs,
            lessDescription = stringResource(Res.string.body_step_less, carbsLabel),
            moreDescription = stringResource(Res.string.body_step_more, carbsLabel),
            inputDescription = carbsLabel,
            onLess = { onStepCarbs(-1) },
            onMore = { onStepCarbs(1) },
            suffix = grams,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = caloriesLabel,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                ),
                color = colors.text,
            )
            Text(
                text = view.kcalText,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                ),
                color = colors.text,
            )
        }
    }
}
