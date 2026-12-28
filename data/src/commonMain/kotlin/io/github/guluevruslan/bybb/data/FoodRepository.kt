package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.Eaten
import io.github.guluevruslan.bybb.core.food.FoodLimits
import io.github.guluevruslan.bybb.core.food.FoodTotals
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealKind
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.SavedDay
import io.github.guluevruslan.bybb.core.food.SavedNorm
import io.github.guluevruslan.bybb.core.food.UsedFood
import io.github.guluevruslan.bybb.core.food.dishNutrients
import io.github.guluevruslan.bybb.core.food.dishUnits
import io.github.guluevruslan.bybb.core.food.dishWeightFits
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.uuid.Uuid
import io.github.guluevruslan.bybb.core.food.DishPart as CoreDishPart
import io.github.guluevruslan.bybb.core.food.eaten as eatenOf

private const val PRODUCT_PREFIX = "own:"
private const val DISH_PREFIX = "dish:"

/** An own product; [nutrients] are per 100 g. */
data class OwnProduct(
    val id: String = "",
    val name: String,
    val nutrients: Nutrients,
    val archived: Boolean = false,
    val brand: String? = null,
)

data class DishPart(
    val foodRef: String,
    val name: String,
    val amount: Int,
    val nutrients: Nutrients,
    val unit: FoodUnitKind? = null,
)

/**
 * A dish; [totalWeight] is the weight of the cooked dish in tenths of a gram, null = sum of parts.
 * [servings] is the number of parts (1..99), null = not given.
 */
data class Dish(
    val id: String = "",
    val name: String,
    val totalWeight: Int? = null,
    val parts: List<DishPart>,
    val archived: Boolean = false,
    val servings: Int? = null,
) {
    val nutrients: Nutrients
        get() = dishNutrients(
            parts.map { CoreDishPart(it.nutrients, it.amount) },
            totalWeight,
        )
}

/** A food to log into a meal: one product, own product or dish with its snapshot. */
data class FoodToLog(
    val foodRef: String? = null,
    val name: String,
    val state: String? = null,
    val amount: Int,
    val nutrients: Nutrients,
    val unit: FoodUnitKind? = null,
    val unitAmount: Int? = null,
    val unitWeighted: Boolean = true,
)

/**
 * One logged entry. Either [nutrients] per 100 g with [amount] set, or [totals] for an
 * entry typed as numbers; exactly one of [nutrients] and [totals] is set.
 * [unitAmount] is the weight of one unit at logging time for a dish part or the whole dish.
 * [unitWeighted] is false when the unit's grams are not real (no cooked weight was given).
 * [mealKind] is the stored kind of the meal when the entry was written, null when not stored.
 */
data class FoodLogEntry(
    val id: String,
    val day: LocalDate,
    val meal: String,
    val position: Int,
    val foodRef: String?,
    val name: String,
    val state: String?,
    val amount: Int?,
    val nutrients: Nutrients?,
    val totals: FoodTotals?,
    val createdAt: Long,
    val unit: FoodUnitKind? = null,
    val unitAmount: Int? = null,
    val unitWeighted: Boolean = true,
    val mealKind: MealKind? = null,
) {
    init {
        require((nutrients == null) != (totals == null)) {
            "Exactly one of nutrients and totals must be set"
        }
    }

    val eaten: Eaten
        get() {
            val totals = totals
            if (totals != null) return totals.toEaten()
            val nutrients = nutrients ?: return Eaten.ZERO
            val grams = amount ?: return Eaten.ZERO
            if (grams !in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT) return Eaten.ZERO
            return eatenOf(nutrients, grams)
        }
}

/** One day of the diary: entries by meal in position order, the choice, own meals, skipped meals, snapshot. */
data class FoodDay(
    val day: LocalDate,
    val entries: List<FoodLogEntry>,
    val choice: DayChoice?,
    val meals: List<String>?,
    val skippedMeals: List<String>,
    val saved: SavedDay?,
)

