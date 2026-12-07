package com.example.restapi.di

import com.example.restapi.data.favorites.InMemoryFavoritesRepository
import com.example.restapi.domain.favorites.FavoritesRepository
import eu.anifantakis.lib.ksafe.KSafe
import org.koin.dsl.module

internal actual val platformModule = module {
    // No database on the web yet: favourites are kept in memory.
    single<FavoritesRepository> { InMemoryFavoritesRepository() }
    single { KSafe() }
}
