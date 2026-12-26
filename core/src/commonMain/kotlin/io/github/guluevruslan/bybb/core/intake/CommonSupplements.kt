package io.github.guluevruslan.bybb.core.intake

import io.github.guluevruslan.bybb.core.food.foodWords

/** A common supplement offered by name only; it has no doses. */
data class CommonSupplement(
    val id: String,
    val ru: String,
    val en: String,
    val unit: DoseUnit,
)

/** The common supplements offered when adding an item. */
val COMMON_SUPPLEMENTS: List<CommonSupplement> = listOf(
    CommonSupplement("vitamin_d3", "Витамин D3", "Vitamin D3", DoseUnit.CAPSULE),
    CommonSupplement("omega_3", "Омега-3", "Omega-3", DoseUnit.CAPSULE),
    CommonSupplement("magnesium", "Магний", "Magnesium", DoseUnit.TABLET),
    CommonSupplement("iron", "Железо", "Iron", DoseUnit.TABLET),
    CommonSupplement("zinc", "Цинк", "Zinc", DoseUnit.TABLET),
    CommonSupplement("vitamin_c", "Витамин C", "Vitamin C", DoseUnit.TABLET),
    CommonSupplement("vitamin_b12", "Витамин B12", "Vitamin B12", DoseUnit.TABLET),
    CommonSupplement("creatine", "Креатин", "Creatine", DoseUnit.G),
    CommonSupplement("multivitamin", "Мультивитамины", "Multivitamin", DoseUnit.TABLET),
    CommonSupplement("calcium", "Кальций", "Calcium", DoseUnit.TABLET),
    CommonSupplement("folic_acid", "Фолиевая кислота", "Folic acid", DoseUnit.TABLET),
    CommonSupplement("vitamin_k2", "Витамин K2", "Vitamin K2", DoseUnit.CAPSULE),
    CommonSupplement("b_complex", "Комплекс витаминов B", "B complex", DoseUnit.CAPSULE),
    CommonSupplement("iodine", "Йод", "Iodine", DoseUnit.TABLET),
    CommonSupplement("selenium", "Селен", "Selenium", DoseUnit.TABLET),
    CommonSupplement("collagen", "Коллаген", "Collagen", DoseUnit.G),
    CommonSupplement("protein", "Протеин", "Protein", DoseUnit.G),
    CommonSupplement("probiotics", "Пробиотики", "Probiotics", DoseUnit.CAPSULE),
    CommonSupplement("melatonin", "Мелатонин", "Melatonin", DoseUnit.TABLET),
    CommonSupplement("coenzyme_q10", "Коэнзим Q10", "Coenzyme Q10", DoseUnit.CAPSULE),
)

/**
 * Finds common supplements for [query], with the names shown in [language] ("ru" or "en").
 *
 * Matches like the food search: every word of the query must be the beginning of a word of
 * the Russian or English name, case and punctuation do not matter, 'ё' equals 'е', and an
 * empty query gives an empty list. Order: the name starts with the query; then a word of
 * the name starts with the first word of the query; then the rest; inside a rank shorter
 * names first, then alphabetical.
 */
fun searchSupplements(query: String, language: String): List<CommonSupplement> {
    val queryWords = foodWords(query)
    if (queryWords.isEmpty()) return emptyList()
    val queryText = queryWords.joinToString(" ")
    val russian = language == "ru"

    class Hit(val entry: CommonSupplement, val name: String, val rank: Int)

    val hits = mutableListOf<Hit>()
    for (entry in COMMON_SUPPLEMENTS) {
        val name = if (russian) entry.ru else entry.en
        val nameWords = foodWords(name)
        val allWords = foodWords("${entry.ru} ${entry.en}")
        val matchesAll = queryWords.all { q -> allWords.any { it.startsWith(q) } }
        if (!matchesAll) continue
        val nameText = nameWords.joinToString(" ")
        val rank = when {
            nameText.startsWith(queryText) -> 0
            nameWords.any { it.startsWith(queryWords.first()) } -> 1
            else -> 2
        }
        hits.add(Hit(entry, name, rank))
    }
    return hits
        .sortedWith(
            compareBy<Hit>(
                { it.rank },
                { it.name.length },
                { it.name.lowercase() },
            ),
        )
        .map { it.entry }
}