/** Exact eaten nutrients of one day with its saved norm snapshot. */
data class FoodDaySum(
    val day: LocalDate,
    val eaten: Eaten,
    val saved: SavedDay?,
)

/** How many entries a correction touches: last 7 days, last 30 days and all time. */
data class EntryCounts(
    val sevenDays: Int,
    val thirtyDays: Int,
    val allTime: Int,
)

/** How far back to rewrite entries when a product or a dish is corrected. */
enum class Recalculate {
    NOT,
    DAYS7,
    DAYS30,
    ALL,
}

class FoodRepository(
    database: BybbDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val newId: () -> String = { Uuid.random().toString() },
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val today: () -> LocalDate = {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    },
    private val trainingDays: suspend () -> (LocalDate) -> Boolean = { { false } },
) {
    private val foodDao = database.foodDao()
    private val dayInvalidations = database.invalidationTracker.createFlow(
        "food_entry",
        "food_day",
        "food_day_meal",
        "food_day_skipped_meal",
    )
    private val dishInvalidations = database.invalidationTracker.createFlow(
        "food_dish",
        "food_dish_part",
    )

    val products: Flow<List<OwnProduct>> = foodDao.products()
        .map { rows -> rows.mapNotNull { it.toOwnProductOrNull() } }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    val dishes: Flow<List<Dish>> = dishInvalidations
        .map {
            val snapshot = foodDao.dishesSnapshot()
            val byDish = snapshot.parts.groupBy { it.dishId }
            snapshot.dishes.mapNotNull { dish -> dish.toDishOrNull(byDish[dish.id].orEmpty()) }
        }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    /** Foods logged on [since] and later days, newest first, for frequent food. */
    fun history(since: LocalDate): Flow<List<UsedFood>> =
        foodDao.historyRows(since.toEpochDays().toInt())
            .map { rows ->
                rows.map { row ->
                    UsedFood(
                        ref = row.ref,
                        mealKind = row.mealName,
                        day = LocalDate.fromEpochDays(row.day),
                        amount = row.amountDg,
                        unit = unitFromStored(row.unit),
                        unitAmount = row.unitAmountDg?.takeIf {
                            it in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT
                        },
                        kind = storedMealKind(row.mealKind),
                    )
                }
            }
            .distinctUntilChanged()
            .flowOn(dispatcher)

    fun day(day: LocalDate): Flow<FoodDay> {
        val epochDay = day.toEpochDays().toInt()
        return dayInvalidations
            .map {
                val snapshot = foodDao.daySnapshot(epochDay)
                FoodDay(
                    day = day,
                    entries = snapshot.entries.mapNotNull { it.toLogEntryOrNull() },
                    choice = choiceFromRow(snapshot.day?.choice, snapshot.day?.normId),
                    meals = if (snapshot.day?.ownMeals == true) {
                        snapshot.meals.map { it.name }
                    } else {
                        null
                    },
                    skippedMeals = snapshot.skipped.map { it.name },
                    saved = snapshot.day?.toSavedDay(),
                )
            }
            .distinctUntilChanged()
            .flowOn(dispatcher)
    }

    /** Per-day sums of the days in [from]..[to] that have entries or a saved snapshot. */
    fun range(from: LocalDate, to: LocalDate): Flow<List<FoodDaySum>> {
        require(from <= to) { "Range $from..$to is reversed" }
        val fromEpoch = from.toEpochDays().toInt()
        val toEpoch = to.toEpochDays().toInt()
        return dayInvalidations
            .map {
                val snapshot = foodDao.rangeSnapshot(fromEpoch, toEpoch)
                val entriesByDay = snapshot.entries
                    .mapNotNull { it.toLogEntryOrNull() }
                    .groupBy { it.day }
                val savedByDay = snapshot.days.associate {
                    LocalDate.fromEpochDays(it.day) to it.toSavedDay()
                }
                val allDays = (entriesByDay.keys + savedByDay.keys).sorted()
                allDays.map { day ->
                    FoodDaySum(
                        day = day,
                        eaten = Eaten.sum(entriesByDay[day].orEmpty().map { it.eaten }),
                        saved = savedByDay[day],
                    )
                }
            }
            .distinctUntilChanged()
            .flowOn(dispatcher)
    }

    suspend fun previousDay(day: LocalDate): LocalDate? =
        foodDao.previousEntryDay(day.toEpochDays().toInt())?.let { LocalDate.fromEpochDays(it) }

    suspend fun add(day: LocalDate, meal: String, items: List<FoodToLog>): List<String> {
        requireNotFuture(day)
        require(items.isNotEmpty()) { "At least one food entry is required" }
        val mealName = cleanName(meal)
        val dayEpoch = day.toEpochDays().toInt()
        val mealKind = mealKindFor(dayEpoch, mealName)
        val created = now()
        val entities = items.map { item ->
            requireFoodAmount(item.amount)
            FoodEntryEntity(
                id = newId(),
                day = 0,
                meal = "",
                position = 0,
                foodRef = item.foodRef,
                name = cleanName(item.name),
                createdAt = created,
                state = item.state?.trim()?.takeIf { it.isNotEmpty() },
                amountDg = item.amount,
                kcalTenths = item.nutrients.kcal,
                proteinDg = item.nutrients.protein,
                fatDg = item.nutrients.fat,
                carbsDg = item.nutrients.carbs,
                mealKind = mealKind,
                unit = unitToStored(item.unit),
                unitAmountDg = cleanUnitAmount(item.unit, item.unitAmount),
                unitWeighted = item.unitWeighted,
            )
        }
        return foodDao.addEntries(dayEpoch, mealName, entities).map { it.id }
    }

    suspend fun add(day: LocalDate, meal: String, item: FoodToLog): String =
        add(day, meal, listOf(item)).single()

    suspend fun addNumbers(
        day: LocalDate,
        meal: String,
        totals: FoodTotals,
        name: String = "",
    ): String {
        requireNotFuture(day)
        val mealName = cleanName(meal)
        val dayEpoch = day.toEpochDays().toInt()
        val entity = FoodEntryEntity(
            id = newId(),
            day = 0,
            meal = "",
            position = 0,
            foodRef = null,
            name = name.trim(),
            createdAt = now(),
            state = null,
            totalKcalTenths = totals.kcal,
            totalProteinDg = totals.protein,
            totalFatDg = totals.fat,
            totalCarbsDg = totals.carbs,
            mealKind = mealKindFor(dayEpoch, mealName),
        )
        return foodDao.addEntries(dayEpoch, mealName, listOf(entity)).single().id
    }

    suspend fun updateAmount(id: String, amount: Int, unit: FoodUnitKind? = null): FoodLogEntry {
        requireFoodAmount(amount)
        val entry = foodDao.entryById(id) ?: throw IllegalArgumentException("Entry $id does not exist")
        require(entry.kcalTenths != null) { "A numbers entry has no amount" }
        requireNotFuture(LocalDate.fromEpochDays(entry.day))
        val oldUnit = unitFromStored(entry.unit)
        val dishUnit = unit == FoodUnitKind.PART || unit == FoodUnitKind.WHOLE
        val keep = dishUnit && oldUnit == unit && entry.unitAmountDg != null &&
            entry.unitAmountDg in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT
        val unitAmount: Int?
        val unitWeighted: Boolean
        if (keep) {
            unitAmount = entry.unitAmountDg
            unitWeighted = entry.unitWeighted
        } else if (dishUnit) {
            val computed = dishUnitFor(entry.foodRef, unit)
            unitAmount = computed?.first
            unitWeighted = computed?.second ?: true
        } else {
            unitAmount = null
            unitWeighted = true
        }
        val updated = entry.copy(
            amountDg = amount,
            unit = unitToStored(unit),
            unitAmountDg = cleanUnitAmount(unit, unitAmount),
            unitWeighted = unitWeighted,
        )
        foodDao.insertEntries(listOf(updated))
        return updated.toLogEntryOrNull() ?: throw IllegalStateException("Entry $id is broken")
    }

    /** The weight of one [unit] of the dish [foodRef] today and whether its grams are real. */
    private suspend fun dishUnitFor(
        foodRef: String?,
        unit: FoodUnitKind,
    ): Pair<Int, Boolean>? {
        val dishId = foodRef ?: return null
        val dish = foodDao.dishById(dishId) ?: return null
        val rows = foodDao.partsOfDishNow(dishId)
        if (rows.isEmpty()) return null
        val partsSum = rows.sumOf { it.amountDg.toLong() }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val servings = dish.servings?.takeIf {
            it in FoodLimits.MIN_SERVINGS..FoodLimits.MAX_SERVINGS
        }
        val foodUnit = dishUnits(dish.totalWeightDg, partsSum, servings).firstOrNull { it.kind == unit }
            ?: return null
        val weighted = if (unit == FoodUnitKind.PART) dish.totalWeightDg != null else true
        return foodUnit.amount to weighted
    }

    /** Removes the entry and returns it, so [restore] puts it back at the same position. */
    suspend fun remove(id: String): FoodLogEntry {
        val removed = foodDao.removeEntry(id) ?: throw IllegalArgumentException("Entry $id does not exist")
        return removed.toLogEntryOrNull() ?: throw IllegalStateException("Entry $id is broken")
    }

    suspend fun restore(entry: FoodLogEntry) {
        requireNotFuture(entry.day)
        foodDao.insertEntries(listOf(entry.toEntity()))
    }

    suspend fun copyMeal(
        fromDay: LocalDate,
        fromMeal: String,
        toDay: LocalDate,
        toMeal: String,
    ): List<String> {
        requireNotFuture(toDay)
        val fromName = cleanName(fromMeal)
        val toName = cleanName(toMeal)
        val source = foodDao.entriesInMeal(fromDay.toEpochDays().toInt(), fromName)
        val toDayEpoch = toDay.toEpochDays().toInt()
        val targetKind = mealKindFor(toDayEpoch, toName)
        val created = now()
        val copies = source.mapNotNull { row ->
            if (row.toLogEntryOrNull() == null) return@mapNotNull null
            row.copy(
                id = newId(),
                day = 0,
                meal = "",
                position = 0,
                createdAt = created,
                mealKind = targetKind,
            )
        }
        if (copies.isEmpty()) return emptyList()
        return foodDao.addEntries(toDay.toEpochDays().toInt(), toName, copies).map { it.id }
    }

    suspend fun setChoice(day: LocalDate, choice: DayChoice?) {
        val todayDate = today()
        require(day <= todayDate) { "Day $day must not be after $todayDate" }
        foodDao.setChoiceWithSnapshot(
            dayEpoch = day.toEpochDays().toInt(),
            choice = choice,
            todayEpoch = todayDate.toEpochDays().toInt(),
            isTraining = trainingDays(),
        )
    }

    suspend fun setDayMeals(day: LocalDate, meals: List<String>?) {
        requireNotFuture(day)
        val cleaned = if (meals == null) {
            null
        } else {
            val trimmed = meals.map { it.trim() }.filter { it.isNotEmpty() }
            if (trimmed.isEmpty()) {
                null
            } else {
                MealList(id = "day", name = "day", meals = trimmed)
                trimmed
            }
        }
        foodDao.setDayMeals(day.toEpochDays().toInt(), cleaned)
    }

    suspend fun setSkipped(day: LocalDate, meals: Collection<String>) {
        requireNotFuture(day)
        foodDao.setSkippedMeals(day.toEpochDays().toInt(), cleanLines(meals))
    }

    suspend fun saveProduct(product: OwnProduct): String {
        val id = product.id.ifBlank { PRODUCT_PREFIX + newId() }
        val entity = product.toProductEntity(id, now())
        val existing = foodDao.productById(id) != null
        foodDao.saveProductAndRecalculate(
            product = entity,
            existing = existing,
            recalculate = false,
            periodFrom = null,
            todayEpoch = todayEpoch(),
        )
        return id
    }

    suspend fun updateProduct(product: OwnProduct, recalculate: Recalculate, today: LocalDate) {
        require(product.id.isNotBlank()) { "Product id is required" }
        require(foodDao.productById(product.id) != null) { "Product ${product.id} does not exist" }
        val entity = product.toProductEntity(product.id, now())
        val todayEpoch = today.toEpochDays().toInt()
        foodDao.saveProductAndRecalculate(
            product = entity,
            existing = true,
            recalculate = recalculate != Recalculate.NOT,
            periodFrom = periodFrom(recalculate, todayEpoch),
            todayEpoch = todayEpoch,
        )
    }

    suspend fun archiveProduct(id: String) {
        foodDao.archiveProduct(id, now())
    }

    suspend fun saveDish(dish: Dish): String {
        val id = dish.id.ifBlank { DISH_PREFIX + newId() }
        dish.requireWeightFits()
        val (entity, parts) = dish.toEntities(id, now())
        val existing = foodDao.dishById(id) != null
        foodDao.saveDishAndRecalculate(
            dish = entity,
            parts = parts,
            existing = existing,
            recalculate = false,
            periodFrom = null,
            todayEpoch = todayEpoch(),
        )
        return id
    }

    suspend fun updateDish(dish: Dish, recalculate: Recalculate, today: LocalDate) {
        require(dish.id.isNotBlank()) { "Dish id is required" }
        require(foodDao.dishById(dish.id) != null) { "Dish ${dish.id} does not exist" }
        dish.requireWeightFits()
        val (entity, parts) = dish.toEntities(dish.id, now())
        val todayEpoch = today.toEpochDays().toInt()
        foodDao.saveDishAndRecalculate(
            dish = entity,
            parts = parts,
            existing = true,
            recalculate = recalculate != Recalculate.NOT,
            periodFrom = periodFrom(recalculate, todayEpoch),
            todayEpoch = todayEpoch,
        )
    }

    suspend fun archiveDish(id: String) {
        foodDao.archiveDish(id, now())
    }

    suspend fun countEntries(ref: String, today: LocalDate): EntryCounts {
        val refs = foodDao.affectedRefs(ref)
        val todayEpoch = today.toEpochDays().toInt()
        return EntryCounts(
            sevenDays = foodDao.countEntriesBetween(refs, todayEpoch - (DAYS_7 - 1), todayEpoch),
            thirtyDays = foodDao.countEntriesBetween(
                refs,
                todayEpoch - (DAYS_30 - 1),
                todayEpoch,
            ),
            allTime = foodDao.countEntriesAll(refs),
        )
    }

    /** The kind stored with the meal [mealName] in the lists of the day or in any meal list. */
    private suspend fun mealKindFor(dayEpoch: Int, mealName: String): String? {
        val key = mealName.trim()
        val own: List<FoodDayMealEntity> = if (foodDao.dayRowNow(dayEpoch)?.ownMeals == true) {
            foodDao.dayMealsNow(dayEpoch)
        } else {
            emptyList()
        }
        val ownMatch = own.firstOrNull { it.name.trim().equals(key, ignoreCase = true) }
        if (ownMatch != null) return ownMatch.kind
        val listMatch = foodDao.allMealItemsNow().firstOrNull {
            it.name.trim().equals(key, ignoreCase = true)
        }
        return listMatch?.kind
    }

    private fun requireNotFuture(day: LocalDate): Int {
        val todayDate = today()
        require(day <= todayDate) { "Day $day must not be after $todayDate" }
        return todayDate.toEpochDays().toInt()
    }

    private fun todayEpoch(): Int = today().toEpochDays().toInt()
}

