package com.example.restapi.auth

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

enum class TokenType(val code: String) { Access("a"), Refresh("r") }

/**
 * Self-contained signed tokens: `base64(type:userId:expiresAt:nonce).base64(HMAC-SHA256)`.
 * The server needs no table of sessions, the signature proves that the token was issued here and
 * has not been changed, and the expiry time is inside. Access and refresh tokens cannot be swapped.
 */
class TokenService(
    private val secret: ByteArray,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val random = SecureRandom()
    private val encoder = Base64.getUrlEncoder().withoutPadding()
    private val decoder = Base64.getUrlDecoder()

    fun issue(userId: Int, type: TokenType, ttlSeconds: Long): String {
        val nonce = encoder.encodeToString(ByteArray(8).also(random::nextBytes))
        val payload = "${type.code}:$userId:${clock() / 1000 + ttlSeconds}:$nonce"
        val body = encoder.encodeToString(payload.toByteArray(Charsets.UTF_8))
        return body + "." + encoder.encodeToString(sign(body))
    }

    /** The id of the user the [token] was issued to, or `null` when it is forged, expired or of another type. */
    fun verify(token: String, type: TokenType): Int? {
        val parts = token.split(".")
        if (parts.size != 2) return null
        return try {
            val signature = decoder.decode(parts[1])
            if (!MessageDigest.isEqual(signature, sign(parts[0]))) return null
            val fields = String(decoder.decode(parts[0]), Charsets.UTF_8).split(":")
            if (fields.size != 4 || fields[0] != type.code) return null
            val expiresAt = fields[2].toLong()
            if (clock() / 1000 >= expiresAt) null else fields[1].toInt()
        } catch (e: IllegalArgumentException) { // bad base64 or a number that is not a number
            null
        }
    }

    private fun sign(body: String): ByteArray =
        Mac.getInstance("HmacSHA256").run {
            init(SecretKeySpec(secret, "HmacSHA256"))
            doFinal(body.toByteArray(Charsets.UTF_8))
        }
}
