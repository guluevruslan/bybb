package io.github.guluevruslan.bybb.core.food

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FoodBaseTest {
    private val all = FoodBase.all

    @Test
    fun parsesAllProducts() {
        assertEquals(338, all.size)
        assertEquals(338, all.map { it.key }.toSet().size)
        for (product in all) {
            assertTrue(product.nameRu.isNotBlank(), "empty Russian name: ${product.key}")
            assertTrue(product.nameEn.isNotBlank(), "empty English name: ${product.key}")
            assertEquals(
                product.stateRu == null,
                product.stateEn == null,
                "state must exist in both languages or in none: ${product.key}",
            )
            assertTrue(product.units.isNotEmpty(), "no units: ${product.key}")
            assertEquals(FoodUnitKind.GRAM, product.units.last().kind, "units must end with gram: ${product.key}")
            assertEquals(FoodUnit.GRAM_AMOUNT, product.units.last().amount, "gram must be 10: ${product.key}")
            assertEquals(
                startAmount(product.units),
                product.usualAmount,
                "usual amount is the start amount: ${product.key}",
            )
            if (product.key != "tomato-dried") {
                assertTrue(product.usualAmount >= 40, "start amount is at least 4 g: ${product.key}")
            }
            if (product.units.all { it.kind == FoodUnitKind.GRAM }) {
                assertEquals(
                    FoodLimits.DEFAULT_AMOUNT,
                    product.usualAmount,
                    "grams only starts at 100 g: ${product.key}",
                )
            }
        }
    }

    @Test
    fun groupsFollowTheDataOrder() {
        assertEquals(
            listOf(
                FoodGroup.EGGS_DAIRY,
                FoodGroup.GRAINS,
                FoodGroup.MEAT,
                FoodGroup.FISH,
                FoodGroup.VEGETABLES,
                FoodGroup.LEGUMES,
                FoodGroup.FRUIT,
                FoodGroup.NUTS,
                FoodGroup.OILS,
                FoodGroup.SUGAR,
                FoodGroup.COOKING,
                FoodGroup.DRINKS,
            ),
            FoodGroup.values().toList(),
        )
        assertEquals(FoodGroup.EGGS_DAIRY, FoodBase.find("egg")?.group)
        assertEquals(FoodGroup.DRINKS, FoodBase.find("water")?.group)
        assertEquals("Яйцо куриное", FoodBase.find("egg")?.nameRu)
        assertNull(FoodBase.find("no-such-product"))
        assertNotNull(FoodBase.find("buckwheat"))
    }

    @Test
    fun namesAreUniqueInBothLanguages() {
        assertEquals(338, all.map { it.nameRu to it.stateRu }.toSet().size)
        assertEquals(338, all.map { it.nameEn to it.stateEn }.toSet().size)
    }

    @Test
    fun onlyWaterAndSaltHaveNoCalories() {
        assertEquals(setOf("water", "salt"), all.filter { it.nutrients.kcal == 0 }.map { it.key }.toSet())
    }

    @Test
    fun energyMatchesMacros() {
        val exceptions = setOf("oat-bran", "wheat-bran", "cocoa", "lemon", "lime", "vinegar", "yeast-dry")
        for (product in all) {
            if (product.key in exceptions) continue
            val n = product.nutrients
            val kcal = n.kcal / 10.0
            val p = (n.protein ?: 0) / 10.0
            val f = (n.fat ?: 0) / 10.0
            val c = (n.carbs ?: 0) / 10.0
            val estimate = 4 * p + 9 * f + 4 * c
            val diff = abs(kcal - estimate)
            assertTrue(
                diff <= 15.0 || diff <= 0.2 * kcal,
                "energy ${product.key}: kcal=$kcal estimate=$estimate",
            )
        }
    }

    @Test
    fun parserIsStrictAndNamesTheLine() {
        val bad = "egg|Яйцо|Egg|143|12.6|9.5|0.7|piece:55"
        val error = assertFailsWith<IllegalArgumentException> { parseFoodLine(bad, FoodGroup.EGGS_DAIRY) }
        assertTrue(error.message!!.contains(bad))

        val badUnit = "egg|Яйцо|Egg|143|12.6|9.5|0.7|bucket:55|"
        val unitError = assertFailsWith<IllegalArgumentException> { parseFoodLine(badUnit, FoodGroup.EGGS_DAIRY) }
        assertTrue(unitError.message!!.contains(badUnit))

        val badNumber = "egg|Яйцо|Egg|abc|12.6|9.5|0.7|piece:55|"
        assertFailsWith<IllegalArgumentException> { parseFoodLine(badNumber, FoodGroup.EGGS_DAIRY) }

        val badState = "egg|Яйцо;варёное|Egg|143|12.6|9.5|0.7|piece:55|"
        assertFailsWith<IllegalArgumentException> { parseFoodLine(badState, FoodGroup.EGGS_DAIRY) }

        val badMacros = "egg|Яйцо|Egg|143|12.6||0.7|piece:55|"
        assertFailsWith<IllegalArgumentException> { parseFoodLine(badMacros, FoodGroup.EGGS_DAIRY) }
    }

    @Test
    fun parserReadsDecimalGramsAndAppendsGram() {
        val line = "almonds|Миндаль|Almonds|579|21.1|49.9|21.6|piece:1.2|орехи"
        val product = parseFoodLine(line, FoodGroup.NUTS)
        assertEquals(
            listOf(
                FoodUnit(FoodUnitKind.PIECE, 12),
                FoodUnit(FoodUnitKind.GRAM, 10),
            ),
            product.units,
        )
        assertEquals(120, product.usualAmount)
        assertEquals("орехи", product.words)
    }

    @Test
    fun startAmountsDifferPerProduct() {
        assertEquals(550, FoodBase.find("egg")?.usualAmount)
        assertEquals(50, FoodBase.find("oil-sunflower")?.usualAmount)
        assertEquals(1800, FoodBase.find("apple")?.usualAmount)
        assertEquals(2000, FoodBase.find("milk-25")?.usualAmount)
        assertEquals(1000, FoodBase.find("buckwheat")?.usualAmount)
        // Nuts lighter than 2 g start at ten pieces.
        assertEquals(120, FoodBase.find("almonds")?.usualAmount)
        assertEquals(140, FoodBase.find("hazelnuts")?.usualAmount)
        assertEquals(160, FoodBase.find("cashews")?.usualAmount)
        // An olive of 4 g starts at one piece.
        assertEquals(40, FoodBase.find("olives")?.usualAmount)
    }

    @Test
    fun toEntrySwitchesLanguage() {
        val product = FoodBase.find("buckwheat")!!
        val ru = product.toEntry("ru")
        assertEquals("buckwheat", ru.ref)
        assertEquals("Гречка", ru.name)
        assertEquals("варёная", ru.state)
        assertTrue(ru.otherNames.contains("Buckwheat"))
        assertTrue(ru.otherNames.contains("cooked"))
        assertTrue(ru.otherNames.contains("каша гречневая"))
        assertEquals(false, ru.own)
        assertEquals(product.nutrients, ru.nutrients)
        assertEquals(product.units, ru.units)

        val en = product.toEntry("en")
        assertEquals("Buckwheat", en.name)
        assertEquals("cooked", en.state)
        assertTrue(en.otherNames.contains("Гречка"))
        assertTrue(en.otherNames.contains("варёная"))
    }
}
