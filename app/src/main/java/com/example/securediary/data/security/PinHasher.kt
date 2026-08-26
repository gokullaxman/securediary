package com.example.securediary.data.security

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PinHasher @Inject constructor() {

    fun generateSalt(): String {
        val salt = ByteArray(SALT_LENGTH_BYTES)
        SecureRandom().nextBytes(salt)
        return Base64.getEncoder().encodeToString(salt)
    }

    fun hashPin(pin: String, saltBase64: String): String {
        val salt = Base64.getDecoder().decode(saltBase64)
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance(ALGORITHM)
        val hash = factory.generateSecret(spec).encoded
        return Base64.getEncoder().encodeToString(hash)
    }

    fun verifyPin(pin: String, saltBase64: String, expectedHashBase64: String): Boolean {
        val computedHash = hashPin(pin, saltBase64)
        return slowEquals(computedHash, expectedHashBase64)
    }

    /**
     * Constant-time comparison to prevent timing attacks.
     */
    private fun slowEquals(a: String, b: String): Boolean {
        val aBytes = a.toByteArray()
        val bBytes = b.toByteArray()
        var diff = aBytes.size xor bBytes.size
        var i = 0
        while (i < aBytes.size && i < bBytes.size) {
            diff = diff or (aBytes[i].toInt() xor bBytes[i].toInt())
            i++
        }
        return diff == 0
    }

    companion object {
        const val ALGORITHM = "PBKDF2WithHmacSHA256"
        /**
         * OWASP-recommended modern iteration count for PBKDF2-HMAC-SHA256.
         * Tuned for strong brute-force resistance while keeping unlock latency sub-200ms.
         */
        const val PBKDF2_ITERATIONS = 210_000
        const val SALT_LENGTH_BYTES = 16
        const val KEY_LENGTH_BITS = 256
    }
}
