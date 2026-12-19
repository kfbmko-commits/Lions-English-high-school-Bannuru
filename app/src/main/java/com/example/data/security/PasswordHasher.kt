package com.example.data.security

import android.os.Build
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Secure salted PBKDF2 password hashing for local device accounts.
 * Uses PBKDF2WithHmacSHA256 on API 26+ (and PBKDF2WithHmacSHA1 fallback on API 24-25).
 * Never logs or exposes plaintext passwords.
 */
object PasswordHasher {
    private const val SALT_BYTES = 16
    private const val KEY_LENGTH_BITS = 256
    private const val ITERATIONS = 100_000
    private const val ALG_SHA256 = "PBKDF2WithHmacSHA256"
    private const val ALG_SHA1 = "PBKDF2WithHmacSHA1"

    data class HashedPassword(
        val hash: String,
        val salt: String
    )

    private fun preferredAlgorithm(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ALG_SHA256 else ALG_SHA1
    }

    fun hashPassword(password: CharArray): HashedPassword {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val alg = preferredAlgorithm()
        val derived = deriveKey(password, salt, alg, ITERATIONS)
        val encodedSalt = encodeBase64(salt)
        val encodedHash = "$alg:$ITERATIONS:${encodeBase64(derived)}"
        return HashedPassword(hash = encodedHash, salt = encodedSalt)
    }

    fun verifyPassword(password: CharArray, storedHash: String, storedSalt: String): Boolean {
        return try {
            val parts = storedHash.split(":")
            if (parts.size != 3) return false
            val alg = parts[0]
            val iterations = parts[1].toIntOrNull() ?: return false
            val expectedBytes = decodeBase64(parts[2])
            val saltBytes = decodeBase64(storedSalt)
            val actualBytes = deriveKey(password, saltBytes, alg, iterations)
            MessageDigest.isEqual(expectedBytes, actualBytes)
        } catch (_: Exception) {
            false
        }
    }

    private fun deriveKey(
        password: CharArray,
        salt: ByteArray,
        algorithm: String,
        iterations: Int
    ): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(algorithm)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun encodeBase64(bytes: ByteArray): String {
        return android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
    }

    private fun decodeBase64(value: String): ByteArray {
        return android.util.Base64.decode(value, android.util.Base64.NO_WRAP)
    }
}
