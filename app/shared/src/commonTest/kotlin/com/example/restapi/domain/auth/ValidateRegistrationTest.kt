package com.example.restapi.domain.auth

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ValidateRegistrationTest {

    private val email = ValidateEmailUseCase()
    private val name = ValidateNameUseCase()

    @Test
    fun emailRules() {
        assertEquals(EmailError.Empty, email(" "))
        assertEquals(EmailError.Invalid, email("maria"))
        assertEquals(EmailError.Invalid, email("maria@host"))
        assertEquals(EmailError.Invalid, email("ma ria@host.com"))
        assertNull(email("maria@example.com"))
        assertNull(email("  maria@example.com  "))
    }

    @Test
    fun nameRules() {
        assertEquals(NameError.Empty, name(""))
        assertEquals(NameError.TooLong, name("a".repeat(51)))
        assertNull(name("Марія"))
    }
}