private fun FoodProductEntity.toOwnProductOrNull(): OwnProduct? {
    val nutrients = nutrientsOrNull(kcalTenths, proteinDg, fatDg, carbsDg) ?: return null
    return OwnProduct(
        id = id,
        name = name,
        nutrients = nutrients,
        archived = archived,
        brand = cleanBrand(brand),
    )
}

private fun FoodDishEntity.toDishOrNull(parts: List<FoodDishPartEntity>): Dish? {
    if (totalWeightDg != null && totalWeightDg !in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT) {
        return null
    }
    val mapped = parts.sortedBy { it.position }.mapNotNull { part ->
        val nutrients = nutrientsOrNull(part.kcalTenths, part.proteinDg, part.fatDg, part.carbsDg)
            ?: return@mapNotNull null
        if (part.amountDg !in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT) return@mapNotNull null
        DishPart(
            foodRef = part.foodRef,
            name = part.name,
            amount = part.amountDg,
            nutrients = nutrients,
            unit = unitFromStored(part.unit),
        )
    }
    if (mapped.isEmpty()) return null
    return Dish(
        id = id,
        name = name,
        totalWeight = totalWeightDg,
        parts = mapped,
        archived = archived,
        servings = cleanServings(servings),
    )
}

private fun FoodEntryEntity.toLogEntryOrNull(): FoodLogEntry? {
    if (kcalTenths != null && totalKcalTenths != null) return null
    val storedKind = storedMealKind(mealKind)
    if (kcalTenths != null) {
        val grams = amountDg ?: return null
        if (grams !in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT) return null
        val nutrients = nutrientsOrNull(kcalTenths, proteinDg, fatDg, carbsDg) ?: return null
        val storedUnit = unitFromStored(unit)
        val storedUnitAmount = cleanUnitAmount(storedUnit, unitAmountDg)
        return FoodLogEntry(
            id = id,
            day = LocalDate.fromEpochDays(day),
            meal = meal,
            position = position,
            foodRef = foodRef,
            name = name,
            state = state,
            amount = grams,
            nutrients = nutrients,
            totals = null,
            createdAt = createdAt,
            unit = storedUnit,
            unitAmount = storedUnitAmount,
            unitWeighted = if (storedUnitAmount != null) unitWeighted else true,
            mealKind = storedKind,
        )
    }
    val totalKcal = totalKcalTenths ?: return null
    val totals = totalsOrNull(totalKcal, totalProteinDg, totalFatDg, totalCarbsDg) ?: return null
    return FoodLogEntry(
        id = id,
        day = LocalDate.fromEpochDays(day),
        meal = meal,
        position = position,
        foodRef = foodRef,
        name = name,
        state = state,
        amount = null,
        nutrients = null,
        totals = totals,
        createdAt = createdAt,
        mealKind = storedKind,
    )
}

