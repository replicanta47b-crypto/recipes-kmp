package com.example.restapi.auth

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class StoredUser(
    val id: Int,
    val username: String,
    val email: String,
    val firstName: String,
    val lastName: String,
    val passwordHash: String,
)

/** The accounts. With a [file] they survive a restart of the server; without it they live in memory (tests). */
class UserStore(private val file: File? = null) {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val users = mutableListOf<StoredUser>()

    init {
        if (file != null && file.exists()) {
            users += json.decodeFromString(ListSerializer(StoredUser.serializer()), file.readText())
        }
    }

    @Synchronized
    fun findByUsername(username: String): StoredUser? = users.firstOrNull { it.username.equals(username, ignoreCase = true) }

    @Synchronized
    fun findById(id: Int): StoredUser? = users.firstOrNull { it.id == id }

    /** Adds the account, or returns `null` when the username is already taken (case-insensitively). */
    @Synchronized
    fun create(username: String, email: String, firstName: String, lastName: String, passwordHash: String): StoredUser? {
        if (findByUsername(username) != null) return null
        val user = StoredUser((users.maxOfOrNull { it.id } ?: 0) + 1, username, email, firstName, lastName, passwordHash)
        users += user
        file?.writeText(json.encodeToString(ListSerializer(StoredUser.serializer()), users))
        return user
    }
}
