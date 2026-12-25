package io.github.guluevruslan.bybb.core.model

enum class MuscleGroup(
    val searchSynonyms: List<String>,
) {
    BACK(listOf("спина", "back")),
    CHEST(listOf("грудь", "chest")),
    LEGS(listOf("ноги", "legs")),
    GLUTES(listOf("ягодицы", "ягодичные", "попа", "glutes", "butt")),
    SHOULDERS(listOf("плечи", "shoulders")),
    ARMS(listOf("руки", "arms")),
    ABS(listOf("пресс", "abs")),
    CARDIO(listOf("кардио", "cardio")),
}

enum class SetKind {
    WEIGHT_REPS,
    REPS,
    TIME,
    DISTANCE_TIME,
}

enum class CatalogSection {
    EXERCISE,
    ACTIVITY,
}

data class SetValues(
    val weightGrams: Int? = null,
    val reps: Int? = null,
    val seconds: Int? = null,
    val meters: Int? = null,
) {
    fun isValid(kind: SetKind): Boolean = when (kind) {
        SetKind.WEIGHT_REPS -> weightGrams.inRange(0, MAX_WEIGHT_GRAMS) && reps.inRange(1, MAX_REPS)
        SetKind.REPS -> reps.inRange(1, MAX_REPS)
        SetKind.TIME -> seconds.inRange(1, MAX_SECONDS)
        SetKind.DISTANCE_TIME ->
            seconds.inRange(1, MAX_SECONDS) && meters.inRange(1, MAX_METERS)
    }

    companion object {
        const val MAX_WEIGHT_GRAMS = 1_000_000
        const val MAX_REPS = 1000
        const val MAX_SECONDS = 86_400
        const val MAX_METERS = 1_000_000

        private fun Int?.inRange(min: Int, max: Int): Boolean = this != null && this in min..max
    }
}
