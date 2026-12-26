package io.github.guluevruslan.bybb.core.intake

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CommonSupplementsTest {
    @Test
    fun commonListHasAllItems() {
        assertEquals(20, COMMON_SUPPLEMENTS.size)
        assertEquals(20, COMMON_SUPPLEMENTS.map { it.id }.toSet().size)
        val byId = COMMON_SUPPLEMENTS.associateBy { it.id }
        assertEquals(CommonSupplement("vitamin_d3", "Витамин D3", "Vitamin D3", DoseUnit.CAPSULE), byId["vitamin_d3"])
        assertEquals(CommonSupplement("omega_3", "Омега-3", "Omega-3", DoseUnit.CAPSULE), byId["omega_3"])
        assertEquals(CommonSupplement("creatine", "Креатин", "Creatine", DoseUnit.G), byId["creatine"])
        assertEquals(CommonSupplement("melatonin", "Мелатонин", "Melatonin", DoseUnit.TABLET), byId["melatonin"])
        assertEquals(
            CommonSupplement("coenzyme_q10", "Коэнзим Q10", "Coenzyme Q10", DoseUnit.CAPSULE),
            byId["coenzyme_q10"],
        )
        assertEquals(
            CommonSupplement("b_complex", "Комплекс витаминов B", "B complex", DoseUnit.CAPSULE),
            byId["b_complex"],
        )
    }

    @Test
    fun emptyQueryGivesNothing() {
        assertEquals(emptyList(), searchSupplements("", "ru"))
        assertEquals(emptyList(), searchSupplements("  ,.", "en"))
    }

    @Test
    fun searchMatchesWordsAndRanks() {
        val ru = searchSupplements("витамин", "ru")
        assertEquals(
            listOf(
                "Витамин C",
                "Витамин D3",
                "Витамин K2",
                "Витамин B12",
                "Комплекс витаминов B",
            ),
            ru.map { it.ru },
        )
        assertEquals("vitamin_d3", searchSupplements("витамин d3", "ru").single().id)
        assertEquals("omega_3", searchSupplements("ОМЕГА", "ru").single().id)
        assertEquals("omega_3", searchSupplements("омега-3", "ru").single().id)
    }

    @Test
    fun searchUsesBothNames() {
        assertEquals(listOf("omega_3"), searchSupplements("omega", "ru").map { it.id })
        assertEquals(listOf("omega_3"), searchSupplements("омега", "en").map { it.id })
        assertEquals("Omega-3", searchSupplements("омега", "en").single().en)
        val vitamin = searchSupplements("vitamin", "en").map { it.en }
        assertEquals(listOf("Vitamin C", "Vitamin D3", "Vitamin K2", "Vitamin B12"), vitamin)
        assertTrue(searchSupplements("folic", "ru").any { it.id == "folic_acid" })
    }
}
