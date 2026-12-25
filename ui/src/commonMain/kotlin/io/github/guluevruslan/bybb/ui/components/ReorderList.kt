package io.github.guluevruslan.bybb.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.move_down
import io.github.guluevruslan.bybb.ui.generated.resources.move_up
import io.github.guluevruslan.bybb.ui.generated.resources.reorder_position
import io.github.guluevruslan.bybb.ui.generated.resources.reorder_remove
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

data class ReorderItem(
    val id: String,
    val name: String,
    val details: String = "",
    val move: FigureMove? = null,
    val removable: Boolean = true,
    val checked: Boolean? = null,
    val label: String = name,
    val placeholder: String = "",
    val editDescription: String = "",
)

private class DragSession {
    var cancelled: Boolean = false
}

private class DragHolder {
    var session: DragSession? = null
}

private class FingerState {
    var rootY: Float = 0f
    var pastSlop: Boolean = false
}

@Composable
fun ReorderList(
    items: List<ReorderItem>,
    onMove: (from: Int, to: Int) -> Unit,
    onRemove: (id: String) -> Unit,
    scrollState: ScrollState,
    viewport: () -> LayoutCoordinates?,
    modifier: Modifier = Modifier,
    onMoveItem: ((id: String, delta: Int) -> Unit)? = null,
    onItem: ((id: String) -> Unit)? = null,
    showNumbers: Boolean = true,
    handleLeading: Boolean = false,
    rowMinHeight: Dp = 64.dp,
    nameFontSize: TextUnit = 16.sp,
    nameLineHeight: TextUnit = 21.6.sp,
    onToggle: ((id: String) -> Unit)? = null,
    editable: Boolean = false,
    onRename: ((id: String, text: String) -> Unit)? = null,
    removeIcon: BybbIconKind = BybbIconKind.BIN,
) {
    val colors = BybbTheme.colors
    val density = LocalDensity.current
    val reorder = remember { ReorderState() }
    val holder = remember { DragHolder() }
    val finger = remember { FingerState() }
    val heights = remember { mutableMapOf<String, Int>() }
    val handleCoordinates = remember { mutableMapOf<String, LayoutCoordinates>() }
    val currentItems by rememberUpdatedState(items)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnMoveItem by rememberUpdatedState(onMoveItem)
    val currentOnRemove by rememberUpdatedState(onRemove)
    val currentViewport by rememberUpdatedState(viewport)
    val currentOnItem by rememberUpdatedState(onItem)
    val currentOnToggle by rememberUpdatedState(onToggle)
    val currentOnRename by rememberUpdatedState(onRename)

    LaunchedEffect(items) {
        holder.session?.cancelled = true
        holder.session = null
        if (reorder.dragged != null) reorder.cancel()
    }

    LaunchedEffect(reorder.dragged != null) {
        if (reorder.dragged != null) {
            autoScrollLoop(
                reorder = reorder,
                scrollState = scrollState,
                viewport = { currentViewport() },
                fingerY = { finger.rootY },
                armed = { finger.pastSlop },
                density = density,
            )
        }
    }

    fun beginDrag(id: String, index: Int): DragSession? {
        if (holder.session != null) return null
        val list = currentItems
        if (index !in list.indices) return null
        val listHeights = list.map { heights[it.id] ?: 0 }
        val session = DragSession()
        holder.session = session
        reorder.start(index, listHeights)
        return session
    }

    fun finishDrag(session: DragSession, commit: Boolean) {
        if (holder.session !== session) return
        holder.session = null
        if (!commit || session.cancelled) {
            reorder.cancel()
        } else {
            val move = reorder.drop()
            if (move != null) {
                val itemId = currentItems.getOrNull(move.first)?.id
                val byItem = currentOnMoveItem
                if (byItem != null && itemId != null) {
                    byItem(itemId, move.second - move.first)
                } else {
                    currentOnMove(move.first, move.second)
                }
            }
        }
    }

    val showHandles = items.size > 1
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        items.forEachIndexed { index, item ->
            key(item.id) {
                val currentIndex by rememberUpdatedState(index)
                val isDragged = reorder.dragged == index
                val shift = if (reorder.dragged == null) {
                    0f
                } else if (isDragged) {
                    reorder.shift(index)
                } else {
                    val animatedShift by animateFloatAsState(
                        targetValue = reorder.shift(index),
                        animationSpec = tween(durationMillis = 150),
                        label = "reorder-shift",
                    )
                    animatedShift
                }
                val number = displayedIndex(index, reorder.dragged, reorder.target) + 1
                val removeLabel = stringResource(Res.string.reorder_remove, item.label)
                val shape = if (isDragged) RoundedCornerShape(14.dp) else RoundedCornerShape(0.dp)
                val handle: @Composable () -> Unit = {
                    val positionLabel = stringResource(
                        Res.string.reorder_position,
                        item.label,
                        index + 1,
                        items.size,
                    )
                    val moveUpLabel = stringResource(Res.string.move_up)
                    val moveDownLabel = stringResource(Res.string.move_down)
                    val canMoveUp = index > 0
                    val canMoveDown = index < items.lastIndex
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .onGloballyPositioned { handleCoordinates[item.id] = it }
                            .semantics {
                                contentDescription = positionLabel
                                customActions = buildList {
                                    if (canMoveUp) {
                                        add(
                                            CustomAccessibilityAction(moveUpLabel) {
                                                val byItem = currentOnMoveItem
                                                if (byItem != null) {
                                                    byItem(item.id, -1)
                                                } else {
                                                    val current = currentIndex
                                                    if (current > 0) {
                                                        currentOnMove(current, current - 1)
                                                    }
                                                }
                                                true
                                            },
                                        )
                                    }
                                    if (canMoveDown) {
                                        add(
                                            CustomAccessibilityAction(moveDownLabel) {
                                                val byItem = currentOnMoveItem
                                                if (byItem != null) {
                                                    byItem(item.id, 1)
                                                } else {
                                                    val current = currentIndex
                                                    if (current < currentItems.lastIndex) {
                                                        currentOnMove(current, current + 1)
                                                    }
                                                }
                                                true
                                            },
                                        )
                                    }
                                }
                            }
                            .pointerInput(item.id) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    val session = beginDrag(item.id, currentIndex)
                                    if (session == null) {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes
                                                .firstOrNull { it.id == down.id }
                                                ?: continue
                                            change.consume()
                                            if (!change.pressed) break
                                        }
                                        return@awaitEachGesture
                                    }
                                    val startCoordinates = handleCoordinates[item.id]
                                    var lastRootY = startCoordinates
                                        ?.localToRoot(down.position)
                                        ?.y
                                        ?: down.position.y
                                    val pressRootY = lastRootY
                                    finger.rootY = lastRootY
                                    finger.pastSlop = false
                                    val touchSlop = viewConfiguration.touchSlop
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes
                                                .firstOrNull { it.id == down.id }
                                                ?: continue
                                            val consumedBefore = change.isConsumed
                                            change.consume()
                                            if (!change.pressed) {
                                                finishDrag(
                                                    session,
                                                    commit = !consumedBefore && !session.cancelled,
                                                )
                                                break
                                            }
                                            if (session.cancelled) {
                                                finishDrag(session, commit = false)
                                                break
                                            }
                                            val rootY = handleCoordinates[item.id]
                                                ?.localToRoot(change.position)
                                                ?.y
                                                ?: change.position.y
                                            val dy = rootY - lastRootY
                                            lastRootY = rootY
                                            finger.rootY = rootY
                                            if (!finger.pastSlop &&
                                                kotlin.math.abs(rootY - pressRootY) > touchSlop
                                            ) {
                                                finger.pastSlop = true
                                            }
                                            if (dy != 0f) reorder.dragBy(dy)
                                        }
                                    } finally {
                                        finishDrag(session, commit = false)
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        BybbIcon(
                            icon = if (handleLeading) BybbIconKind.DRAG else BybbIconKind.GRIP,
                            contentDescription = null,
                            size = if (handleLeading) 22.dp else 24.dp,
                            color = colors.secondaryText,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = rowMinHeight)
                        .zIndex(if (isDragged) 2f else 1f)
                        .graphicsLayer { translationY = shift }
                        .clip(shape)
                        .background(if (isDragged) colors.field else Color.Transparent)
                        .drawBehind {
                            val lineWidth = 1.dp.toPx()
                            drawLine(
                                color = colors.line,
                                start = Offset(0f, size.height - lineWidth / 2f),
                                end = Offset(size.width, size.height - lineWidth / 2f),
                                strokeWidth = lineWidth,
                            )
                        }
                        .onGloballyPositioned { heights[item.id] = it.size.height },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (handleLeading && showHandles) handle()
                    val toggle = currentOnToggle
                    val checked = item.checked
                    if (checked != null && toggle != null) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = rowMinHeight)
                                .toggleable(value = checked, role = Role.Checkbox) {
                                    toggle(item.id)
                                }
                                .semantics(mergeDescendants = true) {}
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = item.name,
                                modifier = Modifier.weight(1f),
                                style = TextStyle(
                                    fontFamily = BybbTheme.typography.bodyFont,
                                    fontWeight = FontWeight.W600,
                                    fontSize = nameFontSize,
                                    lineHeight = nameLineHeight,
                                ),
                                color = colors.text,
                            )
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (checked) colors.primaryFill else colors.background)
                                    .border(
                                        width = 2.dp,
                                        color = if (checked) colors.primaryFill else CheckBorderColor,
                                        shape = RoundedCornerShape(8.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (checked) {
                                    BybbIcon(
                                        icon = BybbIconKind.CHECK,
                                        contentDescription = null,
                                        size = 18.dp,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    } else if (editable && currentOnRename != null) {
                        val rename = currentOnRename
                        EditableNameField(
                            value = item.name,
                            onValueChange = { text -> rename?.invoke(item.id, text) },
                            placeholder = item.placeholder,
                            description = item.editDescription,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = rowMinHeight),
                        )
                    } else {
                        val tapItem = currentOnItem
                        if (tapItem != null) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = rowMinHeight)
                                    .clickable(role = Role.Button) { tapItem(item.id) }
                                    .semantics(mergeDescendants = true) {},
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ReorderRowLeading(
                                    number = number,
                                    isDragged = isDragged,
                                    item = item,
                                    showNumber = showNumbers,
                                    nameFontSize = nameFontSize,
                                    nameLineHeight = nameLineHeight,
                                )
                            }
                        } else {
                            ReorderRowLeading(
                                number = number,
                                isDragged = isDragged,
                                item = item,
                                showNumber = showNumbers,
                                nameFontSize = nameFontSize,
                                nameLineHeight = nameLineHeight,
                            )
                        }
                    }
                    if (item.removable) {
                        Box(
                            modifier = Modifier
                                .size(width = 48.dp, height = 48.dp)
                                .clickable(role = Role.Button) { currentOnRemove(item.id) }
                                .semantics { contentDescription = removeLabel },
                            contentAlignment = Alignment.Center,
                        ) {
                            BybbIcon(
                                icon = removeIcon,
                                contentDescription = null,
                                size = 24.dp,
                                color = colors.destructiveText,
                            )
                        }
                    }
                    if (!handleLeading && showHandles) handle()
                }
            }
        }
    }
}

