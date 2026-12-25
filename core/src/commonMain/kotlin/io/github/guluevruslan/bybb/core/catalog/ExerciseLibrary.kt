package io.github.guluevruslan.bybb.core.catalog

import io.github.guluevruslan.bybb.core.search.ExerciseSearch
import io.github.guluevruslan.bybb.core.search.SearchEntry

class ExerciseLibrary(own: List<CatalogExercise> = emptyList()) {
    private val ownEntries: List<CatalogExercise> = own.filter { Catalog.byId(it.id) == null }

    val all: List<CatalogExercise> = ownEntries + Catalog.all

    private val entriesById: Map<String, CatalogExercise> = all.associateBy { it.id }

    fun byId(id: String): CatalogExercise? = entriesById[id]

    val search: ExerciseSearch by lazy {
        ExerciseSearch(
            all.map { item ->
                SearchEntry(
                    id = item.id,
                    names = if (item.own) listOf(item.nameEn) else listOf(item.nameRu, item.nameEn),
                    synonyms = (item.synonyms + item.group?.searchSynonyms.orEmpty()).distinct(),
                    group = item.group,
                    section = item.section,
                )
            },
        )
    }
}
