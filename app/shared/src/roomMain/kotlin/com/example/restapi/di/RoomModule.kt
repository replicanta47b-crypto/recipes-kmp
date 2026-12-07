package com.example.restapi.di

import androidx.room3.RoomDatabase
import com.example.restapi.data.db.RecipeDatabase
import com.example.restapi.data.db.RoomFavoritesRepository
import com.example.restapi.data.db.getRoomDatabase
import com.example.restapi.domain.favorites.FavoritesRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.scope.Scope
import org.koin.dsl.module

/**
 * The database of Android, iOS and desktop. Each platform only tells where the file lives (the builder);
 * everything else is shared. `single`: the app must have exactly one instance of the database.
 */
internal fun roomModule(createBuilder: Scope.() -> RoomDatabase.Builder<RecipeDatabase>) = module {
    single { getRoomDatabase(createBuilder()) }
    singleOf(::RoomFavoritesRepository) { bind<FavoritesRepository>() }
}
