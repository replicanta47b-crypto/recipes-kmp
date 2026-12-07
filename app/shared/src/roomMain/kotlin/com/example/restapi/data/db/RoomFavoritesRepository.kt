package com.example.restapi.data.db

import com.example.restapi.domain.favorites.FavoritesRepository
import com.example.restapi.domain.favorites.SavedRecipe
import com.example.restapi.domain.recipes.Recipe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

internal class RoomFavoritesRepository(database: RecipeDatabase) : FavoritesRepository {

    private val dao = database.recipeDao()

    override fun observeSavedIds(): Flow<Set<Int>> = dao.observeIds().map { it.toSet() }

    /** Both relation queries are joined by the id of the recipe. */
    override fun observeSaved(): Flow<List<SavedRecipe>> =
        combine(dao.observeRecipeWithDetails(), dao.observeRecipeWithIngredients()) { withDetails, withIngredients ->
            val ingredientsById = withIngredients.associate { it.recipe.id to it.ingredients.sortedBy { ingredient -> ingredient.position } }
            withDetails.map { (recipe, details) ->
                SavedRecipe(
                    id = recipe.id,
                    name = recipe.name,
                    cuisine = recipe.cuisine,
                    image = recipe.image,
                    rating = recipe.rating,
                    difficulty = recipe.difficulty,
                    servings = details?.servings ?: 0,
                    prepTimeMinutes = details?.prepTimeMinutes ?: 0,
                    cookTimeMinutes = details?.cookTimeMinutes ?: 0,
                    caloriesPerServing = details?.caloriesPerServing ?: 0,
                    ingredients = ingredientsById[recipe.id].orEmpty().map { it.fullText() },
                )
            }
        }

    override suspend fun toggle(recipe: Recipe) {
        if (dao.count(recipe.id) > 0) {
            dao.deleteById(recipe.id)
        } else {
            dao.save(
                recipe = RecipeEntity(recipe.id, recipe.name, recipe.cuisine, recipe.image, recipe.rating, recipe.difficulty),
                details = RecipeDetailsEntity(
                    recipeId = recipe.id,
                    servings = recipe.servings,
                    prepTimeMinutes = recipe.prepTimeMinutes,
                    cookTimeMinutes = recipe.cookTimeMinutes,
                    caloriesPerServing = recipe.caloriesPerServing,
                ),
                ingredients = recipe.ingredients.mapIndexed { index, text ->
                    splitIngredient(text).let { (name, note) -> IngredientEntity(recipeId = recipe.id, position = index, name = name, note = note) }
                },
            )
        }
    }

    override suspend fun remove(id: Int) = dao.deleteById(id)
}

/** "Fresh mozzarella cheese, sliced" -> ("Fresh mozzarella cheese", "sliced"). The same rule as MIGRATION_3_4. */
internal fun splitIngredient(text: String): Pair<String, String> {
    val comma = text.indexOf(',')
    return if (comma < 0) text to "" else text.substring(0, comma).trim() to text.substring(comma + 1).trim()
}

internal fun IngredientEntity.fullText(): String = if (note.isEmpty()) name else "$name, $note"
