package io.github.guluevruslan.bybb.core.catalog

data class ExerciseGuide(
    val musclesEn: String,
    val musclesRu: String,
    val stepsEn: List<String>,
    val stepsRu: List<String>,
) {
    fun muscles(language: String): String = if (language == "ru") musclesRu else musclesEn

    fun steps(language: String): List<String> = if (language == "ru") stepsRu else stepsEn
}

object ExerciseGuides {
    private val guides: Map<String, ExerciseGuide> = Catalog.entries
        .mapNotNull { entry -> entry.guide?.let { entry.exercise.id to it } }
        .toMap()

    fun byId(id: String): ExerciseGuide? = guides[id]
}
