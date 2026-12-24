package io.github.guluevruslan.bybb.core.search

import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup

data class SearchEntry(
    val id: String,
    val names: List<String>,
    val synonyms: List<String>,
    val group: MuscleGroup?,
    val section: CatalogSection = CatalogSection.EXERCISE,
)

class ExerciseSearch(entries: List<SearchEntry>) {
    private class Prepared(val entry: SearchEntry, val words: List<String>)

    private val items: List<Prepared> = entries.map {
        Prepared(it, words((it.names + it.synonyms).joinToString(" ")))
    }

    fun search(
        query: String,
        group: MuscleGroup? = null,
        section: CatalogSection? = null,
    ): List<String> {
        val hits = find(query, group, section)
        if (hits.isNotEmpty()) return hits
        return find(flip(query), group, section)
    }

    private fun find(query: String, group: MuscleGroup?, section: CatalogSection?): List<String> {
        val queryWords = words(query)
        return items
            .asSequence()
            .filter { group == null || it.entry.group == group }
            .filter { section == null || it.entry.section == section }
            .map { it to score(queryWords, it.words) }
            .filter { it.second < NO_MATCH }
            .sortedBy { it.second }
            .map { it.first.entry.id }
            .toList()
    }

    private fun score(queryWords: List<String>, entryWords: List<String>): Int {
        if (queryWords.isEmpty()) return 0
        if (entryWords.isEmpty()) return NO_MATCH
        var total = 0
        for (q in queryWords) {
            var best = NO_MATCH
            for (w in entryWords) {
                val d = near(q, w)
                if (d < best) best = d
            }
            total += best
        }
        return total
    }

    private fun near(q: String, w: String): Int {
        if (w.startsWith(q)) return 0
        if (q.length > 2 && w.contains(q)) return 1
        val max = when {
            q.length >= 7 -> 2
            q.length >= 4 -> 1
            else -> 0
        }
        if (max == 0) return NO_MATCH
        var best = Int.MAX_VALUE
        for (n in -1..1) {
            val len = (q.length + n).coerceAtLeast(0)
            val d = dist(q, w.take(len))
            if (d < best) best = d
        }
        return if (best <= max) 1 + best else NO_MATCH
    }

    private fun dist(a: String, b: String): Int {
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (k in 0..b.length) d[0][k] = k
        for (i in 1..a.length) {
            for (k in 1..b.length) {
                val cost = if (a[i - 1] == b[k - 1]) 0 else 1
                var v = minOf(d[i - 1][k] + 1, d[i][k - 1] + 1, d[i - 1][k - 1] + cost)
                if (i > 1 && k > 1 && a[i - 1] == b[k - 2] && a[i - 2] == b[k - 1]) {
                    v = minOf(v, d[i - 2][k - 2] + 1)
                }
                d[i][k] = v
            }
        }
        return d[a.length][b.length]
    }

    private companion object {
        const val NO_MATCH = 99
        const val EN = "qwertyuiop[]asdfghjkl;'zxcvbnm,."
        const val RU = "йцукенгшщзхъфывапролджэячсмитьбю"

        fun norm(x: String): String = x.lowercase().replace('ё', 'е')

        fun isWordChar(c: Char): Boolean =
            c in 'a'..'z' || c in 'а'..'я' || c in '0'..'9'

        fun words(x: String): List<String> {
            val out = mutableListOf<String>()
            val cur = StringBuilder()
            for (c in norm(x)) {
                if (isWordChar(c)) {
                    cur.append(c)
                } else if (cur.isNotEmpty()) {
                    out.add(cur.toString())
                    cur.clear()
                }
            }
            if (cur.isNotEmpty()) out.add(cur.toString())
            return out
        }

        fun flip(x: String): String = buildString {
            for (c in norm(x)) {
                val en = EN.indexOf(c)
                val ru = RU.indexOf(c)
                when {
                    en >= 0 -> append(RU[en])
                    ru >= 0 -> append(EN[ru])
                    else -> append(c)
                }
            }
        }
    }
}
