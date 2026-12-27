package io.github.guluevruslan.bybb.ui.common

/** Picks the Russian form of a word for [count]: 1 день, 2 дня, 5 дней. */
internal fun russianPlural(count: Int, one: String, few: String, many: String): String {
    val lastTwo = count % 100
    val last = count % 10
    return when {
        lastTwo in 11..14 -> many
        last == 1 -> one
        last in 2..4 -> few
        else -> many
    }
}
