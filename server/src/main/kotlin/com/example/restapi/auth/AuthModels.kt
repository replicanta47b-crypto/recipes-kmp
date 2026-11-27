package com.example.restapi.auth

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequest(
    val username: String,
    val password: String,
    val email: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val expiresInMins: Int = 30,
)

@Serializable
data class LoginRequest(
    val username: String,
    val password: String,
    val expiresInMins: Int = 30,
)

@Serializable
data class RefreshRequest(
    val refreshToken: String,
    val expiresInMins: Int = 30,
)

/** The profile together with the tokens: the same shape as the answer of dummyjson, so the app reads both alike. */
@Serializable
data class AuthResponse(
    val id: Int,
    val username: String,
    val email: String,
    val firstName: String,
    val lastName: String,
    val accessToken: String,
    val refreshToken: String,
)

@Serializable
data class RefreshResponse(
    val accessToken: String,
    val refreshToken: String,
)

@Serializable
data class UserResponse(
    val id: Int,
    val username: String,
    val email: String,
    val firstName: String,
    val lastName: String,
)

@Serializable
data class ErrorResponse(val error: String)