private fun FoodLogEntry.toEntity(): FoodEntryEntity {
    val totals = totals
    return if (totals != null) {
        require(amount == null) { "A numbers entry has no amount" }
        FoodEntryEntity(
            id = id,
            day = day.toEpochDays().toInt(),
            meal = meal,
            position = position,
            foodRef = foodRef,
            name = name,
            createdAt = createdAt,
            state = state,
            totalKcalTenths = totals.kcal,
            totalProteinDg = totals.protein,
            totalFatDg = totals.fat,
            totalCarbsDg = totals.carbs,
            mealKind = mealKind?.name,
        )
    } else {
        val nutrients = requireNotNull(nutrients) { "A food entry needs nutrients or totals" }
        val grams = requireNotNull(amount) { "A food entry with nutrients needs an amount" }
        val cleanUnit = cleanUnitAmount(unit, unitAmount)
        FoodEntryEntity(
            id = id,
            day = day.toEpochDays().toInt(),
            meal = meal,
            position = position,
            foodRef = foodRef,
            name = name,
            createdAt = createdAt,
            state = state,
            amountDg = grams,
            kcalTenths = nutrients.kcal,
            proteinDg = nutrients.protein,
            fatDg = nutrients.fat,
            carbsDg = nutrients.carbs,
            mealKind = mealKind?.name,
            unit = unitToStored(unit),
            unitAmountDg = cleanUnit,
            unitWeighted = if (cleanUnit != null) unitWeighted else true,
        )
    }
}

