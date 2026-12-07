package com.example.restapi.data.db

import androidx.room3.RenameColumn
import androidx.room3.migration.AutoMigrationSpec

/**
 * Room cannot know that `title` became `name` (it looks like "one column dropped, another one added"),
 * so the build stops with an error until this specification tells it.
 */
@RenameColumn(tableName = "recipe", fromColumnName = "title", toColumnName = "name")
class Migration2To3 : AutoMigrationSpec
