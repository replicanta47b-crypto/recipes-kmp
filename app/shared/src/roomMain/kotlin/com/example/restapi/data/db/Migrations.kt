package com.example.restapi.data.db

import androidx.room3.RenameColumn
import androidx.room3.migration.AutoMigrationSpec
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Room cannot know that `title` became `name` (it looks like "one column dropped, another one added"),
 * so the build stops with an error until this specification tells it.
 */
@RenameColumn(tableName = "recipe", fromColumnName = "title", toColumnName = "name")
class Migration2To3 : AutoMigrationSpec

/**
 * 3 -> 4, by hand: one column becomes two, and Room cannot invent how to cut the old text.
 * The recipe is: create the new table (the SQL is copied from 4.json) -> copy the rows with a conversion ->
 * drop the old table -> rename the new one -> create the indices. The ids of the rows and the links to
 * the recipes are copied unchanged.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `ingredient_new` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`recipeId` INTEGER NOT NULL, " +
                "`position` INTEGER NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`note` TEXT NOT NULL, " +
                "FOREIGN KEY(`recipeId`) REFERENCES `recipe`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
        )
        // Before the first comma is the name, after it is the note ("" when there is no comma).
        connection.execSQL(
            "INSERT INTO `ingredient_new` (`id`, `recipeId`, `position`, `name`, `note`) " +
                "SELECT `id`, `recipeId`, `position`, " +
                "CASE WHEN instr(`text`, ',') > 0 THEN trim(substr(`text`, 1, instr(`text`, ',') - 1)) ELSE trim(`text`) END, " +
                "CASE WHEN instr(`text`, ',') > 0 THEN trim(substr(`text`, instr(`text`, ',') + 1)) ELSE '' END " +
                "FROM `ingredient`",
        )
        connection.execSQL("DROP TABLE `ingredient`")
        connection.execSQL("ALTER TABLE `ingredient_new` RENAME TO `ingredient`")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_ingredient_recipeId` ON `ingredient` (`recipeId`)")
    }
}
