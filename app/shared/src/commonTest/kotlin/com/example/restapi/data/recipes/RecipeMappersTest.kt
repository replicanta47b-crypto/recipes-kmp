package com.example.restapi.data.recipes

import com.example.restapi.domain.favorites.toSaved
import com.example.restapi.testing.sampleRecipe
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RecipeMappersTest {

    private val dto = RecipeDto(
        id = 3,
        name = "Margherita Pizza",
        ingredients = listOf("Pizza dough", "Fresh mozzarella cheese, sliced"),
        instructions = listOf("Preheat", "Bake"),
        prepTimeMinutes = 20,
        cookTimeMinutes = 15,
        servings = 4,
        difficulty = "Medium",
        cuisine = "Italian",
        caloriesPerServing = 300,
        mealType = listOf("Dinner", "Lunch"),
        image = "https://example.com/pizza.png",
        rating = 4.6,
        reviewCount = 98,
    )

    @Test
    fun dtoIsMappedToTheDomainRecipe() {
        val recipe = dto.toDomain()

        assertEquals(3, recipe.id)
        assertEquals("Margherita Pizza", recipe.name)
        assertEquals(dto.ingredients, recipe.ingredients)
        assertEquals(dto.instructions, recipe.instructions)
        assertEquals("Medium", recipe.difficulty)
        assertEquals("Italian", recipe.cuisine)
        assertEquals(300, recipe.caloriesPerServing)
        assertEquals(4.6, recipe.rating)
        assertEquals(98, recipe.reviewCount)
    }

    @Test
    fun theJsonFieldMealTypeBecomesMealTypes() {
        assertEquals(listOf("Dinner", "Lunch"), dto.toDomain().mealTypes)
    }

    @Test
    fun totalTimeIsPrepPlusCook() {
        assertEquals(35, dto.toDomain().totalMinutes)
    }

    @Test
    fun aDtoWithOnlyIdAndNameGetsSafeDefaults() {
        val recipe = RecipeDto(id = 1, name = "Toast").toDomain()

        assertTrue(recipe.ingredients.isEmpty())
        assertTrue(recipe.instructions.isEmpty())
        assertTrue(recipe.mealTypes.isEmpty())
        assertEquals(0, recipe.totalMinutes)
        assertEquals("", recipe.image)
        assertEquals(0.0, recipe.rating)
    }

    @Test
    fun recipeIsReducedToTheSavedRecipe() {
        val saved = sampleRecipe(id = 9, name = "Soup", difficulty = "Hard").toSaved()

        assertEquals(9, saved.id)
        assertEquals("Soup", saved.name)
        assertEquals("Hard", saved.difficulty)
        assertEquals(listOf("Flour", "Fresh mozzarella cheese, sliced"), saved.ingredients)
        assertEquals(30, saved.totalMinutes)
    }
}
