package com.example.restapi.domain.recipes

import com.example.restapi.domain.common.AppResult

internal interface RecipeRepository {
    /** One page of recipes. [skip] is the number of recipes before the page; [query] blank means "everything". */
    suspend fun getRecipesPage(query: String, sort: RecipeSort, limit: Int, skip: Int): AppResult<RecipePage>

    /** Values for the filter drop-downs, taken from the whole catalogue. */
    suspend fun getFacets(): AppResult<RecipeFacets>

    suspend fun getRecipe(id: Int): AppResult<Recipe>
}

internal class GetRecipesPageUseCase(private val repository: RecipeRepository) {
    suspend operator fun invoke(query: String, sort: RecipeSort, limit: Int, skip: Int): AppResult<RecipePage> =
        repository.getRecipesPage(query, sort, limit, skip)
}

internal class GetRecipeFacetsUseCase(private val repository: RecipeRepository) {
    suspend operator fun invoke(): AppResult<RecipeFacets> = repository.getFacets()
}

internal class GetRecipeUseCase(private val repository: RecipeRepository) {
    suspend operator fun invoke(id: Int): AppResult<Recipe> = repository.getRecipe(id)
}
