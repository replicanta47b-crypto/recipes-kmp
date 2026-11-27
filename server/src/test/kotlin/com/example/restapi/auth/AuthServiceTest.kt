package com.example.restapi.auth

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class AuthServiceTest {

    private val service = AuthService.inMemory()

    private fun register(username: String = "maria", password: String = "secret1") =
        service.register(RegisterRequest(username = username, password = password, email = "m@example.com", firstName = "Maria", lastName = "K"))

    @Test
    fun registeredUserCanLoginAndReadProfile() {
        val created = register()
        val login = service.login(LoginRequest("maria", "secret1"))
        assertEquals(created.id, login.id)
        assertEquals("maria", service.me(login.accessToken).username)
    }

    @Test
    fun usernameIsUniqueIgnoringCase() {
        register("maria")
        assertEquals(AuthError.UsernameTaken, assertFailsWith<AuthException> { register("MARIA") }.error)
    }

    @Test
    fun wrongPasswordOrUnknownUserIsRejectedTheSameWay() {
        register()
        assertEquals(AuthError.InvalidCredentials, assertFailsWith<AuthException> { service.login(LoginRequest("maria", "nope-nope")) }.error)
        assertEquals(AuthError.InvalidCredentials, assertFailsWith<AuthException> { service.login(LoginRequest("ghost", "secret1")) }.error)
    }

    @Test
    fun invalidRegistrationIsRejected() {
        assertEquals(AuthError.InvalidRequest, assertFailsWith<AuthException> { register(username = "ab") }.error)
        assertEquals(AuthError.InvalidRequest, assertFailsWith<AuthException> { register(username = "bad name!") }.error)
        assertEquals(AuthError.InvalidRequest, assertFailsWith<AuthException> { register(password = "123") }.error)
    }

    @Test
    fun refreshGivesNewTokensAndAccessTokenCannotBeUsedAsRefresh() {
        val session = register()
        val refreshed = service.refresh(RefreshRequest(session.refreshToken))
        assertNotEquals(session.accessToken, refreshed.accessToken)
        assertEquals("maria", service.me(refreshed.accessToken).username)
        assertEquals(AuthError.InvalidToken, assertFailsWith<AuthException> { service.refresh(RefreshRequest(session.accessToken)) }.error)
        assertEquals(AuthError.InvalidToken, assertFailsWith<AuthException> { service.me(session.refreshToken) }.error)
    }

    @Test
    fun tamperedAndExpiredTokensAreRejected() {
        val tokens = TokenService(ByteArray(32) { it.toByte() }, clock = { 1_000_000L })
        val token = tokens.issue(7, TokenType.Access, ttlSeconds = 60)
        assertEquals(7, tokens.verify(token, TokenType.Access))
        assertNull(tokens.verify(token + "x", TokenType.Access))
        assertNull(tokens.verify("garbage", TokenType.Access))
        val later = TokenService(ByteArray(32) { it.toByte() }, clock = { 1_000_000L + 61_000L })
        assertNull(later.verify(token, TokenType.Access))
    }

    @Test
    fun passwordHashIsSaltedAndVerifiable() {
        val hasher = PasswordHasher(iterations = 1_000)
        val a = hasher.hash("secret1")
        val b = hasher.hash("secret1")
        assertNotEquals(a, b)
        assertEquals(true, hasher.verify("secret1", a))
        assertEquals(false, hasher.verify("secret2", a))
    }
}
