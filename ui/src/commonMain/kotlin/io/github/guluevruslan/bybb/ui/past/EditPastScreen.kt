package io.github.guluevruslan.bybb.ui.past

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.edit_workout
import io.github.guluevruslan.bybb.ui.generated.resources.log_warm_up
import io.github.guluevruslan.bybb.ui.generated.resources.past_add_exercise
import io.github.guluevruslan.bybb.ui.generated.resources.workout_summary
import io.github.guluevruslan.bybb.ui.log.Keypad
import io.github.guluevruslan.bybb.ui.log.LogDraft
import io.github.guluevruslan.bybb.ui.log.ValueBlocks
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditPastScreen(
    state: EditPastState,
    sheet: PastEdit? = null,
    sheetState: PastSheetState? = null,
    onBack: () -> Unit,
    onDuration: () -> Unit,
    onSet: (itemId: String, setId: String) -> Unit,
    onAdd: (PastItemRow) -> Unit,
    onDraft: (LogDraft) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onCloseSheet: () -> Unit,
    onAddExercise: () -> Unit = {},
    scrollToEnd: Int = 0,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val scrollState = rememberScrollState()
    val sheetShown = sheet != null && sheetState != null
    LaunchedEffect(scrollToEnd, state.items.size) {
        if (scrollToEnd > 0) {
            withFrameNanos { }
            scrollState.scrollTo(scrollState.maxValue)
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .then(if (sheetShown) Modifier.clearAndSetSemantics {} else Modifier),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ScreenHeader(
                title = stringResource(Res.string.workout_summary),
                onBack = onBack,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.edit_workout),
                        modifier = Modifier.fillMaxWidth(),
                        style = TextStyle(
                            fontFamily = typography.headingFont,
                            fontWeight = FontWeight.W800,
                            fontSize = 42.sp,
                            lineHeight = 42.sp,
                        ),
                        color = colors.text,
                    )
                    Text(
                        text = state.subtitle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 6.dp),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                        ),
                        color = colors.secondaryText,
                    )
                    DurationRow(
                        title = state.durationTitle,
                        value = state.durationText,
                        onClick = onDuration,
                    )
                    state.items.forEach { row ->
                        PastItemBlock(
                            row = row,
                            onSet = onSet,
                            onAdd = onAdd,
                        )
                    }
                    TextAction(
                        text = stringResource(Res.string.past_add_exercise),
                        icon = BybbIconKind.PLUS,
                        onClick = if (sheetShown) ({}) else onAddExercise,
                    )
                }
            }
        }
        if (sheet != null && sheetState != null) {
            PastEditSheet(
                state = sheetState,
                draft = sheet.draft,
                onDraft = onDraft,
                onSave = onSave,
                onDelete = onDelete,
                onClose = onCloseSheet,
            )
        }
    }
}

@Composable
private fun DurationRow(
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.secondaryText,
            )
            BybbIcon(
                icon = BybbIconKind.NEXT,
                contentDescription = null,
                size = 22.dp,
                color = colors.text,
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
private fun PastItemBlock(
    row: PastItemRow,
    onSet: (itemId: String, setId: String) -> Unit,
    onAdd: (PastItemRow) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = row.name,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                row.sets.forEach { set ->
                    PastSetButtonView(
                        button = set,
                        onClick = { onSet(row.itemId, set.setId) },
                    )
                }
                if (row.addSet) {
                    PastAddButton(row = row, onClick = { onAdd(row) })
                }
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

@Composable
private fun PastSetButtonView(
    button: PastSetButton,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val shape = RoundedCornerShape(14.dp)
    val background = if (button.warmUp) colors.background else colors.field
    val border = if (button.warmUp) colors.line else colors.field
    val editable = button.description.isNotEmpty()
    Box(
        modifier = Modifier
            .heightIn(min = 46.dp)
            .widthIn(min = 44.dp)
            .clip(shape)
            .background(background)
            .border(2.dp, border, shape)
            .then(
                if (editable) {
                    Modifier
                        .semantics { contentDescription = button.description }
                        .clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 11.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = button.text,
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

@Composable
private fun PastAddButton(
    row: PastItemRow,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .heightIn(min = 46.dp)
            .semantics { contentDescription = row.addDescription }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 4.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        BybbIcon(
            icon = BybbIconKind.PLUS,
            contentDescription = null,
            size = 20.dp,
            color = colors.primaryText,
        )
        Text(
            text = row.addText,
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

@Composable
private fun PastEditSheet(
    state: PastSheetState,
    draft: LogDraft,
    onDraft: (LogDraft) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val valid = draft.problem == null
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxHeight < 480.dp
        val deleteText = state.deleteText?.takeIf { state.canDelete }
        BottomSheet(
            onClose = onClose,
            contentPadding = if (compact) {
                PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 2.dp)
            } else {
                PaddingValues(start = 16.dp, top = 22.dp, end = 16.dp, bottom = 8.dp)
            },
            spacing = if (compact) 6.dp else 14.dp,
            footer = {
                if (compact) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (deleteText != null) {
                            SheetDeleteButton(
                                text = deleteText,
                                onClick = onDelete,
                                minHeight = 48.dp,
                            )
                        }
                        SheetSaveButton(
                            text = state.saveText,
                            enabled = valid,
                            onClick = onSave,
                            modifier = Modifier.weight(1f),
                            minHeight = 48.dp,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SheetSaveButton(
                            text = state.saveText,
                            enabled = valid,
                            onClick = onSave,
                            modifier = Modifier.fillMaxWidth(),
                            minHeight = 58.dp,
                        )
                        if (deleteText != null) {
                            SheetDeleteButton(
                                text = deleteText,
                                onClick = onDelete,
                                modifier = Modifier.fillMaxWidth(),
                                minHeight = 48.dp,
                            )
                        }
                    }
                }
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = state.title,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W700,
                        fontSize = 20.sp,
                        lineHeight = 27.sp,
                    ),
                    color = colors.text,
                )
                if (state.subtitle != null) {
                    Text(
                        text = state.subtitle,
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                        ),
                        color = colors.secondaryText,
                    )
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
            ) {
                ValueBlocks(draft, onDraft, goalLabel = false)
                if (draft.field != null) {
                    Keypad(draft, onDraft)
                }
                if (state.canWarmUp) {
                    WarmUpButton(
                        warmUp = draft.warmUp,
                        onClick = { onDraft(draft.toggleWarmUp()) },
                    )
                }
            }
        }
    }
}

@Composable
private fun WarmUpButton(
    warmUp: Boolean,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (warmUp) colors.text else colors.field)
            .semantics { selected = warmUp }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.log_warm_up),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = if (warmUp) colors.background else colors.text,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SheetSaveButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.primaryFill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 18.sp,
                lineHeight = 24.3.sp,
            ),
            color = Color.White,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SheetDeleteButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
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
            textAlign = TextAlign.Center,
        )
    }
}
