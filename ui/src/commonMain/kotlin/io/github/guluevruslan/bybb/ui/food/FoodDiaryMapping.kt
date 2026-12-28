package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.DaySummary
import io.github.guluevruslan.bybb.core.food.DayTarget
import io.github.guluevruslan.bybb.core.food.Eaten
import io.github.guluevruslan.bybb.core.food.FoodBase
import io.github.guluevruslan.bybb.core.food.FoodLimits
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.MealEntry
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.SavedNorm
import io.github.guluevruslan.bybb.core.food.countOf
import io.github.guluevruslan.bybb.core.food.daySummary
import io.github.guluevruslan.bybb.core.food.defaultMeals
import io.github.guluevruslan.bybb.core.food.mealChecklist
import io.github.guluevruslan.bybb.core.food.plannedMeals
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodLogEntry
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.ui.common.russianPlural
import kotlinx.datetime.LocalDate

/** The first day that can be opened in the diary. */
val FIRST_FOOD_DAY: LocalDate = LocalDate(2000, 1, 1)

/** The state of one meal in the diary. */
enum class DiaryMealState {
    FILLED,
    EMPTY,
    SKIPPED,
}

/** One food entry shown inside an open meal. */
data class DiaryEntryLine(
    val id: String,
    val meal: String,
    val name: String,
    val amountText: String,
    val kcalText: String,
    val brand: String? = null,
)

/** One meal block of the diary. */
data class DiaryMeal(
    val name: String,
    val state: DiaryMealState,
    val summaryText: String,
    val entries: List<DiaryEntryLine>,
    val copyText: String?,
)

/** One of the three bars of the day card. */
data class DiaryBar(
    val label: String,
    val fraction: Float,
    val valueText: String,
    val detailText: String,
)

/** The card with calories and the three macro bars. */
data class DiaryCard(
    val hasNorm: Boolean,
    val headline: String,
    val bigNumber: String,
    val unitText: String?,
    val eatenText: String?,
    val normText: String?,
    val bars: List<DiaryBar>,
    val note: String?,
    val extraNote: String?,
)

/** The day line under the title: the day title, the norm pill and the arrow limits. */
data class DiaryHeader(
    val title: String,
    val normName: String,
    val normColor: Int?,
    val canPrevious: Boolean,
    val canNext: Boolean,
)

/** Everything the diary of one day shows. */
data class DiaryView(
    val day: LocalDate,
    val today: LocalDate,
    val isPast: Boolean,
    val header: DiaryHeader,
    val card: DiaryCard,
    val meals: List<DiaryMeal>,
    val plannedMeals: List<String>,
    val usedMeals: List<String>,
)

internal fun isRussian(language: String): Boolean = language == "ru"

private fun dayBefore(day: LocalDate): LocalDate =
    LocalDate.fromEpochDays(day.toEpochDays() - 1)

private fun groupDigits(value: Int, separator: String): String {
    val negative = value < 0
    val digits = if (negative) -(value.toLong()) else value.toLong()
    val text = digits.toString()
    val grouped = text.reversed()
        .chunked(3)
        .joinToString(separator)
        .reversed()
    return if (negative) "-$grouped" else grouped
}

/** [value] with thousands groups: a non-breaking space in Russian, a comma in English. */
fun numberText(value: Int, language: String): String =
    groupDigits(value, if (isRussian(language)) "\u00A0" else ",")

internal fun gramsText(amount: Int, language: String): String {
    val whole = amount / 10
    val fraction = amount % 10
    val number = if (fraction == 0) {
        numberText(whole, language)
    } else {
        "${numberText(whole, language)}${if (isRussian(language)) "," else "."}$fraction"
    }
    return "$number\u00A0${if (isRussian(language)) "г" else "g"}"
}

private data class UnitForms(
    val one: String,
    val few: String,
    val many: String,
    val fraction: String,
)

