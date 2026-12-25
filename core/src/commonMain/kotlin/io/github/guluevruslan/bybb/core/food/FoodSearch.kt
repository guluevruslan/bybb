package io.github.guluevruslan.bybb.core.food

/**
 * Finds food among [entries] for [query].
 *
 * Every word of the query must be the beginning of a word of the name, the state or the other names.
 * Case and punctuation do not matter, 'ё' equals 'е', a decimal comma equals a point.
 * An empty query gives an empty list.
 *
 * Order: the name starts with the query; then a word of the name starts with the first word of the query;
 * then the rest. Inside a rank own food goes first, then shorter names, then alphabetical.
 */
fun searchFood(entries: List<FoodEntry>, query: String): List<FoodEntry> {
    val queryWords = foodWords(query)
    if (queryWords.isEmpty()) return emptyList()
    val queryText = queryWords.joinToString(" ")

    class Hit(val entry: FoodEntry, val rank: Int)

    val hits = mutableListOf<Hit>()
    for (entry in entries) {
        val nameWords = foodWords(entry.name)
        val allWords = foodWords(joinNonBlank(entry.name, entry.state, entry.otherNames))
        val matchesAll = queryWords.all { q -> allWords.any { it.startsWith(q) } }
        if (!matchesAll) continue
        val nameText = nameWords.joinToString(" ")
        val rank = when {
            nameText.startsWith(queryText) -> 0
            nameWords.any { it.startsWith(queryWords.first()) } -> 1
            else -> 2
        }
        hits.add(Hit(entry, rank))
    }

    return hits
        .sortedWith(
            compareBy<Hit>(
                { it.rank },
                { if (it.entry.own) 0 else 1 },
                { it.entry.name.length },
                { it.entry.name.lowercase() },
            ),
        )
        .map { it.entry }
}

private fun foodNorm(text: String): String =
    buildString(text.length) {
        for (c in text.lowercase()) append(if (c == 'ё') 'е' else c)
    }

private fun foodWordChar(c: Char): Boolean =
    c in 'a'..'z' || c in 'а'..'я' || c in '0'..'9'

internal fun foodWords(text: String): List<String> {
    val out = mutableListOf<String>()
    val current = StringBuilder()
    for (c in foodNorm(text)) {
        if (foodWordChar(c)) {
            current.append(c)
        } else if (current.isNotEmpty()) {
            out.add(current.toString())
            current.clear()
        }
    }
    if (current.isNotEmpty()) out.add(current.toString())
    return out
}
