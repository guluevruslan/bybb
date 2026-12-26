package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.defaultMeals
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.ui.components.moved
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

/** The five colors of the norms: blue, yellow, green, purple, orange. */
val NORM_COLORS: List<Int> = listOf(0x1F3FD6, 0xFFC61A, 0x0B7A4B, 0x7A3FC0, 0xE0651A)

/** The longest name of a norm. */
const val NORM_NAME_MAX = 40

/** Where the norm editor returns after it closes. */
enum class NormOrigin {
    SETUP,
    SETUP_CHECK,
    SETTINGS,
    PICK,
    DAY,
}

/** Where the norm picker sheet was opened: the first entry or the settings. */
enum class NormPickFrom {
    FIRST,
    SETTINGS,
}

/** Where the meal list editor returns after it closes. */
enum class MealListOrigin {
    SETTINGS,
    NORM,
    DAY,
}

/** The saved values of a norm, used to tell whether the editor changed it. */
data class NormBaseline(
    val name: String,
    val color: Int,
    val macros: Macros,
    val mealListId: String?,
    val days: NormDays,
)

/** The open norm editor. [editId] is null for a new norm. */
data class NormEditorState(
    val editId: String? = null,
    val origin: NormOrigin = NormOrigin.SETTINGS,
    val name: String = "",
    val color: Int = NORM_COLORS.first(),
    val proteinText: String = "",
    val fatText: String = "",
    val carbsText: String = "",
    val mealListId: String? = null,
    val days: NormDays = NormDays.EveryDay,
    val baseline: NormBaseline = NormBaseline("", NORM_COLORS.first(), Macros.ZERO, null, NormDays.EveryDay),
    val scheduleSheet: Boolean = false,
    val deleteAsk: Boolean = false,
    val unsavedAsk: Boolean = false,
    val scheduleDraft: ScheduleDraft? = null,
    val scheduleMonth: String = "",
    val clashAsk: Boolean = false,
)

/** One editable meal row of the meal list editor with a stable id. */
data class MealDraftRow(
    val id: String,
    val text: String,
)

/** The saved values of a meal list, used to tell whether the editor changed it. */
data class MealListBaseline(
    val name: String,
    val meals: List<String>,
)

/** The open meal list editor. [editId] is null for a new list. */
data class MealListEditorState(
    val editId: String? = null,
    val origin: MealListOrigin = MealListOrigin.SETTINGS,
    val name: String = "",
    val rows: List<MealDraftRow> = emptyList(),
    val nextRowId: Int = 0,
    val baseline: MealListBaseline = MealListBaseline("", emptyList()),
    val deleteAsk: Boolean = false,
    val unsavedAsk: Boolean = false,
)

/** The saved state of the norms, meal lists, setup and the picker sheet. */
data class NormUi(
    val pickOpen: Boolean = false,
    val pickFrom: NormPickFrom = NormPickFrom.FIRST,
    val pickChoice: String? = null,
    val pickNormSaved: Boolean = false,
    val setupFromSettings: Boolean = false,
    val editor: NormEditorState? = null,
    val mealEditor: MealListEditorState? = null,
)

/** Keeps digits only, at most three of them. */
fun cleanNormGramsInput(text: String): String {
    val out = StringBuilder()
    for (c in text) {
        if (c in '0'..'9' && out.length < 3) out.append(c)
    }
    return out.toString()
}

/** Parses grams of a macro; an empty field is 0. Null when out of 0..999. */
fun parseNormGrams(text: String): Int? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return 0
    if (trimmed.length > 3) return null
    if (trimmed.any { it !in '0'..'9' }) return null
    val value = trimmed.toIntOrNull() ?: return null
    return if (value in Macros.MIN..Macros.MAX) value else null
}

/** Moves a typed macro by 1 g; a blank field stays blank when the result is 0. */
fun stepNormGrams(text: String, direction: Int): String {
    val current = parseNormGrams(text) ?: 0
    val next = (current + direction).coerceIn(Macros.MIN, Macros.MAX)
    if (text.isBlank() && next == 0) return ""
    return next.toString()
}

/** The macros of the editor, or null when a field is out of range. */
fun normMacros(editor: NormEditorState): Macros? {
    val protein = parseNormGrams(editor.proteinText) ?: return null
    val fat = parseNormGrams(editor.fatText) ?: return null
    val carbs = parseNormGrams(editor.carbsText) ?: return null
    return runCatching { Macros(protein, fat, carbs) }.getOrNull()
}

