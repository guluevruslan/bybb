package io.github.guluevruslan.bybb.ui.food

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.data.Recalculate
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.BybbTextField
import io.github.guluevruslan.bybb.ui.components.ChoiceChip
import io.github.guluevruslan.bybb.ui.components.InfoButton
import io.github.guluevruslan.bybb.ui.components.InfoTopic
import io.github.guluevruslan.bybb.ui.components.NumberStepper
import io.github.guluevruslan.bybb.ui.components.PillChip
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.SearchField
import io.github.guluevruslan.bybb.ui.components.SheetTitle
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.food_meal_collapse
import io.github.guluevruslan.bybb.ui.generated.resources.food_meal_expand
import io.github.guluevruslan.bybb.ui.generated.resources.food_mine_search
import io.github.guluevruslan.bybb.ui.generated.resources.food_nothing_found
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun HeadingField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val focusManager = LocalFocusManager.current
    val style = TextStyle(
        fontFamily = typography.headingFont,
        fontWeight = FontWeight.W800,
        fontSize = 40.sp,
        lineHeight = 40.sp,
    )
    BasicTextField(
        value = value,
        onValueChange = { text ->
            onValueChange(
                text.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' '),
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = placeholder },
        textStyle = style.copy(color = colors.text),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
        cursorBrush = SolidColor(colors.primaryText),
        decorationBox = { innerTextField ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = style,
                            color = colors.secondaryText,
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
}

@Composable
internal fun SectionHeading(text: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = text,
        style = TextStyle(
            fontFamily = typography.bodyFont,
            fontWeight = FontWeight.W700,
            fontSize = 16.sp,
            lineHeight = 21.6.sp,
        ),
        color = colors.text,
    )
}

@Composable
private fun StepperRow(
    field: StepField,
    onText: (String) -> Unit,
    onStep: (Int) -> Unit,
) {
    val colors = BybbTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        NumberStepper(
            label = field.label,
            labelHint = field.labelHint,
            value = field.value,
            onValueChange = onText,
            lessDescription = field.lessLabel,
            moreDescription = field.moreLabel,
            inputDescription = field.inputLabel,
            onLess = { onStep(-1) },
            onMore = { onStep(1) },
            suffix = field.suffix.ifEmpty { null },
            placeholder = field.placeholder,
            modifier = Modifier.padding(vertical = 5.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.line),
        )
    }
}

@Composable
internal fun DestructiveAction(
    text: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text,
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

@Composable
internal fun NoteText(text: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = text,
        style = TextStyle(
            fontFamily = typography.bodyFont,
            fontWeight = FontWeight.W400,
            fontSize = 14.sp,
            lineHeight = 19.sp,
        ),
        color = colors.secondaryText,
    )
}

@Composable
internal fun ErrorText(text: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = text,
        style = TextStyle(
            fontFamily = typography.bodyFont,
            fontWeight = FontWeight.W400,
            fontSize = 14.sp,
            lineHeight = 19.sp,
        ),
        color = colors.destructiveText,
    )
}

@Composable
private fun BottomAction(
    text: String,
    enabled: Boolean,
    onSave: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        PrimaryButton(
            text = text,
            onClick = onSave,
            enabled = enabled,
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
        )
    }
}

