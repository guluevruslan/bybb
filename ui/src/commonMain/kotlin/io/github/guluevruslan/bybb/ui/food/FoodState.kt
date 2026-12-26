package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.food.Activity
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.FoodLimits
import io.github.guluevruslan.bybb.core.food.FoodTotals
import io.github.guluevruslan.bybb.core.food.Formula
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.countOf
import io.github.guluevruslan.bybb.core.food.startAmount
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.PeriodKind
import io.github.guluevruslan.bybb.core.food.period
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.EntryCounts
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.Recalculate
import io.github.guluevruslan.bybb.ui.components.moved
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/** The destination of the add-food screen that is not ready until T94. */
data class FoodAddTarget(
    val day: LocalDate,
    val meal: String,
)

/** The screen shown inside the Food tab. */
enum class FoodScreen {
    FIRST,
    MEALS,
    DIARY,
    SETTINGS,
    MINE,
    SETUP,
    SETUP_CHECK,
    NORM,
    MEAL_LIST,
    CALC,
    TOTALS,
}

/**
 * The state of the Food tab: which board is open, the meal checklist being edited and
 * the own meal sheet. The saved profile keeps unsaved input across rotation and process
 * death; the write guard is transient.
 */
@Stable
class FoodState(
    screen: FoodScreen? = null,
    mealsOrigin: FoodScreen = FoodScreen.FIRST,
    meals: List<MealChoice> = emptyList(),
    mealSheetOpen: Boolean = false,
    mealDraft: String = "",
    mealError: MealError? = null,
    followToday: Boolean = true,
    selectedDay: LocalDate? = null,
    expandedMeals: Set<String> = emptySet(),
    addMealSheetOpen: Boolean = false,
    addMealDraft: String = "",
    addMealError: MealError? = null,
    addTarget: FoodAddTarget? = null,
    undoIds: List<String> = emptyList(),
    addQuery: String = "",
    amount: AmountSheet? = null,
    numbers: NumbersSheet? = null,
    own: OwnEditor? = null,
    ownDish: OwnEditor? = null,
    normUi: NormUi = NormUi(),
    calc: CalcUi? = null,
    daySheet: DaySheetState? = null,
    stats: StatsUi? = null,
    diaryBackToTotals: Boolean = false,
    diaryFromCalendar: Boolean = false,
    foodCalendar: FoodCalendarUi = FoodCalendarUi(),
) {
    /** The board chosen by the user; null shows the first entry or the diary by the mode. */
    var screen: FoodScreen? by mutableStateOf(screen)
        private set

    /** Where the checklist returns: the first entry or the settings. */
    var mealsOrigin: FoodScreen by mutableStateOf(mealsOrigin)
        private set

    var meals: List<MealChoice> by mutableStateOf(meals)
        private set

    var mealSheetOpen: Boolean by mutableStateOf(mealSheetOpen)
        private set

    var mealDraft: String by mutableStateOf(mealDraft)
        private set

    var mealError: MealError? by mutableStateOf(mealError)
        private set

    /** True while the diary follows today; false when a past day is opened. */
    var followToday: Boolean by mutableStateOf(followToday)
        private set

    /** The open day when it does not follow today. */
    var selectedDay: LocalDate? by mutableStateOf(selectedDay)
        private set

    /** The meals whose food is shown open, by a lowercase meal name. */
    var expandedMeals: Set<String> by mutableStateOf(expandedMeals)
        private set

    var addMealSheetOpen: Boolean by mutableStateOf(addMealSheetOpen)
        private set

    var addMealDraft: String by mutableStateOf(addMealDraft)
        private set

    var addMealError: MealError? by mutableStateOf(addMealError)
        private set

    /** The day and meal passed to the add-food screen that opens in T94. */
    var addTarget: FoodAddTarget? by mutableStateOf(addTarget)
        private set

    /** The entries of the last copied meal that the undo action removes. */
    var undoIds: List<String> by mutableStateOf(undoIds)
        private set

    /** The text of the search field on the add-food screen. */
    var addQuery: String by mutableStateOf(addQuery)
        private set

    /** The open amount sheet, or null when it is closed. */
    var amount: AmountSheet? by mutableStateOf(amount)
        private set

    /** The open "only numbers" sheet, or null when it is closed. */
    var numbers: NumbersSheet? by mutableStateOf(numbers)
        private set

    /** The open screen of an own product or dish, or null when it is closed. */
    var own: OwnEditor? by mutableStateOf(own)
        private set

    /** The dish editor waiting below a product created from its search sheet, or null. */
    var ownDish: OwnEditor? by mutableStateOf(ownDish)
        private set

    /** The state of the norms, meal lists, setup and the norm picker sheet. */
    var normUi: NormUi by mutableStateOf(normUi)
        private set

    /** The open calorie calculator, or null when it is closed. */
    var calc: CalcUi? by mutableStateOf(calc)
        private set

    /** The open day sheet with its draft norm and meal-list choice, or null when closed. */
    var daySheet: DaySheetState? by mutableStateOf(daySheet)
        private set

    /** The open totals board with its period, or null when closed. */
    var stats: StatsUi? by mutableStateOf(stats)
        private set

    /** True when the open diary returns to the totals on Back. */
    var diaryBackToTotals: Boolean by mutableStateOf(diaryBackToTotals)
        private set

    /** True when the Food tab was opened from the nutrition calendar. */
    var diaryFromCalendar: Boolean by mutableStateOf(diaryFromCalendar)
        private set

    /** The month and selected day of the nutrition calendar. */
    var foodCalendar: FoodCalendarUi by mutableStateOf(foodCalendar)
        private set

    /** True while a write is in flight; a second tap must not write again. */
    var saving: Boolean by mutableStateOf(false)
        private set

    /** The day the diary shows: today while it follows today, otherwise the opened day. */
    fun currentDay(today: LocalDate): LocalDate {
        val day = selectedDay
        return if (followToday || day == null || day > today) today else day
    }

    fun canPrevious(today: LocalDate): Boolean = currentDay(today) > FIRST_FOOD_DAY

    fun canNext(today: LocalDate): Boolean = currentDay(today) < today

    /** Opens the previous day; never goes before [FIRST_FOOD_DAY]. */
    fun goPrevious(today: LocalDate) {
        val current = currentDay(today)
        if (current <= FIRST_FOOD_DAY) return
        collapseMeals()
        followToday = false
        selectedDay = LocalDate.fromEpochDays(current.toEpochDays() - 1)
    }

    /** Opens the next day; never goes after today, and coming back to today follows it again. */
    fun goNext(today: LocalDate) {
        val current = currentDay(today)
        if (current >= today) return
        val next = LocalDate.fromEpochDays(current.toEpochDays() + 1)
        collapseMeals()
        if (next >= today) {
            followToday = true
            selectedDay = null
        } else {
            followToday = false
            selectedDay = next
        }
    }

    private fun mealKey(name: String): String = name.trim().lowercase()

    fun isMealOpen(name: String): Boolean = mealKey(name) in expandedMeals

    fun toggleMealOpen(name: String) {
        val key = mealKey(name)
        if (key.isEmpty()) return
        expandedMeals = if (key in expandedMeals) expandedMeals - key else expandedMeals + key
    }

    fun collapseMeals() {
        expandedMeals = emptySet()
    }

    fun openAddMealSheet() {
        addMealSheetOpen = true
        addMealDraft = ""
        addMealError = null
    }

    fun changeAddMealDraft(text: String) {
        if (!addMealSheetOpen) return
        addMealDraft = text.take(MealList.MAX_MEAL_NAME)
        addMealError = null
    }

    fun closeAddMealSheet() {
        if (!addMealSheetOpen) return
        addMealSheetOpen = false
        addMealDraft = ""
        addMealError = null
    }

    /** The trimmed name when [addMealDraft] can be added to a day with [existing] meals. */
    fun validateAddMeal(existing: List<String>): String? {
        val error = ownMealError(addMealDraft, existing)
        if (error != null) {
            addMealError = error
            return null
        }
        return addMealDraft.trim()
    }

    fun addMealDone() {
        addMealSheetOpen = false
        addMealDraft = ""
        addMealError = null
    }

    /** Opens the sheet of one day with its saved choice and meal-list selection. */
    fun openDaySheet(
        day: LocalDate,
        choice: DayChoice?,
        meals: List<String>?,
        listId: String?,
    ) {
        if (daySheet != null) return
        daySheet = DaySheetState(
            day = day,
            originalChoice = choice,
            originalMeals = meals,
            choice = choice,
            meals = meals,
            listId = listId,
        )
    }

    fun closeDaySheet() {
        if (daySheet != null) daySheet = null
    }

    /** Chooses a norm for the day; null means follow the schedule. Any tap marks it touched. */
    fun selectDaySheetChoice(choice: DayChoice?) {
        val sheet = daySheet ?: return
        daySheet = sheet.copy(choice = choice, choiceTouched = true)
    }

    /** Returns the day sheet to the untouched choice after a tap on the saved row. */
    fun resetDaySheetChoice() {
        val sheet = daySheet ?: return
        daySheet = sheet.copy(choice = sheet.originalChoice, choiceTouched = false)
    }

    /** Chooses the meal list of the day; null meals mean following the norm. */
    fun selectDaySheetMeals(listId: String?, meals: List<String>?) {
        val sheet = daySheet ?: return
        if (sheet.listId == listId && sheet.meals == meals) return
        daySheet = sheet.copy(listId = listId, meals = meals)
    }

    fun markDaySheetChoiceSaved() {
        val sheet = daySheet ?: return
        daySheet = sheet.copy(originalChoice = sheet.choice)
    }

    fun markDaySheetMealsSaved() {
        val sheet = daySheet ?: return
        daySheet = sheet.copy(originalMeals = sheet.meals)
    }

    /** Selects the meal list created from the day sheet. */
    fun finishDayMealListSave(id: String, meals: List<String>) {
        val sheet = daySheet ?: return
        daySheet = sheet.copy(listId = id, meals = meals)
    }

    /** Opens the totals board of [kind] around [anchor]; from the calendar Back leaves Food. */
    fun openStats(kind: PeriodKind, anchor: LocalDate, fromCalendar: Boolean) {
        stats = StatsUi(kind = kind, anchor = anchor, selectedDay = null, fromCalendar = fromCalendar)
        diaryBackToTotals = false
        if (fromCalendar) diaryFromCalendar = true
        screen = FoodScreen.TOTALS
    }

    fun selectStatsKind(kind: PeriodKind, today: LocalDate) {
        val current = stats ?: return
        if (current.kind == kind) return
        val anchor = minOf(current.anchor, today)
        val shown = period(current.kind, anchor)
        val representative = if (today >= shown.start && today <= shown.end) today else anchor
        stats = current.copy(kind = kind, anchor = representative, selectedDay = null)
    }

    fun previousStatsPeriod(today: LocalDate) {
        val current = stats ?: return
        val shown = period(current.kind, minOf(current.anchor, today))
        stats = current.copy(anchor = shown.previous().start, selectedDay = null)
    }

    fun nextStatsPeriod(today: LocalDate) {
        val current = stats ?: return
        val shown = period(current.kind, minOf(current.anchor, today))
        val next = shown.next(today) ?: return
        stats = current.copy(anchor = next.start, selectedDay = null)
    }

    fun selectStatsDay(day: LocalDate) {
        val current = stats ?: return
        stats = current.copy(selectedDay = day)
    }

    /** Opens the diary of [day] from the totals; Back returns to the totals. */
    fun openDiaryFromStats(day: LocalDate, today: LocalDate) {
        if (day > today) return
        if (stats == null) return
        collapseMeals()
        followToday = day == today
        selectedDay = if (day == today) null else day
        diaryBackToTotals = true
        diaryFromCalendar = false
        screen = FoodScreen.DIARY
    }

    /** Opens the diary of [day] from the nutrition calendar; Back leaves Food for the calendar. */
    fun openDiaryFromCalendar(day: LocalDate, today: LocalDate) {
        if (day > today) return
        collapseMeals()
        followToday = day == today
        selectedDay = if (day == today) null else day
        diaryBackToTotals = false
        diaryFromCalendar = true
        stats = null
        screen = FoodScreen.DIARY
    }

    /** The month the nutrition calendar shows. */
    fun calendarMonth(today: LocalDate): YearMonth =
        foodCalendar.month ?: YearMonth.of(today)

    fun changeCalendarMonth(target: YearMonth, today: LocalDate) {
        val current = YearMonth.of(today)
        foodCalendar = foodCalendar.copy(
            month = if (target == current) null else target,
            selectedDay = null,
        )
    }

    fun selectCalendarDay(day: LocalDate) {
        foodCalendar = foodCalendar.copy(selectedDay = day)
    }

    /** Resets the boards opened from the nutrition calendar when the Food tab is left. */
    fun leaveFood() {
        if (stats?.fromCalendar == true) {
            stats = null
            diaryBackToTotals = false
            if (screen == FoodScreen.TOTALS || screen == FoodScreen.DIARY) {
                screen = FoodScreen.DIARY
                followToday = true
                selectedDay = null
                collapseMeals()
            }
        }
        if (diaryFromCalendar) {
            diaryFromCalendar = false
            if (screen == FoodScreen.DIARY) {
                followToday = true
                selectedDay = null
                collapseMeals()
            }
        }
    }

    /** Whether the app settings can open over Food: a root board without a sheet or editor. */
    fun canOpenAppSettings(): Boolean {
        val current = screen
        if (current != null && current != FoodScreen.FIRST && current != FoodScreen.DIARY) {
            return false
        }
        return calc == null && own == null && !mealSheetOpen && !addMealSheetOpen &&
            amount == null && numbers == null && addTarget == null && daySheet == null &&
            normUi.editor == null && normUi.mealEditor == null && !normUi.pickOpen
    }

    /** Opens the add-food screen for a meal of a day. */
    fun openAdd(day: LocalDate, meal: String) {
        addTarget = FoodAddTarget(day, meal)
        addQuery = ""
        amount = null
        numbers = null
    }

    fun closeAdd() {
        addTarget = null
        addQuery = ""
        amount = null
        numbers = null
    }

    fun changeAddQuery(text: String) {
        if (addTarget == null) return
        addQuery = text.take(SEARCH_MAX_LENGTH)
    }

    fun showAmount(sheet: AmountSheet) {
        if (addTarget == null) return
        amount = sheet
    }

    fun changeAmountText(text: String) {
        val sheet = amount ?: return
        amount = sheet.copy(countText = cleanDecimalInput(text))
    }

    fun selectAmountUnit(kind: FoodUnitKind, language: String) {
        val sheet = amount ?: return
        if (sheet.isTotals) return
        val nextKind = if (sheet.units.any { it.kind == kind }) kind else FoodUnitKind.GRAM
        val nextText = changeFoodUnit(
            units = sheet.units,
            from = sheet.unit().kind,
            countText = sheet.countText,
            to = nextKind,
            language = language,
        )
        amount = sheet.copy(unitKind = nextKind, countText = nextText)
    }

    fun stepAmount(direction: Int, language: String) {
        val sheet = amount ?: return
        if (sheet.isTotals) return
        val nextText = stepFoodCount(sheet.unit(), sheet.countText, direction, language)
        amount = sheet.copy(countText = nextText)
    }

    /** Chooses a share of the whole dish: [share] in hundredths (100 = all, 50 = half, 25 = quarter). */
    fun selectAmountShare(share: Int, language: String) {
        val sheet = amount ?: return
        if (sheet.isTotals) return
        if (share != 100 && share != 50 && share != 25) return
        if (sheet.units.none { it.kind == FoodUnitKind.WHOLE }) return
        amount = sheet.copy(
            unitKind = FoodUnitKind.WHOLE,
            countText = formatFoodCount(share, language),
        )
    }

    fun closeAmount() {
        amount = null
    }

    fun openNumbers(day: LocalDate, meal: String) {
        if (addTarget == null) return
        numbers = NumbersSheet(day = day, meal = meal)
    }

    fun changeNumbersName(text: String) {
        val sheet = numbers ?: return
        numbers = sheet.copy(name = text.take(NAME_MAX_LENGTH))
    }

    fun changeNumbersProtein(text: String) {
        val sheet = numbers ?: return
        numbers = sheet.copy(protein = cleanDecimalInput(text, 8))
    }

    fun changeNumbersFat(text: String) {
        val sheet = numbers ?: return
        numbers = sheet.copy(fat = cleanDecimalInput(text, 8))
    }

    fun changeNumbersCarbs(text: String) {
        val sheet = numbers ?: return
        numbers = sheet.copy(carbs = cleanDecimalInput(text, 8))
    }

    fun stepNumbersProtein(direction: Int, language: String) {
        val sheet = numbers ?: return
        numbers = sheet.copy(protein = stepMacroText(sheet.protein, direction, language))
    }

    fun stepNumbersFat(direction: Int, language: String) {
        val sheet = numbers ?: return
        numbers = sheet.copy(fat = stepMacroText(sheet.fat, direction, language))
    }

    fun stepNumbersCarbs(direction: Int, language: String) {
        val sheet = numbers ?: return
        numbers = sheet.copy(carbs = stepMacroText(sheet.carbs, direction, language))
    }

    fun closeNumbers() {
        numbers = null
    }

    fun showUndo(ids: List<String>) {
        undoIds = ids
    }

    fun clearUndo() {
        if (undoIds.isNotEmpty()) undoIds = emptyList()
    }

    /** Opens a new product editor from a meal ([target]) or from the settings (null). */
    fun openOwnProduct(target: FoodAddTarget?, plain: Boolean, name: String) {
        if (own != null) return
        addMealSheetOpen = false
        own = newOwnProductEditor(target, plain, name)
    }

    /**
     * Opens a new product editor above the dish that waits with its open search sheet.
     * The name is prefilled with the trimmed query as typed, and the product has no meal target.
     */
    fun openOwnProductFromDish(plain: Boolean) {
        val dish = own ?: return
        if (ownDish != null || dish.kind != OwnKind.DISH || !dish.searchOpen) return
        val name = dish.searchQuery.trim().take(OWN_NAME_MAX)
        ownDish = dish
        own = newOwnProductEditor(target = null, plain = plain, name = name)
    }

    /** Opens an existing product for correction from the settings. */
    fun openOwnProductEdit(product: OwnProduct, language: String) {
        if (own != null) return
        own = ownProductEditor(product, language)
    }

    /** Opens a new dish editor from a meal ([target]) or from the settings (null). */
    fun openOwnDish(target: FoodAddTarget?, name: String) {
        if (own != null) return
        addMealSheetOpen = false
        own = newOwnDishEditor(target, name)
    }

    /** Opens an existing dish for correction from the settings. */
    fun openOwnDishEdit(
        dish: Dish,
        language: String,
        unitsByRef: Map<String, List<FoodUnit>> = emptyMap(),
    ) {
        if (own != null) return
        own = ownDishEditor(dish, language, unitsByRef)
    }

    /**
     * Remembers the product just saved by the editor. If adding it to the meal fails,
     * the next save updates this product instead of creating a second one.
     */
    fun ownProductCreated(id: String, product: OwnProduct) {
        updateOwn { editor ->
            if (editor.kind != OwnKind.PRODUCT || (editor.editId != null && editor.editId != id)) {
                editor
            } else {
                editor.copy(editId = id, original = ownProductOriginal(product))
            }
        }
    }

    /** Remembers the dish just saved by the editor, for a retry after a failed add. */
    fun ownDishCreated(id: String, dish: Dish) {
        updateOwn { editor ->
            if (editor.kind != OwnKind.DISH || (editor.editId != null && editor.editId != id)) {
                editor
            } else {
                editor.copy(editId = id, original = ownDishOriginal(dish))
            }
        }
    }

    /** Opens the list "Own products and dishes" from the nutrition settings. */
    fun openMine() {
        if (screen != FoodScreen.SETTINGS || own != null) return
        screen = FoodScreen.MINE
    }

    /** Closes the open editor; a product above a dish returns to that dish instead. */
    fun closeOwn() {
        val waiting = ownDish
        if (waiting != null) {
            own = waiting
            ownDish = null
        } else {
            own = null
        }
    }

    /**
     * Adds the product just created from the search sheet of [ownDish] as its last part
     * and returns to the dish with the search sheet closed. Nothing goes to the meal.
     */
    fun finishDishProduct(id: String, title: String, nutrients: Nutrients) {
        val dish = ownDish ?: return
        if (dish.kind != OwnKind.DISH) return
        val part = OwnPart(
            ref = id,
            title = title,
            nutrients = nutrients,
            amountText = "",
            unit = null,
            units = listOf(FoodUnit.GRAM),
        )
        ownDish = null
        own = dish.copy(
            parts = dish.parts + part,
            focusPart = dish.parts.size,
            searchOpen = false,
            searchQuery = "",
        )
    }

    private fun updateOwn(block: (OwnEditor) -> OwnEditor) {
        val editor = own ?: return
        own = block(editor)
    }

    fun changeOwnName(text: String) {
        updateOwn { it.copy(name = text.take(OWN_NAME_MAX)) }
    }

    fun changeOwnBrand(text: String) {
        updateOwn { it.copy(brand = text.take(OWN_BRAND_MAX)) }
    }

    fun changeOwnKcal(text: String) {
        updateOwn { it.copy(kcalText = cleanOwnInput(text)) }
    }

    fun changeOwnProtein(text: String) {
        updateOwn { it.copy(proteinText = cleanOwnInput(text)) }
    }

    fun changeOwnFat(text: String) {
        updateOwn { it.copy(fatText = cleanOwnInput(text)) }
    }

    fun changeOwnCarbs(text: String) {
        updateOwn { it.copy(carbsText = cleanOwnInput(text)) }
    }

    fun changeOwnWeight(text: String) {
        updateOwn { it.copy(weightText = cleanOwnInput(text)) }
    }

    fun changeOwnServings(text: String) {
        updateOwn { it.copy(servingsText = cleanServingsInput(text)) }
    }

    fun stepOwnServings(direction: Int) {
        updateOwn { it.copy(servingsText = stepServingsText(it.servingsText, direction)) }
    }

    fun changeOwnPartAmount(index: Int, text: String) {
        updateOwn { editor ->
            if (index !in editor.parts.indices) return@updateOwn editor
            editor.copy(
                parts = editor.parts.mapIndexed { i, part ->
                    if (i == index) part.copy(amountText = cleanOwnPartInput(part, text)) else part
                },
            )
        }
    }

    fun stepOwnKcal(direction: Int, language: String) {
        updateOwn { it.copy(kcalText = stepKcalText(it.kcalText, direction, language)) }
    }

    fun stepOwnProtein(direction: Int, language: String) {
        updateOwn { it.copy(proteinText = stepMacro100Text(it.proteinText, direction, language)) }
    }

    fun stepOwnFat(direction: Int, language: String) {
        updateOwn { it.copy(fatText = stepMacro100Text(it.fatText, direction, language)) }
    }

    fun stepOwnCarbs(direction: Int, language: String) {
        updateOwn { it.copy(carbsText = stepMacro100Text(it.carbsText, direction, language)) }
    }

    fun stepOwnWeight(direction: Int, language: String) {
        updateOwn { editor ->
            val current = editor.weightText.ifBlank {
                ownPartsSum(editor.parts)?.let { formatTenths(it, language) }.orEmpty()
            }
            editor.copy(weightText = stepGramText(current, direction, language))
        }
    }

    fun stepOwnPartAmount(index: Int, direction: Int, language: String) {
        updateOwn { editor ->
            if (index !in editor.parts.indices) return@updateOwn editor
            editor.copy(
                parts = editor.parts.mapIndexed { i, part ->
                    if (i == index) {
                        val next = if (ownPartUnitKind(part) == FoodUnitKind.GRAM) {
                            stepGramText(part.amountText, direction, language)
                        } else {
                            stepFoodCount(ownPartUnit(part), part.amountText, direction, language)
                        }
                        part.copy(amountText = next)
                    } else {
                        part
                    }
                },
            )
        }
    }

    /** Switches a part between grams and a natural unit, keeping its weight. */
    fun selectOwnPartUnit(index: Int, kind: FoodUnitKind, language: String) {
        updateOwn { editor ->
            if (index !in editor.parts.indices) return@updateOwn editor
            editor.copy(
                parts = editor.parts.mapIndexed { i, part ->
                    if (i != index) return@mapIndexed part
                    val from = ownPartUnitKind(part)
                    val next = if (kind == FoodUnitKind.GRAM || part.units.any { it.kind == kind }) {
                        kind
                    } else {
                        FoodUnitKind.GRAM
                    }
                    if (from == next) return@mapIndexed part
                    val converted = if (part.amountText.isBlank()) {
                        ""
                    } else {
                        changeFoodUnit(part.units, from, part.amountText, next, language)
                    }
                    part.copy(
                        unit = next.takeIf { it != FoodUnitKind.GRAM },
                        amountText = converted,
                    )
                },
            )
        }
    }

    /** Clears the one-time focus request of a part once its field got the focus. */
    fun clearOwnPartFocus(index: Int) {
        updateOwn { editor ->
            if (editor.focusPart == index) editor.copy(focusPart = null) else editor
        }
    }

    fun removeOwnPart(index: Int) {
        updateOwn { editor ->
            if (index !in editor.parts.indices) {
                editor
            } else {
                editor.copy(parts = editor.parts.filterIndexed { i, _ -> i != index })
            }
        }
    }

    fun showOwnPartSearch() {
        updateOwn { editor ->
            if (editor.kind != OwnKind.DISH) editor else editor.copy(searchOpen = true, searchQuery = "")
        }
    }

    fun changeOwnPartQuery(text: String) {
        updateOwn { editor ->
            if (!editor.searchOpen) editor else editor.copy(searchQuery = text.take(SEARCH_MAX_LENGTH))
        }
    }

    fun closeOwnPartSearch() {
        updateOwn { it.copy(searchOpen = false, searchQuery = "") }
    }

    /** Adds a product as a new part of the dish; the same product can be added again. */
    fun addOwnPart(
        ref: String,
        title: String,
        nutrients: Nutrients,
        units: List<FoodUnit>,
        language: String,
    ) {
        updateOwn { editor ->
            if (!editor.searchOpen || editor.kind != OwnKind.DISH) return@updateOwn editor
            val safeUnits = units.ifEmpty { listOf(FoodUnit.GRAM) }
            val natural = safeUnits.firstOrNull { it.kind != FoodUnitKind.GRAM }
            val count = natural?.let { countOf(it, startAmount(safeUnits)) }
            val part = OwnPart(
                ref = ref,
                title = title,
                nutrients = nutrients,
                amountText = if (count == null) "" else formatFoodCount(count, language),
                unit = natural?.kind,
                units = safeUnits,
            )
            editor.copy(
                parts = editor.parts + part,
                focusPart = if (natural == null) editor.parts.size else null,
                searchOpen = false,
                searchQuery = "",
            )
        }
    }

    /** Shows the calories side of the product editor, offering the calculated calories when empty. */
    fun showOwnCalories() {
        updateOwn { editor ->
            if (editor.kind != OwnKind.PRODUCT || editor.plain) {
                editor
            } else {
                val kcal = if (editor.kcalText.isEmpty()) ownCalculatedKcalText(editor) else editor.kcalText
                editor.copy(plain = true, kcalText = kcal)
            }
        }
    }

    /** Shows the macros side of the product editor without changing the typed numbers. */
    fun showOwnMacros() {
        updateOwn { editor ->
            if (editor.kind != OwnKind.PRODUCT || !editor.plain) editor else editor.copy(plain = false)
        }
    }

    fun askOwnDelete() {
        updateOwn { editor -> if (editor.editId == null) editor else editor.copy(deleteAsk = true) }
    }

    fun cancelOwnDelete() {
        updateOwn { it.copy(deleteAsk = false) }
    }

    fun openOwnUnsaved() {
        updateOwn { editor -> if (editor.unsavedAsk) editor else editor.copy(unsavedAsk = true) }
    }

    fun closeOwnUnsaved() {
        updateOwn { it.copy(unsavedAsk = false) }
    }

    /** Opens the recalculate sheet after a correction changed the nutrients. */
    fun openRecalc(counts: EntryCounts) {
        updateOwn { editor ->
            if (editor.editId == null) {
                editor
            } else {
                editor.copy(
                    unsavedAsk = false,
                    recalc = RecalcSheet(counts = counts, choice = defaultRecalc(counts)),
                )
            }
        }
    }

    fun selectRecalc(choice: Recalculate) {
        updateOwn { editor ->
            val sheet = editor.recalc ?: return@updateOwn editor
            editor.copy(recalc = sheet.copy(choice = choice))
        }
    }

    fun closeRecalc() {
        updateOwn { it.copy(recalc = null) }
    }

    /** Opens the checklist with [saved] meals (or the default choice) in [language]. */
    fun openMeals(saved: List<String>, language: String, origin: FoodScreen) {
        if (screen == FoodScreen.MEALS) return
        meals = checklistItems(saved, language)
        mealsOrigin = origin
        mealSheetOpen = false
        mealDraft = ""
        mealError = null
        screen = FoodScreen.MEALS
    }

    fun toggleMeal(name: String) {
        if (screen != FoodScreen.MEALS) return
        meals = meals.map { meal ->
            if (meal.name == name) meal.copy(marked = !meal.marked) else meal
        }
    }

    fun moveMeal(from: Int, to: Int) {
        if (screen != FoodScreen.MEALS) return
        if (from !in meals.indices || to !in meals.indices) return
        meals = meals.moved(from, to)
    }

    fun moveMealById(name: String, delta: Int) {
        if (screen != FoodScreen.MEALS) return
        val index = meals.indexOfFirst { it.name == name }
        if (index < 0) return
        val to = (index + delta).coerceIn(0, meals.lastIndex)
        if (to == index) return
        meals = meals.moved(index, to)
    }

    fun markedMeals(): List<String> = meals.filter { it.marked }.map { it.name }

    fun canDone(): Boolean = meals.any { it.marked }

    fun openMealSheet() {
        if (screen != FoodScreen.MEALS) return
        mealSheetOpen = true
        mealDraft = ""
        mealError = null
    }

    fun changeMealDraft(text: String) {
        if (!mealSheetOpen) return
        mealDraft = text
        mealError = null
    }

    fun closeMealSheet() {
        if (!mealSheetOpen) return
        mealSheetOpen = false
        mealDraft = ""
        mealError = null
    }

    /** Adds the typed own meal when it is valid; otherwise keeps the sheet with an error. */
    fun addOwnMeal(): Boolean {
        if (!mealSheetOpen) return false
        val error = ownMealError(mealDraft, meals.map { it.name })
        if (error != null) {
            mealError = error
            return false
        }
        val name = mealDraft.trim()
        meals = meals + MealChoice(name = name, marked = true)
        mealSheetOpen = false
        mealDraft = ""
        mealError = null
        return true
    }

    /** Opens the nutrition settings from the diary. */
    fun showSettings() {
        if (screen == FoodScreen.MEALS || screen == FoodScreen.FIRST) return
        screen = FoodScreen.SETTINGS
    }

    /** Closes the checklist or the settings after a successful save or without one. */
    fun mealsDone() {
        if (screen != FoodScreen.MEALS) return
        screen = if (mealsOrigin == FoodScreen.SETTINGS) FoodScreen.SETTINGS else FoodScreen.DIARY
        meals = emptyList()
        mealSheetOpen = false
        mealDraft = ""
        mealError = null
    }

    /** True when Back would close something inside the Food tab. */
    fun canGoBack(): Boolean {
        if (
            calc != null || own != null || addMealSheetOpen || amount != null || numbers != null ||
            addTarget != null || mealSheetOpen || normUi.mealEditor != null || normUi.editor != null ||
            daySheet != null || normUi.pickOpen
        ) {
            return true
        }
        return when (screen) {
            FoodScreen.MEALS, FoodScreen.SETTINGS, FoodScreen.MINE, FoodScreen.SETUP,
            FoodScreen.SETUP_CHECK -> true
            FoodScreen.TOTALS -> stats?.fromCalendar != true
            FoodScreen.DIARY -> diaryBackToTotals
            else -> false
        }
    }

    /** Closes the open sheet first, then the add target, then the checklist or the settings. */
    fun back(): Boolean {
        if (calc != null) {
            closeCalc()
            return true
        }
        val editor = own
        if (editor != null) {
            when {
                editor.searchOpen -> closeOwnPartSearch()
                editor.deleteAsk -> cancelOwnDelete()
                editor.recalc != null -> closeRecalc()
                editor.unsavedAsk -> closeOwnUnsaved()
                ownDirty(editor, ownDish) -> openOwnUnsaved()
                else -> closeOwn()
            }
            return true
        }
        if (addMealSheetOpen) {
            closeAddMealSheet()
            return true
        }
        if (amount != null) {
            closeAmount()
            return true
        }
        if (numbers != null) {
            closeNumbers()
            return true
        }
        if (addTarget != null) {
            closeAdd()
            return true
        }
        if (mealSheetOpen) {
            closeMealSheet()
            return true
        }
        val mealEditor = normUi.mealEditor
        if (mealEditor != null) {
            when {
                mealEditor.deleteAsk -> cancelMealListDelete()
                mealEditor.unsavedAsk -> closeMealListUnsaved()
                mealListDirty(mealEditor) -> openMealListUnsaved()
                else -> mealListEditorDone()
            }
            return true
        }
        val normEditor = normUi.editor
        if (normEditor != null) {
            when {
                normEditor.clashAsk -> closeNormClash()
                normEditor.scheduleSheet -> closeNormScheduleSheet()
                normEditor.deleteAsk -> cancelNormDelete()
                normEditor.unsavedAsk -> closeNormUnsaved()
                normEditorDirty(normEditor) -> openNormUnsaved()
                else -> normEditorDone()
            }
            return true
        }
        if (daySheet != null) {
            closeDaySheet()
            return true
        }
        if (normUi.pickOpen) {
            closePickNorm()
            return true
        }
        return when (screen) {
            FoodScreen.MEALS -> {
                screen = if (mealsOrigin == FoodScreen.SETTINGS) {
                    FoodScreen.SETTINGS
                } else {
                    FoodScreen.FIRST
                }
                meals = emptyList()
                mealsOrigin = FoodScreen.FIRST
                return true
            }
            FoodScreen.SETTINGS -> {
                screen = FoodScreen.DIARY
                return true
            }
            FoodScreen.MINE -> {
                screen = FoodScreen.SETTINGS
                return true
            }
            FoodScreen.SETUP -> {
                screen = if (normUi.setupFromSettings) FoodScreen.SETTINGS else FoodScreen.FIRST
                normUi = normUi.copy(setupFromSettings = false)
                return true
            }
            FoodScreen.SETUP_CHECK -> {
                screen = if (normUi.setupFromSettings) FoodScreen.SETTINGS else FoodScreen.FIRST
                normUi = normUi.copy(setupFromSettings = false)
                return true
            }
            FoodScreen.NORM, FoodScreen.MEAL_LIST -> false
            FoodScreen.TOTALS -> {
                if (stats?.fromCalendar == true) {
                    false
                } else {
                    stats = null
                    diaryBackToTotals = false
                    screen = FoodScreen.DIARY
                    true
                }
            }
            FoodScreen.DIARY -> {
                if (diaryBackToTotals) {
                    diaryBackToTotals = false
                    screen = FoodScreen.TOTALS
                    true
                } else {
                    false
                }
            }
            else -> false
        }
    }

    // --- Setup, norm picker, norm editor and meal list editor ---

    fun openSetup(fromSettings: Boolean) {
        if (screen == FoodScreen.SETUP) return
        normUi = normUi.copy(
            pickOpen = false,
            pickChoice = null,
            pickNormSaved = false,
            setupFromSettings = fromSettings,
            editor = null,
            mealEditor = null,
        )
        screen = FoodScreen.SETUP
    }

    fun openPickNorm(fromSettings: Boolean) {
        if (normUi.pickOpen) return
        normUi = normUi.copy(
            pickOpen = true,
            pickFrom = if (fromSettings) NormPickFrom.SETTINGS else NormPickFrom.FIRST,
            pickChoice = null,
            pickNormSaved = false,
        )
    }

    fun closePickNorm() {
        if (!normUi.pickOpen) return
        normUi = normUi.copy(pickOpen = false, pickChoice = null, pickNormSaved = false)
    }

    fun selectPickNorm(normId: String?) {
        if (!normUi.pickOpen) return
        if (normUi.pickChoice == normId) return
        normUi = normUi.copy(pickChoice = normId, pickNormSaved = false)
    }

    fun markPickNormSaved() {
        if (!normUi.pickOpen) return
        normUi = normUi.copy(pickNormSaved = true)
    }

    fun finishPickNorm() {
        val fromSettings = normUi.pickFrom == NormPickFrom.SETTINGS
        normUi = normUi.copy(
            pickOpen = false,
            pickChoice = null,
            pickNormSaved = false,
            editor = null,
            mealEditor = null,
        )
        screen = if (fromSettings) FoodScreen.SETTINGS else FoodScreen.DIARY
        if (!fromSettings) {
            followToday = true
            selectedDay = null
        }
    }

    fun openNewNorm(origin: NormOrigin, firstMealListId: String?, firstNorm: Boolean, usedColors: List<Int>) {
        if (screen == FoodScreen.NORM && normUi.editor != null) return
        if (origin == NormOrigin.PICK) {
            normUi = normUi.copy(pickOpen = false, pickChoice = null, pickNormSaved = false)
        }
        normUi = normUi.copy(
            editor = newNormEditor(origin, firstMealListId, firstNorm, usedColors),
            mealEditor = null,
        )
        screen = FoodScreen.NORM
    }

    fun openNormEdit(norm: Norm, origin: NormOrigin) {
        if (screen == FoodScreen.NORM && normUi.editor != null) return
        normUi = normUi.copy(editor = normEditorOf(norm, origin), mealEditor = null)
        screen = FoodScreen.NORM
    }

    private fun updateNormEditor(block: (NormEditorState) -> NormEditorState) {
        val editor = normUi.editor ?: return
        normUi = normUi.copy(editor = block(editor))
    }

    fun changeNormName(text: String) {
        updateNormEditor { it.copy(name = text.take(NORM_NAME_MAX)) }
    }

    fun selectNormColor(color: Int) {
        if (color !in NORM_COLORS) return
        updateNormEditor { it.copy(color = color) }
    }

    fun changeNormProtein(text: String) {
        updateNormEditor { it.copy(proteinText = cleanNormGramsInput(text)) }
    }

    fun changeNormFat(text: String) {
        updateNormEditor { it.copy(fatText = cleanNormGramsInput(text)) }
    }

    fun changeNormCarbs(text: String) {
        updateNormEditor { it.copy(carbsText = cleanNormGramsInput(text)) }
    }

    fun stepNormMacro(index: Int, direction: Int) {
        updateNormEditor { editor ->
            when (index) {
                0 -> editor.copy(proteinText = stepNormGrams(editor.proteinText, direction))
                1 -> editor.copy(fatText = stepNormGrams(editor.fatText, direction))
                2 -> editor.copy(carbsText = stepNormGrams(editor.carbsText, direction))
                else -> editor
            }
        }
    }

    fun selectNormMealList(id: String) {
        updateNormEditor { it.copy(mealListId = id) }
    }

    fun openNormScheduleSheet() {
        updateNormEditor { editor ->
            if (editor.scheduleSheet) {
                editor
            } else {
                editor.copy(
                    scheduleSheet = true,
                    scheduleDraft = scheduleDraftOf(editor.days),
                    scheduleMonth = "",
                )
            }
        }
    }

    fun closeNormScheduleSheet() {
        updateNormEditor { editor ->
            editor.copy(scheduleSheet = false, scheduleDraft = null, scheduleMonth = "")
        }
    }

    fun selectScheduleKind(kind: ScheduleOptionKind) {
        updateNormEditor { editor ->
            val draft = editor.scheduleDraft
            if (!editor.scheduleSheet || draft == null) {
                editor
            } else {
                editor.copy(scheduleDraft = draft.copy(kind = kind))
            }
        }
    }

    fun toggleScheduleWeekday(day: DayOfWeek) {
        updateNormEditor { editor ->
            val draft = editor.scheduleDraft
            if (!editor.scheduleSheet || draft == null || draft.kind != ScheduleOptionKind.WEEKDAYS) {
                editor
            } else {
                val next = if (day in draft.weekdays) draft.weekdays - day else draft.weekdays + day
                editor.copy(scheduleDraft = draft.copy(weekdays = next))
            }
        }
    }

    fun toggleScheduleTraining() {
        updateNormEditor { editor ->
            val draft = editor.scheduleDraft
            if (
                !editor.scheduleSheet || draft == null ||
                draft.kind != ScheduleOptionKind.BY_TRAINING
            ) {
                editor
            } else {
                editor.copy(scheduleDraft = draft.copy(training = !draft.training))
            }
        }
    }

    fun toggleScheduleRest() {
        updateNormEditor { editor ->
            val draft = editor.scheduleDraft
            if (
                !editor.scheduleSheet || draft == null ||
                draft.kind != ScheduleOptionKind.BY_TRAINING
            ) {
                editor
            } else {
                editor.copy(scheduleDraft = draft.copy(rest = !draft.rest))
            }
        }
    }

    fun toggleScheduleDate(date: LocalDate, today: LocalDate) {
        if (date < today) return
        updateNormEditor { editor ->
            val draft = editor.scheduleDraft
            if (!editor.scheduleSheet || draft == null || draft.kind != ScheduleOptionKind.DATES) {
                editor
            } else {
                val next = if (date in draft.dates) draft.dates - date else draft.dates + date
                editor.copy(scheduleDraft = draft.copy(dates = next))
            }
        }
    }

    fun shiftScheduleMonth(delta: Int, today: LocalDate) {
        updateNormEditor { editor ->
            if (!editor.scheduleSheet) {
                editor
            } else {
                val draft = editor.scheduleDraft ?: scheduleDraftOf(editor.days)
                val shown = scheduleMonthOf(editor.copy(scheduleDraft = draft), today)
                val target = scheduleMonthShift(shown, delta, today)
                editor.copy(scheduleDraft = draft, scheduleMonth = encodeScheduleMonth(target))
            }
        }
    }

    /** Puts the choice of the schedule sheet into the draft of the norm and closes the sheet. */
    fun finishNormSchedule() {
        val editor = normUi.editor ?: return
        if (!editor.scheduleSheet) return
        val draft = editor.scheduleDraft ?: return
        val days = scheduleDraftDays(draft) ?: return
        normUi = normUi.copy(
            editor = editor.copy(
                days = days,
                scheduleSheet = false,
                scheduleDraft = null,
                scheduleMonth = "",
            ),
        )
    }

    /** Shows the question about days taken by other norms after "Сохранить". */
    fun openNormClash() {
        updateNormEditor { if (it.clashAsk) it else it.copy(clashAsk = true) }
    }

    fun closeNormClash() {
        updateNormEditor { if (!it.clashAsk) it else it.copy(clashAsk = false) }
    }

    /** Closes the clash question and opens the schedule sheet to choose other days. */
    fun chooseOtherNormDays() {
        updateNormEditor { editor ->
            editor.copy(
                clashAsk = false,
                scheduleSheet = true,
                scheduleDraft = scheduleDraftOf(editor.days),
                scheduleMonth = "",
            )
        }
    }

    fun selectNormDays(days: NormDays) {
        updateNormEditor { editor ->
            editor.copy(
                days = days,
                scheduleSheet = false,
                scheduleDraft = null,
                scheduleMonth = "",
            )
        }
    }

    fun askNormDelete() {
        updateNormEditor { if (it.editId == null) it else it.copy(deleteAsk = true) }
    }

    fun cancelNormDelete() {
        updateNormEditor { it.copy(deleteAsk = false) }
    }

    fun openNormUnsaved() {
        updateNormEditor { if (it.unsavedAsk) it else it.copy(unsavedAsk = true) }
    }

    fun closeNormUnsaved() {
        updateNormEditor { it.copy(unsavedAsk = false) }
    }

    /** Closes the norm editor and returns to the screen it was opened from. */
    fun normEditorDone() {
        val editor = normUi.editor ?: return
        when (editor.origin) {
            NormOrigin.SETUP -> {
                normUi = normUi.copy(editor = null, mealEditor = null)
                screen = FoodScreen.SETUP
            }
            NormOrigin.SETUP_CHECK -> {
                normUi = normUi.copy(editor = null, mealEditor = null)
                screen = FoodScreen.SETUP_CHECK
            }
            NormOrigin.SETTINGS -> {
                normUi = normUi.copy(editor = null, mealEditor = null)
                screen = FoodScreen.SETTINGS
            }
            NormOrigin.DAY -> {
                normUi = normUi.copy(editor = null, mealEditor = null)
                screen = FoodScreen.DIARY
            }
            NormOrigin.PICK -> {
                val fromSettings = normUi.pickFrom == NormPickFrom.SETTINGS
                normUi = normUi.copy(
                    editor = null,
                    mealEditor = null,
                    pickOpen = true,
                    pickChoice = null,
                    pickNormSaved = false,
                )
                screen = if (fromSettings) FoodScreen.SETTINGS else FoodScreen.FIRST
            }
        }
    }

    /** Closes the norm editor after its save; from the picker sheet the new norm is chosen. */
    fun finishNormSave(id: String) {
        val editor = normUi.editor ?: return
        if (editor.origin == NormOrigin.DAY) {
            normUi = normUi.copy(editor = null, mealEditor = null)
            val sheet = daySheet
            if (sheet != null) {
                daySheet = sheet.copy(choice = DayChoice.Norm(id), choiceTouched = true)
            }
            screen = FoodScreen.DIARY
        } else if (editor.origin == NormOrigin.PICK) {
            val fromSettings = normUi.pickFrom == NormPickFrom.SETTINGS
            normUi = normUi.copy(
                editor = null,
                mealEditor = null,
                pickOpen = true,
                pickChoice = id,
                pickNormSaved = false,
            )
            screen = if (fromSettings) FoodScreen.SETTINGS else FoodScreen.FIRST
        } else {
            normUi = normUi.copy(editor = null, mealEditor = null)
            screen = when (editor.origin) {
                NormOrigin.SETUP, NormOrigin.SETUP_CHECK -> FoodScreen.SETUP_CHECK
                else -> FoodScreen.SETTINGS
            }
        }
    }

    fun finishNormDelete() {
        normEditorDone()
    }

    fun finishSetupConfirm() {
        normUi = normUi.copy(setupFromSettings = false, editor = null, mealEditor = null)
        screen = FoodScreen.DIARY
        followToday = true
        selectedDay = null
    }

    fun openNewMealList(origin: MealListOrigin, language: String) {
        if (normUi.mealEditor != null) return
        normUi = normUi.copy(mealEditor = newMealListEditor(origin, language))
        screen = FoodScreen.MEAL_LIST
    }

    fun openMealListEdit(list: MealList, origin: MealListOrigin) {
        if (normUi.mealEditor != null) return
        normUi = normUi.copy(mealEditor = mealListEditorOf(list, origin))
        screen = FoodScreen.MEAL_LIST
    }

    private fun updateMealEditor(block: (MealListEditorState) -> MealListEditorState) {
        val editor = normUi.mealEditor ?: return
        normUi = normUi.copy(mealEditor = block(editor))
    }

    fun changeMealListName(text: String) {
        updateMealEditor { it.copy(name = text.take(MealList.MAX_MEAL_NAME)) }
    }

    fun applyMealListPreset(count: Int, language: String) {
        updateMealEditor { mealListWithPreset(it, count, language) }
    }

    fun changeMealListRow(id: String, text: String) {
        updateMealEditor { mealListWithRowText(it, id, text) }
    }

    fun removeMealListRow(id: String) {
        updateMealEditor { mealListWithoutRow(it, id) }
    }

    fun moveMealListRow(from: Int, to: Int) {
        updateMealEditor { mealListWithMovedRow(it, from, to) }
    }

    fun moveMealListRowById(id: String, delta: Int) {
        updateMealEditor { mealListWithMovedRowById(it, id, delta) }
    }

    fun addMealListRow() {
        updateMealEditor { mealListWithAddedRow(it) }
    }

    fun askMealListDelete() {
        updateMealEditor { if (it.editId == null) it else it.copy(deleteAsk = true) }
    }

    fun cancelMealListDelete() {
        updateMealEditor { it.copy(deleteAsk = false) }
    }

    fun openMealListUnsaved() {
        updateMealEditor { if (it.unsavedAsk) it else it.copy(unsavedAsk = true) }
    }

    fun closeMealListUnsaved() {
        updateMealEditor { it.copy(unsavedAsk = false) }
    }

    fun mealListEditorDone() {
        val editor = normUi.mealEditor ?: return
        normUi = normUi.copy(mealEditor = null)
        screen = when (editor.origin) {
            MealListOrigin.NORM -> FoodScreen.NORM
            MealListOrigin.DAY -> FoodScreen.DIARY
            MealListOrigin.SETTINGS -> FoodScreen.SETTINGS
        }
    }

    fun finishMealListSave(id: String) {
        val editor = normUi.mealEditor ?: return
        if (editor.origin == MealListOrigin.NORM) {
            val norm = normUi.editor
            normUi = normUi.copy(
                mealEditor = null,
                editor = norm?.copy(mealListId = id),
            )
            screen = FoodScreen.NORM
        } else if (editor.origin == MealListOrigin.DAY) {
            val meals = editor.rows.map { it.text.trim() }.filter { it.isNotEmpty() }
            normUi = normUi.copy(mealEditor = null)
            finishDayMealListSave(id, meals)
            screen = FoodScreen.DIARY
        } else {
            normUi = normUi.copy(mealEditor = null)
            screen = FoodScreen.SETTINGS
        }
    }

    fun finishMealListDelete() {
        val editor = normUi.mealEditor ?: return
        if (editor.origin == MealListOrigin.NORM) {
            val norm = normUi.editor
            val deletedId = editor.editId
            normUi = normUi.copy(
                mealEditor = null,
                editor = if (norm != null && norm.mealListId == deletedId) {
                    norm.copy(mealListId = null)
                } else {
                    norm
                },
            )
            screen = FoodScreen.NORM
        } else if (editor.origin == MealListOrigin.DAY) {
            normUi = normUi.copy(mealEditor = null)
            screen = FoodScreen.DIARY
        } else {
            normUi = normUi.copy(mealEditor = null)
            screen = FoodScreen.SETTINGS
        }
    }

    // --- Calorie calculator ---

    /** Opens the calculator, copying the body parameters into the manual form fields. */
    fun openCalc(origin: CalcOrigin, seed: CalcSeed?) {
        if (calc != null) return
        calc = CalcUi(
            origin = origin,
            sex = seed?.sex,
            ageText = seed?.ageText ?: "",
            heightText = seed?.heightText ?: "",
            weightText = seed?.weightText ?: "",
        )
        screen = FoodScreen.CALC
    }

    /** Closes the calculator and returns to the screen it was opened from. */
    fun closeCalc() {
        val current = calc ?: return
        calc = null
        screen = if (current.origin == CalcOrigin.SETUP) FoodScreen.SETUP else FoodScreen.NORM
    }

    /** Fills the norm editor with the calculated macros; from the setup it opens a new norm. */
    fun applyCalc(
        macros: Macros,
        firstMealListId: String?,
        firstNorm: Boolean,
        usedColors: List<Int>,
    ) {
        val current = calc ?: return
        calc = null
        when (current.origin) {
            CalcOrigin.SETUP -> {
                val editor = normEditorWithMacros(
                    newNormEditor(
                        origin = NormOrigin.SETUP,
                        firstMealListId = firstMealListId,
                        firstNorm = firstNorm,
                        usedColors = usedColors,
                    ),
                    macros,
                )
                normUi = normUi.copy(editor = editor, mealEditor = null)
                screen = FoodScreen.NORM
            }
            CalcOrigin.NORM -> {
                val editor = normUi.editor
                if (editor != null) {
                    normUi = normUi.copy(editor = normEditorWithMacros(editor, macros))
                }
                screen = FoodScreen.NORM
            }
        }
    }

    private fun updateCalc(block: (CalcUi) -> CalcUi) {
        val current = calc ?: return
        calc = block(current)
    }

    fun selectCalcSource(source: CalcSource) {
        updateCalc { current ->
            val formula = if (source == CalcSource.HAND && current.formula == Formula.KATCH) {
                Formula.MIFFLIN
            } else {
                current.formula
            }
            current.copy(source = source, formula = formula)
        }
    }

    fun selectCalcSex(sex: Sex) {
        updateCalc { it.copy(sex = sex) }
    }

    fun changeCalcAge(text: String) {
        updateCalc { it.copy(ageText = cleanCalcInt(text)) }
    }

    fun changeCalcHeight(text: String) {
        updateCalc { it.copy(heightText = cleanOwnInput(text)) }
    }

    fun changeCalcWeight(text: String) {
        updateCalc { it.copy(weightText = cleanOwnInput(text)) }
    }

    fun changeCalcGoal(text: String) {
        updateCalc { it.copy(goalWeightText = cleanOwnInput(text)) }
    }

    fun stepCalcAge(direction: Int) {
        updateCalc { it.copy(ageText = stepCalcAge(it.ageText, direction)) }
    }

    fun stepCalcHeight(direction: Int, language: String) {
        updateCalc { it.copy(heightText = stepCalcHeightMm(it.heightText, direction, language)) }
    }

    fun stepCalcWeight(direction: Int, language: String) {
        updateCalc { it.copy(weightText = stepCalcWeightTenths(it.weightText, direction, language)) }
    }

    fun stepCalcGoal(direction: Int, language: String, placeholder: String = "") {
        updateCalc {
            it.copy(
                goalWeightText = stepCalcGoalTenths(
                    it.goalWeightText,
                    placeholder,
                    direction,
                    language,
                ),
            )
        }
    }

    fun setCalcUpdateParams(checked: Boolean) {
        updateCalc { it.copy(updateParams = checked) }
    }

    fun selectCalcActivity(activity: Activity) {
        updateCalc { it.copy(activity = activity) }
    }

    fun selectCalcTempo(tempo: CalcTempo) {
        updateCalc { it.copy(tempo = tempo) }
    }

    fun selectCalcFormula(formula: Formula) {
        updateCalc { it.copy(formula = formula) }
    }

    fun beginWrite(): Boolean {
        if (saving) return false
        saving = true
        return true
    }

    fun endWrite() {
        saving = false
    }

    /** The state as one saveable list. */
    fun saveValues(): List<Any> = listOf(
        screen?.name ?: "",
        mealsOrigin.name,
        ArrayList(meals.map { it.name }),
        ArrayList(meals.map { it.marked }),
        mealSheetOpen,
        mealDraft,
        mealError?.name ?: "",
        followToday,
        selectedDay?.toString() ?: "",
        ArrayList(expandedMeals.sorted()),
        addMealSheetOpen,
        addMealDraft,
        addMealError?.name ?: "",
        addTarget?.day?.toString() ?: "",
        addTarget?.meal ?: "",
        ArrayList(undoIds),
        addQuery,
        saveAmount(amount),
        saveNumbers(numbers),
        saveOwn(own),
        saveNormUi(normUi),
        saveCalcUi(calc),
        saveDaySheet(daySheet),
        encodeFoodExtras(
            FoodExtras(
                stats = stats,
                diaryBackToTotals = diaryBackToTotals,
                diaryFromCalendar = diaryFromCalendar,
                calendar = foodCalendar,
            ),
        ),
        saveOwn(ownDish),
    )

    companion object {
        val Saver: Saver<FoodState, Any> = listSaver(
            save = { it.saveValues() },
            restore = { values -> restore(values) },
        )

        private fun restoreDay(value: Any?): LocalDate? =
            (value as? String)
                ?.takeIf { it.isNotEmpty() }
                ?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() }

        fun restore(values: List<*>): FoodState {
            val screenName = values.getOrNull(0) as? String ?: ""
            val screen = FoodScreen.entries.firstOrNull { it.name == screenName }
            val originName = values.getOrNull(1) as? String ?: ""
            val origin = FoodScreen.entries.firstOrNull { it.name == originName }
                ?: FoodScreen.FIRST
            val names = (values.getOrNull(2) as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
            val marked = (values.getOrNull(3) as? List<*>)
                ?.map { it as? Boolean ?: false }
                .orEmpty()
            val meals = names.indices.map { index ->
                MealChoice(names[index], marked.getOrNull(index) ?: false)
            }
            val errorName = values.getOrNull(6) as? String ?: ""
            val selectedDay = restoreDay(values.getOrNull(8))
            val expanded = (values.getOrNull(9) as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
                .toSet()
            val addErrorName = values.getOrNull(12) as? String ?: ""
            val targetDay = restoreDay(values.getOrNull(13))
            val targetMeal = values.getOrNull(14) as? String ?: ""
            val target = if (targetDay == null || targetMeal.isEmpty()) {
                null
            } else {
                FoodAddTarget(targetDay, targetMeal)
            }
            val undo = (values.getOrNull(15) as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
            val extras = decodeFoodExtras(values.getOrNull(23))
            return FoodState(
                screen = screen,
                mealsOrigin = origin,
                meals = meals,
                mealSheetOpen = values.getOrNull(4) as? Boolean ?: false,
                mealDraft = values.getOrNull(5) as? String ?: "",
                mealError = MealError.entries.firstOrNull { it.name == errorName },
                followToday = values.getOrNull(7) as? Boolean ?: true,
                selectedDay = selectedDay,
                expandedMeals = expanded,
                addMealSheetOpen = values.getOrNull(10) as? Boolean ?: false,
                addMealDraft = values.getOrNull(11) as? String ?: "",
                addMealError = MealError.entries.firstOrNull { it.name == addErrorName },
                addTarget = target,
                undoIds = undo,
                addQuery = values.getOrNull(16) as? String ?: "",
                amount = restoreAmount(values.getOrNull(17) as? List<*>),
                numbers = restoreNumbers(values.getOrNull(18) as? List<*>),
                own = restoreOwn(values.getOrNull(19) as? List<*>),
                ownDish = restoreOwn(values.getOrNull(24) as? List<*>),
                normUi = restoreNormUi(values.getOrNull(20)),
                calc = restoreCalcUi(values.getOrNull(21)),
                daySheet = restoreDaySheet(values.getOrNull(22)),
                stats = extras.stats,
                diaryBackToTotals = extras.diaryBackToTotals,
                diaryFromCalendar = extras.diaryFromCalendar,
                foodCalendar = extras.calendar,
            )
        }
    }
}

private const val SEARCH_MAX_LENGTH = 60
private const val NAME_MAX_LENGTH = 60

private fun saveAmount(sheet: AmountSheet?): ArrayList<Any> {
    if (sheet == null) return ArrayList()
    return arrayListOf(
        sheet.entryId ?: "",
        sheet.day.toString(),
        sheet.meal,
        sheet.ref ?: "",
        sheet.name,
        sheet.state ?: "",
        sheet.nutrients?.kcal ?: -1,
        sheet.nutrients?.protein ?: -1,
        sheet.nutrients?.fat ?: -1,
        sheet.nutrients?.carbs ?: -1,
        sheet.totals?.kcal ?: -1,
        sheet.totals?.protein ?: -1,
        sheet.totals?.fat ?: -1,
        sheet.totals?.carbs ?: -1,
        ArrayList(sheet.units.map { "${it.kind.name}:${it.amount}" }),
        sheet.unitKind.name,
        sheet.countText,
        sheet.dishServings ?: -1,
        sheet.dishCookedWeight ?: -1,
        sheet.stalePart,
        sheet.stalePartWeighted,
    )
}

private fun intOrNull(value: Any?): Int? = (value as? Int)?.takeIf { it >= 0 }

private fun restoreAmount(saved: List<*>?): AmountSheet? {
    if (saved == null || saved.size < 17) return null
    val dayText = saved[1] as? String ?: return null
    val day = runCatching { LocalDate.parse(dayText) }.getOrNull() ?: return null
    val meal = saved[2] as? String ?: return null
    if (meal.isEmpty()) return null
    val nutrientsKcal = intOrNull(saved[6])
    val nutrientsProtein = intOrNull(saved[7])
    val nutrientsFat = intOrNull(saved[8])
    val nutrientsCarbs = intOrNull(saved[9])
    val nutrients = if (nutrientsKcal != null) {
        runCatching {
            Nutrients(
                kcal = nutrientsKcal,
                protein = nutrientsProtein,
                fat = nutrientsFat,
                carbs = nutrientsCarbs,
            )
        }.getOrNull()
    } else {
        null
    }
    val totalsKcal = intOrNull(saved[10])
    val totals = if (totalsKcal != null) {
        runCatching {
            FoodTotals(
                kcal = totalsKcal,
                protein = intOrNull(saved[11]),
                fat = intOrNull(saved[12]),
                carbs = intOrNull(saved[13]),
            )
        }.getOrNull()
    } else {
        null
    }
    var oldUnitTenths: Int? = null
    val units = (saved[14] as? List<*>)
        ?.mapNotNull { item ->
            val text = item as? String ?: return@mapNotNull null
            val parts = text.split(':')
            if (parts.size != 2) return@mapNotNull null
            val amount = parts[1].toIntOrNull() ?: return@mapNotNull null
            if (parts[0] == "PORTION") {
                oldUnitTenths = amount
                return@mapNotNull null
            }
            val kind = FoodUnitKind.entries.firstOrNull { it.name == parts[0] } ?: return@mapNotNull null
            runCatching { FoodUnit(kind, amount) }.getOrNull()
        }
        .orEmpty()
        .ifEmpty { listOf(FoodUnit.GRAM) }
    val unitKindName = saved[15] as? String ?: FoodUnitKind.GRAM.name
    val savedCountText = saved[16] as? String ?: ""
    val entryId = (saved[0] as? String)?.takeIf { it.isNotEmpty() }
    if (entryId == null && nutrients == null && totals == null) return null
    val base = AmountSheet(
        entryId = entryId,
        day = day,
        meal = meal,
        ref = (saved[3] as? String)?.takeIf { it.isNotEmpty() },
        name = saved[4] as? String ?: "",
        state = (saved[5] as? String)?.takeIf { it.isNotEmpty() },
        nutrients = nutrients,
        totals = totals,
        units = units,
        unitKind = FoodUnitKind.GRAM,
        countText = savedCountText,
        dishServings = intOrNull(saved.getOrNull(17)),
        dishCookedWeight = intOrNull(saved.getOrNull(18)),
        stalePart = saved.getOrNull(19) as? Boolean ?: false,
        stalePartWeighted = saved.getOrNull(20) as? Boolean ?: true,
    )
    if (unitKindName == "PORTION" || oldUnitTenths != null) {
        // An older saved sheet with portions reads as grams with the same weight.
        val oldUnitAmount = oldUnitTenths ?: return null
        val count = parseFoodCount(savedCountText) ?: return null
        if (count <= 0) return null
        val amountLong = (oldUnitAmount.toLong() * count + 50L) / 100L
        if (amountLong !in FoodLimits.MIN_AMOUNT.toLong()..FoodLimits.MAX_AMOUNT.toLong()) return null
        val gramsCount = countOf(FoodUnit.GRAM, amountLong.toInt())
        val language = if (savedCountText.contains('.')) "en" else "ru"
        return base.copy(
            units = listOf(FoodUnit.GRAM),
            unitKind = FoodUnitKind.GRAM,
            countText = formatFoodCount(gramsCount, language),
        )
    }
    val unitKind = FoodUnitKind.entries.firstOrNull { it.name == unitKindName } ?: FoodUnitKind.GRAM
    return base.copy(unitKind = unitKind)
}

private fun saveNumbers(sheet: NumbersSheet?): ArrayList<Any> {
    if (sheet == null) return ArrayList()
    return arrayListOf(sheet.day.toString(), sheet.meal, sheet.name, sheet.protein, sheet.fat, sheet.carbs)
}

private fun restoreNumbers(saved: List<*>?): NumbersSheet? {
    if (saved == null || saved.size < 6) return null
    val dayText = saved[0] as? String ?: return null
    val day = runCatching { LocalDate.parse(dayText) }.getOrNull() ?: return null
    val meal = saved[1] as? String ?: return null
    if (meal.isEmpty()) return null
    return NumbersSheet(
        day = day,
        meal = meal,
        name = saved[2] as? String ?: "",
        protein = saved[3] as? String ?: "",
        fat = saved[4] as? String ?: "",
        carbs = saved[5] as? String ?: "",
    )
}

private fun saveOwn(editor: OwnEditor?): ArrayList<Any> {
    if (editor == null) return ArrayList()
    val original = editor.original
    val recalc = editor.recalc
    return arrayListOf(
        editor.kind.name,
        editor.editId ?: "",
        editor.target?.day?.toString() ?: "",
        editor.target?.meal ?: "",
        editor.plain,
        editor.name,
        editor.kcalText,
        editor.proteinText,
        editor.fatText,
        editor.carbsText,
        "",
        editor.weightText,
        editor.searchOpen,
        editor.searchQuery,
        editor.deleteAsk,
        editor.unsavedAsk,
        recalc != null,
        recalc?.counts?.sevenDays ?: 0,
        recalc?.counts?.thirtyDays ?: 0,
        recalc?.counts?.allTime ?: 0,
        recalc?.choice?.name ?: "",
        stringList(editor.parts.map { it.ref }),
        stringList(editor.parts.map { it.title }),
        intList(editor.parts.map { it.nutrients.kcal }),
        intList(editor.parts.map { it.nutrients.protein ?: -1 }),
        intList(editor.parts.map { it.nutrients.fat ?: -1 }),
        intList(editor.parts.map { it.nutrients.carbs ?: -1 }),
        stringList(editor.parts.map { it.amountText }),
        original != null,
        original?.name ?: "",
        original?.kcal ?: 0,
        original?.protein ?: -1,
        original?.fat ?: -1,
        original?.carbs ?: -1,
        0,
        original?.totalWeight ?: -1,
        original?.nutrients?.kcal ?: 0,
        original?.nutrients?.protein ?: -1,
        original?.nutrients?.fat ?: -1,
        original?.nutrients?.carbs ?: -1,
        stringList(original?.parts?.map { it.ref }.orEmpty()),
        stringList(original?.parts?.map { it.title }.orEmpty()),
        intList(original?.parts?.map { it.nutrients.kcal }.orEmpty()),
        intList(original?.parts?.map { it.nutrients.protein ?: -1 }.orEmpty()),
        intList(original?.parts?.map { it.nutrients.fat ?: -1 }.orEmpty()),
        intList(original?.parts?.map { it.nutrients.carbs ?: -1 }.orEmpty()),
        intList(original?.parts?.map { it.amount }.orEmpty()),
        stringList(editor.parts.map { encodeOwnPartUnits(it) }),
        stringList(
            original?.parts?.map { part ->
                part.unit?.takeIf { it != FoodUnitKind.GRAM }?.name ?: ""
            }.orEmpty(),
        ),
        editor.servingsText,
        original?.servings ?: -1,
        editor.brand,
        original?.brand.orEmpty(),
    )
}

private fun encodeOwnPartUnits(part: OwnPart): String =
    (part.unit?.name ?: "") + "|" +
        part.units.joinToString(";") { "${it.kind.name}:${it.amount}" }

private fun decodeOwnPartUnits(raw: String?): Pair<FoodUnitKind?, List<FoodUnit>> {
    val pieces = raw?.split('|', limit = 2).orEmpty()
    val selected = FoodUnitKind.entries
        .firstOrNull { it.name == pieces.getOrNull(0) }
        ?.takeIf { it != FoodUnitKind.GRAM }
    val units = pieces.getOrNull(1).orEmpty().split(';').mapNotNull { item ->
        val parts = item.split(':')
        if (parts.size != 2) return@mapNotNull null
        val kind = FoodUnitKind.entries.firstOrNull { it.name == parts[0] } ?: return@mapNotNull null
        val amount = parts[1].toIntOrNull() ?: return@mapNotNull null
        runCatching { FoodUnit(kind, amount) }.getOrNull()
    }.distinctBy { it.kind }
    val safeUnits = if (units.isEmpty()) listOf(FoodUnit.GRAM) else units
    val unit = selected?.takeIf { kind -> safeUnits.any { it.kind == kind } }
    return unit to safeUnits
}

private fun unitKindFromName(name: String?): FoodUnitKind? =
    FoodUnitKind.entries.firstOrNull { it.name == name }?.takeIf { it != FoodUnitKind.GRAM }

private fun stringList(items: List<String>): ArrayList<String> = ArrayList(items)

private fun intList(items: List<Int>): ArrayList<Int> = ArrayList(items)

private fun savedStrings(value: Any?): List<String> =
    (value as? List<*>)?.mapNotNull { it as? String }.orEmpty()

private fun savedInts(value: Any?): List<Int> =
    (value as? List<*>)?.map { (it as? Int) ?: -1 }.orEmpty()

private fun ownNutrients(kcal: Int, protein: Int, fat: Int, carbs: Int): Nutrients? {
    if (kcal !in 0..Nutrients.MAX_KCAL) return null
    return runCatching {
        if (protein < 0 && fat < 0 && carbs < 0) {
            Nutrients(kcal)
        } else {
            Nutrients(kcal, protein, fat, carbs)
        }
    }.getOrNull()
}

private fun restoreOwnParts(raw: List<*>, unitData: List<String>): List<OwnPart> {
    val refs = savedStrings(raw[0])
    val titles = savedStrings(raw[1])
    val kcals = savedInts(raw[2])
    val proteins = savedInts(raw[3])
    val fats = savedInts(raw[4])
    val carbs = savedInts(raw[5])
    val texts = savedStrings(raw[6])
    if (refs.size != titles.size || refs.size != kcals.size || refs.size != proteins.size ||
        refs.size != fats.size || refs.size != carbs.size || refs.size != texts.size
    ) {
        return emptyList()
    }
    val parts = mutableListOf<OwnPart>()
    for (index in refs.indices) {
        val nutrients = ownNutrients(kcals[index], proteins[index], fats[index], carbs[index])
            ?: return emptyList()
        val (unit, units) = decodeOwnPartUnits(unitData.getOrNull(index))
        parts += OwnPart(
            ref = refs[index],
            title = titles[index],
            nutrients = nutrients,
            amountText = texts[index],
            unit = unit,
            units = units,
        )
    }
    return parts
}

private fun restoreOriginal(raw: List<*>, start: Int, unitNames: List<String>): OwnOriginal? {
    val present = raw[start] as? Boolean ?: return null
    if (!present || raw.size < start + 19) return null
    val nutrients = ownNutrients(
        raw[start + 8] as? Int ?: return null,
        raw[start + 9] as? Int ?: return null,
        raw[start + 10] as? Int ?: return null,
        raw[start + 11] as? Int ?: return null,
    ) ?: return null
    val refs = savedStrings(raw[start + 12])
    val titles = savedStrings(raw[start + 13])
    val kcals = savedInts(raw[start + 14])
    val proteins = savedInts(raw[start + 15])
    val fats = savedInts(raw[start + 16])
    val carbs = savedInts(raw[start + 17])
    val amounts = savedInts(raw[start + 18])
    val count = refs.size
    if (titles.size != count || kcals.size != count || proteins.size != count ||
        fats.size != count || carbs.size != count || amounts.size != count
    ) {
        return null
    }
    val parts = mutableListOf<OwnSnapshotPart>()
    for (index in 0 until count) {
        val partNutrients = ownNutrients(kcals[index], proteins[index], fats[index], carbs[index])
            ?: return null
        if (amounts[index] !in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT) return null
        parts += OwnSnapshotPart(
            ref = refs[index],
            title = titles[index],
            nutrients = partNutrients,
            amount = amounts[index],
            unit = unitKindFromName(unitNames.getOrNull(index)),
        )
    }
    val totalWeight = (raw[start + 7] as? Int)?.takeIf { it >= 0 }
    return OwnOriginal(
        name = raw[start + 1] as? String ?: return null,
        kcal = raw[start + 2] as? Int ?: return null,
        protein = (raw[start + 3] as? Int)?.takeIf { it >= 0 },
        fat = (raw[start + 4] as? Int)?.takeIf { it >= 0 },
        carbs = (raw[start + 5] as? Int)?.takeIf { it >= 0 },
        totalWeight = totalWeight,
        parts = parts,
        nutrients = nutrients,
    )
}

private fun restoreOwn(saved: List<*>?): OwnEditor? {
    if (saved == null || saved.size < 47) return null
    val kindName = saved[0] as? String ?: return null
    val kind = OwnKind.entries.firstOrNull { it.name == kindName } ?: return null
    val editId = (saved[1] as? String)?.takeIf { it.isNotEmpty() }
    val targetDay = (saved[2] as? String)
        ?.takeIf { it.isNotEmpty() }
        ?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() }
    val targetMeal = saved[3] as? String ?: ""
    val target = if (targetDay == null || targetMeal.isEmpty()) null else FoodAddTarget(targetDay, targetMeal)
    val partUnitData = savedStrings(saved.getOrNull(47))
    val parts = restoreOwnParts(saved.subList(21, 28), partUnitData)
    val recalc = if (saved[16] as? Boolean == true) {
        val choice = Recalculate.entries.firstOrNull { it.name == (saved[20] as? String) }
        val counts = EntryCounts(
            sevenDays = saved[17] as? Int ?: 0,
            thirtyDays = saved[18] as? Int ?: 0,
            allTime = saved[19] as? Int ?: 0,
        )
        if (choice == null || counts.allTime <= 0) return null
        RecalcSheet(counts = counts, choice = choice)
    } else {
        null
    }
    val originalPartUnits = savedStrings(saved.getOrNull(48))
    val originalServings = intOrNull(saved.getOrNull(50))
    val originalBrand = (saved.getOrNull(52) as? String)?.takeIf { it.isNotEmpty() }
    val original = if (saved[28] as? Boolean == true) {
        restoreOriginal(saved, 28, originalPartUnits)
            ?.copy(servings = originalServings, brand = originalBrand)
            ?: return null
    } else {
        null
    }
    return OwnEditor(
        kind = kind,
        editId = editId,
        target = target,
        plain = saved[4] as? Boolean ?: false,
        name = saved[5] as? String ?: "",
        brand = saved.getOrNull(51) as? String ?: "",
        kcalText = saved[6] as? String ?: "",
        proteinText = saved[7] as? String ?: "",
        fatText = saved[8] as? String ?: "",
        carbsText = saved[9] as? String ?: "",
        weightText = saved[11] as? String ?: "",
        servingsText = saved.getOrNull(49) as? String ?: "",
        searchOpen = saved[12] as? Boolean ?: false,
        searchQuery = saved[13] as? String ?: "",
        deleteAsk = saved[14] as? Boolean ?: false,
        unsavedAsk = saved[15] as? Boolean ?: false,
        parts = parts,
        recalc = recalc,
        original = original,
    )
}