/** True when the norm editor has unsaved changes. */
fun normEditorDirty(editor: NormEditorState): Boolean {
    val macros = normMacros(editor) ?: return true
    val baseline = editor.baseline
    return editor.name.trim() != baseline.name ||
        macros != baseline.macros ||
        editor.color != baseline.color ||
        editor.days != baseline.days ||
        editor.mealListId != baseline.mealListId
}

/** A short line about what is missing when the norm cannot be saved, or null when it can. */
fun normProblem(editor: NormEditorState, language: String): String? {
    val ru = isRussian(language)
    val name = editor.name.trim()
    return when {
        name.isEmpty() -> if (ru) "Укажите название" else "Enter a name"
        name.length > NORM_NAME_MAX -> if (ru) "Не больше 40 символов" else "At most 40 characters"
        normMacros(editor) == null ->
            if (ru) "Проверьте белки, жиры и углеводы" else "Check protein, fat and carbs"
        normMacros(editor) == Macros.ZERO ->
            if (ru) "Укажите белки, жиры или углеводы" else "Enter protein, fat or carbs"
        else -> null
    }
}

/** The first of [NORM_COLORS] that no norm uses yet; when all are used, the first one. */
fun freeNormColor(usedColors: List<Int>): Int =
    NORM_COLORS.firstOrNull { it !in usedColors } ?: NORM_COLORS.first()

/** A new norm editor. The first norm gets every day, any other one gets no schedule. */
fun newNormEditor(
    origin: NormOrigin,
    firstMealListId: String?,
    firstNorm: Boolean,
    usedColors: List<Int>,
): NormEditorState {
    val days = if (firstNorm) NormDays.EveryDay else NormDays.None
    val color = freeNormColor(usedColors)
    return NormEditorState(
        editId = null,
        origin = origin,
        name = "",
        color = color,
        proteinText = "",
        fatText = "",
        carbsText = "",
        mealListId = firstMealListId,
        days = days,
        baseline = NormBaseline(
            name = "",
            color = color,
            macros = Macros.ZERO,
            mealListId = firstMealListId,
            days = days,
        ),
    )
}

/** The editor of a saved norm. */
fun normEditorOf(norm: Norm, origin: NormOrigin): NormEditorState = NormEditorState(
    editId = norm.id,
    origin = origin,
    name = norm.name,
    color = norm.color,
    proteinText = norm.macros.protein.toString(),
    fatText = norm.macros.fat.toString(),
    carbsText = norm.macros.carbs.toString(),
    mealListId = norm.mealListId,
    days = norm.days,
    baseline = NormBaseline(
        name = norm.name,
        color = norm.color,
        macros = norm.macros,
        mealListId = norm.mealListId,
        days = norm.days,
    ),
)

private fun mealRows(names: List<String>): List<MealDraftRow> =
    names.mapIndexed { index, name -> MealDraftRow("m$index", name) }

/** A new meal list editor with the four usual meals. */
fun newMealListEditor(origin: MealListOrigin, language: String): MealListEditorState {
    val meals = defaultMeals(language)
    return MealListEditorState(
        editId = null,
        origin = origin,
        name = "",
        rows = mealRows(meals),
        nextRowId = meals.size,
        baseline = MealListBaseline(name = "", meals = meals),
    )
}

/** The editor of a saved meal list. */
fun mealListEditorOf(list: MealList, origin: MealListOrigin): MealListEditorState {
    val meals = list.meals.map { it.trim() }
    return MealListEditorState(
        editId = list.id,
        origin = origin,
        name = list.name,
        rows = mealRows(meals),
        nextRowId = meals.size,
        baseline = MealListBaseline(name = list.name.trim(), meals = meals),
    )
}

/** True when the meal list editor has unsaved changes. */
fun mealListDirty(editor: MealListEditorState): Boolean {
    val baseline = editor.baseline
    return editor.name.trim() != baseline.name ||
        editor.rows.map { it.text.trim() } != baseline.meals
}

/** A short line about what is missing when the meal list cannot be saved, or null when it can. */
fun mealListProblem(editor: MealListEditorState, language: String): String? {
    val ru = isRussian(language)
    val name = editor.name.trim()
    if (name.isEmpty()) return if (ru) "Укажите название" else "Enter a name"
    if (name.length > MealList.MAX_MEAL_NAME) return if (ru) "Не больше 40 символов" else "At most 40 characters"
    if (editor.rows.isEmpty()) return if (ru) "Добавьте приём пищи" else "Add a meal"
    if (editor.rows.size > MealList.MAX_MEALS) {
        return if (ru) "Не больше 12 приёмов пищи" else "At most 12 meals"
    }
    val meals = editor.rows.map { it.text.trim() }
    if (meals.any { it.isEmpty() }) {
        return if (ru) "Введите названия приёмов пищи" else "Enter meal names"
    }
    if (meals.any { it.length > MealList.MAX_MEAL_NAME }) {
        return if (ru) "Не больше 40 символов" else "At most 40 characters"
    }
    if (meals.map { it.lowercase() }.toSet().size != meals.size) {
        return if (ru) "Названия не должны повторяться" else "Meal names must be different"
    }
    return null
}

