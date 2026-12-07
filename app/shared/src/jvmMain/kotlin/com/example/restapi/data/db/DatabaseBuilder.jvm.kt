package com.example.restapi.data.db

import androidx.room3.Room
import androidx.room3.RoomDatabase
import java.io.File

/** `~/.recipe_book/recipes.db`, next to the encrypted tokens: it must survive a restart of the app. */
fun getDatabaseBuilder(): RoomDatabase.Builder<RecipeDatabase> {
    val folder = File(System.getProperty("user.home"), ".recipe_book").apply { mkdirs() }
    return Room.databaseBuilder<RecipeDatabase>(name = File(folder, "recipes.db").absolutePath)
}
