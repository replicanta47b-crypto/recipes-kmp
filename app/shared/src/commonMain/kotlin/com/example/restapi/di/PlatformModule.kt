package com.example.restapi.di

import org.koin.core.module.Module

/** Things that cannot be created in common code. KSafe (needs a Context on Android, a folder on desktop) and the favourites storage (Room, or memory on the web). */
internal expect val platformModule: Module