private val CheckBorderColor = Color(0xFF8B8D92)

@Composable
private fun EditableNameField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val textStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W600,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
    )
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.field)
            .semantics { if (description.isNotEmpty()) contentDescription = description },
        textStyle = textStyle.copy(color = colors.text),
        singleLine = true,
        cursorBrush = SolidColor(colors.primaryText),
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = textStyle,
                        color = colors.secondaryText,
                        maxLines = 1,
                    )
                }
                innerTextField()
            }
        },
    )
}

@Composable
private fun RowScope.ReorderRowLeading(
    number: Int,
    isDragged: Boolean,
    item: ReorderItem,
    showNumber: Boolean,
    nameFontSize: TextUnit,
    nameLineHeight: TextUnit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    if (showNumber) {
        Text(
            text = number.toString(),
            modifier = Modifier
                .padding(start = if (isDragged) 10.dp else 0.dp)
                .widthIn(min = 26.dp),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.secondaryText,
            maxLines = 1,
            softWrap = false,
        )
    }
    if (item.move != null) {
        ExerciseTile(
            move = item.move,
            modifier = Modifier.padding(end = 4.dp),
        )
    }
    Column(
        modifier = Modifier
            .weight(1f)
            .padding(vertical = 6.dp),
    ) {
        Text(
            text = item.name,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = nameFontSize,
                lineHeight = nameLineHeight,
            ),
            color = colors.text,
        )
        if (item.details.isNotEmpty()) {
            Text(
                text = item.details,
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
}

private fun displayedIndex(index: Int, dragged: Int?, target: Int): Int {
    if (dragged == null) return index
    return when {
        index == dragged -> target
        dragged < target && index in (dragged + 1)..target -> index - 1
        target < dragged && index in target until dragged -> index + 1
        else -> index
    }
}

private suspend fun autoScrollLoop(
    reorder: ReorderState,
    scrollState: ScrollState,
    viewport: () -> LayoutCoordinates?,
    fingerY: () -> Float,
    armed: () -> Boolean,
    density: Density,
) {
    val zonePx = with(density) { 56.dp.toPx() }
    val maxPerMs = with(density) { 12.dp.toPx() } / 16f
    var lastFrame = withFrameNanos { it }
    while (reorder.dragged != null) {
        val frame = withFrameNanos { it }
        if (reorder.dragged == null) break
        val elapsedMs = (frame - lastFrame) / 1_000_000f
        lastFrame = frame
        if (elapsedMs <= 0f) continue
        if (!armed()) continue
        val coordinates = viewport()?.takeIf { it.isAttached } ?: continue
        val bounds = coordinates.boundsInRoot()
        val y = fingerY()
        val upper = ((bounds.top + zonePx - y) / zonePx).coerceIn(0f, 1f)
        val lower = ((y - (bounds.bottom - zonePx)) / zonePx).coerceIn(0f, 1f)
        val factor = when {
            upper >= lower && upper > 0f -> -upper
            lower > 0f -> lower
            else -> 0f
        }
        if (factor == 0f) continue
        val amount = factor * maxPerMs * elapsedMs
        val consumed = scrollState.scrollBy(amount)
        if (consumed != 0f) reorder.dragBy(consumed)
    }
}
