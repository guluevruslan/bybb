package io.github.guluevruslan.bybb.core.food

/** Groups of the built-in products, in the order of the parts of [FoodData]. */
enum class FoodGroup {
    EGGS_DAIRY,
    GRAINS,
    MEAT,
    FISH,
    VEGETABLES,
    LEGUMES,
    FRUIT,
    NUTS,
    OILS,
    SUGAR,
    COOKING,
    DRINKS,
}

data class FoodProduct(
    val key: String,
    val nameRu: String,
    val stateRu: String?,
    val nameEn: String,
    val stateEn: String?,
    val group: FoodGroup,
    val nutrients: Nutrients,
    val units: List<FoodUnit>,
    val words: String,
) {
    /** The amount a food starts with: the first natural unit or 100 g when it has only grams. */
    val usualAmount: Int get() = startAmount(units)

    /** This product as an entry of the search in the given language ("ru" or "en"). */
    fun toEntry(language: String): FoodEntry {
        val ru = language == "ru"
        val name = if (ru) nameRu else nameEn
        val state = if (ru) stateRu else stateEn
        val other = joinNonBlank(
            if (ru) nameEn else nameRu,
            if (ru) stateEn else stateRu,
            words,
        )
        return FoodEntry(
            ref = key,
            name = name,
            state = state,
            otherNames = other,
            nutrients = nutrients,
            units = units,
            own = false,
        )
    }
}

/**
 * What makes a dish special in the food lists: [cookedWeight] is the given weight of
 * the cooked dish in tenths of a gram (null = not given), [weight] is W (the cooked
 * weight or the sum of the raw parts) and [servings] is the number of parts.
 */
data class DishAmounts(
    val cookedWeight: Int?,
    val weight: Int,
    val servings: Int?,
)

/** What the food search works on: a built-in product, an own product or a dish. */
data class FoodEntry(
    val ref: String,
    val name: String,
    val state: String?,
    val otherNames: String,
    val nutrients: Nutrients,
    val units: List<FoodUnit>,
    val own: Boolean,
    val dish: DishAmounts? = null,
)

internal fun joinNonBlank(vararg parts: String?): String =
    parts.filter { !it.isNullOrBlank() }.joinToString(" ")

/** Built-in products from [FoodData]. */
object FoodBase {
    private val parts = listOf(
        FoodGroup.EGGS_DAIRY to FoodData.eggsDairy,
        FoodGroup.GRAINS to FoodData.grains,
        FoodGroup.MEAT to FoodData.meat,
        FoodGroup.FISH to FoodData.fish,
        FoodGroup.VEGETABLES to FoodData.vegetables,
        FoodGroup.LEGUMES to FoodData.legumes,
        FoodGroup.FRUIT to FoodData.fruit,
        FoodGroup.NUTS to FoodData.nuts,
        FoodGroup.OILS to FoodData.oils,
        FoodGroup.SUGAR to FoodData.sugar,
        FoodGroup.COOKING to FoodData.cooking,
        FoodGroup.DRINKS to FoodData.drinks,
    )

    val all: List<FoodProduct> by lazy {
        val out = mutableListOf<FoodProduct>()
        val seen = mutableSetOf<String>()
        for ((group, text) in parts) {
            for (raw in text.lines()) {
                val line = raw.trim()
                if (line.isEmpty()) continue
                val product = parseFoodLine(line, group)
                require(seen.add(product.key)) { "Duplicate food key in line: $line" }
                out.add(product)
            }
        }
        out.toList()
    }

    private val byKey: Map<String, FoodProduct> by lazy { all.associateBy { it.key } }

    fun find(key: String): FoodProduct? = byKey[key]
}

private fun fail(line: String, reason: String): Nothing =
    throw IllegalArgumentException("Bad food line ($reason): $line")

internal fun parseFoodLine(line: String, group: FoodGroup): FoodProduct {
    val fields = line.split('|')
    if (fields.size != 9) fail(line, "expected 9 fields, got ${fields.size}")
    val key = fields[0].trim()
    if (key.isEmpty()) fail(line, "empty key")
    val (nameRu, stateRu) = parseNameState(fields[1], line)
    val (nameEn, stateEn) = parseNameState(fields[2], line)
    if ((stateRu == null) != (stateEn == null)) fail(line, "state must exist in both languages or in none")
    val kcal = parseTenths(fields[3], line)
    val protein = parseTenths(fields[4], line)
    val fat = parseTenths(fields[5], line)
    val carbs = parseTenths(fields[6], line)
    val nutrients = try {
        Nutrients(kcal, protein, fat, carbs)
    } catch (e: IllegalArgumentException) {
        fail(line, e.message ?: "bad nutrients")
    }
    val units = parseUnits(fields[7], line)
    val words = fields[8].trim()
    return FoodProduct(
        key = key,
        nameRu = nameRu,
        stateRu = stateRu,
        nameEn = nameEn,
        stateEn = stateEn,
        group = group,
        nutrients = nutrients,
        units = units,
        words = words,
    )
}

private fun parseNameState(raw: String, line: String): Pair<String, String?> {
    val parts = raw.split(';')
    if (parts.size > 2) fail(line, "more than one state")
    val name = parts[0].trim()
    if (name.isEmpty()) fail(line, "empty name")
    val state = if (parts.size == 2) {
        val s = parts[1].trim()
        if (s.isEmpty()) fail(line, "empty state")
        s
    } else {
        null
    }
    return name to state
}

/** Parses a non-negative decimal with at most one fractional digit into tenths. */
private fun parseTenths(raw: String, line: String): Int {
    val text = raw.trim()
    if (text.isEmpty()) fail(line, "empty number")
    val parts = text.split('.')
    if (parts.size > 2) fail(line, "bad number '$text'")
    val whole = parts[0].toIntOrNull() ?: fail(line, "bad number '$text'")
    val fraction = if (parts.size == 2) {
        val f = parts[1]
        if (f.length != 1 || f[0] !in '0'..'9') fail(line, "bad number '$text'")
        f[0] - '0'
    } else {
        0
    }
    if (whole < 0) fail(line, "negative number '$text'")
    return whole * 10 + fraction
}

private fun parseUnits(raw: String, line: String): List<FoodUnit> {
    val result = mutableListOf<FoodUnit>()
    val kinds = mutableSetOf<FoodUnitKind>()
    for (part in raw.split(';')) {
        val text = part.trim()
        if (text.isEmpty()) fail(line, "empty unit")
        val pieces = text.split(':')
        if (pieces.size != 2) fail(line, "bad unit '$text'")
        val kind = when (pieces[0].trim()) {
            "piece" -> FoodUnitKind.PIECE
            "slice" -> FoodUnitKind.SLICE
            "tbsp" -> FoodUnitKind.TABLESPOON
            "tsp" -> FoodUnitKind.TEASPOON
            "glass" -> FoodUnitKind.GLASS
            "cup" -> FoodUnitKind.CUP
            "gram" -> FoodUnitKind.GRAM
            else -> fail(line, "unknown unit '${pieces[0]}'")
        }
        if (!kinds.add(kind)) fail(line, "duplicate unit '${pieces[0]}'")
        val amount = parseTenths(pieces[1], line)
        val unit = try {
            FoodUnit(kind, amount)
        } catch (e: IllegalArgumentException) {
            fail(line, e.message ?: "bad unit")
        }
        result.add(unit)
    }
    if (result.isEmpty()) fail(line, "no units")
    if (result.last().kind != FoodUnitKind.GRAM) result.add(FoodUnit.GRAM)
    return result
}
