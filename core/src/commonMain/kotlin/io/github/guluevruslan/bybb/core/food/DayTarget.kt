package io.github.guluevruslan.bybb.core.food

import kotlinx.datetime.LocalDate

/** The norm of a past day as it was on that day. */
data class SavedNorm(
    val name: String,
    val color: Int,
    val macros: Macros,
)

/** The norm saved for a past day: a snapshot, or no norm at all. */
sealed interface SavedDay {
    data object NoNorm : SavedDay
    data class WithNorm(val norm: SavedNorm) : SavedDay
}

/** The user's choice of the norm for one day. */
sealed interface DayChoice {
    data object WithoutNorm : DayChoice
    data class Norm(val id: String) : DayChoice
}

/** The norm that counts on a day. [normId] is null for a saved snapshot. */
data class DayTarget(
    val normId: String?,
    val name: String,
    val color: Int,
    val macros: Macros,
)

/**
 * What counts on [day].
 *
 * A past day with a saved state always keeps it: [SavedDay.NoNorm] means no norm, and
 * [SavedDay.WithNorm] gives its snapshot. Otherwise the user's [choice] for this day
 * wins. Then, when [counting] is on, the day belongs to its owner. Otherwise there is
 * no norm.
 */
fun resolveDay(
    day: LocalDate,
    today: LocalDate,
    choice: DayChoice?,
    saved: SavedDay?,
    norms: List<Norm>,
    isTraining: (LocalDate) -> Boolean,
    counting: Boolean,
): DayTarget? {
    if (day < today && saved != null) {
        return when (saved) {
            SavedDay.NoNorm -> null
            is SavedDay.WithNorm -> DayTarget(
                normId = null,
                name = saved.norm.name,
                color = saved.norm.color,
                macros = saved.norm.macros,
            )
        }
    }
    when (choice) {
        DayChoice.WithoutNorm -> return null
        is DayChoice.Norm -> {
            val norm = norms.firstOrNull { it.id == choice.id }
            if (norm != null) return norm.toTarget()
        }
        null -> Unit
    }
    if (counting) {
        val owner = ownerOf(norms, day, isTraining)
        if (owner != null) return owner.toTarget()
    }
    return null
}

private fun Norm.toTarget(): DayTarget = DayTarget(
    normId = id,
    name = name,
    color = color,
    macros = macros,
)
