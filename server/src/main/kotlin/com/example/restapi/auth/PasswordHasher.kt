package com.example.restapi.auth

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Passwords are never stored: only `salt:hash` of PBKDF2-HMAC-SHA256 with a random salt per user,
 * so equal passwords give different records and a stolen file does not reveal the passwords.
 */
class PasswordHasher(private val iterations: Int = 120_000) {

    private val random = SecureRandom()
    private val encoder = Base64.getUrlEncoder().withoutPadding()
    private val decoder = Base64.getUrlDecoder()

    fun hash(password: String): String {
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        return encoder.encodeToString(salt) + ":" + encoder.encodeToString(derive(password, salt))
    }

    fun verify(password: String, stored: String): Boolean {
        val parts = stored.split(":")
        if (parts.size != 2) return false
        return try {
            val salt = decoder.decode(parts[0])
            val expected = decoder.decode(parts[1])
            // Constant-time comparison: the time does not depend on how many bytes match.
            MessageDigest.isEqual(expected, derive(password, salt))
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    private fun derive(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private companion object {
        const val SALT_BYTES = 16
        const val KEY_BITS = 256
    }
}