/** The meal list to save when the editor is valid, otherwise null. */
fun mealListToSave(editor: MealListEditorState): MealList? {
    val name = editor.name.trim()
    if (name.isEmpty() || name.length > MealList.MAX_MEAL_NAME) return null
    if (editor.rows.isEmpty() || editor.rows.size > MealList.MAX_MEALS) return null
    val meals = editor.rows.map { it.text.trim() }
    if (meals.any { it.isEmpty() || it.length > MealList.MAX_MEAL_NAME }) return null
    if (meals.map { it.lowercase() }.toSet().size != meals.size) return null
    return runCatching {
        MealList(
            id = editor.editId.orEmpty(),
            name = name,
            meals = meals,
        )
    }.getOrNull()
}

/** Replaces the meal rows with a preset of 3, 4 or 6 usual meals. */
fun mealListWithPreset(editor: MealListEditorState, count: Int, language: String): MealListEditorState {
    val meals = defaultMeals(language, count)
    val start = editor.nextRowId
    val rows = meals.mapIndexed { index, name -> MealDraftRow("m${start + index}", name) }
    return editor.copy(rows = rows, nextRowId = start + meals.size)
}

/** Adds an empty meal row at the end when the limit allows it. */
fun mealListWithAddedRow(editor: MealListEditorState): MealListEditorState {
    if (editor.rows.size >= MealList.MAX_MEALS) return editor
    val row = MealDraftRow("m${editor.nextRowId}", "")
    return editor.copy(rows = editor.rows + row, nextRowId = editor.nextRowId + 1)
}

/** Removes the meal row with [id] when at least one meal remains. */
fun mealListWithoutRow(editor: MealListEditorState, id: String): MealListEditorState {
    if (editor.rows.size <= MealList.MIN_MEALS) return editor
    if (editor.rows.none { it.id == id }) return editor
    return editor.copy(rows = editor.rows.filterNot { it.id == id })
}

/** Renames the meal row with [id]. */
fun mealListWithRowText(editor: MealListEditorState, id: String, text: String): MealListEditorState {
    if (editor.rows.none { it.id == id }) return editor
    val cleaned = text.take(MealList.MAX_MEAL_NAME)
    return editor.copy(
        rows = editor.rows.map { row -> if (row.id == id) row.copy(text = cleaned) else row },
    )
}

/** Moves a meal row from [from] to [to]. */
fun mealListWithMovedRow(editor: MealListEditorState, from: Int, to: Int): MealListEditorState {
    if (from !in editor.rows.indices || to !in editor.rows.indices) return editor
    if (from == to) return editor
    return editor.copy(rows = editor.rows.moved(from, to))
}

/** Moves the meal row with [id] by [delta] places. */
fun mealListWithMovedRowById(editor: MealListEditorState, id: String, delta: Int): MealListEditorState {
    val index = editor.rows.indexOfFirst { it.id == id }
    if (index < 0) return editor
    val to = (index + delta).coerceIn(0, editor.rows.lastIndex)
    if (to == index) return editor
    return editor.copy(rows = editor.rows.moved(index, to))
}

/** The meal rows with names for the reorder list labels: blank rows get [fallback]. */
fun mealRowLabels(editor: MealListEditorState, fallback: String): List<String> =
    editor.rows.map { row -> row.text.trim().ifEmpty { fallback } }

internal fun saveNormDays(days: NormDays): ArrayList<Any> = when (days) {
    NormDays.EveryDay -> arrayListOf("EVERY_DAY")
    NormDays.None -> arrayListOf("NONE")
    is NormDays.Weekdays -> arrayListOf("WEEKDAYS", ArrayList(days.days.map { it.isoDayNumber }))
    is NormDays.ByTraining -> arrayListOf("BY_TRAINING", days.training, days.rest)
    is NormDays.Dates -> arrayListOf("DATES", ArrayList(days.dates.map { it.toString() }))
}

