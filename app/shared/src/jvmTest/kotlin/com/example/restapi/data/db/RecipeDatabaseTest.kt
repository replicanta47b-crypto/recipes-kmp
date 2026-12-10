package com.example.restapi.data.db

import androidx.room3.Room
import com.example.restapi.testing.sampleRecipe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * The same checks as `RecipeDatabaseInstrumentedTest` (androidDeviceTest), but they run on the desktop JVM, so they
 * need no emulator: `./gradlew :app:shared:jvmTest`. Every test opens its own empty database file.
 */
class RecipeDatabaseTest {

    private val dbFile = Files.createTempFile("recipes-db-test", ".db").also { it.toFile().deleteOnExit() }
    private val database = getRoomDatabase(Room.databaseBuilder<RecipeDatabase>(name = dbFile.toString()))
    private val dao = database.recipeDao()
    private val repository = RoomFavoritesRepository(database)

    @AfterTest
    fun tearDown() = database.close()

    private val recipe = RecipeEntity(id = 1, name = "Pizza", cuisine = "Italian", image = "", rating = 4.5, difficulty = "Easy")
    private val details = RecipeDetailsEntity(recipeId = 1, servings = 4, prepTimeMinutes = 10, cookTimeMinutes = 20, caloriesPerServing = 300)
    private fun ingredients(vararg names: String) = names.mapIndexed { i, n -> IngredientEntity(recipeId = 1, position = i, name = n, note = "") }

    @Test
    fun saveWritesTheWholeAggregate() = runTest {
        dao.save(recipe, details, ingredients("Flour", "Cheese"))

        assertEquals(listOf(1), dao.observeIds().first())
        assertEquals(details, dao.observeRecipeWithDetails().first().single().details)
        assertEquals(listOf("Flour", "Cheese"), dao.observeRecipeWithIngredients().first().single().ingredients.map { it.name })
    }

    @Test
    fun savingTheSameRecipeAgainReplacesItsIngredients() = runTest {
        dao.save(recipe, details, ingredients("Flour", "Cheese"))

        dao.save(recipe.copy(name = "Pizza 2"), details, ingredients("Tomato"))

        val saved = dao.observeRecipeWithIngredients().first().single()
        assertEquals("Pizza 2", saved.recipe.name)
        assertEquals(listOf("Tomato"), saved.ingredients.map { it.name })
    }

    @Test
    fun deletingARecipeDeletesItsChildrenToo() = runTest {
        dao.save(recipe, details, ingredients("Flour", "Cheese"))

        dao.deleteById(1)

        assertTrue(dao.observeIds().first().isEmpty())
        assertTrue(database.recipeDetailsDao().observeAll().first().isEmpty())
        assertTrue(database.ingredientDao().observeAll().first().isEmpty())
    }

    @Test
    fun aChildOfAMissingRecipeIsRejectedByTheForeignKey() = runTest {
        assertFailsWith<Exception> { database.recipeDetailsDao().upsert(details) }
    }

    @Test
    fun countTellsWhetherTheRecipeIsSaved() = runTest {
        assertEquals(0, dao.count(1))

        dao.save(recipe, details, emptyList())

        assertEquals(1, dao.count(1))
    }

    @Test
    fun toggleSavesAndThenRemovesTheRecipe() = runTest {
        val pizza = sampleRecipe(id = 7, name = "Pizza")

        repository.toggle(pizza)
        assertEquals(setOf(7), repository.observeSavedIds().first())

        repository.toggle(pizza)
        assertTrue(repository.observeSavedIds().first().isEmpty())
    }

    @Test
    fun aSavedRecipeComesBackWithAllItsData() = runTest {
        val original = sampleRecipe(id = 7, name = "Pizza", difficulty = "Medium", ingredients = listOf("Flour", "Fresh mozzarella cheese, sliced"))

        repository.toggle(original)

        val saved = repository.observeSaved().first().single()
        assertEquals("Pizza", saved.name)
        assertEquals("Medium", saved.difficulty)
        assertEquals(4, saved.servings)
        assertEquals(30, saved.totalMinutes)
        assertEquals(300, saved.caloriesPerServing)
        // The ingredient is split into name and note in the database and joined back, in the original order.
        assertEquals(listOf("Flour", "Fresh mozzarella cheese, sliced"), saved.ingredients)
    }

    @Test
    fun removeDeletesTheRecipeById() = runTest {
        repository.toggle(sampleRecipe(1))
        repository.toggle(sampleRecipe(2))

        repository.remove(1)

        assertEquals(setOf(2), repository.observeSavedIds().first())
    }

    @Test
    fun observeSavedIsSortedByName() = runTest {
        repository.toggle(sampleRecipe(1, name = "Zucchini soup"))
        repository.toggle(sampleRecipe(2, name = "Apple pie"))

        assertEquals(listOf("Apple pie", "Zucchini soup"), repository.observeSaved().first().map { it.name })
    }
}
