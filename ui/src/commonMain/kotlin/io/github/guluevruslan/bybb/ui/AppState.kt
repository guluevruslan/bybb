package io.github.guluevruslan.bybb.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.ui.item.ItemDraft
import io.github.guluevruslan.bybb.ui.item.ItemKind
import io.github.guluevruslan.bybb.ui.item.itemKind
import io.github.guluevruslan.bybb.ui.picker.PickerGroup

enum class AppScreen {
    Home,
    NewProgram,
    Picker,
}

@Stable
class AppState internal constructor(
    screens: List<AppScreen>,
    name: String,
    color: ProgramColor,
    colorSheet: Boolean,
    draftId: Int,
    query: String,
    section: CatalogSection,
    group: PickerGroup,
    items: List<ItemDraft>,
    sheet: ItemDraft?,
) {
    constructor() : this(
        screens = listOf(AppScreen.Home),
        name = "",
        color = ProgramColor.MAIN.first(),
        colorSheet = false,
        draftId = 0,
        query = "",
        section = CatalogSection.EXERCISE,
        group = PickerGroup.ALL,
        items = emptyList(),
        sheet = null,
    )

    private val stack = mutableStateListOf<AppScreen>().apply { addAll(screens) }

    val screen: AppScreen get() = stack.last()

    val canGoBack: Boolean get() = stack.size > 1

    var draftId: Int = draftId

    var name by mutableStateOf(name)

    var color by mutableStateOf(color)

    var colorSheet by mutableStateOf(colorSheet)

    var query by mutableStateOf(query)

    var section by mutableStateOf(section)

    var group by mutableStateOf(group)

    var items: List<ItemDraft> by mutableStateOf(items)
        private set

    var sheet: ItemDraft? by mutableStateOf(sheet)
        private set

    val sheetIsNew: Boolean
        get() {
            val current = sheet ?: return false
            return items.none { it.exerciseId == current.exerciseId }
        }

    internal val screens: List<AppScreen> get() = stack

    fun openNewProgram() {
        if (screen == AppScreen.NewProgram) return
        draftId += 1
        name = ""
        color = ProgramColor.MAIN.first()
        colorSheet = false
        query = ""
        section = CatalogSection.EXERCISE
        group = PickerGroup.ALL
        items = emptyList()
        sheet = null
        stack.add(AppScreen.NewProgram)
    }

    fun openPicker() {
        if (screen != AppScreen.NewProgram) return
        query = ""
        section = CatalogSection.EXERCISE
        group = PickerGroup.ALL
        stack.add(AppScreen.Picker)
    }

    fun chooseSection(section: CatalogSection) {
        this.section = section
        group = PickerGroup.ALL
    }

    fun toggle(exerciseId: String) {
        if (items.any { it.exerciseId == exerciseId }) {
            items = items.filterNot { it.exerciseId == exerciseId }
            return
        }
        val entry = Catalog.byId(exerciseId) ?: return
        sheet = ItemDraft(
            exerciseId = exerciseId,
            kind = itemKind(entry.section, entry.kind),
        )
    }

    fun openItem(exerciseId: String) {
        val draft = items.firstOrNull { it.exerciseId == exerciseId } ?: return
        sheet = draft
    }

    fun changeSheet(draft: ItemDraft) {
        val current = sheet ?: return
        if (current.exerciseId != draft.exerciseId) return
        sheet = draft
    }

    fun saveSheet() {
        val current = sheet ?: return
        if (!current.canSave) return
        val index = items.indexOfFirst { it.exerciseId == current.exerciseId }
        items = if (index >= 0) {
            items.toMutableList().also { it[index] = current }
        } else {
            items + current
        }
        sheet = null
    }

    fun removeSheetItem() {
        val current = sheet ?: return
        items = items.filterNot { it.exerciseId == current.exerciseId }
        sheet = null
    }

    fun back() {
        when {
            sheet != null -> sheet = null
            colorSheet -> colorSheet = false
            stack.size > 1 -> stack.removeAt(stack.lastIndex)
        }
    }

    fun finishNewProgram(draftId: Int) {
        if (screen != AppScreen.NewProgram || this.draftId != draftId) return
        colorSheet = false
        sheet = null
        items = emptyList()
        stack.removeAt(stack.lastIndex)
    }

    companion object {
        val Saver: Saver<AppState, Any> = listSaver(
            save = { state ->
                val items = state.items
                val sheet = state.sheet
                listOf(
                    state.screens.joinToString(",") { it.name },
                    state.name,
                    state.color.rgb,
                    state.colorSheet,
                    state.draftId,
                    state.query,
                    state.section.name,
                    state.group.name,
                    items.map { it.exerciseId },
                    items.map { it.kind.name },
                    items.map { it.restSeconds },
                    items.map { it.stepGrams },
                    items.map { it.ownStep != null },
                    items.map { it.ownStep ?: "" },
                    items.map { it.prepSeconds },
                    items.map { it.minutes },
                    sheet != null,
                    sheet?.exerciseId ?: "",
                    sheet?.kind?.name ?: "",
                    sheet?.restSeconds ?: 0,
                    sheet?.stepGrams ?: 0,
                    sheet?.ownStep != null,
                    sheet?.ownStep ?: "",
                    sheet?.prepSeconds ?: 0,
                    sheet?.minutes ?: 0,
                )
            },
            restore = { values ->
                val screens = (values[0] as String)
                    .split(",")
                    .filter { it.isNotEmpty() }
                    .map(AppScreen::valueOf)
                    .ifEmpty { listOf(AppScreen.Home) }
                val ids = values[8] as List<*>
                val kinds = values[9] as List<*>
                val rests = values[10] as List<*>
                val steps = values[11] as List<*>
                val ownPresent = values[12] as List<*>
                val owns = values[13] as List<*>
                val preps = values[14] as List<*>
                val minutes = values[15] as List<*>
                val items = ids.indices.map { index ->
                    ItemDraft(
                        exerciseId = ids[index] as String,
                        kind = ItemKind.valueOf(kinds[index] as String),
                        restSeconds = rests[index] as Int,
                        stepGrams = steps[index] as Int,
                        ownStep = if (ownPresent[index] as Boolean) owns[index] as String else null,
                        prepSeconds = preps[index] as Int,
                        minutes = minutes[index] as Int,
                    )
                }
                val hasSheet = values[16] as Boolean
                val sheet = if (hasSheet) {
                    ItemDraft(
                        exerciseId = values[17] as String,
                        kind = ItemKind.valueOf(values[18] as String),
                        restSeconds = values[19] as Int,
                        stepGrams = values[20] as Int,
                        ownStep = if (values[21] as Boolean) values[22] as String else null,
                        prepSeconds = values[23] as Int,
                        minutes = values[24] as Int,
                    )
                } else {
                    null
                }
                AppState(
                    screens = screens,
                    name = values[1] as String,
                    color = ProgramColor(values[2] as Int),
                    colorSheet = values[3] as Boolean,
                    draftId = values[4] as Int,
                    query = values[5] as String,
                    section = CatalogSection.valueOf(values[6] as String),
                    group = PickerGroup.valueOf(values[7] as String),
                    items = items,
                    sheet = sheet,
                )
            },
        )
    }
}

@Composable
fun rememberAppState(): AppState = rememberSaveable(saver = AppState.Saver) { AppState() }
