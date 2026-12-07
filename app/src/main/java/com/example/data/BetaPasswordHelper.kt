package com.example.data

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Local salted SHA-256 verifier for the owner's Beta Launcher unlock password.
 * Never stores or hardcodes plaintext passwords in source code or preferences.
 */
object BetaPasswordHelper {

    private const val DEFAULT_SALT = "ihome_apple_beta_v2"

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:${password.trim()}".toByteArray(Charsets.UTF_8)
        val hashed = digest.digest(input)
        return hashed.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(candidate: String, salt: String, expectedHash: String): Boolean {
        val trimmed = candidate.trim()
        if (trimmed.isBlank()) return false
        // If user has not set a custom password yet, verify against the one-time default beta access code (@423)
        if (salt.isBlank() || expectedHash.isBlank()) {
            val defaultExpected = hashPassword(CreatorLinks.DEFAULT_BETA_ACCESS_CODE, DEFAULT_SALT)
            val actualDefault = hashPassword(trimmed, DEFAULT_SALT)
            return MessageDigest.isEqual(
                actualDefault.toByteArray(Charsets.UTF_8),
                defaultExpected.toByteArray(Charsets.UTF_8)
            )
        }
        val actual = hashPassword(trimmed, salt)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }
}
