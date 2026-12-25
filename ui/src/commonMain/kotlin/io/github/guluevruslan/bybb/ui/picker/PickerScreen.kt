package io.github.guluevruslan.bybb.ui.picker

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.catalog.ActivityGroup
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.ExerciseTile
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.SearchField
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.activity_group_calm
import io.github.guluevruslan.bybb.ui.generated.resources.activity_group_games
import io.github.guluevruslan.bybb.ui.generated.resources.activity_group_gym
import io.github.guluevruslan.bybb.ui.generated.resources.activity_group_outdoors
import io.github.guluevruslan.bybb.ui.generated.resources.activity_group_water
import io.github.guluevruslan.bybb.ui.generated.resources.add_named
import io.github.guluevruslan.bybb.ui.generated.resources.create_own_activity
import io.github.guluevruslan.bybb.ui.generated.resources.create_own_exercise
import io.github.guluevruslan.bybb.ui.generated.resources.exercises_section
import io.github.guluevruslan.bybb.ui.generated.resources.group_abs
import io.github.guluevruslan.bybb.ui.generated.resources.group_all
import io.github.guluevruslan.bybb.ui.generated.resources.group_arms
import io.github.guluevruslan.bybb.ui.generated.resources.group_back
import io.github.guluevruslan.bybb.ui.generated.resources.group_cardio
import io.github.guluevruslan.bybb.ui.generated.resources.group_chest
import io.github.guluevruslan.bybb.ui.generated.resources.group_glutes
import io.github.guluevruslan.bybb.ui.generated.resources.group_legs
import io.github.guluevruslan.bybb.ui.generated.resources.group_shoulders
import io.github.guluevruslan.bybb.ui.generated.resources.picker_done
import io.github.guluevruslan.bybb.ui.generated.resources.picker_done_short
import io.github.guluevruslan.bybb.ui.generated.resources.picker_find
import io.github.guluevruslan.bybb.ui.generated.resources.picker_none
import io.github.guluevruslan.bybb.ui.generated.resources.picker_search_hint
import io.github.guluevruslan.bybb.ui.generated.resources.remove_named
import io.github.guluevruslan.bybb.ui.generated.resources.section_activities
import io.github.guluevruslan.bybb.ui.generated.resources.section_exercises
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun PickerScreen(
    state: PickerState,
    onBack: () -> Unit,
    onQuery: (String) -> Unit,
    onSection: (CatalogSection) -> Unit,
    onGroup: (PickerGroup) -> Unit,
    onOpen: (String) -> Unit,
    onToggle: (String) -> Unit,
    onCreateOwn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val listState = rememberLazyListState()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ScreenHeader(title = state.backTitle, onBack = onBack)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val compact = maxHeight < 480.dp
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth(),
                        ) {
                            if (!compact) {
                                TitleAndPurpose(state)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SearchField(
                                    value = state.query,
                                    onValueChange = onQuery,
                                    placeholder = stringResource(Res.string.picker_search_hint),
                                    description = stringResource(Res.string.picker_find),
                                    modifier = Modifier.weight(1f),
                                )
                                if (compact && state.chosenCount > 0) {
                                    CompactDoneButton(state.chosenCount, onBack)
                                }
                            }
                            if (!compact && !state.searching) {
                                SectionButtons(state.section, onSection)
                                if (state.section == CatalogSection.EXERCISE) {
                                    GroupChips(state.group, onGroup)
                                }
                            }
                        }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 600.dp)
                                .fillMaxWidth(),
                        ) {
                            var hasItems = false
                            if (compact && !state.searching) {
                                item(key = "controls") {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        SectionButtons(state.section, onSection)
                                        if (state.section == CatalogSection.EXERCISE) {
                                            GroupChips(state.group, onGroup)
                                        }
                                    }
                                }
                                hasItems = true
                            }
                            val showHeadings = state.section == CatalogSection.ACTIVITY &&
                                !state.searching
                            var lastGroup: ActivityGroup? = null
                            state.items.forEach { entry ->
                                val group = entry.activityGroup
                                if (showHeadings && group != null && group != lastGroup) {
                                    val first = !hasItems
                                    item(key = "group-${group.name}", contentType = "group") {
                                        GroupHeading(
                                            text = stringResource(group.label),
                                            first = first,
                                        )
                                    }
                                    lastGroup = group
                                    hasItems = true
                                }
                                item(key = entry.id, contentType = "item") {
                                    PickerRow(
                                        item = entry,
                                        onOpen = onOpen,
                                        onToggle = onToggle,
                                    )
                                }
                                hasItems = true
                            }
                            if (state.items.isEmpty()) {
                                item(key = "none") {
                                    Text(
                                        text = stringResource(Res.string.picker_none),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
                                        style = TextStyle(
                                            fontFamily = BybbTheme.typography.bodyFont,
                                            fontWeight = FontWeight.W600,
                                            fontSize = 16.sp,
                                            lineHeight = 21.6.sp,
                                        ),
                                        color = colors.text,
                                    )
                                }
                            }
                            item(key = "create") {
                                val createText = if (
                                    pickerActivity(state.section, state.query)
                                ) {
                                    Res.string.create_own_activity
                                } else {
                                    Res.string.create_own_exercise
                                }
                                TextAction(
                                    text = stringResource(createText),
                                    icon = BybbIconKind.PLUS,
                                    onClick = onCreateOwn,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                        }
                    }
                    if (!compact && state.chosenCount > 0) {
                        PrimaryButton(
                            text = stringResource(Res.string.picker_done, state.chosenCount),
                            onClick = onBack,
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
                        )
                    }
                }
            }
        }
    }
    var lastSection by rememberSaveable { mutableStateOf(state.section.name) }
    var lastGroup by rememberSaveable { mutableStateOf(state.group.name) }
    var lastQuery by rememberSaveable { mutableStateOf(state.query) }
    val firstId = state.items.firstOrNull()?.id.orEmpty()
    var lastFirst by rememberSaveable { mutableStateOf(firstId) }
    LaunchedEffect(state.section, state.group, state.query, firstId) {
        if (
            lastSection != state.section.name ||
            lastGroup != state.group.name ||
            lastQuery != state.query ||
            lastFirst != firstId
        ) {
            lastSection = state.section.name
            lastGroup = state.group.name
            lastQuery = state.query
            lastFirst = firstId
            listState.scrollToItem(0)
        }
    }
}

