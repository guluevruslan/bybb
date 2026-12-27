package io.github.guluevruslan.bybb.ui.program

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.ItemRow
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ReorderItem
import io.github.guluevruslan.bybb.ui.components.ReorderList
import io.github.guluevruslan.bybb.ui.components.ScheduleRow
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.add_more
import io.github.guluevruslan.bybb.ui.generated.resources.create_program
import io.github.guluevruslan.bybb.ui.generated.resources.enter_name
import io.github.guluevruslan.bybb.ui.generated.resources.exercises_section
import io.github.guluevruslan.bybb.ui.generated.resources.new_program
import io.github.guluevruslan.bybb.ui.generated.resources.reorder_tap_hint
import io.github.guluevruslan.bybb.ui.generated.resources.schedule_placeholder
import io.github.guluevruslan.bybb.ui.generated.resources.title_workouts
import io.github.guluevruslan.bybb.core.figure.programFigure
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun NewProgramScreen(
    state: NewProgramState,
    onBack: () -> Unit,
    onName: (String) -> Unit,
    onColor: (ProgramColor) -> Unit,
    onColorSheet: (Boolean) -> Unit,
    onSchedule: () -> Unit,
    onMove: (Int, Int) -> Unit,
    onAddItem: () -> Unit,
    onItem: (String) -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
    notifyDuring: Boolean? = null,
    notifications: NotificationSettings = NotificationSettings(),
    notificationsEnabled: Boolean = true,
    onNotifyDuring: (Boolean) -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onPictureOpen: (Boolean) -> Unit = {},
    onFigure: (String?) -> Unit = {},
) {
    val scrollState = rememberScrollState()
    var viewport by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val moves = state.items.map { it.move }
    val automatic = programFigure(null, moves, whenEmpty = FigureMove.PRESS)
    ProgramFormScaffold(
        headerTitle = stringResource(Res.string.title_workouts),
        onBack = onBack,
        scrollState = scrollState,
        colorSheet = state.colorSheet,
        selectedColor = state.color,
        onColor = onColor,
        onColorSheet = onColorSheet,
        pictureOpen = state.pictureOpen,
        pictureContent = {
            ProgramPictureSheet(
                selected = state.figure,
                automatic = automatic,
                color = state.color,
                onSelect = { figure ->
                    onFigure(figure)
                    onPictureOpen(false)
                },
                onBack = { onPictureOpen(false) },
            )
        },
        button = {
            PrimaryButton(
                text = stringResource(Res.string.create_program),
                onClick = { if (state.canCreate) onCreate() },
                enabled = state.canCreate,
                hint = if (state.canCreate) null else stringResource(Res.string.enter_name),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
            )
        },
        onViewport = { viewport = it },
        modifier = modifier,
        content = {
            ProgramFormTitle(stringResource(Res.string.new_program))
            ProgramNameCard(
                name = state.name,
                onName = onName,
                color = state.color,
                move = programFigure(state.figure, moves, whenEmpty = FigureMove.PRESS),
                onPicture = { onPictureOpen(true) },
            )
            ProgramColorBlock(
                selected = state.color,
                onSelect = onColor,
                onMore = { onColorSheet(true) },
            )
            ScheduleRow(
                text = state.scheduleText ?: stringResource(Res.string.schedule_placeholder),
                onClick = onSchedule,
            )
            val notifyChecked = notifyDuring ?: notifications.duringWorkoutOn
            ProgramNotifyRow(
                checked = notifyChecked,
                onCheckedChange = onNotifyDuring,
                showNote = notifyChecked &&
                    (!notifications.duringWorkoutOn || !notificationsEnabled),
                onOpenNotificationSettings = onOpenNotificationSettings,
            )
            ExercisesSection(
                items = state.items,
                onMove = onMove,
                onAddItem = onAddItem,
                onItem = onItem,
                scrollState = scrollState,
                viewport = { viewport },
            )
        },
    )
}

@Composable
private fun ExercisesSection(
    items: List<NewProgramItem>,
    onMove: (Int, Int) -> Unit,
    onAddItem: () -> Unit,
    onItem: (String) -> Unit,
    scrollState: ScrollState,
    viewport: () -> LayoutCoordinates?,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.exercises_section),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 15.sp,
                lineHeight = 20.sp,
            ),
            color = colors.text,
        )
        if (items.isEmpty()) {
            ProgramChooseButton(onClick = onAddItem)
        } else {
            if (items.size > 1) {
                Text(
                    text = stringResource(Res.string.reorder_tap_hint),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
            }
            if (items.size == 1) {
                val item = items.single()
                ItemRow(
                    name = item.name,
                    details = item.details,
                    move = item.move,
                    onClick = { onItem(item.id) },
                )
            } else {
                ReorderList(
                    items = items.map { item ->
                        ReorderItem(
                            id = item.id,
                            name = item.name,
                            details = item.details,
                            move = item.move,
                            removable = false,
                        )
                    },
                    onMove = onMove,
                    onRemove = {},
                    scrollState = scrollState,
                    viewport = viewport,
                    modifier = Modifier.fillMaxWidth(),
                    onItem = onItem,
                    showNumbers = false,
                )
            }
            TextAction(
                text = stringResource(Res.string.add_more),
                icon = BybbIconKind.PLUS,
                onClick = onAddItem,
            )
        }
    }
}
