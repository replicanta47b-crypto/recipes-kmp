package com.example.restapi.data.favorites

import com.example.restapi.domain.favorites.FavoritesRepository
import com.example.restapi.domain.favorites.SavedRecipe
import com.example.restapi.domain.favorites.toSaved
import com.example.restapi.domain.recipes.Recipe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Favourites without a database. Used on the web, where Room needs a web worker, and in tests.
 * The data lives until the page (or the process) is closed.
 */
internal class InMemoryFavoritesRepository : FavoritesRepository {

    private val saved = MutableStateFlow<Map<Int, SavedRecipe>>(emptyMap())

    override fun observeSavedIds(): Flow<Set<Int>> = saved.map { it.keys }

    override fun observeSaved(): Flow<List<SavedRecipe>> = saved.map { map -> map.values.sortedBy { it.name } }

    override suspend fun toggle(recipe: Recipe) {
        saved.update { current -> if (recipe.id in current) current - recipe.id else current + (recipe.id to recipe.toSaved()) }
    }

    override suspend fun remove(id: Int) {
        saved.update { it - id }
    }
}
