package com.example.restapi.di

import com.example.restapi.data.db.getDatabaseBuilder
import eu.anifantakis.lib.ksafe.KSafe
import org.koin.android.ext.koin.androidApplication
import org.koin.dsl.module

internal actual val platformModule = module {
    includes(roomModule { getDatabaseBuilder(androidApplication()) })
    single { KSafe(androidApplication()) }
}
