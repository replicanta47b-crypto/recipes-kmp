package com.example.restapi.domain.recipes

internal data class Recipe(
    val id: Int,
    val name: String,
    val ingredients: List<String>,
    val instructions: List<String>,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val servings: Int,
    val difficulty: String,
    val cuisine: String,
    val caloriesPerServing: Int,
    val mealTypes: List<String>,
    val image: String,
    val rating: Double,
    val reviewCount: Int,
) {
    val totalMinutes: Int get() = prepTimeMinutes + cookTimeMinutes
}

/** One page of the list plus what is needed to know whether there is more: the size of the whole list. */
internal data class RecipePage(val items: List<Recipe>, val total: Int, val skip: Int) {
    val hasMore: Boolean get() = items.isNotEmpty() && skip + items.size < total
}

/** What can be chosen in the filter drop-downs. */
internal data class RecipeFacets(
    val mealTypes: List<String> = emptyList(),
    val cuisines: List<String> = emptyList(),
    val difficulties: List<String> = emptyList(),
)

internal enum class RecipeSort { Default, Rating, Quickest, Lightest }

/** Everything the user can choose on the home screen. Empty sets mean "no restriction". */
internal data class RecipeFilter(
    val query: String = "",
    val mealTypes: Set<String> = emptySet(),
    val cuisines: Set<String> = emptySet(),
    val difficulties: Set<String> = emptySet(),
    val sort: RecipeSort = RecipeSort.Default,
) {
    /** Number of chosen options in the drop-downs (the sort order is not a filter). */
    val activeCount: Int get() = mealTypes.size + cuisines.size + difficulties.size

    val isActive: Boolean get() = activeCount > 0 || query.isNotBlank()
}

/**
 * The drop-down part of the filter (meal type, cuisine, difficulty). The server cannot combine several values,
 * so it is applied to every loaded page on the device; the text query and the sort order are sent to the server.
 */
internal fun Recipe.matchesOptions(filter: RecipeFilter): Boolean =
    (filter.mealTypes.isEmpty() || mealTypes.any { it in filter.mealTypes }) &&
        (filter.cuisines.isEmpty() || cuisine in filter.cuisines) &&
        (filter.difficulties.isEmpty() || difficulty in filter.difficulties)

/**
 * Search, multi-select filters and sorting. The query is looked for in the name, the cuisine and the
 * ingredients. Inside one group the options are alternatives (Breakfast OR Lunch), the groups are combined with AND.
 */
internal fun List<Recipe>.applyFilter(filter: RecipeFilter): List<Recipe> {
    val text = filter.query.trim()
    val matched = filter { recipe ->
        recipe.matchesOptions(filter) &&
            (text.isEmpty() ||
                recipe.name.contains(text, ignoreCase = true) ||
                recipe.cuisine.contains(text, ignoreCase = true) ||
                recipe.ingredients.any { it.contains(text, ignoreCase = true) })
    }
    return when (filter.sort) {
        RecipeSort.Default -> matched
        RecipeSort.Rating -> matched.sortedByDescending { it.rating }
        RecipeSort.Quickest -> matched.sortedBy { it.totalMinutes }
        RecipeSort.Lightest -> matched.sortedBy { it.caloriesPerServing }
    }
}