private fun unitForms(kind: FoodUnitKind, language: String): UnitForms =
    if (isRussian(language)) {
        when (kind) {
            FoodUnitKind.PIECE -> UnitForms("шт", "шт", "шт", "шт")
            FoodUnitKind.SLICE -> UnitForms("ломтик", "ломтика", "ломтиков", "ломтика")
            FoodUnitKind.TABLESPOON -> UnitForms("ст. л.", "ст. л.", "ст. л.", "ст. л.")
            FoodUnitKind.TEASPOON -> UnitForms("ч. л.", "ч. л.", "ч. л.", "ч. л.")
            FoodUnitKind.GLASS -> UnitForms("стакан", "стакана", "стаканов", "стакана")
            FoodUnitKind.CUP -> UnitForms("чашка", "чашки", "чашек", "чашки")
            FoodUnitKind.GRAM -> UnitForms("г", "г", "г", "г")
            FoodUnitKind.PART -> UnitForms("часть", "части", "частей", "части")
            FoodUnitKind.WHOLE -> UnitForms("блюдо", "блюда", "блюд", "блюда")
        }
    } else {
        when (kind) {
            FoodUnitKind.PIECE -> UnitForms("pc", "pcs", "pcs", "pcs")
            FoodUnitKind.SLICE -> UnitForms("slice", "slices", "slices", "slices")
            FoodUnitKind.TABLESPOON -> UnitForms("tbsp", "tbsp", "tbsp", "tbsp")
            FoodUnitKind.TEASPOON -> UnitForms("tsp", "tsp", "tsp", "tsp")
            FoodUnitKind.GLASS -> UnitForms("glass", "glasses", "glasses", "glasses")
            FoodUnitKind.CUP -> UnitForms("cup", "cups", "cups", "cups")
            FoodUnitKind.GRAM -> UnitForms("g", "g", "g", "g")
            FoodUnitKind.PART -> UnitForms("part", "parts", "parts", "parts")
            FoodUnitKind.WHOLE -> UnitForms("dish", "dishes", "dishes", "dishes")
        }
    }

/** The word of [kind] for [count] hundredths of a unit. */
internal fun foodUnitWord(kind: FoodUnitKind, count: Int, language: String): String {
    val forms = unitForms(kind, language)
    if (isRussian(language)) {
        return if (count % 100 == 0) {
            russianPlural(count / 100, forms.one, forms.few, forms.many)
        } else {
            forms.fraction
        }
    }
    return if (count == 100) forms.one else forms.many
}

/** The text of a share of a whole dish by its count in hundredths of the whole. */
private fun wholeDishText(count: Int, language: String): String {
    val ru = isRussian(language)
    return when {
        count <= 37 -> if (ru) "четверть блюда" else "quarter of the dish"
        count <= 75 -> if (ru) "половина блюда" else "half of the dish"
        else -> if (ru) "всё блюдо" else "whole dish"
    }
}

/** The same share text with a capital first letter, for the big line of an amount sheet. */
internal fun wholeDishTitle(count: Int, language: String): String =
    wholeDishText(count, language).replaceFirstChar { it.uppercase() }

/**
 * The amount of an entry: "110 г" in grams, "2 шт, 110 г" in a natural unit,
 * "1 часть, 375 г" for a dish part (or "1 часть" when its grams are not real),
 * and "половина блюда" for a share of the whole dish.
 * Falls back to grams when the kind is null or not among [units].
 */
fun foodAmountText(
    amount: Int,
    unitKind: FoodUnitKind?,
    units: List<FoodUnit>,
    language: String,
    unitAmount: Int? = null,
    unitWeighted: Boolean = true,
): String {
    val safe = amount.coerceIn(FoodLimits.MIN_AMOUNT, FoodLimits.MAX_AMOUNT)
    val grams = gramsText(safe, language)
    if (unitKind == null || unitKind == FoodUnitKind.GRAM) return grams
    if (unitKind == FoodUnitKind.PART) {
        val weight = unitAmount?.takeIf { it in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT }
            ?: units.firstOrNull { it.kind == FoodUnitKind.PART }?.amount
            ?: return grams
        val count = countOf(FoodUnit(FoodUnitKind.PART, weight), safe)
        val word = foodUnitWord(FoodUnitKind.PART, count, language)
        val head = "${formatFoodCount(count, language)}\u00A0$word"
        return if (unitWeighted) "$head, $grams" else head
    }
    if (unitKind == FoodUnitKind.WHOLE) {
        val weight = unitAmount?.takeIf { it in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT }
            ?: units.firstOrNull { it.kind == FoodUnitKind.WHOLE }?.amount
            ?: return grams
        val count = countOf(FoodUnit(FoodUnitKind.WHOLE, weight), safe)
        return wholeDishText(count, language)
    }
    val unit = units.firstOrNull { it.kind == unitKind } ?: return grams
    val count = countOf(unit, safe)
    val word = foodUnitWord(unitKind, count, language)
    return "${formatFoodCount(count, language)}\u00A0$word, $grams"
}

