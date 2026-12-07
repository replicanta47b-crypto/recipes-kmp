package com.example.restapi.data.db

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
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
}
