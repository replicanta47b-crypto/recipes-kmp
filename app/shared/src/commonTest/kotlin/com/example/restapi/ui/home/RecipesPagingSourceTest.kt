package com.example.restapi.ui.home

import androidx.paging.PagingSource
import com.example.restapi.domain.common.AppError
import com.example.restapi.domain.common.AppResult
import com.example.restapi.domain.recipes.GetRecipesPageUseCase
import com.example.restapi.domain.recipes.Recipe
import com.example.restapi.domain.recipes.RecipeFacets
import com.example.restapi.domain.recipes.RecipePage
import com.example.restapi.domain.recipes.RecipeRepository
import com.example.restapi.domain.recipes.RecipeSort
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

private fun testRecipe(id: Int) = Recipe(
    id = id, name = "Recipe $id", ingredients = emptyList(), instructions = emptyList(),
    prepTimeMinutes = 10, cookTimeMinutes = 10, servings = 2, difficulty = "Easy", cuisine = "Italian",
    caloriesPerServing = 200, mealTypes = listOf("Dinner"), image = "", rating = 4.0, reviewCount = 1,
)

class RecipesPagingSourceTest {

    /** A server with [total] recipes that records the last request. */
    private class FakeRepository(val total: Int, val failure: AppError? = null) : RecipeRepository {
        var lastQuery: String? = null
        var lastSort: RecipeSort? = null
        var lastLimit: Int? = null
        var lastSkip: Int? = null

        override suspend fun getRecipesPage(query: String, sort: RecipeSort, limit: Int, skip: Int): AppResult<RecipePage> {
            lastQuery = query; lastSort = sort; lastLimit = limit; lastSkip = skip
            failure?.let { return AppResult.Failure(it) }
            val ids = (skip until minOf(skip + limit, total)).toList()
            return AppResult.Success(RecipePage(ids.map { id -> testRecipe(id + 1) }, total, skip))
        }

        override suspend fun getFacets(): AppResult<RecipeFacets> = AppResult.Success(RecipeFacets())
        override suspend fun getRecipe(id: Int): AppResult<Recipe> = AppResult.Failure(AppError.Unknown)
    }

    private fun source(repository: FakeRepository, query: String = "", sort: RecipeSort = RecipeSort.Default) =
        RecipesPagingSource(GetRecipesPageUseCase(repository), query, sort)

    private fun refresh(key: Int?, size: Int) =
        PagingSource.LoadParams.Refresh(key = key, loadSize = size, placeholdersEnabled = false)

    @Test
    fun firstPageStartsAtZeroAndPointsToTheNextOffset() = runTest {
        val repository = FakeRepository(total = 25)
        val result = source(repository).load(refresh(key = null, size = 10))

        val page = assertIs<PagingSource.LoadResult.Page<Int, Recipe>>(result)
        assertEquals(10, page.data.size)
        assertEquals(0, repository.lastSkip)
        assertEquals(10, page.nextKey)
        assertNull(page.prevKey)
    }

    @Test
    fun lastPageHasNoNextKey() = runTest {
        val repository = FakeRepository(total = 25)
        val result = source(repository).load(refresh(key = 20, size = 10))

        val page = assertIs<PagingSource.LoadResult.Page<Int, Recipe>>(result)
        assertEquals(5, page.data.size)
        assertNull(page.nextKey)
    }

    @Test
    fun pageThatEndsExactlyAtTheTotalHasNoNextKey() = runTest {
        val result = source(FakeRepository(total = 20)).load(refresh(key = 10, size = 10))
        assertNull(assertIs<PagingSource.LoadResult.Page<Int, Recipe>>(result).nextKey)
    }

    @Test
    fun queryAndSortAreSentToTheServer() = runTest {
        val repository = FakeRepository(total = 5)
        source(repository, query = "pasta", sort = RecipeSort.Rating).load(refresh(key = null, size = 10))

        assertEquals("pasta", repository.lastQuery)
        assertEquals(RecipeSort.Rating, repository.lastSort)
        assertEquals(10, repository.lastLimit)
    }

    @Test
    fun failureBecomesLoadResultErrorWithTheTypedError() = runTest {
        val result = source(FakeRepository(total = 5, failure = AppError.Network)).load(refresh(key = null, size = 10))

        val error = assertIs<PagingSource.LoadResult.Error<Int, Recipe>>(result)
        assertEquals(AppError.Network, error.throwable.toAppError())
    }
}