internal fun restoreNormDays(value: Any?): NormDays? {
    val list = value as? List<*> ?: return null
    return when (list.getOrNull(0) as? String) {
        "EVERY_DAY" -> NormDays.EveryDay
        "NONE" -> NormDays.None
        "WEEKDAYS" -> {
            val numbers = (list.getOrNull(1) as? List<*>)?.mapNotNull { it as? Int }.orEmpty()
            val days = numbers.mapNotNull { number ->
                DayOfWeek.entries.firstOrNull { it.isoDayNumber == number }
            }.toSet()
            if (days.isEmpty()) null else NormDays.Weekdays(days)
        }
        "BY_TRAINING" -> {
            val training = list.getOrNull(1) as? Boolean ?: false
            val rest = list.getOrNull(2) as? Boolean ?: false
            if (!training && !rest) null else NormDays.ByTraining(training = training, rest = rest)
        }
        "DATES" -> {
            val dates = (list.getOrNull(1) as? List<*>)?.mapNotNull { raw ->
                (raw as? String)?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() }
            }.orEmpty().toSet()
            if (dates.isEmpty()) null else NormDays.Dates(dates)
        }
        else -> null
    }
}

private fun saveBaseline(baseline: NormBaseline): ArrayList<Any> = arrayListOf(
    baseline.name,
    baseline.color,
    baseline.macros.protein,
    baseline.macros.fat,
    baseline.macros.carbs,
    baseline.mealListId ?: "",
    saveNormDays(baseline.days),
)

private fun restoreBaseline(value: Any?): NormBaseline? {
    val raw = value as? List<*> ?: return null
    if (raw.size < 7) return null
    val name = raw[0] as? String ?: return null
    val color = raw[1] as? Int ?: return null
    val protein = raw[2] as? Int ?: return null
    val fat = raw[3] as? Int ?: return null
    val carbs = raw[4] as? Int ?: return null
    val macros = runCatching { Macros(protein, fat, carbs) }.getOrNull() ?: return null
    val mealListId = (raw[5] as? String)?.takeIf { it.isNotEmpty() }
    val days = restoreNormDays(raw[6]) ?: return null
    return NormBaseline(name, color, macros, mealListId, days)
}

private fun saveScheduleDraft(draft: ScheduleDraft?): ArrayList<Any> {
    if (draft == null) return ArrayList()
    return arrayListOf(
        draft.kind.name,
        ArrayList(draft.weekdays.map { it.isoDayNumber }),
        draft.training,
        draft.rest,
        ArrayList(draft.dates.map { it.toString() }),
    )
}

private fun restoreScheduleDraft(value: Any?): ScheduleDraft? {
    val raw = value as? List<*> ?: return null
    if (raw.isEmpty()) return null
    val kind = ScheduleOptionKind.entries.firstOrNull { it.name == raw.getOrNull(0) as? String }
        ?: return null
    val weekdays = (raw.getOrNull(1) as? List<*>)?.mapNotNull { it as? Int }.orEmpty()
        .mapNotNull { number -> DayOfWeek.entries.firstOrNull { it.isoDayNumber == number } }
        .toSet()
    val training = raw.getOrNull(2) as? Boolean ?: false
    val rest = raw.getOrNull(3) as? Boolean ?: false
    val dates = (raw.getOrNull(4) as? List<*>)?.mapNotNull { rawDate ->
        (rawDate as? String)?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() }
    }.orEmpty().toSet()
    return ScheduleDraft(
        kind = kind,
        weekdays = weekdays,
        training = training,
        rest = rest,
        dates = dates,
    )
}

private fun saveNormEditor(editor: NormEditorState?): ArrayList<Any> {
    if (editor == null) return ArrayList()
    return arrayListOf(
        editor.editId ?: "",
        editor.origin.name,
        editor.name,
        editor.color,
        editor.proteinText,
        editor.fatText,
        editor.carbsText,
        editor.mealListId ?: "",
        saveNormDays(editor.days),
        saveBaseline(editor.baseline),
        editor.scheduleSheet,
        editor.deleteAsk,
        editor.unsavedAsk,
        saveScheduleDraft(editor.scheduleDraft),
        editor.scheduleMonth,
        editor.clashAsk,
    )
}

private fun restoreNormEditor(value: Any?): NormEditorState? {
    val raw = value as? List<*> ?: return null
    if (raw.size < 13) return null
    val origin = NormOrigin.entries.firstOrNull { it.name == raw[1] as? String } ?: return null
    val color = raw[3] as? Int ?: return null
    val days = restoreNormDays(raw[8]) ?: return null
    val baseline = restoreBaseline(raw[9]) ?: return null
    val scheduleSheet = raw[10] as? Boolean ?: false
    val scheduleDraft = restoreScheduleDraft(raw.getOrNull(13))
        ?: if (scheduleSheet) scheduleDraftOf(days) else null
    return NormEditorState(
        editId = (raw[0] as? String)?.takeIf { it.isNotEmpty() },
        origin = origin,
        name = raw[2] as? String ?: "",
        color = color,
        proteinText = raw[4] as? String ?: "",
        fatText = raw[5] as? String ?: "",
        carbsText = raw[6] as? String ?: "",
        mealListId = (raw[7] as? String)?.takeIf { it.isNotEmpty() },
        days = days,
        baseline = baseline,
        scheduleSheet = scheduleSheet,
        deleteAsk = raw[11] as? Boolean ?: false,
        unsavedAsk = raw[12] as? Boolean ?: false,
        scheduleDraft = scheduleDraft,
        scheduleMonth = raw.getOrNull(14) as? String ?: "",
        clashAsk = raw.getOrNull(15) as? Boolean ?: false,
    )
}

