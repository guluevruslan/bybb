package io.github.guluevruslan.bybb.ui.picker

import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.search.ExerciseSearch

fun pickerIds(
    search: ExerciseSearch,
    query: String,
    section: CatalogSection,
    group: PickerGroup,
): List<String> {
    if (query.any { it.isLetterOrDigit() }) {
        return search.search(query)
    }
    return Catalog.all
        .filter { item ->
            item.section == section &&
                (section != CatalogSection.EXERCISE ||
                    group.muscle == null ||
                    item.group == group.muscle)
        }
        .map { it.id }
}
