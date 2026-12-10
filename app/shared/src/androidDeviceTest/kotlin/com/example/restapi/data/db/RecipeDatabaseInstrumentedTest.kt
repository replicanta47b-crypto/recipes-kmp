package com.example.restapi.data.db

import androidx.room3.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.restapi.testing.sampleRecipe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Instrumented tests: they run on an Android device or an emulator, with the real Android file system and the
 * same Room database that the app uses. Run: `./gradlew :app:shared:connectedAndroidDeviceTest`
 * (or the green arrow next to the class in Android Studio with a running emulator).
 *
 * Every test starts with an empty database file and removes it afterwards.
 */
@RunWith(AndroidJUnit4::class)
class RecipeDatabaseInstrumentedTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val dbFile = context.getDatabasePath("recipes-instrumented-test.db")

    private lateinit var database: RecipeDatabase
    private lateinit var repository: RoomFavoritesRepository

    private val recipe = RecipeEntity(id = 1, name = "Pizza", cuisine = "Italian", image = "", rating = 4.5, difficulty = "Easy")
    private val details = RecipeDetailsEntity(recipeId = 1, servings = 4, prepTimeMinutes = 10, cookTimeMinutes = 20, caloriesPerServing = 300)
    private fun ingredients(vararg names: String) = names.mapIndexed { i, n -> IngredientEntity(recipeId = 1, position = i, name = n, note = "") }

    @Before
    fun openDatabase() {
        deleteFiles()
        database = getRoomDatabase(Room.databaseBuilder<RecipeDatabase>(context = context, name = dbFile.absolutePath))
        repository = RoomFavoritesRepository(database)
    }

    @After
    fun closeDatabase() {
        database.close()
        deleteFiles()
    }

    private fun deleteFiles() {
        listOf("", "-wal", "-shm").forEach { suffix -> context.getDatabasePath(dbFile.name + suffix).delete() }
    }

    @Test
    fun databaseFileIsCreatedOnTheDevice() = runTest {
        database.recipeDao().count(1) // the first query opens the file
        assertTrue(dbFile.exists())
    }

    @Test
    fun saveWritesTheWholeAggregate() = runTest {
        val dao = database.recipeDao()

        dao.save(recipe, details, ingredients("Flour", "Cheese"))

        assertEquals(listOf(1), dao.observeIds().first())
        assertEquals(details, dao.observeRecipeWithDetails().first().single().details)
        assertEquals(listOf("Flour", "Cheese"), dao.observeRecipeWithIngredients().first().single().ingredients.map { it.name })
    }

    @Test
    fun savingTheSameRecipeAgainReplacesItsIngredients() = runTest {
        val dao = database.recipeDao()
        dao.save(recipe, details, ingredients("Flour", "Cheese"))

        dao.save(recipe.copy(name = "Pizza 2"), details, ingredients("Tomato"))

        val saved = dao.observeRecipeWithIngredients().first().single()
        assertEquals("Pizza 2", saved.recipe.name)
        assertEquals(listOf("Tomato"), saved.ingredients.map { it.name })
    }

    @Test
    fun deletingARecipeDeletesItsChildrenToo() = runTest {
        val dao = database.recipeDao()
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
    fun toggleSavesAndThenRemovesTheRecipe() = runTest {
        val pizza = sampleRecipe(id = 7, name = "Pizza")

        repository.toggle(pizza)
        assertEquals(setOf(7), repository.observeSavedIds().first())

        repository.toggle(pizza)
        assertTrue(repository.observeSavedIds().first().isEmpty())
    }

    @Test
    fun aSavedRecipeComesBackWithAllItsData() = runTest {
        repository.toggle(sampleRecipe(id = 7, name = "Pizza", difficulty = "Medium", ingredients = listOf("Flour", "Fresh mozzarella cheese, sliced")))

        val saved = repository.observeSaved().first().single()
        assertEquals("Pizza", saved.name)
        assertEquals("Medium", saved.difficulty)
        assertEquals(30, saved.totalMinutes)
        assertEquals(listOf("Flour", "Fresh mozzarella cheese, sliced"), saved.ingredients)
    }

    @Test
    fun theDataSurvivesClosingAndReopeningTheDatabase() = runTest {
        repository.toggle(sampleRecipe(id = 3, name = "Soup"))
        database.close()

        database = getRoomDatabase(Room.databaseBuilder<RecipeDatabase>(context = context, name = dbFile.absolutePath))
        repository = RoomFavoritesRepository(database)

        assertEquals(setOf(3), repository.observeSavedIds().first())
    }
}
