package com.example.restapi.data.network

/**
 * Address of our own Ktor `:server`, which keeps the accounts (registration, login, refresh, profile).
 * The recipes still come from dummyjson. Differs per platform: the Android emulator reaches the computer as 10.0.2.2.
 */
internal expect val authServerUrl: String