@Composable
private fun OwnHeader(
    parentTitle: String,
    onBack: () -> Unit,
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
                title = parentTitle,
                onBack = onBack,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FoodProductScreen(
    view: OwnProductView,
    onBack: () -> Unit,
    onName: (String) -> Unit,
    onBrand: (String) -> Unit,
    onKcal: (String) -> Unit,
    onKcalStep: (Int) -> Unit,
    onProtein: (String) -> Unit,
    onProteinStep: (Int) -> Unit,
    onFat: (String) -> Unit,
    onFatStep: (Int) -> Unit,
    onCarbs: (String) -> Unit,
    onCarbsStep: (Int) -> Unit,
    onSide: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val scroll = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .imePadding(),
    ) {
        OwnHeader(parentTitle = view.parentTitle, onBack = onBack)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                HeadingField(
                    value = view.name,
                    onValueChange = onName,
                    placeholder = view.namePlaceholder,
                )
                BybbTextField(
                    value = view.brand,
                    onValueChange = onBrand,
                    placeholder = view.brandPlaceholder,
                    label = view.brandLabel,
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SectionHeading(view.sectionTitle)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (chip in view.sideChips) {
                            PillChip(
                                text = chip.label,
                                selected = chip.selected,
                                onClick = { onSide(chip.calories) },
                            )
                        }
                    }
                    val kcalRow = view.kcalRow
                    if (kcalRow != null) {
                        StepperRow(field = kcalRow, onText = onKcal, onStep = onKcalStep)
                    }
                    for (index in view.macros.indices) {
                        val field = view.macros[index]
                        when (index) {
                            0 -> StepperRow(field = field, onText = onProtein, onStep = onProteinStep)
                            1 -> StepperRow(field = field, onText = onFat, onStep = onFatStep)
                            2 -> StepperRow(field = field, onText = onCarbs, onStep = onCarbsStep)
                        }
                    }
                    val limitText = view.limitText
                    if (limitText != null) {
                        ErrorText(limitText)
                    }
                    if (kcalRow == null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = view.kcalLabel,
                                style = TextStyle(
                                    fontFamily = typography.bodyFont,
                                    fontWeight = FontWeight.W700,
                                    fontSize = 18.sp,
                                    lineHeight = 24.sp,
                                ),
                                color = colors.text,
                            )
                            Text(
                                text = view.kcalValueText,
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
                val deleteText = view.deleteText
                if (deleteText != null) {
                    DestructiveAction(text = deleteText, onClick = onDelete)
                }
            }
        }
        BottomAction(text = view.saveText, enabled = view.canSave, onSave = onSave)
    }
}

