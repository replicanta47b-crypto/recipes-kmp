package com.example.restapi.data.recipes

import com.example.restapi.data.network.ApiConfig
import com.example.restapi.data.network.safeCall
import com.example.restapi.domain.common.AppError
import com.example.restapi.domain.common.AppResult
import com.example.restapi.domain.common.map
import com.example.restapi.domain.recipes.Recipe
import com.example.restapi.domain.recipes.RecipeFacets
import com.example.restapi.domain.recipes.RecipePage
import com.example.restapi.domain.recipes.RecipeRepository
import com.example.restapi.domain.recipes.RecipeSort
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter

internal class RecipeRepositoryImpl(private val client: HttpClient) : RecipeRepository {

    /** `limit` and `skip` are the paging parameters of dummyjson; the response also tells the `total`. */
    override suspend fun getRecipesPage(query: String, sort: RecipeSort, limit: Int, skip: Int): AppResult<RecipePage> {
        val text = query.trim()
        val path = if (text.isEmpty()) ApiConfig.RECIPES_PATH else "${ApiConfig.RECIPES_PATH}/search"
        return client.safeCall<RecipesResponseDto>(httpError = { AppError.Server(it) }) {
            get(path) {
                if (text.isNotEmpty()) parameter("q", text)
                parameter("limit", limit)
                parameter("skip", skip)
                when (sort) {
                    RecipeSort.Default -> Unit
                    RecipeSort.Rating -> { parameter("sortBy", "rating"); parameter("order", "desc") }
                    RecipeSort.Quickest -> { parameter("sortBy", "prepTimeMinutes"); parameter("order", "asc") }
                    RecipeSort.Lightest -> { parameter("sortBy", "caloriesPerServing"); parameter("order", "asc") }
                }
            }
        }.map { response -> RecipePage(response.recipes.map { it.toDomain() }, response.total, response.skip) }
    }

    override suspend fun getFacets(): AppResult<RecipeFacets> =
        client.safeCall<RecipeFacetsResponseDto>(httpError = { AppError.Server(it) }) {
            // The catalogue is small (50 recipes) and only three short fields are requested.
            get(ApiConfig.RECIPES_PATH) {
                parameter("limit", 0)
                parameter("select", "cuisine,mealType,difficulty")
            }
        }.map { response ->
            RecipeFacets(
                mealTypes = response.recipes.flatMap { it.mealType }.distinct(),
                cuisines = response.recipes.map { it.cuisine }.filter { it.isNotEmpty() }.distinct().sorted(),
                difficulties = response.recipes.map { it.difficulty }.filter { it.isNotEmpty() }.distinct(),
            )
        }

    override suspend fun getRecipe(id: Int): AppResult<Recipe> =
        client.safeCall<RecipeDto>(httpError = { AppError.Server(it) }) {
            get("${ApiConfig.RECIPES_PATH}/$id")
        }.map { it.toDomain() }
}