private fun unitToStored(unit: FoodUnitKind?): String? =
    unit?.takeIf { it != FoodUnitKind.GRAM }?.name

private fun unitFromStored(text: String?): FoodUnitKind? {
    if (text == null) return null
    val kind = FoodUnitKind.entries.firstOrNull { it.name == text } ?: return null
    return kind.takeIf { it != FoodUnitKind.GRAM }
}

/** Only a dish part or the whole dish keeps the weight of one unit; a wrong value reads as null. */
private fun cleanUnitAmount(unit: FoodUnitKind?, amount: Int?): Int? {
    if (unit != FoodUnitKind.PART && unit != FoodUnitKind.WHOLE) return null
    return amount?.takeIf { it in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT }
}

private fun cleanServings(servings: Int?): Int? =
    servings?.takeIf { it in FoodLimits.MIN_SERVINGS..FoodLimits.MAX_SERVINGS }

private fun FoodDayEntity.toSavedDay(): SavedDay? {
    if (!saved) return null
    val name = savedName ?: return SavedDay.NoNorm
    val color = savedColor ?: return SavedDay.NoNorm
    val protein = savedProteinG ?: return SavedDay.NoNorm
    val fat = savedFatG ?: return SavedDay.NoNorm
    val carbs = savedCarbsG ?: return SavedDay.NoNorm
    val macros = runCatching { Macros(protein, fat, carbs) }.getOrNull() ?: return SavedDay.NoNorm
    return SavedDay.WithNorm(SavedNorm(name = name, color = color, macros = macros))
}

