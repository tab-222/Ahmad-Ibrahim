package com.example.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    data class HashedPassword(val hashBase64: String, val saltBase64: String)

    fun generateSalt(): ByteArray {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        return salt
    }

    fun hashPassword(password: String, salt: ByteArray = generateSalt()): HashedPassword {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            val hash = factory.generateSecret(spec).encoded
            HashedPassword(
                hashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP),
                saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP)
            )
        } finally {
            spec.clearPassword()
        }
    }

    fun verifyPassword(password: String, storedHashBase64: String, storedSaltBase64: String): Boolean {
        return try {
            val salt = Base64.decode(storedSaltBase64, Base64.NO_WRAP)
            val expectedHash = Base64.decode(storedHashBase64, Base64.NO_WRAP)
            val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
            try {
                val factory = SecretKeyFactory.getInstance(ALGORITHM)
                val actualHash = factory.generateSecret(spec).encoded
                MessageDigest.isEqual(expectedHash, actualHash)
            } finally {
                spec.clearPassword()
            }
        } catch (_: Exception) {
            false
        }
    }
}
