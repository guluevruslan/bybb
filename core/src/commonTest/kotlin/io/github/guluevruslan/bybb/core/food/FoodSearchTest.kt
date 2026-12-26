package io.github.guluevruslan.bybb.core.food

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FoodSearchTest {
    private val ruEntries = FoodBase.all.map { it.toEntry("ru") }
    private val enEntries = FoodBase.all.map { it.toEntry("en") }

    private fun refs(entries: List<FoodEntry>, query: String) = searchFood(entries, query).map { it.ref }

    @Test
    fun emptyQueryGivesNothing() {
        assertEquals(emptyList(), refs(ruEntries, ""))
        assertEquals(emptyList(), refs(ruEntries, "   "))
        assertEquals(emptyList(), refs(ruEntries, ",."))
    }

    @Test
    fun rawAndCookedAreSeparate() {
        val raw = refs(ruEntries, "сырое")
        assertTrue("chicken-thigh-raw" in raw)
        assertTrue("chicken-thigh" !in raw)
        val boiled = refs(ruEntries, "варёное")
        assertTrue("egg-boiled" in boiled)
        assertTrue("millet" in boiled)
        assertTrue("egg" !in boiled)
    }

    @Test
    fun commonQueries() {
        val apple = refs(ruEntries, "ябл")
        assertEquals("apple", apple.first())
        assertTrue("juice-apple" in apple)
        assertTrue("dried-apples" in apple)

        val buckwheat = refs(ruEntries, "греч")
        assertEquals("buckwheat-dry", buckwheat.first())
        assertTrue("buckwheat" in buckwheat)
        assertTrue("soba" in buckwheat)

        // The English name is in other names, so it is found in the Russian interface too.
        val english = refs(ruEntries, "buckwheat")
        assertTrue("buckwheat" in english)
        assertTrue("buckwheat-dry" in english)

        assertTrue("apple" in refs(enEntries, "apple"))
        assertTrue("apple" in refs(enEntries, "ябл"))
    }

    @Test
    fun multiWordQueryNeedsAllWords() {
        assertEquals(listOf("curd-5"), refs(ruEntries, "творог 5"))
        val first = refs(ruEntries, "куриное сырое")
        val second = refs(ruEntries, "сырое куриное")
        assertEquals(first.toSet(), second.toSet())
        assertTrue("chicken-thigh-raw" in first)
        assertEquals(emptyList(), refs(ruEntries, "творог 95"))
    }

    @Test
    fun yoEqualsYeAndCommaEqualsPoint() {
        assertEquals(refs(ruEntries, "мед"), refs(ruEntries, "мёд"))
        assertTrue("honey" in refs(ruEntries, "мед"))
        assertEquals(refs(ruEntries, "2,5"), refs(ruEntries, "2.5"))
        val milk = refs(ruEntries, "2,5")
        assertTrue("milk-25" in milk)
        assertTrue("kefir-25" in milk)
    }

    @Test
    fun punctuationAndCaseDoNotMatter() {
        assertEquals(refs(ruEntries, "гречка варёная"), refs(ruEntries, "  ГРЕЧКА,  ВАРЁНАЯ! "))
        assertEquals(listOf("egg-boiled"), refs(ruEntries, "яйцо варёное"))
    }

    @Test
    fun ownFoodGoesFirstInsideRank() {
        val own = FoodEntry(
            ref = "own-apple",
            name = "Яблоко своё",
            state = null,
            otherNames = "",
            nutrients = Nutrients(500, 10, 10, 100),
            units = listOf(FoodUnit.GRAM),
            own = true,
        )
        val result = refs(ruEntries + own, "ябл")
        assertEquals("own-apple", result.first())
        assertEquals("apple", result[1])
    }

    @Test
    fun rankingPutsPrefixOfNameFirst() {
        val entries = listOf(
            FoodEntry("word", "Каша гречневая", null, "", Nutrients(1000), listOf(FoodUnit.GRAM), false),
            FoodEntry("prefix", "Гречка", null, "", Nutrients(1000), listOf(FoodUnit.GRAM), false),
            FoodEntry("other", "Крупа", null, "гречневая", Nutrients(1000), listOf(FoodUnit.GRAM), false),
        )
        assertEquals(listOf("prefix", "word", "other"), refs(entries, "греч"))
    }

    @Test
    fun findsCookingProducts() {
        assertTrue("tomato-paste" in refs(ruEntries, "томатная паста"))
        val tomato = refs(ruEntries, "томат")
        assertTrue(tomato.size > 1)
        assertTrue("tomato-paste" in tomato)
        assertTrue("tomato-dried" in tomato)
        assertTrue("ketchup" in tomato)
        assertTrue("milk-condensed" in refs(ruEntries, "сгущёнка"))
        val cucumbers = refs(ruEntries, "огурцы")
        assertTrue("cucumber" in cucumbers)
        assertTrue("cucumber-pickled" in cucumbers)
        assertTrue("tomato-paste" in refs(enEntries, "paste"))
    }

    @Test
    fun brandIsSearchedLikeAnyOtherWord() {
        val heinz = FoodEntry(
            ref = "own:1",
            name = "Кетчуп",
            state = "Heinz",
            otherNames = "",
            nutrients = Nutrients(1010, 10, 1, 274),
            units = listOf(FoodUnit.GRAM),
            own = true,
        )
        val makheev = FoodEntry(
            ref = "own:2",
            name = "Кетчуп",
            state = "Махеевъ",
            otherNames = "",
            nutrients = Nutrients(850, 8, 0, 220),
            units = listOf(FoodUnit.GRAM),
            own = true,
        )
        val entries = ruEntries + heinz + makheev

        // Found by the brand alone and at the beginning of its word.
        assertEquals(listOf("own:1"), refs(entries, "heinz"))
        assertEquals(listOf("own:1"), refs(entries, "HEI"))
        // Name and brand in any order.
        assertEquals(refs(entries, "кетчуп heinz"), refs(entries, "heinz кетчуп"))
        assertEquals(listOf("own:1"), refs(entries, "кетчуп heinz"))
        // All products of one brand.
        val heinzAgain = heinz.copy(ref = "own:3", name = "Соус", nutrients = Nutrients(500, 5, 1, 100))
        assertEquals(setOf("own:1", "own:3"), refs(entries + heinzAgain, "heinz").toSet())
        // Two products with the same name and different brands are both shown; the built-in ketchup follows.
        assertEquals(listOf("own:1", "own:2", "ketchup"), refs(entries, "кетчуп"))
        assertEquals(listOf("own:2"), refs(entries, "махеев"))
    }

    @Test
    fun noMatch() {
        assertEquals(emptyList(), refs(ruEntries, "xyzxyz"))
        assertEquals(emptyList(), refs(ruEntries, "ябл nonexistent"))
    }
}