private fun parseScheduleMonth(text: String): YearMonth? {
    val parts = text.split("-")
    if (parts.size != 2) return null
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull() ?: return null
    if (month !in 1..12) return null
    return YearMonth(year, month)
}

internal fun encodeScheduleMonth(month: YearMonth): String =
    "${month.year}-${month.month.toString().padStart(2, '0')}"

/** The month the calendar of the schedule sheet shows. */
fun scheduleMonthOf(editor: NormEditorState, today: LocalDate): YearMonth {
    parseScheduleMonth(editor.scheduleMonth)?.let { return it }
    val draft = editor.scheduleDraft ?: scheduleDraftOf(editor.days)
    val earliest = draft.dates.filter { it >= today }.minOrNull()
    return earliest?.let { YearMonth.of(it) } ?: YearMonth.of(today)
}

fun scheduleMonthShift(month: YearMonth, delta: Int, today: LocalDate): YearMonth {
    var result = month
    if (delta > 0) repeat(delta) { result = result.next() }
    else repeat(-delta) { result = result.previous() }
    val current = YearMonth.of(today)
    return if (result < current) current else result
}

private fun saveMealEditor(editor: MealListEditorState?): ArrayList<Any> {
    if (editor == null) return ArrayList()
    return arrayListOf(
        editor.editId ?: "",
        editor.origin.name,
        editor.name,
        ArrayList(editor.rows.map { it.id }),
        ArrayList(editor.rows.map { it.text }),
        editor.nextRowId,
        editor.baseline.name,
        ArrayList(editor.baseline.meals),
        editor.deleteAsk,
        editor.unsavedAsk,
    )
}

private fun restoreMealEditor(value: Any?): MealListEditorState? {
    val raw = value as? List<*> ?: return null
    if (raw.size < 10) return null
    val origin = MealListOrigin.entries.firstOrNull { it.name == raw[1] as? String } ?: return null
    val ids = (raw[3] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
    val texts = (raw[4] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
    if (ids.size != texts.size) return null
    if (texts.size !in MealList.MIN_MEALS..MealList.MAX_MEALS) return null
    val rows = ids.indices.map { index -> MealDraftRow(ids[index], texts[index]) }
    val baselineMeals = (raw[7] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
    return MealListEditorState(
        editId = (raw[0] as? String)?.takeIf { it.isNotEmpty() },
        origin = origin,
        name = raw[2] as? String ?: "",
        rows = rows,
        nextRowId = (raw[5] as? Int)?.coerceAtLeast(rows.size) ?: rows.size,
        baseline = MealListBaseline(
            name = raw[6] as? String ?: "",
            meals = baselineMeals,
        ),
        deleteAsk = raw[8] as? Boolean ?: false,
        unsavedAsk = raw[9] as? Boolean ?: false,
    )
}

internal fun saveNormUi(ui: NormUi): ArrayList<Any> = arrayListOf(
    ui.pickOpen,
    ui.pickFrom.name,
    ui.pickChoice ?: "",
    ui.pickNormSaved,
    ui.setupFromSettings,
    saveNormEditor(ui.editor),
    saveMealEditor(ui.mealEditor),
)

internal fun restoreNormUi(value: Any?): NormUi {
    val raw = value as? List<*> ?: return NormUi()
    if (raw.size < 7) return NormUi()
    val pickFrom = NormPickFrom.entries.firstOrNull { it.name == raw[1] as? String }
        ?: NormPickFrom.FIRST
    return NormUi(
        pickOpen = raw[0] as? Boolean ?: false,
        pickFrom = pickFrom,
        pickChoice = (raw[2] as? String)?.takeIf { it.isNotEmpty() },
        pickNormSaved = raw[3] as? Boolean ?: false,
        setupFromSettings = raw[4] as? Boolean ?: false,
        editor = restoreNormEditor(raw[5]),
        mealEditor = restoreMealEditor(raw[6]),
    )
}
