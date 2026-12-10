package com.example.restapi.data.auth

import com.example.restapi.data.auth.model.LoginResponseDto
import com.example.restapi.data.auth.model.UserDto
import com.example.restapi.data.auth.model.toDomain
import com.example.restapi.data.auth.model.toUser
import com.example.restapi.domain.auth.User
import kotlin.test.Test
import kotlin.test.assertEquals

class AuthMappersTest {

    @Test
    fun userDtoIsMappedFieldByField() {
        val dto = UserDto(id = 5, username = "emilys", email = "emily@example.com", firstName = "Emily", lastName = "Johnson")

        assertEquals(User(5, "emilys", "Emily", "Johnson", "emily@example.com"), dto.toDomain())
    }

    @Test
    fun loginResponseGivesTheUserAndLeavesTheTokensOut() {
        val dto = LoginResponseDto(
            id = 7, username = "michaelw", email = "m@example.com", firstName = "Michael", lastName = "Williams",
            accessToken = "access", refreshToken = "refresh",
        )

        val user = dto.toUser()

        // `User` has no token fields at all: the tokens never leave the data layer through this mapper.
        assertEquals(User(7, "michaelw", "Michael", "Williams", "m@example.com"), user)
    }

    @Test
    fun missingOptionalFieldsBecomeEmptyStrings() {
        val user = UserDto(id = 1, username = "bob").toDomain()

        assertEquals("", user.email)
        assertEquals("", user.firstName)
        assertEquals("", user.lastName)
    }

    @Test
    fun displayNameUsesTheFullNameOrFallsBackToTheUsername() {
        assertEquals("Emily Johnson", UserDto(1, "emilys", "e@e.com", "Emily", "Johnson").toDomain().displayName)
        assertEquals("bob", UserDto(2, "bob").toDomain().displayName)
        assertEquals("Emily", UserDto(3, "emilys", firstName = "Emily").toDomain().displayName)
    }
}
