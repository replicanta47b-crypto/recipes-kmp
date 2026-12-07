package com.example.restapi.data.db

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase

fun getDatabaseBuilder(context: Context): RoomDatabase.Builder<RecipeDatabase> {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath("recipes.db")
    return Room.databaseBuilder<RecipeDatabase>(context = appContext, name = dbFile.absolutePath)
}