@Composable
private fun TitleAndPurpose(state: PickerState) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(Res.string.exercises_section),
            style = TextStyle(
                fontFamily = typography.headingFont,
                fontWeight = FontWeight.W800,
                fontSize = 40.sp,
                lineHeight = 40.sp,
            ),
            color = colors.text,
        )
        Text(
            text = state.purpose,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun SectionButtons(
    section: CatalogSection,
    onSection: (CatalogSection) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ToggleButton(
            text = stringResource(Res.string.section_exercises),
            selected = section == CatalogSection.EXERCISE,
            onClick = { onSection(CatalogSection.EXERCISE) },
            modifier = Modifier.weight(1f),
        )
        ToggleButton(
            text = stringResource(Res.string.section_activities),
            selected = section == CatalogSection.ACTIVITY,
            onClick = { onSection(CatalogSection.ACTIVITY) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ToggleButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.text else colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 8.dp),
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
            color = if (selected) colors.background else colors.text,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun GroupChips(
    group: PickerGroup,
    onGroup: (PickerGroup) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PickerGroup.entries.forEach { entry ->
            Chip(
                text = stringResource(entry.label),
                selected = entry == group,
                onClick = { onGroup(entry) },
            )
        }
    }
}

@Composable
private fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected) colors.text else colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = if (selected) colors.background else colors.text,
            maxLines = 1,
        )
    }
}

private val PickerGroup.label: StringResource
    get() = when (this) {
        PickerGroup.ALL -> Res.string.group_all
        PickerGroup.BACK -> Res.string.group_back
        PickerGroup.CHEST -> Res.string.group_chest
        PickerGroup.LEGS -> Res.string.group_legs
        PickerGroup.GLUTES -> Res.string.group_glutes
        PickerGroup.SHOULDERS -> Res.string.group_shoulders
        PickerGroup.ARMS -> Res.string.group_arms
        PickerGroup.ABS -> Res.string.group_abs
        PickerGroup.CARDIO -> Res.string.group_cardio
    }

private val ActivityGroup.label: StringResource
    get() = when (this) {
        ActivityGroup.GYM_CARDIO -> Res.string.activity_group_gym
        ActivityGroup.OUTDOORS -> Res.string.activity_group_outdoors
        ActivityGroup.WATER -> Res.string.activity_group_water
        ActivityGroup.CALM -> Res.string.activity_group_calm
        ActivityGroup.GROUPS_AND_GAMES -> Res.string.activity_group_games
    }

@Composable
private fun GroupHeading(
    text: String,
    first: Boolean,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = if (first) 12.dp else 20.dp,
                bottom = 4.dp,
            )
            .semantics { heading() },
        style = TextStyle(
            fontFamily = typography.bodyFont,
            fontWeight = FontWeight.W700,
            fontSize = 14.sp,
            lineHeight = 18.9.sp,
        ),
        color = colors.secondaryText,
    )
}

@Composable
private fun CompactDoneButton(
    chosenCount: Int,
    onBack: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Box(
        modifier = Modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.primaryFill)
            .clickable(role = Role.Button, onClick = onBack)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.picker_done_short, chosenCount),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = MaterialTheme.colorScheme.onPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun PickerRow(
    item: PickerItem,
    onOpen: (String) -> Unit,
    onToggle: (String) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val toggleLabel = stringResource(
        if (item.chosen) Res.string.remove_named else Res.string.add_named,
        item.name,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(role = Role.Button, onClick = { onOpen(item.id) })
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExerciseTile(move = item.move)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W600,
                            fontSize = 16.sp,
                            lineHeight = 21.6.sp,
                        ),
                        color = colors.text,
                    )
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
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (item.chosen) colors.primaryFill else colors.field)
                    .clickable(role = Role.Button, onClick = { onToggle(item.id) })
                    .semantics(mergeDescendants = true) {
                        selected = item.chosen
                        contentDescription = toggleLabel
                    },
                contentAlignment = Alignment.Center,
            ) {
                BybbIcon(
                    icon = if (item.chosen) BybbIconKind.CHECK else BybbIconKind.PLUS,
                    contentDescription = null,
                    size = 24.dp,
                    color = if (item.chosen) MaterialTheme.colorScheme.onPrimary else colors.text,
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