@Composable
internal fun FoodDishScreen(
    view: OwnDishView,
    onBack: () -> Unit,
    onName: (String) -> Unit,
    onPartAmount: (Int, String) -> Unit,
    onPartStep: (Int, Int) -> Unit,
    onPartUnit: (Int, FoodUnitKind) -> Unit,
    onPartFocused: (Int) -> Unit,
    onPartRemove: (Int) -> Unit,
    onAddProduct: () -> Unit,
    onWeight: (String) -> Unit,
    onWeightStep: (Int) -> Unit,
    onServings: (String) -> Unit,
    onServingsStep: (Int) -> Unit,
    onInfo: (InfoTopic) -> Unit = {},
    onDelete: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val scroll = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .imePadding(),
    ) {
        OwnHeader(parentTitle = view.parentTitle, onBack = onBack)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                HeadingField(
                    value = view.name,
                    onValueChange = onName,
                    placeholder = view.namePlaceholder,
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SectionHeading(view.productsTitle)
                    for (part in view.parts) {
                        DishPartRow(
                            part = part,
                            onPartAmount = onPartAmount,
                            onPartStep = onPartStep,
                            onPartUnit = onPartUnit,
                            onPartFocused = onPartFocused,
                            onPartRemove = onPartRemove,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(colors.line),
                        )
                    }
                    TextAction(
                        text = view.addProductText,
                        icon = BybbIconKind.PLUS,
                        onClick = onAddProduct,
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            SectionHeading(view.cookedTitle)
                        }
                        InfoButton(
                            subject = view.cookedTitle,
                            onClick = { onInfo(InfoTopic.DISH_YIELD) },
                        )
                    }
                    NoteText(view.yieldHint)
                    StepperRow(field = view.weight, onText = onWeight, onStep = onWeightStep)
                    StepperRow(field = view.servings, onText = onServings, onStep = onServingsStep)
                }
                if (view.nutrients.isNotEmpty()) {
                    if (view.nutrientsTitle.isNotEmpty()) {
                        SectionHeading(view.nutrientsTitle)
                    }
                    NutrientGrid(cells = view.nutrients)
                }
                if (view.totalLine.isNotEmpty()) {
                    NoteText(view.totalLine)
                }
                val limitText = view.limitText
                if (limitText != null) {
                    ErrorText(limitText)
                }
                val deleteText = view.deleteText
                if (deleteText != null) {
                    DestructiveAction(text = deleteText, onClick = onDelete)
                }
            }
        }
        BottomAction(text = view.saveText, enabled = view.canSave, onSave = onSave)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DishPartRow(
    part: OwnDishPartView,
    onPartAmount: (Int, String) -> Unit,
    onPartStep: (Int, Int) -> Unit,
    onPartUnit: (Int, FoodUnitKind) -> Unit,
    onPartFocused: (Int) -> Unit,
    onPartRemove: (Int) -> Unit,
) {
    val colors = BybbTheme.colors
    val bringRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    LaunchedEffect(part.focus) {
        if (part.focus) {
            scope.launch { bringRequester.bringIntoView() }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringRequester)
            .padding(vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val mark = part.mark
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (mark != null) {
                        Modifier.semantics { contentDescription = mark }
                    } else {
                        Modifier
                    },
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                OwnMarkedTitle(
                    title = part.title,
                    mark = mark,
                    style = TextStyle(
                        fontFamily = BybbTheme.typography.bodyFont,
                        fontWeight = FontWeight.W600,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.text,
                    brand = part.brand,
                )
                if (part.kcalText.isNotEmpty()) {
                    Text(
                        text = part.kcalText,
                        style = TextStyle(
                            fontFamily = BybbTheme.typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                        ),
                        color = colors.secondaryText,
                    )
                }
            }
            RemovePartButton(
                description = part.removeLabel,
                onClick = { onPartRemove(part.index) },
            )
        }
        if (part.chips.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (chip in part.chips) {
                    ChoiceChip(
                        text = chip.label,
                        selected = chip.selected,
                        onClick = { onPartUnit(part.index, chip.kind) },
                        minHeight = 48.dp,
                        corner = 22.dp,
                        horizontalPadding = 16.dp,
                    )
                }
            }
        }
        NumberStepper(
            label = null,
            labelHint = null,
            value = part.value,
            onValueChange = { text -> onPartAmount(part.index, text) },
            lessDescription = part.lessLabel,
            moreDescription = part.moreLabel,
            inputDescription = part.inputLabel,
            onLess = { onPartStep(part.index, -1) },
            onMore = { onPartStep(part.index, 1) },
            suffix = part.suffix,
            requestFocus = part.focus,
            onFocusRequested = { onPartFocused(part.index) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun RemovePartButton(
    description: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        BybbIcon(
            icon = BybbIconKind.BIN,
            contentDescription = null,
            size = 20.dp,
            color = colors.destructiveText,
        )
    }
}

@Composable
internal fun FoodMineScreen(
    view: MineView,
    scroll: ScrollState,
    onBack: () -> Unit,
    onQuery: (String) -> Unit,
    onToggle: (OwnKind) -> Unit,
    onRow: (MineRow) -> Unit,
    onProduct: (String) -> Unit,
    onDish: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    var firstQuery by remember { mutableStateOf(true) }
    LaunchedEffect(view.query) {
        if (firstQuery) {
            firstQuery = false
        } else {
            scroll.scrollTo(0)
        }
    }
    val hasFoods = view.searching || view.sections.any { it.count > 0 }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        OwnHeader(parentTitle = view.parentTitle, onBack = onBack)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = view.title,
                    style = TextStyle(
                        fontFamily = typography.headingFont,
                        fontWeight = FontWeight.W800,
                        fontSize = 42.sp,
                        lineHeight = 42.sp,
                    ),
                    color = colors.text,
                )
                if (hasFoods) {
                    SearchField(
                        value = view.query,
                        onValueChange = onQuery,
                        placeholder = view.searchPlaceholder,
                        description = stringResource(Res.string.food_mine_search),
                    )
                } else {
                    NoteText(view.emptyText)
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    for (section in view.sections) {
                        MineSectionView(
                            section = section,
                            searching = view.searching,
                            onToggle = { onToggle(section.kind) },
                            onAdd = {
                                when (section.kind) {
                                    OwnKind.PRODUCT -> onProduct("")
                                    OwnKind.DISH -> onDish("")
                                }
                            },
                            onRow = onRow,
                        )
                    }
                }
                if (view.searching && view.sections.isEmpty()) {
                    Text(
                        text = view.nothingText,
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W700,
                            fontSize = 18.sp,
                            lineHeight = 24.sp,
                        ),
                        color = colors.text,
                    )
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AddOwnProductAction(
                            text = view.addProductText,
                            onClick = { onProduct(view.query.trim()) },
                        )
                        AddOwnProductAction(
                            text = view.addDishText,
                            onClick = { onDish(view.query.trim()) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MineSectionView(
    section: MineSection,
    searching: Boolean,
    onToggle: () -> Unit,
    onAdd: () -> Unit,
    onRow: (MineRow) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.field),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(start = 14.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (searching) {
                MineHeadingText(
                    section = section,
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                )
            } else {
                val toggleLabel = stringResource(
                    if (section.expanded) Res.string.food_meal_collapse else Res.string.food_meal_expand,
                    section.title,
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 64.dp)
                        .clickable(role = Role.Button, onClickLabel = toggleLabel, onClick = onToggle),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BybbIcon(
                        icon = if (section.expanded) {
                            BybbIconKind.CHEVRON_UP
                        } else {
                            BybbIconKind.CHEVRON_DOWN
                        },
                        contentDescription = null,
                        size = 20.dp,
                        color = colors.secondaryText,
                    )
                    MineHeadingText(
                        section = section,
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 8.dp),
                    )
                }
            }
            MinePlusButton(description = section.addLabel, onClick = onAdd)
        }
        if (section.expanded) {
            if (section.rows.isEmpty()) {
                Text(
                    text = section.emptyText,
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (row in section.rows) {
                        MineRowView(row = row, onClick = { onRow(row) })
                    }
                }
            }
        }
    }
}

