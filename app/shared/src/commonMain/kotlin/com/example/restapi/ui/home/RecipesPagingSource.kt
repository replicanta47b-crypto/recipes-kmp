package com.example.restapi.ui.home

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.example.restapi.domain.common.AppError
import com.example.restapi.domain.common.AppResult
import com.example.restapi.domain.recipes.GetRecipesPageUseCase
import com.example.restapi.domain.recipes.Recipe
import com.example.restapi.domain.recipes.RecipeSort

/** Paging wants a [Throwable] in LoadResult.Error; this carries the typed error up to the UI, which translates it. */
internal class AppErrorException(val error: AppError) : Exception("Load failed: $error")

internal fun Throwable.toAppError(): AppError = (this as? AppErrorException)?.error ?: AppError.Unknown

/**
 * Loads the recipes page by page. The key is the offset (`skip`) of the page; `null` means the first page.
 * The source knows nothing about the network: it only calls the use case, so the paging types stay in the UI layer.
 * A new source is created for every new search or sort order (see the Pager factory in HomeViewModel).
 */
internal class RecipesPagingSource(
    private val getPage: GetRecipesPageUseCase,
    private val query: String,
    private val sort: RecipeSort,
) : PagingSource<Int, Recipe>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Recipe> {
        val skip = params.key ?: 0
        return when (val result = getPage(query, sort, limit = params.loadSize, skip = skip)) {
            is AppResult.Success -> {
                val page = result.data
                LoadResult.Page(
                    data = page.items,
                    prevKey = null, // the list is only ever extended at the end
                    nextKey = if (page.hasMore) skip + page.items.size else null,
                )
            }
            is AppResult.Failure -> LoadResult.Error(AppErrorException(result.error))
        }
    }

    /** `null` = a refresh starts from the first page, so the list never jumps to a stale offset. */
    override fun getRefreshKey(state: PagingState<Int, Recipe>): Int? = null
}
