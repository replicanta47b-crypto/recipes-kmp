package com.example.restapi.domain.favorites

import com.example.restapi.domain.recipes.Recipe
import kotlinx.coroutines.flow.Flow

/** What is kept on the device about a saved recipe (the list and the saved page need no more than this). */
internal data class SavedRecipe(
    val id: Int,
    val name: String,
    val cuisine: String,
    val image: String,
    val rating: Double,
    val difficulty: String,
    val servings: Int,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val caloriesPerServing: Int,
    val ingredients: List<String>,
) {
    val totalMinutes: Int get() = prepTimeMinutes + cookTimeMinutes
}

internal fun Recipe.toSaved() = SavedRecipe(
    id = id,
    name = name,
    cuisine = cuisine,
    image = image,
    rating = rating,
    difficulty = difficulty,
    servings = servings,
    prepTimeMinutes = prepTimeMinutes,
    cookTimeMinutes = cookTimeMinutes,
    caloriesPerServing = caloriesPerServing,
    ingredients = ingredients,
)

internal interface FavoritesRepository {
    /** Ids of the saved recipes: the network list uses them to draw the heart filled or outlined. */
    fun observeSavedIds(): Flow<Set<Int>>

    /** The saved recipes with everything stored about them (the result of the SQL queries). */
    fun observeSaved(): Flow<List<SavedRecipe>>

    /** Saves the recipe, or deletes it from the database if it is saved already. */
    suspend fun toggle(recipe: Recipe)

    suspend fun remove(id: Int)
}

internal class ObserveSavedIdsUseCase(private val repository: FavoritesRepository) {
    operator fun invoke(): Flow<Set<Int>> = repository.observeSavedIds()
}

internal class ObserveSavedRecipesUseCase(private val repository: FavoritesRepository) {
    operator fun invoke(): Flow<List<SavedRecipe>> = repository.observeSaved()
}

internal class ToggleSavedRecipeUseCase(private val repository: FavoritesRepository) {
    suspend operator fun invoke(recipe: Recipe) = repository.toggle(recipe)
}

internal class RemoveSavedRecipeUseCase(private val repository: FavoritesRepository) {
    suspend operator fun invoke(id: Int) = repository.remove(id)
}
