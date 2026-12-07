package com.example.restapi.data.db

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

@Database(
    entities = [RecipeEntity::class, RecipeDetailsEntity::class, IngredientEntity::class],
    version = 4,
    // One change - one version: a new column with a default value is something Room can migrate by itself.
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3, spec = Migration2To3::class),
    ],
    // 3 -> 4 is not here: it is the manual MIGRATION_3_4, registered in getRoomDatabase().
)
@ConstructedBy(RecipeDatabaseConstructor::class)
abstract class RecipeDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun recipeDetailsDao(): RecipeDetailsDao
    abstract fun ingredientDao(): IngredientDao
}

/** Room generates the `actual` implementation of this object on every platform. */
@Suppress("KotlinNoActualForExpect")
expect object RecipeDatabaseConstructor : RoomDatabaseConstructor<RecipeDatabase> {
    override fun initialize(): RecipeDatabase
}

/** One configuration for all platforms: the same SQLite everywhere (bundled) and queries off the main thread. */
fun getRoomDatabase(builder: RoomDatabase.Builder<RecipeDatabase>): RecipeDatabase =
    builder
        .setDriver(BundledSQLiteDriver())
        .addMigrations(MIGRATION_3_4)
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
