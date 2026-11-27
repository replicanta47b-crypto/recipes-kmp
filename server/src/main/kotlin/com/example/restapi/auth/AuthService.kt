package com.example.restapi.auth

import org.slf4j.LoggerFactory
import java.io.File
import java.security.SecureRandom
import java.util.Base64

enum class AuthError(val code: String) {
    InvalidRequest("invalid_request"),
    UsernameTaken("username_taken"),
    InvalidCredentials("invalid_credentials"),
    InvalidToken("invalid_token"),
}

class AuthException(val error: AuthError) : Exception(error.code)

class AuthService(
    private val users: UserStore,
    private val hasher: PasswordHasher,
    private val tokens: TokenService,
) {
    // Checked for an unknown username too, so the answer takes the same time and does not reveal which names exist.
    private val dummyHash = hasher.hash("not-a-real-password")

    fun register(request: RegisterRequest): AuthResponse {
        validate(request)
        val user = users.create(
            username = request.username.trim(),
            email = request.email.trim(),
            firstName = request.firstName.trim(),
            lastName = request.lastName.trim(),
            passwordHash = hasher.hash(request.password),
        ) ?: throw AuthException(AuthError.UsernameTaken)
        return session(user, request.expiresInMins)
    }

    fun login(request: LoginRequest): AuthResponse {
        val user = users.findByUsername(request.username.trim())
        val passwordOk = hasher.verify(request.password, user?.passwordHash ?: dummyHash)
        if (user == null || !passwordOk) throw AuthException(AuthError.InvalidCredentials)
        return session(user, request.expiresInMins)
    }

    fun refresh(request: RefreshRequest): RefreshResponse {
        val userId = tokens.verify(request.refreshToken, TokenType.Refresh) ?: throw AuthException(AuthError.InvalidToken)
        val user = users.findById(userId) ?: throw AuthException(AuthError.InvalidToken)
        val pair = session(user, request.expiresInMins)
        return RefreshResponse(pair.accessToken, pair.refreshToken)
    }

    fun me(accessToken: String): UserResponse {
        val userId = tokens.verify(accessToken, TokenType.Access) ?: throw AuthException(AuthError.InvalidToken)
        val user = users.findById(userId) ?: throw AuthException(AuthError.InvalidToken)
        return UserResponse(user.id, user.username, user.email, user.firstName, user.lastName)
    }

    private fun session(user: StoredUser, expiresInMins: Int) = AuthResponse(
        id = user.id,
        username = user.username,
        email = user.email,
        firstName = user.firstName,
        lastName = user.lastName,
        accessToken = tokens.issue(user.id, TokenType.Access, expiresInMins.coerceIn(1, MAX_ACCESS_MINUTES) * 60L),
        refreshToken = tokens.issue(user.id, TokenType.Refresh, REFRESH_TTL_SECONDS),
    )

    /** The same rules as in the app; the server cannot trust that the request came from the app. */
    private fun validate(request: RegisterRequest) {
        val username = request.username.trim()
        val valid = username.length in 3..30 &&
            username.all { it.isLetterOrDigit() || it in "._-" } &&
            request.password.length in 6..64 &&
            request.firstName.length <= 50 && request.lastName.length <= 50 &&
            (request.email.isBlank() || (request.email.contains('@') && request.email.length <= 100))
        if (!valid) throw AuthException(AuthError.InvalidRequest)
    }

    companion object {
        private const val MAX_ACCESS_MINUTES = 24 * 60
        private const val REFRESH_TTL_SECONDS = 7L * 24 * 60 * 60

        /** Accounts only in memory, a new secret on every start. For tests. */
        fun inMemory(): AuthService {
            val secret = ByteArray(32).also(SecureRandom()::nextBytes)
            return AuthService(UserStore(), PasswordHasher(iterations = 1_000), TokenService(secret))
        }

        /**
         * The real service: accounts in `users.json`, the signing secret from the environment variable
         * `AUTH_SECRET` or from the file `auth-secret.key` (created on the first start).
         * The demo account `emilys` / `emilyspass` is created when it does not exist.
         */
        fun create(): AuthService {
            val log = LoggerFactory.getLogger(AuthService::class.java)
            val hasher = PasswordHasher()
            val users = UserStore(File(System.getenv("USERS_FILE") ?: "users.json"))
            val service = AuthService(users, hasher, TokenService(loadSecret()))
            if (users.findByUsername("emilys") == null) {
                users.create("emilys", "emily.johnson@x.dummyjson.com", "Emily", "Johnson", hasher.hash("emilyspass"))
                log.info("Demo account 'emilys' created")
            }
            return service
        }

        private fun loadSecret(): ByteArray {
            System.getenv("AUTH_SECRET")?.takeIf { it.length >= 16 }?.let { return it.toByteArray(Charsets.UTF_8) }
            val file = File("auth-secret.key")
            if (file.exists()) return Base64.getDecoder().decode(file.readText().trim())
            val secret = ByteArray(32).also(SecureRandom()::nextBytes)
            file.writeText(Base64.getEncoder().encodeToString(secret))
            return secret
        }
    }
}
