package com.example.restapi.data.favorites

import com.example.restapi.domain.recipes.Recipe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InMemoryFavoritesRepositoryTest {

    private fun recipe(id: Int, name: String) = Recipe(
        id = id, name = name, ingredients = listOf("Salt", "Flour"), instructions = emptyList(),
        prepTimeMinutes = 10, cookTimeMinutes = 20, servings = 2, difficulty = "Easy", cuisine = "Italian",
        caloriesPerServing = 250, mealTypes = emptyList(), image = "", rating = 4.5, reviewCount = 3,
    )

    @Test
    fun secondToggleDeletesTheRecipe() = runTest {
        val repository = InMemoryFavoritesRepository()
        val pizza = recipe(1, "Pizza")

        repository.toggle(pizza)
        assertEquals(setOf(1), repository.observeSavedIds().first())

        repository.toggle(pizza)
        assertTrue(repository.observeSavedIds().first().isEmpty())
    }

    @Test
    fun savedRecipesKeepTheirNumbersAndIngredients() = runTest {
        val repository = InMemoryFavoritesRepository()
        repository.toggle(recipe(2, "Soup"))

        val saved = repository.observeSaved().first().single()
        assertEquals("Soup", saved.name)
        assertEquals(30, saved.totalMinutes)
        assertEquals(listOf("Salt", "Flour"), saved.ingredients)
    }

    @Test
    fun removeDeletesById() = runTest {
        val repository = InMemoryFavoritesRepository()
        repository.toggle(recipe(1, "Pizza"))
        repository.toggle(recipe(2, "Soup"))

        repository.remove(1)

        assertEquals(listOf("Soup"), repository.observeSaved().first().map { it.name })
    }
}
