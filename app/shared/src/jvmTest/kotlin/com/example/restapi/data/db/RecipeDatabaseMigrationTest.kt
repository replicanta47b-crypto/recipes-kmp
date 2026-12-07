package com.example.restapi.data.db

import androidx.room3.Room
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Real database files, real SQLite. The old versions are created from the exported schemas
 * (`app/shared/schemas/.../1.json`, `2.json`, ...), so these files must be in Git.
 * Run: `./gradlew :app:shared:jvmTest`
 */
class RecipeDatabaseMigrationTest {

    private val dbFile: Path = Files.createTempFile("recipes-migration", ".db").also { it.toFile().deleteOnExit() }

    private fun helper() = MigrationTestHelper(
        schemaDirectoryPath = Path.of("schemas"), // the working directory of the tests is app/shared
        databasePath = dbFile,
        driver = BundledSQLiteDriver(),
        databaseClass = RecipeDatabase::class,
        databaseFactory = { RecipeDatabaseConstructor.initialize() },
        autoMigrationSpecs = listOf(Migration2To3()),
    )

    @Test
    fun migrate1To2_oldRowsGetTheDefaultDifficulty() = runTest {
        val helper = helper()
        val v1 = helper.createDatabase(1)
        // Version 1 has no `difficulty`. The DAOs expect the newest schema, so the old data is written with SQL.
        v1.execSQL("INSERT INTO recipe (id, title, cuisine, image, rating) VALUES (1, 'Pizza', 'Italian', '', 4.6)")
        v1.execSQL("INSERT INTO recipe (id, title, cuisine, image, rating) VALUES (2, 'Soup', 'French', '', 4.1)")
        v1.close()

        val v2 = helper.runMigrationsAndValidate(2, emptyList())

        val difficulties = v2.prepare("SELECT difficulty FROM recipe ORDER BY id").use { statement ->
            buildList { while (statement.step()) add(statement.getText(0)) }
        }
        assertEquals(listOf("Easy", "Easy"), difficulties)
        v2.close()
    }

    @Test
    fun migrate2To3_theRenamedColumnKeepsItsData() = runTest {
        val helper = helper()
        val v2 = helper.createDatabase(2)
        v2.execSQL("INSERT INTO recipe (id, title, cuisine, image, rating, difficulty) VALUES (7, 'Tiramisu', 'Italian', '', 4.8, 'Medium')")
        v2.close()

        val v3 = helper.runMigrationsAndValidate(3, emptyList())

        v3.prepare("SELECT name, difficulty FROM recipe WHERE id = 7").use { statement ->
            assertEquals(true, statement.step())
            assertEquals("Tiramisu", statement.getText(0))
            assertEquals("Medium", statement.getText(1))
        }
        v3.close()
    }

    @Test
    fun migrate3To4_ingredientTextIsSplitAndNothingIsLost() = runTest {
        val helper = helper()
        val v3 = helper.createDatabase(3)
        v3.execSQL("INSERT INTO recipe (id, name, cuisine, image, rating, difficulty) VALUES (1, 'Pizza', 'Italian', '', 4.6, 'Easy')")
        v3.execSQL("INSERT INTO recipe_details (recipeId, servings, prepTimeMinutes, cookTimeMinutes, caloriesPerServing) VALUES (1, 4, 20, 15, 300)")
        v3.execSQL("INSERT INTO ingredient (id, recipeId, position, text) VALUES (10, 1, 0, 'Pizza dough')")
        v3.execSQL("INSERT INTO ingredient (id, recipeId, position, text) VALUES (11, 1, 1, 'Fresh mozzarella cheese, sliced')")
        v3.execSQL("INSERT INTO ingredient (id, recipeId, position, text) VALUES (12, 1, 2, 'Salt, black pepper, to taste')")
        v3.close()

        val v4 = helper.runMigrationsAndValidate(4, listOf(MIGRATION_3_4))

        // The ids and the link to the recipe are the same, the text is cut at the first comma.
        val rows = v4.prepare(
            "SELECT i.id, i.name, i.note, r.name FROM ingredient i JOIN recipe r ON r.id = i.recipeId ORDER BY i.position",
        ).use { statement ->
            buildList { while (statement.step()) add(listOf(statement.getLong(0).toString(), statement.getText(1), statement.getText(2), statement.getText(3))) }
        }
        assertEquals(
            listOf(
                listOf("10", "Pizza dough", "", "Pizza"),
                listOf("11", "Fresh mozzarella cheese", "sliced", "Pizza"),
                listOf("12", "Salt", "black pepper, to taste", "Pizza"),
            ),
            rows,
        )
        v4.close()
    }

    @Test
    fun migrateAll_aDatabaseCreatedInVersion1OpensInVersion4() = runTest {
        // A file written by the first version of the app...
        val helper = helper()
        val v1 = helper.createDatabase(1)
        v1.execSQL("INSERT INTO recipe (id, title, cuisine, image, rating) VALUES (5, 'Pasta', 'Italian', '', 4.4)")
        v1.execSQL("INSERT INTO recipe_details (recipeId, servings, prepTimeMinutes, cookTimeMinutes, caloriesPerServing) VALUES (5, 2, 10, 10, 400)")
        v1.execSQL("INSERT INTO ingredient (recipeId, position, text) VALUES (5, 0, 'Spaghetti, 200 g')")
        v1.close()

        // ...is opened by the real database class of the app, with all the migrations and the real DAOs.
        val database = getRoomDatabase(Room.databaseBuilder<RecipeDatabase>(name = dbFile.toString()))
        try {
            val saved = RoomFavoritesRepository(database).observeSaved().first().single()
            assertEquals("Pasta", saved.name)
            assertEquals("Easy", saved.difficulty)
            assertEquals(20, saved.totalMinutes)
            assertEquals(listOf("Spaghetti, 200 g"), saved.ingredients)
        } finally {
            database.close()
        }
    }
}
