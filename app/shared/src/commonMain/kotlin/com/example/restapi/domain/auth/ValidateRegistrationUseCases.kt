package com.example.restapi.domain.auth

internal enum class EmailError { Empty, Invalid }

internal class ValidateEmailUseCase {
    operator fun invoke(email: String): EmailError? = when {
        email.isBlank() -> EmailError.Empty
        !EMAIL.matches(email.trim()) -> EmailError.Invalid
        else -> null
    }

    private companion object {
        val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    }
}

internal enum class NameError { Empty, TooLong }

internal class ValidateNameUseCase {
    operator fun invoke(name: String): NameError? = when {
        name.isBlank() -> NameError.Empty
        name.trim().length > MAX_LENGTH -> NameError.TooLong
        else -> null
    }

    companion object {
        const val MAX_LENGTH = 50
    }
}