private fun OwnProduct.toProductEntity(id: String, updatedAt: Long): FoodProductEntity {
    return FoodProductEntity(
        id = id,
        name = cleanName(name),
        kcalTenths = nutrients.kcal,
        proteinDg = nutrients.protein,
        fatDg = nutrients.fat,
        carbsDg = nutrients.carbs,
        archived = archived,
        brand = cleanBrand(brand),
        updatedAt = updatedAt,
    )
}

private fun cleanBrand(brand: String?): String? =
    brand?.trim()?.takeIf { it.isNotEmpty() }

private fun Dish.requireWeightFits() {
    val coreParts = parts.map { CoreDishPart(it.nutrients, it.amount) }
    require(dishWeightFits(coreParts, totalWeight)) {
        "The dish gives nutrients above the limits for 100 g"
    }
}

private fun Dish.toEntities(id: String, updatedAt: Long): Pair<FoodDishEntity, List<FoodDishPartEntity>> {
    totalWeight?.let { requireFoodAmount(it) }
    require(parts.isNotEmpty()) { "A dish needs at least one part" }
    val partEntities = parts.mapIndexed { index, part ->
        require(part.foodRef.isNotBlank()) { "A dish part needs a food reference" }
        require(!part.foodRef.startsWith(DISH_PREFIX)) {
            "A dish is made of products only: ${part.foodRef}"
        }
        requireFoodAmount(part.amount)
        FoodDishPartEntity(
            dishId = id,
            position = index,
            foodRef = part.foodRef,
            name = cleanName(part.name),
            amountDg = part.amount,
            kcalTenths = part.nutrients.kcal,
            proteinDg = part.nutrients.protein,
            fatDg = part.nutrients.fat,
            carbsDg = part.nutrients.carbs,
            unit = unitToStored(part.unit),
        )
    }
    val entity = FoodDishEntity(
        id = id,
        name = cleanName(name),
        totalWeightDg = totalWeight,
        servings = cleanServings(servings),
        archived = archived,
        updatedAt = updatedAt,
    )
    return entity to partEntities
}

private const val DAYS_7 = 7
private const val DAYS_30 = 30

private fun periodFrom(recalculate: Recalculate, todayEpoch: Int): Int? = when (recalculate) {
    Recalculate.NOT, Recalculate.ALL -> null
    Recalculate.DAYS7 -> todayEpoch - (DAYS_7 - 1)
    Recalculate.DAYS30 -> todayEpoch - (DAYS_30 - 1)
}