/** The amount text of a recorded entry, stable when its dish changes later. */
internal fun entryAmountText(entry: FoodLogEntry, language: String): String {
    val amount = entry.amount ?: return ""
    return foodAmountText(
        amount = amount,
        unitKind = entry.unit,
        units = unitsOfFoodRef(entry.foodRef),
        language = language,
        unitAmount = entry.unitAmount,
        unitWeighted = entry.unitWeighted,
    )
}

private val RU_WEEKDAYS = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
private val EN_WEEKDAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val RU_MONTHS = listOf("янв", "фев", "мар", "апр", "май", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")
private val EN_MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/** The title of the day: "Сегодня", "Вчера" or "Ср, 20 янв". */
fun dayTitle(day: LocalDate, today: LocalDate, language: String): String {
    val ru = isRussian(language)
    if (day == today) return if (ru) "Сегодня" else "Today"
    if (day == dayBefore(today)) return if (ru) "Вчера" else "Yesterday"
    val weekday = day.dayOfWeek.ordinal
    val month = day.month.ordinal
    val weekdays = if (ru) RU_WEEKDAYS else EN_WEEKDAYS
    val months = if (ru) RU_MONTHS else EN_MONTHS
    return "${weekdays[weekday]}, ${day.day} ${months[month]}"
}

internal fun lowerFirst(text: String): String {
    if (text.isEmpty()) return text
    return text[0].lowercaseChar() + text.substring(1)
}

private fun joinMeals(names: List<String>, language: String): String {
    val cleaned = names.map { lowerFirst(it) }
    return when (cleaned.size) {
        0 -> ""
        1 -> cleaned[0]
        2 -> if (isRussian(language)) {
            "${cleaned[0]} и ${cleaned[1]}"
        } else {
            "${cleaned[0]} and ${cleaned[1]}"
        }
        else -> {
            val head = cleaned.dropLast(1).joinToString(", ")
            val tail = cleaned.last()
            if (isRussian(language)) "$head и $tail" else "$head and $tail"
        }
    }
}

private fun mealKey(name: String): String = name.trim().lowercase()

/** The units of a food by its reference; own products and dishes have only grams. */
internal fun unitsOfFoodRef(ref: String?): List<FoodUnit> =
    ref?.let { FoodBase.find(it)?.units } ?: listOf(FoodUnit.GRAM)

private fun displayName(entry: FoodLogEntry): String {
    val name = entry.name.trim()
    val state = entry.state?.trim().orEmpty()
    return when {
        name.isEmpty() -> state
        state.isEmpty() -> name
        name.endsWith(state, ignoreCase = true) -> name
        else -> "$name $state"
    }
}

private fun entryLine(
    entry: FoodLogEntry,
    meal: String,
    language: String,
): DiaryEntryLine {
    val amount = entry.amount
    val amountText = if (amount != null) entryAmountText(entry, language) else ""
    val rawName = displayName(entry)
    val name = rawName.ifEmpty {
        if (isRussian(language)) "Без названия" else "Unnamed"
    }
    return DiaryEntryLine(
        id = entry.id,
        meal = meal,
        name = name,
        amountText = amountText,
        kcalText = numberText(entry.eaten.kcalRounded(), language),
        brand = foodLogBrand(entry.foodRef, entry.state),
    )
}

private fun productCountText(count: Int, language: String): String {
    if (isRussian(language)) {
        val forms = UnitForms("продукт", "продукта", "продуктов", "продуктов")
        return "Без БЖУ: $count ${russianPlural(count, forms.one, forms.few, forms.many)}"
    }
    val word = if (count == 1) "product" else "products"
    return "Without macros: $count $word"
}

internal fun macroNames(language: String): Triple<String, String, String> =
    if (isRussian(language)) {
        Triple("Белки", "Жиры", "Углеводы")
    } else {
        Triple("Protein", "Fat", "Carbs")
    }

internal fun shortMacroNames(language: String): Triple<String, String, String> =
    if (isRussian(language)) {
        Triple("Б", "Ж", "У")
    } else {
        Triple("P", "F", "C")
    }

/** The short macros of [eaten] with non-breaking spaces inside each letter and number pair. */
internal fun macrosText(eaten: Eaten, language: String): String {
    val names = shortMacroNames(language)
    return "${names.first}\u00A0${eaten.proteinGrams()} " +
        "${names.second}\u00A0${eaten.fatGrams()} " +
        "${names.third}\u00A0${eaten.carbsGrams()}"
}

/** The kcal text with a non-breaking space before the unit. */
internal fun kcalText(kcal: Int, language: String): String {
    val word = if (isRussian(language)) "ккал" else "kcal"
    return "${numberText(kcal, language)}\u00A0$word"
}

/** The prefix of the copy-meal action for a previous day. */
internal fun copyMealPrefix(
    day: LocalDate,
    today: LocalDate,
    previousDay: LocalDate,
    language: String,
): String {
    val ru = isRussian(language)
    val adjacent = previousDay == dayBefore(day)
    return when {
        adjacent && day < today -> if (ru) "Как накануне" else "Like the day before"
        adjacent -> if (ru) "Как вчера" else "Like yesterday"
        else -> if (ru) "Как в прошлый раз" else "Like last time"
    }
}

private fun proteinLeftText(openMeals: List<String>, grams: Int, language: String): String {
    val meals = joinMeals(openMeals, language)
    return if (isRussian(language)) {
        "На $meals осталось $grams\u00A0г белка"
    } else {
        "$grams\u00A0g of protein left for $meals"
    }
}

private fun notRecordedText(openMeals: List<String>, language: String): String {
    val meals = openMeals.joinToString(", ") { lowerFirst(it) }
    return if (isRussian(language)) "Не записано: $meals" else "Not recorded: $meals"
}

private fun calmOverText(language: String): String =
    if (isRussian(language)) {
        "Один день мало что меняет, важнее среднее за неделю"
    } else {
        "One day changes little; the weekly average matters more"
    }

private fun barsHintText(language: String): String =
    if (isRussian(language)) {
        "Полоски показывают, откуда калории"
    } else {
        "The bars show where calories come from"
    }

/**
 * The meal names offered in the add-meal sheet: the checklist of [language] plus the
 * extra usual names, without duplicates of [existing] and without the names already there.
 */
fun mealSuggestions(language: String, existing: List<String>): List<String> {
    val extra = if (isRussian(language)) {
        listOf("Второй перекус", "Поздний ужин")
    } else {
        listOf("Second snack", "Late dinner")
    }
    val taken = existing.map { mealKey(it) }.toSet()
    val seen = mutableSetOf<String>()
    return (mealChecklist(language) + extra).filter { name ->
        val key = mealKey(name)
        key !in taken && seen.add(key)
    }
}

/**
 * Builds the view of [day] from its stored [data], the [norm] of the day, the planned meals
 * and the entries of the previous day that can be copied.
 */
fun diaryView(
    day: LocalDate,
    today: LocalDate,
    data: FoodDay,
    norm: DayTarget?,
    mealLists: List<MealList>,
    plainMeals: List<String>,
    previous: FoodDay?,
    products: List<OwnProduct>,
    dishes: List<Dish>,
    language: String,
    norms: List<Norm> = emptyList(),
): DiaryView {
    val ru = isRussian(language)
    val normMeals = norm?.let { target ->
        val list = target.normId
            ?.let { id -> norms.firstOrNull { it.id == id }?.mealListId }
            ?.let { listId -> mealLists.firstOrNull { it.id == listId }?.meals }
        list ?: defaultMeals(language)
    }
    val effectivePlain = plainMeals.map { it.trim() }.filter { it.isNotEmpty() }
        .ifEmpty { defaultMeals(language) }
    val planned = plannedMeals(data.meals, normMeals, effectivePlain)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { mealKey(it) }
    val summary: DaySummary = daySummary(
        entries = data.entries.map { MealEntry(it.meal, it.eaten) },
        plannedMeals = planned,
        skippedMeals = data.skippedMeals,
        norm = norm?.let { SavedNorm(it.name, it.color, it.macros) },
    )

    val entriesByMeal = data.entries
        .sortedBy { it.position }
        .groupBy { mealKey(it.meal) }
    val previousByMeal = previous?.entries.orEmpty()
        .sortedBy { it.position }
        .groupBy { mealKey(it.meal) }
    val isPast = day < today
    val copyPrefix = if (previous != null) {
        copyMealPrefix(day, today, previous.day, language)
    } else if (ru) {
        "Как в прошлый раз"
    } else {
        "Like last time"
    }

    val meals = summary.meals.map { mealSummary ->
        val key = mealKey(mealSummary.name)
        val mealEntries = entriesByMeal[key].orEmpty()
        val state = when {
            mealSummary.entryCount > 0 -> DiaryMealState.FILLED
            mealSummary.skipped -> DiaryMealState.SKIPPED
            else -> DiaryMealState.EMPTY
        }
        val kcal = mealSummary.eaten.kcalRounded()
        val macrosKnown = mealSummary.eaten.incomplete < mealSummary.entryCount
        val summaryText = if (macrosKnown) {
            "${kcalText(kcal, language)}, ${macrosText(mealSummary.eaten, language)}"
        } else {
            kcalText(kcal, language)
        }
        val copyNames = previousByMeal[key].orEmpty()
            .map { lowerFirst(displayName(it)) }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .take(3)
        val copyText = if (state == DiaryMealState.EMPTY && copyNames.isNotEmpty()) {
            "$copyPrefix: ${copyNames.joinToString(", ")}"
        } else {
            null
        }
        DiaryMeal(
            name = mealSummary.name,
            state = state,
            summaryText = summaryText,
            entries = mealEntries.map { entryLine(it, mealSummary.name, language) },
            copyText = copyText,
        )
    }

    val targetNorm = norm
    val eatenKcal = summary.eaten.kcalRounded()
    val normKcal = targetNorm?.macros?.kcal
    val remaining = summary.remainingKcal
    val headerTitle = dayTitle(day, today, language)
    val normName = targetNorm?.name ?: if (ru) "Без нормы" else "Without norm"
    val header = DiaryHeader(
        title = headerTitle,
        normName = normName,
        normColor = targetNorm?.color,
        canPrevious = day > FIRST_FOOD_DAY,
        canNext = day < today,
    )

    val card = if (targetNorm == null) {
        val (pLabel, fLabel, cLabel) = macroNames(language)
        val shares = summary.shares
        val gramUnit = if (ru) "г" else "g"
        val bars = listOf(
            Triple(pLabel, summary.protein.eaten, shares?.protein),
            Triple(fLabel, summary.fat.eaten, shares?.fat),
            Triple(cLabel, summary.carbs.eaten, shares?.carbs),
        ).map { (label, grams, share) ->
            DiaryBar(
                label = label,
                fraction = (share ?: 0) / 100f,
                valueText = "$grams\u00A0$gramUnit",
                detailText = if (share != null) " $share%" else "",
            )
        }
        DiaryCard(
            hasNorm = false,
            headline = if (ru) "Съедено" else "Eaten",
            bigNumber = numberText(eatenKcal, language),
            unitText = if (ru) "ккал" else "kcal",
            eatenText = null,
            normText = null,
            bars = bars,
            note = barsHintText(language),
            extraNote = if (summary.incompleteEntries > 0) {
                productCountText(summary.incompleteEntries, language)
            } else {
                null
            },
        )
    } else {
        val (pLabel, fLabel, cLabel) = macroNames(language)
        val unit = if (ru) "г" else "g"
        val bars = listOf(
            Triple(pLabel, summary.protein, null),
            Triple(fLabel, summary.fat, null),
            Triple(cLabel, summary.carbs, null),
        ).map { (label, progress, _) ->
            DiaryBar(
                label = label,
                fraction = progress.fraction.toFloat().coerceIn(0f, 1f),
                valueText = progress.eaten.toString(),
                detailText = if (ru) {
                    " из\u00A0${progress.target}\u00A0$unit"
                } else {
                    " of\u00A0${progress.target}\u00A0$unit"
                },
            )
        }
        val over = remaining < 0
        val headline = when {
            over -> if (ru) "Сверх нормы" else "Over norm"
            isPast && remaining > 0 -> if (ru) "Меньше нормы" else "Below norm"
            else -> if (ru) "Осталось" else "Left"
        }
        val big = if (over) -remaining else remaining
        val note = when {
            over -> calmOverText(language)
            isPast -> if (summary.openMeals.isNotEmpty()) {
                notRecordedText(summary.openMeals, language)
            } else {
                null
            }
            summary.proteinLeft > 0 && summary.openMeals.isNotEmpty() -> {
                proteinLeftText(summary.openMeals, summary.proteinLeft, language)
            }
            else -> null
        }
        DiaryCard(
            hasNorm = true,
            headline = headline,
            bigNumber = numberText(big, language),
            unitText = null,
            eatenText = if (ru) {
                "съедено ${numberText(eatenKcal, language)}"
            } else {
                "eaten ${numberText(eatenKcal, language)}"
            },
            normText = if (ru) {
                "из\u00A0${numberText(normKcal ?: 0, language)}\u00A0ккал"
            } else {
                "of\u00A0${numberText(normKcal ?: 0, language)}\u00A0kcal"
            },
            bars = bars,
            note = note,
            extraNote = null,
        )
    }

    return DiaryView(
        day = day,
        today = today,
        isPast = isPast,
        header = header,
        card = card,
        meals = meals,
        plannedMeals = summary.meals.filter { it.planned }.map { it.name },
        usedMeals = summary.meals.map { it.name },
    )
}