@Composable
private fun MineHeadingText(
    section: MineSection,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = buildAnnotatedString {
            append(section.title)
            append(" ")
            withStyle(
                SpanStyle(
                    fontWeight = FontWeight.W400,
                    color = colors.secondaryText,
                ),
            ) {
                append(section.count.toString())
            }
        },
        modifier = modifier,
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
private fun MinePlusButton(
    description: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        BybbIcon(
            icon = BybbIconKind.PLUS,
            contentDescription = null,
            size = 24.dp,
            color = colors.primaryText,
        )
    }
}

@Composable
private fun MineRowView(
    row: MineRow,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.background)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            OwnMarkedTitle(
                title = row.title,
                mark = null,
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
        BybbIcon(
            icon = BybbIconKind.NEXT,
            contentDescription = null,
            size = 18.dp,
            color = colors.text,
        )
    }
}

/** The text action with a plus that creates an own product from the search. */
@Composable
internal fun AddOwnProductAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BybbIcon(
            icon = BybbIconKind.PLUS,
            contentDescription = null,
            size = 24.dp,
            color = colors.primaryText,
        )
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.primaryText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The product search sheet of a dish. */
@Composable
internal fun OwnPartSearchSheet(
    view: OwnSearchView,
    query: String,
    onQuery: (String) -> Unit,
    onPick: (OwnSearchRow) -> Unit,
    onAddOwnProduct: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    BottomSheet(
        onClose = onClose,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 12.dp,
    ) {
        SheetTitle(view.title)
        SearchField(
            value = query,
            onValueChange = onQuery,
            placeholder = view.placeholder,
            description = view.searchDescription,
        )
        if (view.empty) {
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
        }
        Column(modifier = Modifier.fillMaxWidth()) {
            for (row in view.rows) {
                val mark = row.mark
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .clickable(role = Role.Button, onClick = { onPick(row) })
                            .then(
                                if (mark != null) {
                                    Modifier.semantics { contentDescription = mark }
                                } else {
                                    Modifier
                                },
                            )
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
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
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.line),
                    )
                }
            }
            AddOwnProductAction(text = view.addText, onClick = onAddOwnProduct)
        }
    }
}

/** The "Recalculate past entries?" sheet. */
@Composable
internal fun RecalcSheetView(
    view: RecalcView,
    onSelect: (Recalculate) -> Unit,
    onConfirm: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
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
                    text = view.confirmText,
                    onClick = onConfirm,
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                )
            }
        },
    ) {
        Text(
            text = view.title,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 20.sp,
                lineHeight = 27.sp,
            ),
            color = colors.text,
        )
        Text(
            text = view.body,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.secondaryText,
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            for (option in view.options) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clickable(role = Role.RadioButton, onClick = { onSelect(option.choice) })
                        .semantics { selected = option.selected }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RadioDot(selected = option.selected)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = option.title,
                            style = TextStyle(
                                fontFamily = typography.bodyFont,
                                fontWeight = FontWeight.W600,
                                fontSize = 16.sp,
                                lineHeight = 21.6.sp,
                            ),
                            color = colors.text,
                        )
                        Text(
                            text = option.subtitle,
                            style = TextStyle(
                                fontFamily = typography.bodyFont,
                                fontWeight = FontWeight.W400,
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                            ),
                            color = colors.secondaryText,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.line),
                )
            }
        }
    }
}

@Composable
private fun RadioDot(selected: Boolean) {
    val colors = BybbTheme.colors
    Box(
        modifier = Modifier
            .size(22.dp)
            .border(
                width = if (selected) 7.dp else 2.dp,
                color = if (selected) colors.primaryText else colors.secondaryText,
                shape = CircleShape,
            ),
    )
}
