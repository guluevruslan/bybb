package io.github.guluevruslan.bybb.ui.picker

import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.model.CatalogSection

fun pickerIds(
    library: ExerciseLibrary,
    query: String,
    section: CatalogSection,
    group: PickerGroup,
): List<String> {
    if (pickerSearching(query)) {
        return library.search.search(query)
    }
    return library.all
        .filter { item ->
            item.section == section &&
                (
                    section != CatalogSection.EXERCISE ||
                        group.muscle == null ||
                        item.group == group.muscle
                )
        }
        .map { it.id }
}
